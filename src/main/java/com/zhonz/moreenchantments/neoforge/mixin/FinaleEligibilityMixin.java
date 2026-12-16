package com.zhonz.moreenchantments.neoforge.mixin;


import com.zhonz.moreenchantments.enchantment.effect.FinaleEffect;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Enchantment.class)
abstract class FinaleEligibilityMixin {
    @Inject(method = {"isSupportedItem", "canEnchant"}, at = @At("RETURN"), cancellable = true)
    private void zhonz$checkFinale(ItemStack stack, CallbackInfoReturnable<Boolean> result) {
        if (!result.getReturnValueZ()) return;
        var items = ((Enchantment) (Object) this).definition().supportedItems();
        if (items.unwrapKey().filter(FinaleEffect.WEAPONS::equals).isPresent() && !FinaleEffect.eligible(stack)) {
            result.setReturnValue(false);
        }
    }
}
