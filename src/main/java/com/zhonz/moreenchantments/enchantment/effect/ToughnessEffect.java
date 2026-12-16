package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class ToughnessEffect {
    private ToughnessEffect() {}

    public static boolean active(ItemStack shield) {
        return shield.is(Items.SHIELD) && shield.getEnchantmentLevel(ModEnchantments.getHolder(ModEnchantments.TOUGHNESS)) > 0;
    }
}
