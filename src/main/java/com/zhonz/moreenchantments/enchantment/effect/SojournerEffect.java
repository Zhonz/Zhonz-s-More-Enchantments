package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getSlotEnchantmentLevel;
import static com.zhonz.moreenchantments.event.TransientAttributes.rl;
import static com.zhonz.moreenchantments.event.TransientAttributes.setTransient;

public final class SojournerEffect {
    private SojournerEffect() {}

    private static final ResourceLocation SOJOURNER_MOVE = rl("sojourner_move");

    public static void tickSojourner(Player player, boolean live) {
        boolean soj = getSlotEnchantmentLevel(player, ModEnchantments.SOJOURNER, EquipmentSlot.FEET) > 0;
        boolean way = getSlotEnchantmentLevel(player, ModEnchantments.WAYFARER, EquipmentSlot.FEET) > 0;
        if (soj) {
            double atkSpeed = player.getAttributeValue(Attributes.ATTACK_SPEED);
            double mult = way ? 1.0 : 0.5;
            setTransient(player, Attributes.MOVEMENT_SPEED, SOJOURNER_MOVE,
                    atkSpeed * mult, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        } else {
            setTransient(player, Attributes.MOVEMENT_SPEED, SOJOURNER_MOVE, 0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        }
        WayfarerEffect.tick(player, live, soj, way);
    }
}
