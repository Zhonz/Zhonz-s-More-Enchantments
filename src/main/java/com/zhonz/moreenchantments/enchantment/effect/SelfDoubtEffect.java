package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;

import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getEnchantmentLevel;

public final class SelfDoubtEffect {
    private SelfDoubtEffect() {}

    public static void applySelfDoubt(LivingEntity attacker, LivingEntity defender) {
        if (getEnchantmentLevel(attacker, ModEnchantments.SELF_DOUBT) <= 0) return;
        if (EffectSupport.RANDOM.nextFloat() >= 0.20f) return;

        for (MobEffectInstance effect : defender.getActiveEffects()) {
            if (effect.getEffect().value().isBeneficial()) {
                defender.removeEffect(effect.getEffect());
                attacker.addEffect(new MobEffectInstance(effect.getEffect(), effect.getDuration(), effect.getAmplifier()));
                return;
            }
        }
    }
}
