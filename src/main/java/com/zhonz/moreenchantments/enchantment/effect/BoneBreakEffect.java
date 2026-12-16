package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import com.zhonz.moreenchantments.common.damage.EnchantmentLevelLookup;
import com.zhonz.moreenchantments.common.enchant.EnchantIds;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.enchantment.ItemEnchantments;

public final class BoneBreakEffect {
    private static final String UNTIL = "zhonz_bone_break_until";

    private BoneBreakEffect() {}

    public static void start(LivingEntity entity) {
        var stack = entity.getMainHandItem();
        if (ModEnchantments.getLevel(stack, ModEnchantments.FLESH_SACRIFICE) <= 0) return;
        swap(stack, true);
        long until = entity.level().getGameTime() + 60;
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.putLong(UNTIL, until));
    }

    public static void tick(Player player) {
        long now = player.level().getGameTime();
        var inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            expire(inventory.getItem(slot), now);
        }
        expire(player.containerMenu.getCarried(), now);
    }

    public static void expire(ItemStack stack, long now) {
        var data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null || !data.contains(UNTIL) || data.copyTag().getLong(UNTIL) > now) return;
        CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> tag.remove(UNTIL));
        if (ModEnchantments.getLevel(stack, ModEnchantments.BONE_BREAK) > 0) swap(stack, false);
    }

    private static void swap(ItemStack stack, boolean active) {
        var enchantments = new ItemEnchantments.Mutable(stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY));
        enchantments.set(ModEnchantments.getHolder(ModEnchantments.FLESH_SACRIFICE), active ? 0 : 1);
        enchantments.set(ModEnchantments.getHolder(ModEnchantments.BONE_BREAK), active ? 1 : 0);
        stack.set(DataComponents.ENCHANTMENTS, enchantments.toImmutable());
    }

    public static double multiplier(EnchantmentLevelLookup levels, LivingEntity entity) {
        return levels.mainHand(entity, EnchantIds.BONE_BREAK) > 0 ? 6 : 1;
    }
}
