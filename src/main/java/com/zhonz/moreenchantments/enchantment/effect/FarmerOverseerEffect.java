package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class FarmerOverseerEffect {
    private FarmerOverseerEffect() {}

    public static void onBlockBreak(net.neoforged.neoforge.event.level.BlockEvent.BreakEvent event) {
        if (event.getLevel().isClientSide()) return;
        Player player = event.getPlayer();
        if (player == null) return;
        ItemStack hoe = player.getMainHandItem();
        if (!hoe.is(net.minecraft.tags.ItemTags.HOES)) return;
        if (hoe.getEnchantmentLevel(ModEnchantments.getHolder(ModEnchantments.FARMER_OVERSEER)) <= 0) return;

        net.minecraft.world.level.block.state.BlockState state = event.getState();
        net.minecraft.world.level.block.Block block = state.getBlock();
        net.minecraft.world.level.block.Block crop = null;
        Item seed = null;
        if (block == net.minecraft.world.level.block.Blocks.WHEAT) { crop = net.minecraft.world.level.block.Blocks.WHEAT; seed = Items.WHEAT_SEEDS; }
        else if (block == net.minecraft.world.level.block.Blocks.CARROTS) { crop = net.minecraft.world.level.block.Blocks.CARROTS; seed = Items.CARROT; }
        else if (block == net.minecraft.world.level.block.Blocks.POTATOES) { crop = net.minecraft.world.level.block.Blocks.POTATOES; seed = Items.POTATO; }
        else if (block == net.minecraft.world.level.block.Blocks.BEETROOTS) { crop = net.minecraft.world.level.block.Blocks.BEETROOTS; seed = Items.BEETROOT_SEEDS; }
        if (crop == null || seed == null) return;
        if (!(event.getLevel() instanceof ServerLevel sl)) return;

        // 缺陷修复: 不能在 BreakEvent 里直接 setBlockAndUpdate —— 此刻方块**还没被破坏**,
        // 紧随其后的破坏流程会把刚种下去的作物一起删掉, 结果是"种子白扣一格、地里什么也没有"。
        // 改为排到本次破坏结算之后执行, 并在那时先确认目标位置确实空了(破坏被取消则不补种),
        // 种子也改成"真正补种成功才扣"。
        net.minecraft.core.BlockPos pos = event.getPos();
        var cropState = crop.defaultBlockState();
        final Item seedItem = seed;
        // execute 在服务器线程可能立即运行。排队到当前破坏操作返回之后。
        sl.getServer().tell(new net.minecraft.server.TickTask(sl.getServer().getTickCount(), () -> {
            if (player.level() != sl || !player.isAlive() || !sl.getBlockState(pos).isAir()
                    || !cropState.canSurvive(sl, pos)) {
                return; // 方块还在: 破坏没生效/被取消, 不该补种
            }
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                ItemStack stack = player.getInventory().getItem(i);
                if (!stack.isEmpty() && stack.is(seedItem)) {
                    if (sl.setBlockAndUpdate(pos, cropState)) stack.shrink(1);
                    break;
                }
            }
        }));
    }
}
