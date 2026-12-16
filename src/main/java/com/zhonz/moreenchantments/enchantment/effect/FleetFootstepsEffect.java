package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

import static com.zhonz.moreenchantments.common.storage.EntityDataStorage.getEntityData;
import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getSlotEnchantmentLevel;
import static com.zhonz.moreenchantments.event.TransientAttributes.rl;
import static com.zhonz.moreenchantments.event.TransientAttributes.setTransient;
import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE;
import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE;

public final class FleetFootstepsEffect {
    public static final String KEY_FLEET_LAST_ATTACK = "zhonz_fleet_last_attack";

    private FleetFootstepsEffect() {}

    private static final ResourceLocation FLEET_FOOTSTEPS_SPEED_MODIFIER = rl("fleet_footsteps_speed");
    private static final ResourceLocation FLEET_FOOTSTEPS_STEP_MODIFIER = rl("fleet_footsteps_step");

    public static void tickFleetFootsteps(Player player) {
        boolean active = getSlotEnchantmentLevel(player, ModEnchantments.FLEET_FOOTSTEPS, EquipmentSlot.FEET) > 0;
        setTransient(player, Attributes.MOVEMENT_SPEED, FLEET_FOOTSTEPS_SPEED_MODIFIER, active ? 0.5 : 0, ADD_MULTIPLIED_BASE);
        setTransient(player, Attributes.STEP_HEIGHT, FLEET_FOOTSTEPS_STEP_MODIFIER, active ? 0.5 : 0, ADD_VALUE);
    }

    public static double bonus(LivingEntity attacker) {
        return getSlotEnchantmentLevel(attacker, ModEnchantments.FLEET_FOOTSTEPS, EquipmentSlot.FEET) > 0
                ? getEntityData(attacker).getFloat(KEY_FLEET_LAST_ATTACK) * 0.10D : 0;
    }

    public static void record(LivingEntity attacker, float amount) {
        if (getSlotEnchantmentLevel(attacker, ModEnchantments.FLEET_FOOTSTEPS, EquipmentSlot.FEET) > 0) {
            getEntityData(attacker).putFloat(KEY_FLEET_LAST_ATTACK, amount);
        }
    }
}
