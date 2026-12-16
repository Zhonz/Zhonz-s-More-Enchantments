package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class SuppressionEffect {
    private SuppressionEffect() {}

    public static void applySuppression(LivingEntity attacker, LivingEntity defender, DamageSource source) {
        var direct = source.getDirectEntity();
        if (direct != attacker && !(direct instanceof ThrownTrident)) return;
        ItemStack weapon = direct instanceof ThrownTrident thrown ? thrown.getWeaponItem() : attacker.getMainHandItem();
        if (weapon == null || !weapon.is(Items.TRIDENT)
                || ModEnchantments.getLevel(weapon, ModEnchantments.SUPPRESSION) <= 0) return;
        defender.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 255));
        if (direct instanceof ThrownTrident thrown) thrown.discard();
        else weapon.shrink(1);
    }
}
