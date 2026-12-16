package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import com.zhonz.moreenchantments.event.TimedCombatEffects;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getEnchantmentLevel;

public final class EyeLampEffect {
    private EyeLampEffect() {}

    public static void applyEyeLampMark(LivingEntity defender, LivingIncomingDamageEvent event) {
        if (getEnchantmentLevel(defender, ModEnchantments.EYE_LAMP) <= 0) return;
        if (event.getSource().getEntity() instanceof LivingEntity attacker && attacker != defender) {
            TimedCombatEffects.eyeLamp(attacker);
        }
    }
}
