package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import dev.shadowsoffire.apothic_attributes.api.ALObjects;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import static com.zhonz.moreenchantments.common.storage.EntityDataStorage.getEntityData;
import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getSlotEnchantmentLevel;
import static com.zhonz.moreenchantments.event.TransientAttributes.rl;
import static com.zhonz.moreenchantments.event.TransientAttributes.setTransient;

public final class IncompleteForeknowledgeEyeEffect {
    public static final String KEY_FOREKNOWLEDGE_DODGE = "zhonz_foreknowledge_dodge_prob";
    public static final String KEY_FOREKNOWLEDGE_LAST_COMBAT = "zhonz_foreknowledge_last_combat";

    private IncompleteForeknowledgeEyeEffect() {}

    private static final ResourceLocation FOREKNOWLEDGE_DODGE_MODIFIER = rl("foreknowledge_dodge");

    public static boolean tryForeknowledgeDodge(LivingEntity defender, LivingIncomingDamageEvent event) {
        if (getSlotEnchantmentLevel(defender, ModEnchantments.INCOMPLETE_FOREKNOWLEDGE_EYE, EquipmentSlot.HEAD) <= 0) {
            return false;
        }
        CompoundTag data = getEntityData(defender);
        data.putLong(KEY_FOREKNOWLEDGE_LAST_COMBAT, defender.level().getGameTime());

        if (event.isCanceled()) {
            // Apothic 已判定闪避成功:按文档向 5 个方向之一位移 1/4 格
            displaceForeknowledgeEyeDodge(defender);
            if (EffectSupport.LOGGER.isDebugEnabled()) {
                EffectSupport.LOGGER.debug("[ForeknowledgeEye] Dodged via Apothic! entity={}", defender.getName().getString());
            }
            return true;
        }

        // Apothic 事件未拦截时兜底: 该 tick 的确定性闪避判定为真则自行闪避(兼容事件顺序差异)
        if (dev.shadowsoffire.apothic_attributes.impl.AttributeEvents.isDodging(defender)) {
            displaceForeknowledgeEyeDodge(defender);
            event.setCanceled(true);
            if (EffectSupport.LOGGER.isDebugEnabled()) {
                EffectSupport.LOGGER.debug("[ForeknowledgeEye] Dodged via fallback (apoth isDodging)! entity={}", defender.getName().getString());
            }
            return true;
        }

        // 闪避失败:概率 -10%,下次 tick 同步到 DODGE_CHANCE 修饰。
        // 文档 #33(ENCHANTMENTS.md:195 / README.md:322):「每次闪避失败降低 10% 的闪避概率」,
        // 文档未给下限 —— 80% 起算第 8 次即 0%。原实现钳 5% 下限, 与文档不符;
        // 现只钳概率自身的下界 0(不再提前停在 5%)。
        float prob = data.contains(KEY_FOREKNOWLEDGE_DODGE) ? data.getFloat(KEY_FOREKNOWLEDGE_DODGE) : 0.80f;
        float newProb = Math.max(0.0f, prob - 0.10f);
        data.putFloat(KEY_FOREKNOWLEDGE_DODGE, newProb);
        if (EffectSupport.LOGGER.isDebugEnabled()) {
            // 诊断:Apothic 的属性值与该 tick 的确定性闪避判定
            var dodgeAttr = defender.getAttribute(ALObjects.Attributes.DODGE_CHANCE);
            EffectSupport.LOGGER.debug("[ForeknowledgeEye] Dodge failed! newProb={} dodgeChance={} apothIsDodging={}",
                    newProb,
                    dodgeAttr != null ? dodgeAttr.getValue() : -1.0,
                    dev.shadowsoffire.apothic_attributes.impl.AttributeEvents.isDodging(defender));
        }
        return false;
    }

    private static void displaceForeknowledgeEyeDodge(LivingEntity defender) {
        final float[] docDirections = {-90.0f, 180.0f, 90.0f, -135.0f, 135.0f}; // 左/后/右/左后/右后
        double rad = Math.toRadians(defender.getYRot() + docDirections[EffectSupport.RANDOM.nextInt(docDirections.length)]);
        defender.teleportTo(defender.getX() - Math.sin(rad) * 0.25,
                defender.getY(),
                defender.getZ() + Math.cos(rad) * 0.25);
    }

    public static void tickIncompleteForeknowledge(Player player, int tickCount) {
        CompoundTag data = getEntityData(player);
        int level = getSlotEnchantmentLevel(player, ModEnchantments.INCOMPLETE_FOREKNOWLEDGE_EYE, EquipmentSlot.HEAD);

        float prob = data.contains(KEY_FOREKNOWLEDGE_DODGE) ? data.getFloat(KEY_FOREKNOWLEDGE_DODGE) : 0.80f;
        if (level > 0 && prob < 0.80f && player.level().getGameTime() > data.getLong(KEY_FOREKNOWLEDGE_LAST_COMBAT)) {
            prob = Math.min(0.80f, prob + 0.0005f);
            data.putFloat(KEY_FOREKNOWLEDGE_DODGE, prob);
        }
        setTransient(player, ALObjects.Attributes.DODGE_CHANCE, FOREKNOWLEDGE_DODGE_MODIFIER,
                level > 0 ? prob : 0, AttributeModifier.Operation.ADD_VALUE);
        if (level <= 0) return;

        // 低闪避率时持续反胃模糊视野: 每 10 tick 施加,持续 60 tick,保证无断档且 HUD 可见
        if (prob < 0.20f && tickCount % 10 == 0) {
            player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 60, 0, false, true));
        }
    }

    public static void attack(LivingEntity attacker) {
        if (attacker instanceof Player p && getSlotEnchantmentLevel(p, ModEnchantments.INCOMPLETE_FOREKNOWLEDGE_EYE, EquipmentSlot.HEAD) > 0) {
            getEntityData(p).putLong(KEY_FOREKNOWLEDGE_LAST_COMBAT, p.level().getGameTime());
        }
    }
}
