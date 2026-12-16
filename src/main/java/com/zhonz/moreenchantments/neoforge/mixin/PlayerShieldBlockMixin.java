package com.zhonz.moreenchantments.neoforge.mixin;

import com.zhonz.moreenchantments.enchantment.effect.ToughnessEffect;
import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import com.zhonz.moreenchantments.event.TimedCombatEffects;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Mixin for Player to implement the "坚韧" (Toughness) enchantment's
 * axe-shield-break event trigger.
 *
 * When the player gets hit by an axe attack that disables their shield,
 * if their shield has the Toughness enchantment, +20 armor and +20 toughness
 * attribute modifiers are applied temporarily.
 *
 * 检测条件: 玩家在格挡时被斧头攻击,导致格挡被禁用
 */
@Mixin(Player.class)
public abstract class PlayerShieldBlockMixin {

    /**
     * Player.disableShield() - 在被斧头攻击时调用
     * 通过注入这个方法,当disableShield触发时,检查玩家格挡的盾是否有坚韧附魔
     */
    @Inject(method = "disableShield", at = @At("HEAD"))
    private void onDisableShield(CallbackInfo ci) {
        Player self = (Player)(Object)this;
        if (self.level().isClientSide()) return;

        // 检查玩家是否在格挡
        if (!self.isUsingItem()) return;
        ItemStack useItem = self.getUseItem();
        if (!useItem.is(Items.SHIELD)) return;

        // 检查盾是否有坚韧附魔
        if (!ToughnessEffect.active(useItem)) return;

        if (!TimedCombatEffects.triggerToughness(self)) return;
        if (self.level() instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, self.getX(), self.getY(), self.getZ(),
                    SoundEvents.SHIELD_BREAK, SoundSource.PLAYERS, 1.0f, 0.7f);
        }
    }
}
