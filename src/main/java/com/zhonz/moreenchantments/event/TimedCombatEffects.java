package com.zhonz.moreenchantments.event;

import com.zhonz.moreenchantments.common.storage.EntityDataStorage;
import com.zhonz.moreenchantments.enchantment.effect.CeaselessHuntEffect;
import com.zhonz.moreenchantments.enchantment.effect.EyeLampEffect;
import com.zhonz.moreenchantments.enchantment.effect.FinalCountdownEffect;
import com.zhonz.moreenchantments.enchantment.effect.GrievousWoundEffect;
import com.zhonz.moreenchantments.enchantment.effect.ToughnessEffect;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;

/**
 * 战斗效果按游戏时间到期。TickTask 的时间戳表示任务提交时间，不能指定延迟。
 * 只在施加时创建状态，刷新时以同一截止时间覆盖旧值，不保留对目标的强引用。
 */
public final class TimedCombatEffects {
    private TimedCombatEffects() {}

    public static boolean active(CompoundTag data, String key, long now) {
        if (now < data.getLong(key)) return true;
        data.remove(key);
        return false;
    }

    static void tick(LivingEntity target) {
        CompoundTag data = EntityDataStorage.getDataIfExists(target);
        if (data == null) return;
        long now = target.level().getGameTime();
        CeaselessHuntEffect.expireHunt(data, now);
        GrievousWoundEffect.tick(target, data, now);
        EyeLampEffect.tick(target, data, now);
        ToughnessEffect.tick(target, data, now);
        FinalCountdownEffect.tick(target, data, now);
    }
}
