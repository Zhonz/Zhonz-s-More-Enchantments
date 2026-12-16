package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.common.storage.EntityDataStorage;
import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import com.zhonz.moreenchantments.util.WeepingFireHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;

public final class SnowSorrowEffect {
    private static final String UNTIL = "zhonz_winter_mark_until";

    private SnowSorrowEffect() {}

    public static boolean apply(DamageSource source, LivingEntity attacker, LivingEntity defender) {
        var weapon = WeepingFireHelper.attackWeapon(source, attacker);
        if (ModEnchantments.getLevel(weapon, ModEnchantments.SNOW_SORROW) <= 0) return false;
        var level = defender.level();
        EntityDataStorage.getEntityData(defender).putLong(UNTIL, level.getGameTime() + 200);
        var pos = defender.blockPosition();
        if (level.getBlockState(pos).isAir()) {
            level.setBlock(pos, Blocks.POWDER_SNOW.defaultBlockState(), 3);
        }
        boolean combo = ModEnchantments.getLevel(weapon, ModEnchantments.SNOW_WOUND) > 0;
        if (combo && level instanceof ServerLevel server) {
            server.setWeatherParameters(0, 400, true, false);
        }
        return combo;
    }

    public static double factor(CompoundTag data, long now, DamageSource source) {
        long until = data.getLong(UNTIL);
        if (until <= 0 || now >= until) return 1.0D;
        boolean freezing = source.is(WeepingFireHelper.FROST) || source.is(DamageTypeTags.IS_FREEZING)
                || (source.getEntity() instanceof LivingEntity attacker
                    && ModEnchantments.getLevel(WeepingFireHelper.attackWeapon(source, attacker), ModEnchantments.SNOW_WOUND) > 0);
        return freezing ? 1.5D : 1.0D;
    }


}
