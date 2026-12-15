package com.zhonz.moreenchantments.neoforge.mixin;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 食腐者仅拦截进食产生的饥饿，保留已有的饥饿和其他来源的效果。 */
@Mixin(LivingEntity.class)
public abstract class PlayerFoodEffectMixin {
    @Unique private int zhonz$eating;

    @Inject(method = "eat(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/food/FoodProperties;)Lnet/minecraft/world/item/ItemStack;", at = @At("HEAD"))
    private void zhonz$startMeal(Level level, ItemStack stack, FoodProperties food, CallbackInfoReturnable<ItemStack> cir) {
        zhonz$eating++;
    }

    @Inject(method = "eat(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/food/FoodProperties;)Lnet/minecraft/world/item/ItemStack;", at = @At("RETURN"))
    private void zhonz$endMeal(Level level, ItemStack stack, FoodProperties food, CallbackInfoReturnable<ItemStack> cir) {
        zhonz$eating--;
    }

    @Inject(method = "canBeAffected", at = @At("RETURN"), cancellable = true)
    private void zhonz$foodHunger(MobEffectInstance effect, CallbackInfoReturnable<Boolean> cir) {
        if (zhonz$eating == 0 || !effect.getEffect().equals(MobEffects.HUNGER)) return;
        if ((Object) this instanceof Player player && ModEnchantments.getLevel(
                player.getItemBySlot(EquipmentSlot.HEAD), ModEnchantments.SCAVENGER) > 0) {
            cir.setReturnValue(false);
        }
    }
}
