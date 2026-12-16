package com.zhonz.moreenchantments.enchantment.effect;

import dev.shadowsoffire.apothic_attributes.api.ALObjects;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import static com.zhonz.moreenchantments.event.TransientAttributes.rl;
import static com.zhonz.moreenchantments.event.TransientAttributes.setTransient;
import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE;

public final class PerfunctoryEffect {
    private PerfunctoryEffect() {}

    private static final ResourceLocation PERFUNCTORY_MOVE_MODIFIER = rl("perfunctory_move");
    private static final ResourceLocation PERFUNCTORY_ATTACK_SPEED_MODIFIER = rl("perfunctory_attack_speed");
    private static final ResourceLocation PERFUNCTORY_MINING_MODIFIER = rl("perfunctory_mining");
    private static final ResourceLocation PERFUNCTORY_DRAW_MODIFIER = rl("perfunctory_draw");

    public static void tickPerfunctory(Player player) {
        var inventory = player.getInventory();
        int count = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            var stack = inventory.getItem(i);
            if (!stack.isEmpty() && (hasCurse(stack.get(DataComponents.ENCHANTMENTS))
                    || hasCurse(stack.get(DataComponents.STORED_ENCHANTMENTS)))) count++;
        }
        double mult = -0.2 * count;
        setTransient(player, Attributes.MOVEMENT_SPEED, PERFUNCTORY_MOVE_MODIFIER, mult, ADD_MULTIPLIED_BASE);
        setTransient(player, Attributes.ATTACK_SPEED, PERFUNCTORY_ATTACK_SPEED_MODIFIER, mult, ADD_MULTIPLIED_BASE);
        setTransient(player, ALObjects.Attributes.MINING_SPEED, PERFUNCTORY_MINING_MODIFIER, mult, ADD_MULTIPLIED_BASE);
        setTransient(player, ALObjects.Attributes.DRAW_SPEED, PERFUNCTORY_DRAW_MODIFIER, mult, ADD_MULTIPLIED_BASE);
    }

    private static boolean hasCurse(ItemEnchantments enchantments) {
        if (enchantments == null) return false;
        for (var entry : enchantments.entrySet()) {
            if (entry.getKey().is(EnchantmentTags.CURSE)) return true;
        }
        return false;
    }
}
