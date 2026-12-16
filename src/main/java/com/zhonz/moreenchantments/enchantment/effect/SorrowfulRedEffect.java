package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.common.damage.EnchantmentLevelLookup;
import com.zhonz.moreenchantments.common.damage.TickBonusRules;
import com.zhonz.moreenchantments.common.enchant.EnchantIds;
import com.zhonz.moreenchantments.enchantment.EquipmentEnchantments;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import static com.zhonz.moreenchantments.event.TransientAttributes.addPercentBonus;
import static com.zhonz.moreenchantments.event.TransientAttributes.rl;

public final class SorrowfulRedEffect {
    private SorrowfulRedEffect() {}

    private static final ResourceLocation SORROWFUL_RED_BONUS_MODIFIER = rl("bonus_sorrowful_red");

    public static void tickBonus(Player player) {
        addPercentBonus(player, SORROWFUL_RED_BONUS_MODIFIER, TickBonusRules.sorrowfulRed(EquipmentEnchantments.INSTANCE, player));
    }

    public static double sorrowfulRed(EnchantmentLevelLookup lv, LivingEntity entity) {
        if (lv.slot(entity, EnchantIds.SORROWFUL_RED, EquipmentSlot.CHEST) <= 0) return 0.0;
        if (!(entity instanceof Player player)) return 0.0;
        int filled = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (!player.getInventory().getItem(i).isEmpty()) filled++;
        }
        return 0.10 * filled;
    }
}
