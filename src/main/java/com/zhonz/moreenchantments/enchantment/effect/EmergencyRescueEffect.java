package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;

import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getSlotEnchantmentLevel;

public final class EmergencyRescueEffect {
    private EmergencyRescueEffect() {}

    public static void applyEmergencyRescue(LivingEntity defender) {
        if (defender.getHealth() > 5.0F
                || getSlotEnchantmentLevel(defender, ModEnchantments.EMERGENCY_RESCUE, EquipmentSlot.LEGS) <= 0) return;
        defender.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 2));
        for (LivingEntity nearby : EffectSupport.getNearbySameType(defender, 10.0)) {
            nearby.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 2));
        }
    }
}
