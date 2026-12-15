package com.zhonz.moreenchantments.neoforge.mixin;

import com.zhonz.moreenchantments.ZhonzMoreEnchantments;
import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockItem.class)
public abstract class DragonEggPlacementMixin {
    // 龙蛋无方块实体。用独立方块保存附魔，随重力、传送和区块存档一起移动。
    @Inject(method = "getPlacementState", at = @At("RETURN"), cancellable = true)
    private void zhonz$placeEgg(BlockPlaceContext context, CallbackInfoReturnable<BlockState> result) {
        var state = result.getReturnValue();
        if (state != null && state.is(Blocks.DRAGON_EGG)
                && ModEnchantments.getLevel(context.getItemInHand(), ModEnchantments.THIRTY_MILLION_TURNS) > 0) {
            result.setReturnValue(ZhonzMoreEnchantments.ENCHANTED_EGG.get().defaultBlockState());
        }
    }
}
