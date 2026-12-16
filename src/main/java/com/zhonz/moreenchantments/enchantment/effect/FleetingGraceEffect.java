package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;

import static com.zhonz.moreenchantments.common.storage.EntityDataStorage.getEntityData;
import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getEnchantmentLevel;

public final class FleetingGraceEffect {
    private FleetingGraceEffect() {}

    private static final String KEY_FLEETING_GRACE_STORED = "zhonz_fleeting_grace_stored";

    public static void recordFleetingGrace(LivingEntity defender, float rawDamage) {
        if (getEnchantmentLevel(defender, ModEnchantments.FLEETING_GRACE) <= 0) return;
        CompoundTag data = getEntityData(defender);
        data.putFloat(KEY_FLEETING_GRACE_STORED, data.getFloat(KEY_FLEETING_GRACE_STORED) + rawDamage);
    }

    public static double consumeFleetingGrace(LivingEntity attacker) {
        if (getEnchantmentLevel(attacker, ModEnchantments.FLEETING_GRACE) <= 0) return 0.0D;
        CompoundTag data = getEntityData(attacker);
        float stored = data.getFloat(KEY_FLEETING_GRACE_STORED);
        if (stored <= 0) return 0.0D;
        data.putFloat(KEY_FLEETING_GRACE_STORED, 0);
        return stored * 2.0D;
    }
}
