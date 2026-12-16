package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

public final class EternalStandingEffect {
    private EternalStandingEffect() {}

    public static void tickEternalStanding(Player player) {
        if (player.tickCount % 20 != 0) return;
        var enchantment = ModEnchantments.getHolder(ModEnchantments.ETERNAL_STANDING);
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = player.getItemBySlot(slot);
            if (!stack.isDamageableItem() || stack.getDamageValue() <= 0) continue;
            if (stack.getEnchantmentLevel(enchantment) <= 0) continue;
            int repair = Math.max(1, (int) Math.ceil(stack.getMaxDamage() * 0.02));
            stack.setDamageValue(Math.max(0, stack.getDamageValue() - repair));
        }
    }
}
