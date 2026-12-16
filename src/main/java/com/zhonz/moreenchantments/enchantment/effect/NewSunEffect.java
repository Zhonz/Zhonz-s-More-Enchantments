package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.common.damage.EnchantmentLevelLookup;
import com.zhonz.moreenchantments.common.damage.TickBonusRules;
import com.zhonz.moreenchantments.common.enchant.EnchantIds;
import com.zhonz.moreenchantments.enchantment.EquipmentEnchantments;
import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getSlotEnchantmentLevel;
import static com.zhonz.moreenchantments.event.TransientAttributes.addPercentBonus;
import static com.zhonz.moreenchantments.event.TransientAttributes.rl;

public final class NewSunEffect {
    private NewSunEffect() {}

    private static final ResourceLocation NEW_SUN_BONUS_MODIFIER = rl("bonus_new_sun");

    public static void applyNewSun(LivingEntity attacker, LivingEntity defender) {
        if (getSlotEnchantmentLevel(attacker, ModEnchantments.NEW_SUN, EquipmentSlot.LEGS) <= 0) return;
        defender.setRemainingFireTicks(Math.max(defender.getRemainingFireTicks(), 60)); // 点燃 3 秒
        // 加伤部分已迁移到 bonus_damage 属性通道(见 tickBonuses), 此处仅保留点燃副作用
    }

    public static void tickBonus(Player player) {
        addPercentBonus(player, NEW_SUN_BONUS_MODIFIER, TickBonusRules.newSun(EquipmentEnchantments.INSTANCE, player));
    }

    public static double newSun(EnchantmentLevelLookup lv, LivingEntity entity) {
        if (lv.slot(entity, EnchantIds.NEW_SUN, EquipmentSlot.LEGS) <= 0) return 0.0;
        int light = entity.level().getMaxLocalRawBrightness(entity.blockPosition());
        return (light / 15.0) * 1.5;
    }
}
