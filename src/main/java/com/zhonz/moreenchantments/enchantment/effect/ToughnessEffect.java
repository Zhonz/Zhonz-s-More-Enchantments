package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.common.storage.EntityDataStorage;
import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import com.zhonz.moreenchantments.event.TimedCombatEffects;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import static com.zhonz.moreenchantments.event.TransientAttributes.rl;
import static com.zhonz.moreenchantments.event.TransientAttributes.setTransient;
import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE;

public final class ToughnessEffect {
    private static final String TOUGHNESS = "zhonz_toughness_until";
    private static final ResourceLocation ARMOR = rl("toughness_armor");
    private static final ResourceLocation ARMOR_TOUGHNESS = rl("toughness_toughness");
    private static final int TOUGHNESS_TICKS = 400;

    private ToughnessEffect() {}

    public static boolean active(ItemStack shield) {
        return shield.is(Items.SHIELD) && shield.getEnchantmentLevel(ModEnchantments.getHolder(ModEnchantments.TOUGHNESS)) > 0;
    }

    public static boolean triggerToughness(LivingEntity target) {
        if (target == null || target.level().isClientSide()) return false;
        CompoundTag data = EntityDataStorage.getEntityData(target);
        long until = target.level().getGameTime() + TOUGHNESS_TICKS;
        if (data.getLong(TOUGHNESS) == until) return false;
        data.putLong(TOUGHNESS, until);
        setToughness(target, true);
        return true;
    }

    private static void setToughness(LivingEntity target, boolean active) {
        double amount = active ? 20 : 0;
        setTransient(target, Attributes.ARMOR, ARMOR, amount, ADD_VALUE);
        setTransient(target, Attributes.ARMOR_TOUGHNESS, ARMOR_TOUGHNESS, amount, ADD_VALUE);
    }

    public static void tick(LivingEntity target, CompoundTag data, long now) {
        if (data.contains(TOUGHNESS)) setToughness(target, TimedCombatEffects.active(data, TOUGHNESS, now));
    }
}
