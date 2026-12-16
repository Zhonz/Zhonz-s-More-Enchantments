package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.ZhonzMoreEnchantments;
import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

public final class ThirtyMillionTurnsEffect {
    private ThirtyMillionTurnsEffect() {}

    public static void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) return;
        ItemStack hand = event.getItemStack();
        if (hand.isEmpty()) return;
        if (hand.is(Items.NETHER_STAR) && player.level().getBlockState(event.getPos())
                .is(ZhonzMoreEnchantments.ENCHANTED_EGG.get())) {
            if (event.getUseBlock() == net.neoforged.neoforge.common.util.TriState.FALSE
                    || !player.mayBuild() || !player.level().mayInteract(player, event.getPos())) return;
            event.setCanceled(true);
            ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
            var stored = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
            stored.set(ModEnchantments.getHolder(ModEnchantments.ETERNAL_RETURN), 1);
            book.set(DataComponents.STORED_ENCHANTMENTS, stored.toImmutable());
            if (!player.level().destroyBlock(event.getPos(), false, player)) return;
            hand.shrink(1);
            if (!player.getInventory().add(book)) player.drop(book, false);
            event.setCancellationResult(net.minecraft.world.InteractionResult.SUCCESS);
            return;
        }
    }
}
