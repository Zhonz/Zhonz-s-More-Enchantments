package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getSlotEnchantmentLevel;
import static com.zhonz.moreenchantments.event.TransientAttributes.addPercentBonus;
import static com.zhonz.moreenchantments.event.TransientAttributes.rl;
import static com.zhonz.moreenchantments.event.TransientAttributes.setTransient;
import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE;
import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE;

public final class SelfBoundEffect {
    private SelfBoundEffect() {}

    private static final ResourceLocation SELF_BOUND_STEP_MODIFIER = rl("self_bound_step");
    private static final ResourceLocation SELF_BOUND_DAMAGE_MODIFIER = rl("self_bound_damage");
    private static final ResourceLocation SELF_BOUND_MOVEMENT_MODIFIER = rl("self_bound_movement");

    public static void tickSelfBound(Player player) {
        boolean active = getSlotEnchantmentLevel(player, ModEnchantments.SELF_BOUND, EquipmentSlot.LEGS) > 0;
        setTransient(player, Attributes.STEP_HEIGHT, SELF_BOUND_STEP_MODIFIER, active ? -1 : 0, ADD_VALUE);
        addPercentBonus(player, SELF_BOUND_DAMAGE_MODIFIER, active ? -0.9 : 0);
        setTransient(player, Attributes.MOVEMENT_SPEED, SELF_BOUND_MOVEMENT_MODIFIER, active ? -0.5 : 0, ADD_MULTIPLIED_BASE);
    }
}
