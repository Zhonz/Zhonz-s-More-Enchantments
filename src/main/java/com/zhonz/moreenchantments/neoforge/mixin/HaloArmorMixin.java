package com.zhonz.moreenchantments.neoforge.mixin;

import com.zhonz.moreenchantments.HaloLight;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.world.entity.EquipmentSlot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArgs;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;

@Mixin(HumanoidArmorLayer.class)
abstract class HaloArmorMixin {
    @ModifyArgs(method = "render", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/renderer/entity/layers/HumanoidArmorLayer;renderArmorPiece(" +
            "Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;" +
            "Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;" +
            "ILnet/minecraft/client/model/HumanoidModel;FFFFFF)V"))
    private void zhonz$lightHelmet(Args args) {
        if (args.get(3) == EquipmentSlot.HEAD && HaloLight.wearsHalo(args.get(2))) {
            args.set(4, LightTexture.FULL_BRIGHT);
        }
    }
}
