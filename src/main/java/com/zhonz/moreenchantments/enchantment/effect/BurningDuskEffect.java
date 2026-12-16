package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import com.zhonz.moreenchantments.util.WeepingFireHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

import static com.zhonz.moreenchantments.common.storage.EntityDataStorage.getEntityData;
import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getMainHandEnchantmentLevel;

public final class BurningDuskEffect {
    private static final String DUSK_PCT = "zhonz_burning_dusk_pct";
    private static final String DUSK_UNTIL = "zhonz_burning_dusk_until";

    private BurningDuskEffect() {}

    public static void applyBurningDusk(LivingEntity attacker, LivingEntity defender) {
        if (getMainHandEnchantmentLevel(attacker, ModEnchantments.BURNING_DUSK) <= 0) return;
        if (!defender.isOnFire()) return;
        boolean noon = getMainHandEnchantmentLevel(attacker, ModEnchantments.LONELY_NOON) > 0;
        addBurningDusk(getEntityData(defender), defender.level().getGameTime(),
                noon ? 0.20F : 0.10F);
    }

    public static void addBurningDusk(CompoundTag data, long now, float add) {
        expireDusk(data, now);
        data.putFloat(DUSK_PCT, data.getFloat(DUSK_PCT) + add);
        data.putLong(DUSK_UNTIL, now + 200);
    }

    public static void expireDusk(CompoundTag data, long now) {
        if ((data.contains(DUSK_UNTIL) || data.contains(DUSK_PCT)) && now >= data.getLong(DUSK_UNTIL)) {
            data.remove(DUSK_PCT);
            data.remove(DUSK_UNTIL);
        }
    }

    public static double incoming(CompoundTag data, DamageSource source) {
        float pct = data.getFloat(DUSK_PCT);
        return pct > 0 && (source.is(DamageTypeTags.IS_FIRE) || source.is(WeepingFireHelper.WEEPING_FIRE))
                ? 1.0F + pct : 1;
    }
}
