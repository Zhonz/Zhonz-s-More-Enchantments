package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import dev.shadowsoffire.apothic_attributes.api.ALObjects;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;

import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getMainHandEnchantmentLevel;
import static com.zhonz.moreenchantments.event.TransientAttributes.rl;
import static com.zhonz.moreenchantments.event.TransientAttributes.setTransient;

public final class ShatterEffect {
    private ShatterEffect() {}

    private static final String KEY_SHATTER_STACKS = "zhonz_shatter_stacks";
    private static final String KEY_SHATTER_LAST = "zhonz_shatter_last_tick";
    private static final ResourceLocation SHATTER_PIERCE = rl("shatter_pierce");

    public static void tickShatter(Player player, CompoundTag data, boolean attacking) {
        boolean hit = attacking && getMainHandEnchantmentLevel(player, ModEnchantments.SHATTER) > 0;
        int stacks = EffectSupport.refreshStacks(player, data, KEY_SHATTER_STACKS, KEY_SHATTER_LAST, 100, Integer.MAX_VALUE, hit);
        setTransient(player, ALObjects.Attributes.PROT_PIERCE, SHATTER_PIERCE,
                stacks * 0.04, AttributeModifier.Operation.ADD_VALUE);
    }
}
