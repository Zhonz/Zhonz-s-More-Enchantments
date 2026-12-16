package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.common.damage.EnchantmentLevelLookup;
import com.zhonz.moreenchantments.common.damage.TickBonusRules;
import com.zhonz.moreenchantments.common.enchant.EnchantIds;
import com.zhonz.moreenchantments.enchantment.EquipmentEnchantments;
import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getMainHandEnchantmentLevel;
import static com.zhonz.moreenchantments.event.TransientAttributes.addPercentBonus;
import static com.zhonz.moreenchantments.event.TransientAttributes.rl;
import static com.zhonz.moreenchantments.event.TransientAttributes.setTransient;
import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE;
import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE;

public final class SupremeArtEffect {
    private SupremeArtEffect() {}

    private static final ResourceLocation SUPREME_ART_RANGE_MODIFIER = rl("supreme_art_range");
    private static final ResourceLocation SUPREME_ART_ATTACK_SPEED_MODIFIER = rl("supreme_art_attack_speed");
    private static final ResourceLocation SUPREME_ART_BONUS_MODIFIER = rl("bonus_supreme_art");

    public static void tickSupremeArt(Player player) {
        int level = getMainHandEnchantmentLevel(player, ModEnchantments.SUPREME_ART);
        addPercentBonus(player, SUPREME_ART_BONUS_MODIFIER, TickBonusRules.supremeArt(EquipmentEnchantments.INSTANCE, player));
        setTransient(player, Attributes.ENTITY_INTERACTION_RANGE, SUPREME_ART_RANGE_MODIFIER, level * 2.0, ADD_VALUE);
        setTransient(player, Attributes.BLOCK_INTERACTION_RANGE, SUPREME_ART_RANGE_MODIFIER, level * 2.0, ADD_VALUE);
        setTransient(player, Attributes.ATTACK_SPEED, SUPREME_ART_ATTACK_SPEED_MODIFIER, level * 0.3, ADD_MULTIPLIED_BASE);
    }

    public static double supremeArt(EnchantmentLevelLookup lv, LivingEntity entity) {
        int level = lv.mainHand(entity, EnchantIds.SUPREME_ART);
        return level > 0 ? 0.2 * level : 0.0;
    }
}
