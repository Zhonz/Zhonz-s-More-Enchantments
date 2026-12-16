package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;

import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getEnchantmentLevel;

public final class DeepSeasGraceEffect {
    private DeepSeasGraceEffect() {}

    public static void tickDeepSeasGrace(Player player, int tickCount) {
        int level = getEnchantmentLevel(player, ModEnchantments.DEEP_SEAS_GRACE);
        if (level <= 0) return;
        // 文档 #5(ENCHANTMENTS.md:40, README.md:68)的盾牌侧回血**不在这里**:
        // 原实现"举着盾每 40 tick 无条件回血"从未判定是否真的扛下伤害, 等于白送回复
        // (受伤侧才有判定, 见 applyDeepSeasGrace)。盾牌侧现挂在 LivingShieldBlockEvent
        // (onDeepSeasGraceShieldBlock), 只有真正扛伤时才回血。
        if (player.isInWater()) {
            player.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 40, level - 1));
        }
    }

    public static void onDeepSeasGraceShieldBlock(LivingShieldBlockEvent event) {
        LivingEntity defender = event.getEntity();
        if (defender.level().isClientSide()) return;
        if (!event.getBlocked()) return;
        applyDeepSeasGrace(defender);
    }

    public static void applyDeepSeasGrace(LivingEntity defender) {
        int level = getEnchantmentLevel(defender, ModEnchantments.DEEP_SEAS_GRACE);
        if (level <= 0) return;
        float healRatio = level == 1 ? 0.05f : (level == 2 ? 0.10f : 0.20f);
        defender.heal(defender.getMaxHealth() * healRatio);
    }
}
