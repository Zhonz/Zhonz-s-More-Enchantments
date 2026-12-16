package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.common.damage.EnchantmentLevelLookup;
import com.zhonz.moreenchantments.common.enchant.EnchantIds;
import net.minecraft.world.entity.LivingEntity;

public final class FleshSacrificeEffect {
    private FleshSacrificeEffect() {}

    public static void onHit(LivingEntity defender) {
        BoneBreakEffect.start(defender);
    }

    public static double incoming(EnchantmentLevelLookup levels, LivingEntity holder) {
        if (holder.getMainHandItem().isEmpty()) return 1;
        if (levels.mainHand(holder, EnchantIds.FLESH_SACRIFICE) > 0) return 1.3;
        return levels.mainHand(holder, EnchantIds.BONE_BREAK) > 0 ? 0.7 : 1;
    }
}
