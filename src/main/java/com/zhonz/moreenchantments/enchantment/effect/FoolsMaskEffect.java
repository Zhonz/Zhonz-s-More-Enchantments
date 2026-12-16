package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.common.damage.EventDamageContext;
import com.zhonz.moreenchantments.common.enchant.EnchantIds;
import com.zhonz.moreenchantments.common.storage.EntityDataStorage;
import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import static com.zhonz.moreenchantments.common.storage.EntityDataStorage.getEntityData;
import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getSlotEnchantmentLevel;

public final class FoolsMaskEffect {
    public static final String KEY_FOOLS_MASK_LUCKY = "zhonz_fools_mask_lucky";

    private FoolsMaskEffect() {}

    private static final String KEY_FOOLS_MASK_CHANGE_TICK = "zhonz_fools_mask_change_tick";

    public static void applyFoolsMaskOnHit(LivingEntity defender) {
        if (getSlotEnchantmentLevel(defender, ModEnchantments.FOOLS_MASK, EquipmentSlot.HEAD) <= 0) return;
        CompoundTag data = getEntityData(defender);
        if (data.getBoolean(KEY_FOOLS_MASK_LUCKY)) {
            applyRandomBuff(defender);
        } else {
            applyRandomDebuff(defender);
        }
    }

    public static void tickFoolsMask(Player player, CompoundTag data, int tickCount) {
        if (getSlotEnchantmentLevel(player, ModEnchantments.FOOLS_MASK, EquipmentSlot.HEAD) <= 0) return;
        int changeTick = data.getInt(KEY_FOOLS_MASK_CHANGE_TICK);
        if (tickCount < changeTick) return;

        boolean isLucky = EffectSupport.RANDOM.nextBoolean();
        data.putBoolean(KEY_FOOLS_MASK_LUCKY, isLucky);
        data.putInt(KEY_FOOLS_MASK_CHANGE_TICK, tickCount + EffectSupport.RANDOM.nextInt(1181) + 20);

        if (player.level() instanceof ServerLevel) {
            player.displayClientMessage(
                    Component.literal(isLucky ? "§a§l✦ 幸运 ✦" : "§c§l✧ 不幸 ✧"),
                    true);
        }
    }

    private static void applyRandomBuff(LivingEntity entity) {
        MobEffectInstance[] buffs = {
                new MobEffectInstance(MobEffects.DAMAGE_BOOST, 200, 1),
                new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 1),
                new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 1),
                new MobEffectInstance(MobEffects.REGENERATION, 200, 0),
                new MobEffectInstance(MobEffects.JUMP, 200, 1),
                new MobEffectInstance(MobEffects.DIG_SPEED, 200, 1),
                new MobEffectInstance(MobEffects.INVISIBILITY, 200, 0),
                new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 200, 0),
                new MobEffectInstance(MobEffects.WATER_BREATHING, 200, 0),
                new MobEffectInstance(MobEffects.NIGHT_VISION, 200, 0)
        };
        entity.addEffect(buffs[EffectSupport.RANDOM.nextInt(buffs.length)]);
    }

    private static void applyRandomDebuff(LivingEntity entity) {
        MobEffectInstance[] debuffs = {
                new MobEffectInstance(MobEffects.WEAKNESS, 200, 1),
                new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 1),
                new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 200, 1),
                new MobEffectInstance(MobEffects.WITHER, 200, 0),
                new MobEffectInstance(MobEffects.POISON, 200, 1),
                new MobEffectInstance(MobEffects.BLINDNESS, 200, 0),
                new MobEffectInstance(MobEffects.HUNGER, 200, 1),
                new MobEffectInstance(MobEffects.LEVITATION, 100, 0),
                new MobEffectInstance(MobEffects.UNLUCK, 200, 1)
        };
        entity.addEffect(debuffs[EffectSupport.RANDOM.nextInt(debuffs.length)]);
    }

    public static double multiplier(EventDamageContext ctx, LivingEntity attacker, LivingEntity defender) {
        double product = 1;
        // 假面的愚者(Fools Mask, 头上): 随机乘伤 ×(1~3) 幸运 或 ×(0.01~1) 不幸(Q1 允许 <1)。
        // buff/debuff 副作用保留链上; 此处只按同一天平掷乘数。
        if (ctx.levels.slot(attacker, EnchantIds.FOOLS_MASK, EquipmentSlot.HEAD) > 0) {
            CompoundTag maskData = EntityDataStorage.getData(attacker);
            if (maskData.getBoolean(ctx.keyFoolsMaskLucky)) {
                product *= 1.0D + EffectSupport.RANDOM.nextDouble() * EffectSupport.RANDOM.nextDouble() * 2.0D;
            } else {
                product *= Math.max(0.01D, 1.0D - EffectSupport.RANDOM.nextDouble() * EffectSupport.RANDOM.nextDouble() * 0.99D);
            }
        }
        return product;
    }
}
