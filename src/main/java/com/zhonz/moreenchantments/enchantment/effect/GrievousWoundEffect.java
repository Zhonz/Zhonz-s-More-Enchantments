package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.common.storage.EntityDataStorage;
import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import com.zhonz.moreenchantments.event.TimedCombatEffects;
import dev.shadowsoffire.apothic_attributes.api.ALObjects;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getMainHandEnchantmentLevel;
import static com.zhonz.moreenchantments.event.TransientAttributes.rl;
import static com.zhonz.moreenchantments.event.TransientAttributes.setTransient;
import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL;

public final class GrievousWoundEffect {
    private static final String WOUND = "zhonz_grievous_wound_until";
    private static final ResourceLocation HEALING = rl("grievous_wound_healing");

    private GrievousWoundEffect() {}

    public static void applyGrievousWound(LivingEntity attacker, LivingEntity defender) {
        if (getMainHandEnchantmentLevel(attacker, ModEnchantments.GRIEVOUS_WOUND) <= 0) return;
        wound(defender);
    }

    public static void wound(LivingEntity target) {
        EntityDataStorage.getEntityData(target).putLong(WOUND, target.level().getGameTime() + 100);
        setWound(target, true);
    }

    private static void setWound(LivingEntity target, boolean active) {
        setTransient(target, ALObjects.Attributes.HEALING_RECEIVED, HEALING, active ? -0.3 : 0, ADD_MULTIPLIED_TOTAL);
    }

    public static void tick(LivingEntity target, CompoundTag data, long now) {
        if (data.contains(WOUND)) setWound(target, TimedCombatEffects.active(data, WOUND, now));
    }
}
