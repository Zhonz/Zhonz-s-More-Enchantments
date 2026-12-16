package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;

public final class CityShieldEffect {
    private CityShieldEffect() {}

    public static void onCityShieldBlock(LivingShieldBlockEvent event) {
        LivingEntity defender = event.getEntity();
        if (defender.level().isClientSide()) return;
        if (!event.getBlocked()) return;
        ItemStack shield = defender.getUseItem();
        if (shield.isEmpty() || !shield.is(Items.SHIELD)) return;
        if (shield.getEnchantmentLevel(ModEnchantments.getHolder(ModEnchantments.CITY_SHIELD)) <= 0) return;
        Entity src = event.getDamageSource().getEntity();
        if (src instanceof LivingEntity attacker) {
            // 文档 #81(ENCHANTMENTS.md:535, README.md:716):「使攻击来源**无法移动**」——
            // 不是"减速"。本仓既有的"无法移动"口径 = MOVEMENT_SLOWDOWN amplifier 255
            // (原版把放大等级钳在 [0,255], 移速被压到下限 0; 见 SuppressionEffect.applySuppression)。
            // 原实现 amplifier 4(Slowness V, 仅 -75%)仍可移动。
            attacker.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 255));
            attacker.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 20, 0));
            attacker.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20, 2));
            attacker.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 20, 0));
        }
        float blocked = event.getBlockedDamage();
        if (blocked > 0 && defender.isAlive()) defender.heal(blocked);
    }
}
