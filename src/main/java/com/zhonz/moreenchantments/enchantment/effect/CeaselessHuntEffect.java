package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.common.damage.EnchantmentLevelLookup;
import com.zhonz.moreenchantments.common.damage.EventDamageContext;
import com.zhonz.moreenchantments.common.enchant.EnchantIds;
import com.zhonz.moreenchantments.common.storage.EntityDataStorage;
import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import com.zhonz.moreenchantments.event.DefenseRules;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;

import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getMainHandEnchantmentLevel;

public final class CeaselessHuntEffect {
    private static final String HUNT_LAST = "zhonz_ceaseless_last_combat";
    public static final String HUNT_STACKS = "zhonz_ceaseless_stacks";
    private static final String HUNT_PEAK = "zhonz_ceaseless_at_hit";

    private CeaselessHuntEffect() {}

    public static void applyCeaselessHuntStack(LivingEntity attacker) {
        if (getMainHandEnchantmentLevel(attacker, ModEnchantments.CEASELESS_HUNT) > 0) {
            updateHunt(EntityDataStorage.getData(attacker), attacker.level().getGameTime());
        }
    }

    public static double bonus(EventDamageContext ctx, LivingEntity attacker, LivingEntity defender) {
        double percent = 0;
        // 49. 不停狩(Ceaseless Hunt): 连续战斗叠层, 每层伤害 +5%(叠层副作用保留平台层链函数)
        if (ctx.levels.mainHand(attacker, EnchantIds.CEASELESS_HUNT) > 0) {
            int stacks = EntityDataStorage.getData(attacker).getInt(ctx.keyCeaselessStacks);
            percent += 0.05 * stacks;
        }
        return percent;
    }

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

    public static double incoming(EnchantmentLevelLookup levels, LivingEntity defender, long now) {
        if (levels.mainHand(defender, EnchantIds.CEASELESS_HUNT) <= 0) return 1;
        int stacks = updateHunt(EntityDataStorage.getData(defender), now);
        return Math.max(0, 1.0D - 0.10D * stacks);
    }
}
