package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.ZhonzMoreEnchantments;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public final class EffectSupport {
    private EffectSupport() {}

    public static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger("ZhonzMoreEnchantments");
    public static final Random RANDOM = new Random();
    public static final String KEY_LIBERATOR_LAST_ATTACK = "zhonz_liberator_last_attack";
    public static final String KEY_FOOLS_MASK_LUCKY = "zhonz_fools_mask_lucky";
    public static final String KEY_MUST_OPEN_PATH_CD = "zhonz_must_open_path_cd";
    public static final String KEY_FOREKNOWLEDGE_DODGE = "zhonz_foreknowledge_dodge_prob";
    public static final String KEY_FOREKNOWLEDGE_LAST_COMBAT = "zhonz_foreknowledge_last_combat";
    public static final String KEY_FLEET_LAST_ATTACK = "zhonz_fleet_last_attack";
    public static final String KEY_RHYTHM_HIT_ATTACK = "zhonz_rhythm_hit_attack";
    public static final String KEY_PATIENCE_HOLD_TICKS = "zhonz_patience_hold_ticks";
    public static final String KEY_PATIENCE_READY = "zhonz_patience_ready";
    public static final String KEY_TITAN_ELITE = "zhonz_elite"; // 泰坦: 自定义精英标记(置于实体 persistent data)

    public static int refreshStacks(Player player, CompoundTag data, String key, String lastKey,
                                     int duration, int cap, boolean hit) {
        long now = player.level().getGameTime();
        int stacks = data.getInt(key);
        long age = now - data.getLong(lastKey);
        if (age < 0 || age >= duration) stacks = 0;
        if (hit) {
            if (stacks < cap) stacks++;
            data.putInt(key, stacks);
            data.putLong(lastKey, now);
        } else if (stacks == 0 && data.contains(key)) {
            data.remove(key);
            data.remove(lastKey);
        }
        return stacks;
    }

    public static List<LivingEntity> getNearbySameType(LivingEntity center, double radius) {
        EntityType<?> type = center.getType();
        List<LivingEntity> result = new ArrayList<>();
        for (LivingEntity living : center.level().getEntitiesOfClass(LivingEntity.class, center.getBoundingBox().inflate(radius))) {
            if (living != center && living.isAlive() && living.getType() == type && living.distanceToSqr(center) <= radius * radius) {
                result.add(living);
            }
        }
        return result;
    }
}
