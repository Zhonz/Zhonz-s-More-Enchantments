package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getMainHandEnchantmentLevel;

public final class AutoMergeEffect {
    private AutoMergeEffect() {}

    private record Compression(Item result, int cost) {}
    private static final java.util.Map<Item, Compression> MERGES = java.util.Map.ofEntries(
            java.util.Map.entry(Items.RAW_IRON, new Compression(Items.RAW_IRON_BLOCK, 9)),
            java.util.Map.entry(Items.RAW_GOLD, new Compression(Items.RAW_GOLD_BLOCK, 9)),
            java.util.Map.entry(Items.RAW_COPPER, new Compression(Items.RAW_COPPER_BLOCK, 9)),
            java.util.Map.entry(Items.COAL, new Compression(Items.COAL_BLOCK, 9)),
            java.util.Map.entry(Items.IRON_INGOT, new Compression(Items.IRON_BLOCK, 9)),
            java.util.Map.entry(Items.GOLD_INGOT, new Compression(Items.GOLD_BLOCK, 9)),
            java.util.Map.entry(Items.COPPER_INGOT, new Compression(Items.COPPER_BLOCK, 9)),
            java.util.Map.entry(Items.NETHERITE_INGOT, new Compression(Items.NETHERITE_BLOCK, 9)),
            java.util.Map.entry(Items.DIAMOND, new Compression(Items.DIAMOND_BLOCK, 9)),
            java.util.Map.entry(Items.EMERALD, new Compression(Items.EMERALD_BLOCK, 9)),
            java.util.Map.entry(Items.LAPIS_LAZULI, new Compression(Items.LAPIS_BLOCK, 9)),
            java.util.Map.entry(Items.REDSTONE, new Compression(Items.REDSTONE_BLOCK, 9)),
            java.util.Map.entry(Items.QUARTZ, new Compression(Items.QUARTZ_BLOCK, 4)),
            java.util.Map.entry(Items.AMETHYST_SHARD, new Compression(Items.AMETHYST_BLOCK, 4)),
            java.util.Map.entry(Items.SNOWBALL, new Compression(Items.SNOW_BLOCK, 4)),
            java.util.Map.entry(Items.BONE_MEAL, new Compression(Items.BONE_BLOCK, 9)),
            java.util.Map.entry(Items.SLIME_BALL, new Compression(Items.SLIME_BLOCK, 9)));

    public static void tickAutoMerge(Player player, int tickCount) {
        if (tickCount % 10 != 0 || getMainHandEnchantmentLevel(player, ModEnchantments.AUTO_MERGE) == 0) return;
        var inventory = player.getInventory();
        var counts = new java.util.HashMap<Item, Integer>();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            var stack = inventory.getItem(i);
            if (stack.isEmpty() || !stack.getComponentsPatch().isEmpty()) continue;
            var recipe = MERGES.get(stack.getItem());
            if (recipe == null || counts.merge(stack.getItem(), stack.getCount(), Integer::sum) < recipe.cost()) continue;
            Item source = stack.getItem();
            int remaining = recipe.cost();
            for (int j = 0; j <= i && remaining > 0; j++) {
                var material = inventory.getItem(j);
                if (!material.is(source) || !material.getComponentsPatch().isEmpty()) continue;
                int used = Math.min(remaining, material.getCount());
                material.shrink(used);
                remaining -= used;
            }
            ItemStack result = new ItemStack(recipe.result());
            if (!inventory.add(result)) player.drop(result, false);
            return;
        }
    }
}
