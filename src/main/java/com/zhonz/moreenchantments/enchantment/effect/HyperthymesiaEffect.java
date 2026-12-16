package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;

import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getEnchantmentLevel;
import static com.zhonz.moreenchantments.event.TransientAttributes.rl;
import static com.zhonz.moreenchantments.event.TransientAttributes.setTransient;

public final class HyperthymesiaEffect {
    private HyperthymesiaEffect() {}

    private static final ResourceLocation HYPERTHYMESIA_HP = rl("hyperthymesia_hp");

    public static void tickHyperthymesia(Player player) {
        if (getEnchantmentLevel(player, ModEnchantments.HYPERTHYMESIA) <= 0) {
            setTransient(player, Attributes.MAX_HEALTH, HYPERTHYMESIA_HP, 0, AttributeModifier.Operation.ADD_VALUE);
            return;
        }
        int sum = 0;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack armor = player.getItemBySlot(slot);
            if (armor.isEmpty()) continue;
            var ench = armor.get(DataComponents.ENCHANTMENTS);
            if (ench == null) continue;
            for (var entry : ench.entrySet()) {
                ResourceKey<Enchantment> key = entry.getKey().unwrapKey().orElse(null);
                if (key == null) continue;
                String path = key.location().getPath();
                // 保护 / 耐久类附魔(含原版 protection 各系与 unbreaking)
                if (path.startsWith("protection") || path.equals("unbreaking")
                        || path.equals("fire_protection") || path.equals("blast_protection")
                        || path.equals("projectile_protection") || path.equals("feather_falling")) {
                    sum += entry.getIntValue();
                }
            }
        }
        setTransient(player, Attributes.MAX_HEALTH, HYPERTHYMESIA_HP, sum, AttributeModifier.Operation.ADD_VALUE);
    }
}
