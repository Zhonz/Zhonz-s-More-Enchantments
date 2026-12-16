package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import com.zhonz.moreenchantments.event.TimedCombatEffects;
import net.minecraft.world.entity.LivingEntity;
import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getMainHandEnchantmentLevel;

public final class GrievousWoundEffect {
    private GrievousWoundEffect() {}

    public static void applyGrievousWound(LivingEntity attacker, LivingEntity defender) {
        if (getMainHandEnchantmentLevel(attacker, ModEnchantments.GRIEVOUS_WOUND) <= 0) return;
        TimedCombatEffects.wound(defender);
    }
}
