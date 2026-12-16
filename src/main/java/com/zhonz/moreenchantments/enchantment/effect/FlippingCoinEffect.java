package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

import static com.zhonz.moreenchantments.common.storage.EntityDataStorage.getEntityData;
import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getMainHandEnchantmentLevel;
import static com.zhonz.moreenchantments.event.TransientAttributes.rl;

public final class FlippingCoinEffect {
    private FlippingCoinEffect() {}

    private static final String KEY_FLIPPING_COIN_ATTACK_STACKS = "zhonz_flipping_coin_attack_stacks";
    private static final String KEY_FLIPPING_COIN_TARGET_STACKS = "zhonz_flipping_coin_target_stacks";
    private static final ResourceLocation FLIPPING_COIN_MAX_HP = rl("flipping_coin_max_hp");
    private static final ResourceLocation FLIPPING_COIN_TARGET_MAX_HP = rl("flipping_coin_target_max_hp");

    public static void applyFlippingCoin(LivingEntity attacker, LivingEntity defender) {
        if (getMainHandEnchantmentLevel(attacker, ModEnchantments.FLIPPING_COIN) <= 0) return;

        CompoundTag attackerData = getEntityData(attacker);
        int attackStacks = attackerData.getInt(KEY_FLIPPING_COIN_ATTACK_STACKS);
        if (attackStacks < 3) {
            attackStacks++;
            attackerData.putInt(KEY_FLIPPING_COIN_ATTACK_STACKS, attackStacks);
            attacker.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, Integer.MAX_VALUE, attackStacks - 1, false, false));
            var maxHp = attacker.getAttribute(Attributes.MAX_HEALTH);
            if (maxHp != null) {
                maxHp.removeModifier(FLIPPING_COIN_MAX_HP);
                maxHp.addPermanentModifier(new AttributeModifier(
                        FLIPPING_COIN_MAX_HP, attackStacks, AttributeModifier.Operation.ADD_VALUE));
                attacker.setHealth(attacker.getHealth() + 1.0f);
            }
        }

        CompoundTag defenderData = getEntityData(defender);
        int targetStacks = defenderData.getInt(KEY_FLIPPING_COIN_TARGET_STACKS);
        if (targetStacks < 3) {
            targetStacks++;
            defenderData.putInt(KEY_FLIPPING_COIN_TARGET_STACKS, targetStacks);
            defender.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 600, targetStacks - 1));
            var maxHp = defender.getAttribute(Attributes.MAX_HEALTH);
            if (maxHp != null) {
                maxHp.removeModifier(FLIPPING_COIN_TARGET_MAX_HP);
                maxHp.addPermanentModifier(new AttributeModifier(
                        FLIPPING_COIN_TARGET_MAX_HP, -targetStacks, AttributeModifier.Operation.ADD_VALUE));
                defender.setHealth(Math.min(defender.getHealth(), (float) maxHp.getValue()));
            }
        }
    }

    public static void cleanup(Player player, CompoundTag data) {
        if (data.getInt(KEY_FLIPPING_COIN_ATTACK_STACKS) > 0 && !player.isAlive()) {
            data.remove(KEY_FLIPPING_COIN_ATTACK_STACKS);
            var maxHp = player.getAttribute(Attributes.MAX_HEALTH);
            if (maxHp != null) maxHp.removeModifier(FLIPPING_COIN_MAX_HP);
            player.removeEffect(MobEffects.DAMAGE_BOOST);
        }
    }
}
