package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getMainHandEnchantmentLevel;
import static com.zhonz.moreenchantments.event.TransientAttributes.rl;
import static com.zhonz.moreenchantments.event.TransientAttributes.setTransient;

public final class KeenWillEffect {
    private KeenWillEffect() {}

    private static final String KEY_KEEN_STACKS = "zhonz_keen_stacks";
    private static final String KEY_KEEN_LAST = "zhonz_keen_last_tick";
    private static final ResourceLocation KEEN_WILL_ATTACK_MODIFIER = rl("keen_will_attack");

    public static void tickKeenWill(Player player, CompoundTag data, boolean hit) {
        boolean equipped = getMainHandEnchantmentLevel(player, ModEnchantments.KEEN_WILL) > 0;
        if (!equipped) {
            data.remove(KEY_KEEN_STACKS);
            data.remove(KEY_KEEN_LAST);
        }
        int stacks = equipped ? EffectSupport.refreshStacks(player, data, KEY_KEEN_STACKS, KEY_KEEN_LAST, 200, 20, hit) : 0;
        setTransient(player, Attributes.ATTACK_DAMAGE, KEEN_WILL_ATTACK_MODIFIER, stacks, AttributeModifier.Operation.ADD_VALUE);
    }
}
