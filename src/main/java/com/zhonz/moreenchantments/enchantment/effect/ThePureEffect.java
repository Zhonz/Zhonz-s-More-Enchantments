package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getSlotEnchantmentLevel;

public final class ThePureEffect {
    private ThePureEffect() {}

    public static void tickThePure(Player player) {
        if (getSlotEnchantmentLevel(player, ModEnchantments.THE_PURE, EquipmentSlot.LEGS) > 0) {
            removeDebuffs(player);
        }
    }

    private static void removeDebuffs(LivingEntity entity) {
        // 缺陷修复(运行时已复现): 原版 getActiveEffects() 返回 activeEffects 的 live view,
        // 边遍历边 removeEffect 会在"同时存在 2 个符合条件的效果"时抛
        // ConcurrentModificationException, 而调用点在 PlayerTick 里 → 直接崩 tick。
        // 先快照再删即可(与同文件既有安全写法一致)。
        var snapshot = new java.util.ArrayList<MobEffectInstance>(entity.getActiveEffects());
        for (MobEffectInstance effect : snapshot) {
            if (effect.getEffect().value().getCategory() == net.minecraft.world.effect.MobEffectCategory.HARMFUL) {
                entity.removeEffect(effect.getEffect());
            }
        }
    }
}
