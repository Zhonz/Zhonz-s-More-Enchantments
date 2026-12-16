package com.zhonz.moreenchantments.event;

import com.zhonz.moreenchantments.event.ModEventHandlers;
import com.zhonz.moreenchantments.event.MercyAverages;
import com.zhonz.moreenchantments.enchantment.effect.PerfunctoryEffect;
import com.zhonz.moreenchantments.ZhonzMoreEnchantments;
import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

import java.util.Set;

public final class EnchantmentScenarios {
    public static void verify(GameTestHelper helper) {
        var level = helper.getLevel();
        var player = FakePlayerFactory.getMinecraft(level);
        var hand = InteractionHand.MAIN_HAND;
        var pos = helper.absolutePos(new BlockPos(2, 2, 2));
        level.setBlockAndUpdate(pos.below(), Blocks.STONE.defaultBlockState());
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        player.getInventory().clearContent();
        try {
            var egg = new ItemStack(Items.DRAGON_EGG);
            egg.enchant(ModEnchantments.getHolder(ModEnchantments.THIRTY_MILLION_TURNS), 1);
            player.setItemInHand(hand, egg);
            var place = new BlockHitResult(Vec3.atCenterOf(pos.below()), Direction.UP, pos.below(), false);
            ((BlockItem) Items.DRAGON_EGG).place(new BlockPlaceContext(player, hand, egg, place));
            helper.assertTrue(level.getBlockState(pos).is(ZhonzMoreEnchantments.ENCHANTED_EGG.get()), "egg placement");
            ItemStack star = new ItemStack(Items.NETHER_STAR);
            player.setItemInHand(hand, star);
            var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
            ModEventHandlers.onRightClick(new PlayerInteractEvent.RightClickBlock(player, hand, pos, hit));
            helper.assertTrue(star.isEmpty() && level.isEmptyBlock(pos), "egg and star consumed");
            boolean book = false;
            for (var stack : player.getInventory().items) {
                if (stack.is(Items.ENCHANTED_BOOK) && ModEnchantments.getLevel(stack, ModEnchantments.ETERNAL_RETURN) == 1) book = true;
            }
            helper.assertTrue(book, "eternal return book");
            level.setBlockAndUpdate(pos, Blocks.DRAGON_EGG.defaultBlockState());
            var plain = new ItemStack(Items.NETHER_STAR);
            player.setItemInHand(hand, plain);
            ModEventHandlers.onRightClick(new PlayerInteractEvent.RightClickBlock(player, hand, pos, hit));
            helper.assertTrue(!plain.isEmpty() && level.getBlockState(pos).is(Blocks.DRAGON_EGG), "unenchanted egg");

            var cursed = new ItemStack(Items.IRON_SWORD);
            cursed.enchant(level.registryAccess().registryOrThrow(Registries.ENCHANTMENT)
                    .getHolderOrThrow(Enchantments.VANISHING_CURSE), 1);
            player.setItemInHand(hand, cursed);
            double speed = player.getAttributeValue(Attributes.ATTACK_SPEED);
            PerfunctoryEffect.tickPerfunctory(player);
            helper.assertTrue(Math.abs(player.getAttributeValue(Attributes.ATTACK_SPEED) - speed * .8) < 1e-5, "vanilla curse");
            cursed.enchant(ModEnchantments.getHolder(ModEnchantments.PERFUNCTORY), 1);
            PerfunctoryEffect.tickPerfunctory(player);
            helper.assertTrue(Math.abs(player.getAttributeValue(Attributes.ATTACK_SPEED) - speed * .8) < 1e-5, "two curses on one item");
        } finally {
            player.getInventory().clearContent();
            PerfunctoryEffect.tickPerfunctory(player);
        }

        var cow = helper.spawn(EntityType.COW, 1, 2, 1);
        var pig = helper.spawn(EntityType.PIG, 3, 2, 3);
        var a = cow.getAttribute(Attributes.MAX_HEALTH);
        var b = pig.getAttribute(Attributes.MAX_HEALTH);
        a.setBaseValue(30);
        b.setBaseValue(10);
        var mercy = new MercyAverages();
        mercy.average(Set.of(cow, pig));
        helper.assertTrue(a.getValue() == 20 && b.getValue() == 20, "cross-species maximum health");
        mercy.clear();
        helper.assertTrue(a.getValue() == 30 && b.getValue() == 10, "restore original attributes");
        FirstPartScenarios.verify(helper);
        SecondPartScenarios.verify(helper);
    }
}
