package com.zhonz.moreenchantments.enchantment.effect;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;

public final class TitanEffect {
    private TitanEffect() {}

    public static boolean isEliteOrBoss(LivingEntity entity, String eliteTag) {
        return entity instanceof EnderDragon || entity instanceof WitherBoss
                || entity.getPersistentData().getBoolean(eliteTag)
                // 兼容 /tag @s add zhonz_elite 指令标记
                || entity.getTags().contains(eliteTag);
    }
}
