package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;

import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getMainHandEnchantmentLevel;
import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getSlotEnchantmentLevel;

public final class FishballEffect {
    private FishballEffect() {}

    public static final class SharedDamage extends DamageSource {
        SharedDamage(DamageSource original) {
            super(original.typeHolder(), original.getDirectEntity(), original.getEntity());
        }
    }

    private static boolean wearsFishball(LivingEntity entity) {
        return getSlotEnchantmentLevel(entity, ModEnchantments.FISHBALL, EquipmentSlot.CHEST) > 0
                || (entity.getMainHandItem().is(Items.SHIELD)
                    && getMainHandEnchantmentLevel(entity, ModEnchantments.FISHBALL) > 0)
                || (entity.getOffhandItem().is(Items.SHIELD)
                    && getSlotEnchantmentLevel(entity, ModEnchantments.FISHBALL, EquipmentSlot.OFFHAND) > 0);
    }

    private static List<LivingEntity> getNearbySameTypeWithFishball(LivingEntity center, double radius) {
        List<LivingEntity> sameType = EffectSupport.getNearbySameType(center, radius);
        List<LivingEntity> result = new ArrayList<>();
        for (LivingEntity living : sameType) {
            if (wearsFishball(living)) {
                result.add(living);
            }
        }
        return result;
    }

    public static boolean transferFishball(LivingEntity defender, DamageSource source, float amount) {
        if (amount <= 0 || wearsFishball(defender)) return false;
        var wearers = getNearbySameTypeWithFishball(defender, 10);
        if (wearers.isEmpty()) return false;
        float share = amount / wearers.size();
        for (var wearer : wearers) wearer.hurt(new SharedDamage(source), share);
        return true;
    }
}
