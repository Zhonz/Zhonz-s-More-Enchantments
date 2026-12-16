package com.zhonz.moreenchantments.event;

import com.zhonz.moreenchantments.enchantment.effect.SnowSorrowEffect;
import com.zhonz.moreenchantments.enchantment.effect.FleshSacrificeEffect;
import com.zhonz.moreenchantments.common.damage.EnchantmentLevelLookup;
import com.zhonz.moreenchantments.common.enchant.EnchantIds;
import com.zhonz.moreenchantments.common.storage.EntityDataStorage;
import com.zhonz.moreenchantments.util.WeepingFireHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;

/** 受击倍率分为受击前的装备快照和副作用执行后的事件判定。 */
public final class IncomingDamageRules {
    private static final String SEA_START = "zhonz_my_sea_domain_start";
    private static final String SEA_UNTIL = "zhonz_my_sea_domain_until";
    private static final String PROPHET_ACTIVE = "zhonz_prophets_call_active";
    private static final String PROPHET_UNTIL = "zhonz_prophets_call_until";
    private static final String DUSK_PCT = "zhonz_burning_dusk_pct";
    private static final String DUSK_UNTIL = "zhonz_burning_dusk_until";
    private static final String PALE_UNTIL = "zhonz_pale_midnight_vuln_until";
    private static final String HUNT_LAST = "zhonz_ceaseless_last_combat";
    public static final String HUNT_STACKS = "zhonz_ceaseless_stacks";

    private IncomingDamageRules() {}

    public static double equipment(EnchantmentLevelLookup levels, LivingEntity entity) {
        double product = 1.0D;
        float health = entity.getHealth();
        float max = entity.getMaxHealth();
        if (DefenseRules.cornered(health, max)
                && levels.slot(entity, EnchantIds.CORNERED_BEAST, EquipmentSlot.HEAD) > 0) {
            product *= 0.5D;
        }
        if (health >= max && levels.anySlot(entity, EnchantIds.LUXURIOUS_HOPE) > 0) {
            product *= 1.5D;
        }
        if (!entity.getMainHandItem().isEmpty()) {
            if (levels.mainHand(entity, EnchantIds.FLESH_SACRIFICE) > 0) product *= FleshSacrificeEffect.incoming();
            else if (levels.mainHand(entity, EnchantIds.BONE_BREAK) > 0) product *= 0.7D;
        }
        double y = entity.getY();
        if (y < 0 && levels.slot(entity, EnchantIds.RAPID_ASCENT, EquipmentSlot.FEET) > 0) {
            product *= 1.0D + y * 0.01D;
        }
        return product;
    }

    public static void markSea(CompoundTag data, long now) {
        if (!data.contains(SEA_START) || seaExpired(data, now)) {
            data.putLong(SEA_START, now);
        }
        data.putLong(SEA_UNTIL, now + DefenseRules.SEA_DURATION);
    }

    private static boolean seaExpired(CompoundTag data, long now) {
        return DefenseRules.seaExpired(data.getLong(SEA_START), data.getLong(SEA_UNTIL), now);
    }

    public static void markProphet(CompoundTag data, long now) {
        data.putBoolean(PROPHET_ACTIVE, true);
        data.putLong(PROPHET_UNTIL, now + 80);
    }

    public static void markPale(CompoundTag data, long now) {
        data.putLong(PALE_UNTIL, now + 600);
    }

    public static void addBurningDusk(CompoundTag data, long now, float add) {
        expireDusk(data, now);
        data.putFloat(DUSK_PCT, data.getFloat(DUSK_PCT) + add);
        data.putLong(DUSK_UNTIL, now + 200);
    }

    private static void expireDusk(CompoundTag data, long now) {
        if ((data.contains(DUSK_UNTIL) || data.contains(DUSK_PCT)) && now >= data.getLong(DUSK_UNTIL)) {
            data.remove(DUSK_PCT);
            data.remove(DUSK_UNTIL);
        }
    }

    // 玩家 tick 和非玩家受击共用同一过期判定。
    public static void expireTimedMarks(CompoundTag data, long now) {
        expireDusk(data, now);
        if (data.contains(PALE_UNTIL) && now >= data.getLong(PALE_UNTIL)) data.remove(PALE_UNTIL);
    }

    // 保存上次交战时的层数。按绝对时间重算，避免 tick 和命中在同一刻重复扣层。
    private static final String HUNT_PEAK = "zhonz_ceaseless_at_hit";

    public static void expireHunt(CompoundTag data, long now) {
        if (!data.contains(HUNT_LAST)) return;
        long elapsed = now - data.getLong(HUNT_LAST);
        if (elapsed >= 0 && elapsed < DefenseRules.HUNT_WINDOW) return;
        int remaining = DefenseRules.huntStacks(elapsed, data.getInt(HUNT_PEAK));
        if (remaining == 0) {
            data.remove(HUNT_LAST);
            data.remove(HUNT_PEAK);
            data.remove(HUNT_STACKS);
        } else if (remaining != data.getInt(HUNT_STACKS)) {
            data.putInt(HUNT_STACKS, remaining);
        }
    }

    public static int updateHunt(CompoundTag data, long now) {
        int stacks = data.contains(HUNT_LAST)
                ? DefenseRules.huntStacks(now - data.getLong(HUNT_LAST), data.getInt(HUNT_PEAK)) : 0;
        data.putLong(HUNT_LAST, now);
        data.putInt(HUNT_PEAK, stacks);
        data.putInt(HUNT_STACKS, stacks);
        return stacks;
    }

    public static double onHit(EnchantmentLevelLookup levels, LivingEntity defender, DamageSource source) {
        long now = defender.level().getGameTime();
        CompoundTag data = EntityDataStorage.getDataIfExists(defender);
        double product = 1.0D;
        if (data != null) {
            expireTimedMarks(data, now);
            if (data.contains(SEA_START)) {
                if (seaExpired(data, now)) {
                    data.remove(SEA_START);
                    data.remove(SEA_UNTIL);
                } else {
                    product *= DefenseRules.seaFactor(now - data.getLong(SEA_START));
                }
            }
            if (data.getBoolean(PROPHET_ACTIVE)) {
                if (now >= data.getLong(PROPHET_UNTIL)) {
                    data.remove(PROPHET_ACTIVE);
                    data.remove(PROPHET_UNTIL);
                } else {
                    product *= 2.7D;
                }
            }
            product *= SnowSorrowEffect.factor(data, now, source);
            float pct = data.getFloat(DUSK_PCT);
            if (pct > 0 && (source.is(DamageTypeTags.IS_FIRE) || source.is(WeepingFireHelper.WEEPING_FIRE))) {
                product *= 1.0F + pct;
            }
            if (data.contains(PALE_UNTIL)) product *= 1.3D;
        }
        if (levels.mainHand(defender, EnchantIds.CEASELESS_HUNT) > 0) {
            int stacks = updateHunt(data != null ? data : EntityDataStorage.getData(defender), now);
            product *= Math.max(0, 1.0D - 0.10D * stacks);
        }
        return product;
    }
}
