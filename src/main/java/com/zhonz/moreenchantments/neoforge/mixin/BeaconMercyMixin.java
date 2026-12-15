package com.zhonz.moreenchantments.neoforge.mixin;

import com.zhonz.moreenchantments.event.MercyAverages;
import com.zhonz.moreenchantments.util.BeaconMercyHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BeaconBlockEntity.class)
public abstract class BeaconMercyMixin {
    // 原版只为有光柱和有效基座的信标调用此方法，每 80 刻一次。
    @Inject(method = "applyEffects", at = @At("HEAD"))
    private static void zhonz$collect(Level level, BlockPos pos, int tiers, Holder<MobEffect> primary,
                                      Holder<MobEffect> secondary, CallbackInfo ci) {
        if (level instanceof ServerLevel server && level.getBlockEntity(pos) instanceof BeaconBlockEntity beacon
                && BeaconMercyHelper.getMercyLevel(beacon) > 0) {
            MercyAverages.collect(server, pos, tiers);
        }
    }
}
