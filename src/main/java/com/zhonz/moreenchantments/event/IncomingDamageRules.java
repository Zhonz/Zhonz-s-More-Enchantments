package com.zhonz.moreenchantments.event;

import com.zhonz.moreenchantments.common.damage.EnchantmentLevelLookup;
import com.zhonz.moreenchantments.common.storage.EntityDataStorage;
import com.zhonz.moreenchantments.enchantment.effect.BurningDuskEffect;
import com.zhonz.moreenchantments.enchantment.effect.CeaselessHuntEffect;
import com.zhonz.moreenchantments.enchantment.effect.CorneredBeastEffect;
import com.zhonz.moreenchantments.enchantment.effect.FleshSacrificeEffect;
import com.zhonz.moreenchantments.enchantment.effect.LuxuriousHopeEffect;
import com.zhonz.moreenchantments.enchantment.effect.MySeaDomainEffect;
import com.zhonz.moreenchantments.enchantment.effect.PaleMidnightEffect;
import com.zhonz.moreenchantments.enchantment.effect.ProphetsCallEffect;
import com.zhonz.moreenchantments.enchantment.effect.RapidAscentEffect;
import com.zhonz.moreenchantments.enchantment.effect.SnowSorrowEffect;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/** 受击倍率分为受击前的装备快照和副作用执行后的事件判定。 */
public final class IncomingDamageRules {
    private IncomingDamageRules() {}

    static double equipment(EnchantmentLevelLookup levels, LivingEntity entity) {
        return CorneredBeastEffect.incoming(levels, entity)
                * LuxuriousHopeEffect.incoming(levels, entity)
                * FleshSacrificeEffect.incoming(levels, entity)
                * RapidAscentEffect.incoming(levels, entity);
    }

    static void expireTimedMarks(CompoundTag data, long now) {
        BurningDuskEffect.expireDusk(data, now);
        PaleMidnightEffect.expire(data, now);
    }

    static double onHit(EnchantmentLevelLookup levels, LivingEntity defender, DamageSource source) {
        long now = defender.level().getGameTime();
        CompoundTag data = EntityDataStorage.getDataIfExists(defender);
        double product = 1;
        if (data != null) {
            expireTimedMarks(data, now);
            product *= MySeaDomainEffect.incoming(data, now);
            product *= ProphetsCallEffect.incoming(data, now);
            product *= SnowSorrowEffect.factor(data, now, source);
            product *= BurningDuskEffect.incoming(data, source);
            product *= PaleMidnightEffect.incoming(data);
        }
        return product * CeaselessHuntEffect.incoming(levels, defender, now);
    }
}
