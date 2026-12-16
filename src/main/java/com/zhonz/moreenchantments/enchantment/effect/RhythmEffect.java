package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.common.damage.EventDamageContext;
import com.zhonz.moreenchantments.common.storage.EntityDataStorage;
import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;

import static com.zhonz.moreenchantments.common.storage.EntityDataStorage.getEntityData;
import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getMainHandEnchantmentLevel;

public final class RhythmEffect {
    public static final String KEY_RHYTHM_HIT_ATTACK = "zhonz_rhythm_hit_attack";

    private RhythmEffect() {}

    private static final String KEY_RHYTHM_LAST_ATTACK = "zhonz_rhythm_last_attack";
    private static final String KEY_RHYTHM_RECORDED_INTERVAL = "zhonz_rhythm_recorded_interval";

    public static void applyRhythm(LivingEntity attacker) {
        if (getMainHandEnchantmentLevel(attacker, ModEnchantments.RHYTHM) <= 0) return;
        CompoundTag data = getEntityData(attacker);
        long now = attacker.level().getGameTime();
        if (data.contains(KEY_RHYTHM_LAST_ATTACK)) {
            long interval = now - data.getLong(KEY_RHYTHM_LAST_ATTACK);
            if (data.contains(KEY_RHYTHM_RECORDED_INTERVAL)
                    && Math.abs(interval - data.getLong(KEY_RHYTHM_RECORDED_INTERVAL)) <= 4) {
                data.putBoolean(KEY_RHYTHM_HIT_ATTACK, true);
            }
            data.putLong(KEY_RHYTHM_RECORDED_INTERVAL, interval);
        }
        data.putLong(KEY_RHYTHM_LAST_ATTACK, now);
    }

    public static double multiplier(EventDamageContext ctx, LivingEntity attacker, LivingEntity defender) {
        double product = 1;
        // 41. 节奏(Rhythm): 攻击间隔命中(+50% ×1.5)标志由链上副作用写入, 读取后清除
        CompoundTag rhythmData = EntityDataStorage.getEntityData(attacker);
        if (rhythmData.getBoolean(ctx.keyRhythmHit)) {
            rhythmData.remove(ctx.keyRhythmHit);
            product *= 1.5D;
        }
        return product;
    }
}
