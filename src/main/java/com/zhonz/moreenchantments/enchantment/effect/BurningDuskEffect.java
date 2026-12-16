package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import com.zhonz.moreenchantments.event.IncomingDamageRules;
import net.minecraft.world.entity.LivingEntity;
import static com.zhonz.moreenchantments.common.storage.EntityDataStorage.getEntityData;
import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getMainHandEnchantmentLevel;

public final class BurningDuskEffect {
    private BurningDuskEffect() {}

    public static void applyBurningDusk(LivingEntity attacker, LivingEntity defender) {
        if (getMainHandEnchantmentLevel(attacker, ModEnchantments.BURNING_DUSK) <= 0) return;
        if (!defender.isOnFire()) return;
        boolean noon = getMainHandEnchantmentLevel(attacker, ModEnchantments.LONELY_NOON) > 0;
        IncomingDamageRules.addBurningDusk(getEntityData(defender), defender.level().getGameTime(),
                noon ? 0.20F : 0.10F);
    }
}
