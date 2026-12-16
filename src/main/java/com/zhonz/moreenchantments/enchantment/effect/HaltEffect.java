package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.common.damage.EventDamageContext;
import com.zhonz.moreenchantments.common.enchant.EnchantIds;
import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getMainHandEnchantmentLevel;

public final class HaltEffect {
    private HaltEffect() {}

    public static void applyHaltSlow(LivingEntity attacker, LivingEntity defender) {
        if (getMainHandEnchantmentLevel(attacker, ModEnchantments.HALT) <= 0) return;
        defender.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 4, 10, false, false));
    }

    public static double bonus(EventDamageContext ctx, LivingEntity attacker, LivingEntity defender) {
        double percent = 0;
        // 54. 止步(Halt): 目标当前不移动 → 伤害 +40%(减速副作用保留链上)
        if (ctx.levels.mainHand(attacker, EnchantIds.HALT) > 0) {
            double hSpeed = Math.sqrt(defender.getDeltaMovement().x * defender.getDeltaMovement().x
                    + defender.getDeltaMovement().z * defender.getDeltaMovement().z);
            if (hSpeed < 0.01) {
                percent += 0.40;
            }
        }
        return percent;
    }
}
