package com.zhonz.moreenchantments.event;

import com.zhonz.moreenchantments.common.damage.EnchantmentLevelLookup;
import com.zhonz.moreenchantments.common.enchant.EnchantIds;
import com.zhonz.moreenchantments.common.storage.EntityDataStorage;
import com.zhonz.moreenchantments.util.WeepingFireHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;

/** 雪的殇在攻击阶段写入冬痕，同次命中的受击阶段即可读到。 */
final class WinterMark {
    private static final String UNTIL = "zhonz_winter_mark_until";

    private WinterMark() {}

    static void apply(EnchantmentLevelLookup levels, Player attacker, LivingEntity defender) {
        if (levels.mainHand(attacker, EnchantIds.SNOW_SORROW) <= 0) return;
        var level = defender.level();
        EntityDataStorage.getEntityData(defender).putLong(UNTIL, level.getGameTime() + 200);
        var pos = defender.blockPosition();
        if (level.getBlockState(pos).isAir()) {
            level.setBlock(pos, Blocks.POWDER_SNOW.defaultBlockState(), 3);
        }
        if (level instanceof ServerLevel server && levels.mainHand(attacker, EnchantIds.SNOW_WOUND) > 0) {
            server.setWeatherParameters(0, 400, true, false);
        }
    }

    static double factor(EnchantmentLevelLookup levels, CompoundTag data, long now, DamageSource source) {
        long until = data.getLong(UNTIL);
        if (until <= 0 || now >= until) return 1.0D;
        boolean freezing = source.is(WeepingFireHelper.FROST) || source.is(DamageTypeTags.IS_FREEZING)
                || (source.getEntity() instanceof LivingEntity attacker
                    && levels.mainHand(attacker, EnchantIds.SNOW_WOUND) > 0);
        return freezing ? 1.5D : 1.0D;
    }
}
