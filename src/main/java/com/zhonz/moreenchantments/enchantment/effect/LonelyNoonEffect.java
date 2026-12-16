package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.common.damage.EventDamageContext;
import com.zhonz.moreenchantments.common.enchant.EnchantIds;
import net.minecraft.world.entity.LivingEntity;

public final class LonelyNoonEffect {
    private LonelyNoonEffect() {}

    public static double multiplier(EventDamageContext ctx, LivingEntity attacker, LivingEntity defender) {
        double product = 1;
        // 42. 孤独的正午(Lonely Noon): 对着火目标 ×1.5; 同持燃烧的黄昏 → ×2
        if (ctx.levels.mainHand(attacker, EnchantIds.LONELY_NOON) > 0 && defender.isOnFire()) {
            boolean dusk = ctx.levels.mainHand(attacker, EnchantIds.BURNING_DUSK) > 0;
            product *= dusk ? 2.0D : 1.5D;
        }
        return product;
    }
}
