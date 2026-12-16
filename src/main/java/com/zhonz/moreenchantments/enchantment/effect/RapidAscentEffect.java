package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.common.damage.EnchantmentLevelLookup;
import com.zhonz.moreenchantments.common.damage.TickBonusRules;
import com.zhonz.moreenchantments.common.enchant.EnchantIds;
import com.zhonz.moreenchantments.enchantment.EquipmentEnchantments;
import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getSlotEnchantmentLevel;
import static com.zhonz.moreenchantments.event.TransientAttributes.addPercentBonus;
import static com.zhonz.moreenchantments.event.TransientAttributes.rl;
import static com.zhonz.moreenchantments.event.TransientAttributes.setTransient;
import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE;

public final class RapidAscentEffect {

    private RapidAscentEffect() {}

    private static final ResourceLocation RAPID_ASCENT_STEP_MODIFIER = rl("rapid_ascent_step");
    private static final ResourceLocation RAPID_ASCENT_BONUS_MODIFIER = rl("bonus_rapid_ascent");

    public static void tickRapidAscent(Player player) {
        boolean active = getSlotEnchantmentLevel(player, ModEnchantments.RAPID_ASCENT, EquipmentSlot.FEET) > 0;
        setTransient(player, Attributes.STEP_HEIGHT, RAPID_ASCENT_STEP_MODIFIER, active ? 2 : 0, ADD_VALUE);
    }

    public static void tickBonus(Player player) {
        addPercentBonus(player, RAPID_ASCENT_BONUS_MODIFIER, TickBonusRules.rapidAscent(EquipmentEnchantments.INSTANCE, player));
    }

    public static double rapidAscent(EnchantmentLevelLookup lv, LivingEntity entity) {
        if (lv.slot(entity, EnchantIds.RAPID_ASCENT, EquipmentSlot.FEET) <= 0) return 0.0;
        double y = entity.getY();
        return y > 0 ? y * 0.01 : 0.0;
    }

    public static double incoming(EnchantmentLevelLookup levels, LivingEntity entity) {
        return entity.getY() < 0 && levels.slot(entity, EnchantIds.RAPID_ASCENT, EquipmentSlot.FEET) > 0
                ? 1 + entity.getY() * 0.01 : 1;
    }
}
