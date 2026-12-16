package com.zhonz.moreenchantments.enchantment.effect;

import net.minecraft.world.entity.LivingEntity;

public final class FleshSacrificeEffect {
    private FleshSacrificeEffect() {}

    public static void onHit(LivingEntity defender) {
        BoneBreakEffect.start(defender);
    }

    public static double incoming() {
        return 1.3;
    }
}
