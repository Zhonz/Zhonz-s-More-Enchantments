package com.zhonz.moreenchantments.neoforge.mixin;

import com.zhonz.moreenchantments.HaloLight;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.lighting.BlockLightEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockLightEngine.class)
abstract class HaloLightMixin {
    @Inject(method = "getEmission", at = @At("RETURN"), cancellable = true)
    private void zhonz$emission(long pos, BlockState state, CallbackInfoReturnable<Integer> result) {
        if (HaloLight.emits(this, pos)) result.setReturnValue(15);
    }
}
