package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.common.damage.EventDamageContext;
import com.zhonz.moreenchantments.common.enchant.EnchantIds;
import net.minecraft.world.entity.LivingEntity;

public final class ArmyBreakerEffect {
    private ArmyBreakerEffect() {}

    public static double bonus(EventDamageContext ctx, LivingEntity attacker, LivingEntity defender) {
        double percent = 0;
        // 19. 破军: 目标血量低于阈值 → +10/20/30%
        int armyBreakerLevel = ctx.levels.mainHand(attacker, EnchantIds.ARMY_BREAKER);
        if (armyBreakerLevel > 0) {
            float threshold = armyBreakerLevel == 1 ? 0.30f : (armyBreakerLevel == 2 ? 0.40f : 0.50f);
            float bonus = armyBreakerLevel == 1 ? 0.10f : (armyBreakerLevel == 2 ? 0.20f : 0.30f);
            if (defender.getHealth() < defender.getMaxHealth() * threshold) {
                percent += bonus;
            }
        }
        return percent;
    }
}
