package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getSlotEnchantmentLevel;
import static com.zhonz.moreenchantments.event.TransientAttributes.rl;
import static com.zhonz.moreenchantments.event.TransientAttributes.setTransient;
import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE;

public final class ViolentPulseEffect {
    private ViolentPulseEffect() {}

    private static final ResourceLocation VIOLENT_ATTACK_SPEED_MODIFIER = rl("violent_pulse_attack_speed");
    private static final ResourceLocation VIOLENT_MOVEMENT_MODIFIER = rl("violent_pulse_movement");

    public static void applyViolentPulseAttack(LivingEntity attacker) {
        if (getSlotEnchantmentLevel(attacker, ModEnchantments.VIOLENT_PULSE, EquipmentSlot.CHEST) <= 0) return;
        // 文档 #47(ENCHANTMENTS.md:303, README.md:446): "生命低于 50%" → 严格小于
        if (attacker.getHealth() < attacker.getMaxHealth() * 0.5f && attacker.isAlive()) {
            attacker.heal(1.0f);
        }
    }

    public static void tickViolentPulse(Player player) {
        boolean active = player.getHealth() < player.getMaxHealth() * 0.5F
                && getSlotEnchantmentLevel(player, ModEnchantments.VIOLENT_PULSE, EquipmentSlot.CHEST) > 0;
        setTransient(player, Attributes.ATTACK_SPEED, VIOLENT_ATTACK_SPEED_MODIFIER, active ? 0.5 : 0, ADD_MULTIPLIED_BASE);
        setTransient(player, Attributes.MOVEMENT_SPEED, VIOLENT_MOVEMENT_MODIFIER, active ? 0.3 : 0, ADD_MULTIPLIED_BASE);
    }
}
