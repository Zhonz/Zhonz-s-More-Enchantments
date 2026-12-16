package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import com.zhonz.moreenchantments.event.DefenseRules;
import com.zhonz.moreenchantments.event.RepeatDamage;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getMainHandEnchantmentLevel;

public final class HarvestEffect {
    private HarvestEffect() {}

    public static void harvest(LivingDamageEvent.Pre event) {
        var target = event.getEntity();
        if (event.getSource() instanceof FishballEffect.SharedDamage || event.getSource() instanceof RepeatDamage) return;
        if (target.level().isClientSide() || !(event.getSource().getEntity() instanceof LivingEntity attacker)) return;
        int level = getMainHandEnchantmentLevel(attacker, ModEnchantments.HARVEST);
        if (DefenseRules.harvest(target.getHealth(), target.getMaxHealth(), event.getNewDamage(), level)) {
            event.setNewDamage(target.getHealth());
        }
    }
}
