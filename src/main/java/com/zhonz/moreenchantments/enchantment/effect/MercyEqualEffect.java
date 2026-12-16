package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

public final class MercyEqualEffect {
    private MercyEqualEffect() {}

    private static int readMercyLevel(ItemStack stack) {
        Holder<Enchantment> holder = ModEnchantments.getHolder(ModEnchantments.MERCY_EQUAL);
        int direct = stack.getEnchantmentLevel(holder);
        if (direct > 0) return direct;
        var stored = stack.get(DataComponents.STORED_ENCHANTMENTS);
        if (stored != null) return stored.getLevel(holder);
        return 0;
    }

    private static void removeMercyFrom(ItemStack stack) {
        Holder<Enchantment> holder = ModEnchantments.getHolder(ModEnchantments.MERCY_EQUAL);
        ItemEnchantments cur = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        ItemEnchantments.Mutable mut = new ItemEnchantments.Mutable(cur);
        mut.set(holder, 0);
        stack.set(DataComponents.ENCHANTMENTS, mut.toImmutable());
        var stored = stack.get(DataComponents.STORED_ENCHANTMENTS);
        if (stored != null) {
            ItemEnchantments.Mutable smut = new ItemEnchantments.Mutable(stored);
            smut.set(holder, 0);
            stack.set(DataComponents.STORED_ENCHANTMENTS, smut.toImmutable());
        }
    }

    public static void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) return;
        ItemStack hand = event.getItemStack();
        if (hand.isEmpty()) return;
        if (!hand.is(Items.ENCHANTED_BOOK)) return;
        int mercyLv = readMercyLevel(hand);
        if (mercyLv <= 0) return;
        var be = player.level().getBlockEntity(event.getPos());
        if (!(be instanceof BeaconBlockEntity beacon)) return;
        if (com.zhonz.moreenchantments.util.BeaconMercyHelper.bindMercy(beacon, mercyLv)) {
            // 移除手持物品上的慈悲附魔(消耗被用来"附魔"信标的物品效果)
            removeMercyFrom(hand);
            event.setCanceled(true);
        }
    }
}
