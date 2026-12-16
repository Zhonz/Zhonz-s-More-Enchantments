package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.ShulkerBoxBlock;

import static com.zhonz.moreenchantments.event.TransientAttributes.rl;
import static com.zhonz.moreenchantments.event.TransientAttributes.setTransient;
import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE;

public final class GoldWineCupEffect {
    private GoldWineCupEffect() {}

    private static final ResourceLocation GOLD_WINE_CUP_ATTACK_SPEED_MODIFIER = rl("gold_wine_cup_attack_speed");

    public static void tickGoldWineCup(Player player) {
        var inventory = player.getInventory();
        var cup = ModEnchantments.getHolder(ModEnchantments.GOLD_WINE_CUP);
        boolean active = false;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            var stack = inventory.getItem(i);
            if (!stack.isEmpty() && stack.getEnchantmentLevel(cup) > 0) {
                active = true;
                break;
            }
        }
        int emeralds = 0;
        if (active) {
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                var stack = inventory.getItem(i);
                if (stack.is(Items.EMERALD)) emeralds += stack.getCount();
                if (!(stack.getItem() instanceof BlockItem block)
                        || !(block.getBlock() instanceof ShulkerBoxBlock)) continue;
                var contents = stack.get(DataComponents.CONTAINER);
                if (contents == null) continue;
                for (var inner : contents.nonEmptyItems()) {
                    if (inner.is(Items.EMERALD)) emeralds += inner.getCount();
                }
            }
        }
        setTransient(player, Attributes.ATTACK_SPEED, GOLD_WINE_CUP_ATTACK_SPEED_MODIFIER,
                emeralds * 0.02, ADD_MULTIPLIED_BASE);
    }
}
