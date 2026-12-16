package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import com.zhonz.moreenchantments.event.TimedCombatEffects;
import com.zhonz.moreenchantments.util.WeepingFireHelper;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getMainHandEnchantmentLevel;

public final class FinalCountdownEffect {
    private FinalCountdownEffect() {}

    public static boolean isCountdown(DamageSource source) {
        return source.getEntity() == null && source.is(WeepingFireHelper.TRUE_DAMAGE);
    }

    public static void applyFinalCountdown(LivingEntity attacker, LivingEntity defender) {
        if (getMainHandEnchantmentLevel(attacker, ModEnchantments.FINAL_COUNTDOWN) <= 0) return;
        TimedCombatEffects.startCountdown(defender);
    }
}
