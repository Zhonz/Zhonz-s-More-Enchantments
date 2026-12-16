package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import dev.shadowsoffire.apothic_attributes.api.ALObjects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

import static com.zhonz.moreenchantments.event.TransientAttributes.rl;
import static com.zhonz.moreenchantments.event.TransientAttributes.setTransient;
import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE;
import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE;

public final class EtiquetteEffect {
    private EtiquetteEffect() {}

    private static final ResourceLocation ETIQUETTE_DODGE_MODIFIER = rl("etiquette_dodge");
    private static final ResourceLocation ETIQUETTE_ATTACK_SPEED_MODIFIER = rl("etiquette_attack_speed");

    private static final EquipmentSlot[] ARMOR = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    public static void tickEtiquette(Player player) {
        int count = 0;
        var holder = ModEnchantments.getHolder(ModEnchantments.ETIQUETTE);
        for (EquipmentSlot slot : ARMOR) {
            if (player.getItemBySlot(slot).getEnchantmentLevel(holder) > 0) count++;
        }
        setTransient(player, ALObjects.Attributes.DODGE_CHANCE, ETIQUETTE_DODGE_MODIFIER, count * 0.05, ADD_VALUE);
        setTransient(player, Attributes.ATTACK_SPEED, ETIQUETTE_ATTACK_SPEED_MODIFIER, count * 0.2, ADD_MULTIPLIED_BASE);
    }
}
