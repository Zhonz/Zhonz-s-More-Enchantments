package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;

import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getSlotEnchantmentLevel;

public final class PhotophileEffect {
    private PhotophileEffect() {}

    public static void tickPhotophile(Player player, int tickCount) {
        if (tickCount % 40 != 0) return;
        if (getSlotEnchantmentLevel(player, ModEnchantments.PHOTOPHILE, EquipmentSlot.HEAD) <= 0) return;
        if (player.level().getMaxLocalRawBrightness(player.blockPosition()) > 0) {
            player.addEffect(new MobEffectInstance(MobEffects.SATURATION, 40, 0, false, false));
        }
    }
}
