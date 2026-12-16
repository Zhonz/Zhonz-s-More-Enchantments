package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;

public final class ScavengerEffect {
    private ScavengerEffect() {}

    public static boolean blocksHunger(Player player) {
        return ModEnchantments.getLevel(player.getItemBySlot(EquipmentSlot.HEAD), ModEnchantments.SCAVENGER) > 0;
    }
}
