package com.zhonz.moreenchantments.enchantment.effect;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;

public final class WayfarerEffect {
    private WayfarerEffect() {}

    public static void tick(Player player, boolean live, boolean soj, boolean way) {
        if (live && way) {
            player.addEffect(new MobEffectInstance(MobEffects.SATURATION, 40, 0, false, false));
            if (soj) {
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 40, 1, false, false));
            }
        }
    }
}
