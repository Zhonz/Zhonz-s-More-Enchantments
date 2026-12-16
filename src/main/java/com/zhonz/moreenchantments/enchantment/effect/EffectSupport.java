package com.zhonz.moreenchantments.enchantment.effect;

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
