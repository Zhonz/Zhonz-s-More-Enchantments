package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import dev.shadowsoffire.apothic_attributes.api.ALObjects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getMainHandEnchantmentLevel;
import static com.zhonz.moreenchantments.event.TransientAttributes.rl;
import static com.zhonz.moreenchantments.event.TransientAttributes.setTransient;

public final class SharpenEffect {
    private SharpenEffect() {}

    private static final ResourceLocation SHARPEN_PIERCE = rl("sharpen_pierce");

    public static void tickSharpen(Player player) {
        ItemStack weapon = player.getMainHandItem();
        int level = getMainHandEnchantmentLevel(player, ModEnchantments.SHARPEN);
        double pierce = 0.0;
        if (level > 0 && weapon.isDamageableItem() && weapon.getMaxDamage() > 0) {
            double fraction = (double) (weapon.getMaxDamage() - weapon.getDamageValue()) / weapon.getMaxDamage();
            pierce = fraction * 0.4;
        }
        setTransient(player, ALObjects.Attributes.ARMOR_PIERCE, SHARPEN_PIERCE, pierce, AttributeModifier.Operation.ADD_VALUE);
    }
}
