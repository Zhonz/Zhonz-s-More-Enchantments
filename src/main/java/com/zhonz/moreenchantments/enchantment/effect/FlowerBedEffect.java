package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;

import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getSlotEnchantmentLevel;

public final class FlowerBedEffect {
    private FlowerBedEffect() {}

    public static void tickFlowerBed(Player player, int tickCount) {
        if (tickCount % 60 != 0) return;
        if (getSlotEnchantmentLevel(player, ModEnchantments.FLOWER_BED, EquipmentSlot.FEET) <= 0) return;
        if (!(player.level() instanceof ServerLevel sl)) return;
        net.minecraft.world.level.block.Block[] flowers = {
                net.minecraft.world.level.block.Blocks.DANDELION, net.minecraft.world.level.block.Blocks.POPPY,
                net.minecraft.world.level.block.Blocks.BLUE_ORCHID, net.minecraft.world.level.block.Blocks.ALLIUM,
                net.minecraft.world.level.block.Blocks.AZURE_BLUET, net.minecraft.world.level.block.Blocks.RED_TULIP,
                net.minecraft.world.level.block.Blocks.ORANGE_TULIP, net.minecraft.world.level.block.Blocks.WHITE_TULIP,
                net.minecraft.world.level.block.Blocks.PINK_TULIP, net.minecraft.world.level.block.Blocks.OXEYE_DAISY,
                net.minecraft.world.level.block.Blocks.CORNFLOWER, net.minecraft.world.level.block.Blocks.LILY_OF_THE_VALLEY,
                // 文档 #70(ENCHANTMENTS.md:464, README.md:626):「随机生成随机的花**或者樱花花瓣**」
                net.minecraft.world.level.block.Blocks.PINK_PETALS
        };
        int dist = 3 + EffectSupport.RANDOM.nextInt(2); // 3-4 格
        net.minecraft.core.BlockPos base = player.blockPosition();
        net.minecraft.core.BlockPos pos = base.offset(EffectSupport.RANDOM.nextInt(2 * dist + 1) - dist, 0, EffectSupport.RANDOM.nextInt(2 * dist + 1) - dist);
        if (Math.abs(pos.getX() - base.getX()) + Math.abs(pos.getZ() - base.getZ()) < 2) return;
        if (sl.getBlockState(pos).isAir() && sl.getBlockState(pos.below()).is(net.minecraft.world.level.block.Blocks.GRASS_BLOCK)) {
            sl.setBlockAndUpdate(pos, flowers[EffectSupport.RANDOM.nextInt(flowers.length)].defaultBlockState());
        }
    }
}
