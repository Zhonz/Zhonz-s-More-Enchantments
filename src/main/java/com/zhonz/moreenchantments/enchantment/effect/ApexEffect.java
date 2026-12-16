package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import dev.shadowsoffire.apothic_attributes.api.ALObjects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getMainHandEnchantmentLevel;
import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getSlotEnchantmentLevel;
import static com.zhonz.moreenchantments.event.TransientAttributes.addPercentBonus;
import static com.zhonz.moreenchantments.event.TransientAttributes.rl;
import static com.zhonz.moreenchantments.event.TransientAttributes.setTransient;
import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE;
import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE;

public final class ApexEffect {
    private ApexEffect() {}

    private static final ResourceLocation APEX_DODGE_MODIFIER = rl("apex_dodge");
    private static final ResourceLocation APEX_DAMAGE_MODIFIER = rl("apex_damage");
    private static final ResourceLocation APEX_MOVEMENT_MODIFIER = rl("apex_movement");

    public static void tickApex(Player player) {
        boolean active = getMainHandEnchantmentLevel(player, ModEnchantments.APEX) > 0
                || getSlotEnchantmentLevel(player, ModEnchantments.APEX, EquipmentSlot.OFFHAND) > 0;
        setTransient(player, ALObjects.Attributes.DODGE_CHANCE, APEX_DODGE_MODIFIER, active ? 1 : 0, ADD_VALUE);
        addPercentBonus(player, APEX_DAMAGE_MODIFIER, active ? 10 : 0);
        setTransient(player, Attributes.MOVEMENT_SPEED, APEX_MOVEMENT_MODIFIER, active ? 1 : 0, ADD_MULTIPLIED_BASE);
    }
}
