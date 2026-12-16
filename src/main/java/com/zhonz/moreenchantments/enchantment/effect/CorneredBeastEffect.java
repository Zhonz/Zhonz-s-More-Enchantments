package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.common.damage.EnchantmentLevelLookup;
import com.zhonz.moreenchantments.common.damage.TickBonusRules;
import com.zhonz.moreenchantments.common.enchant.EnchantIds;
import com.zhonz.moreenchantments.enchantment.EquipmentEnchantments;
import com.zhonz.moreenchantments.event.DefenseRules;
import dev.shadowsoffire.apothic_attributes.api.ALObjects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import static com.zhonz.moreenchantments.event.TransientAttributes.addPercentBonus;
import static com.zhonz.moreenchantments.event.TransientAttributes.rl;
import static com.zhonz.moreenchantments.event.TransientAttributes.setTransient;
import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL;

public final class CorneredBeastEffect {

    private CorneredBeastEffect() {}

    private static final ResourceLocation CORNERED_HEALING_MODIFIER = rl("cornered_beast_healing");
    private static final ResourceLocation CORNERED_BEAST_BONUS_MODIFIER = rl("bonus_cornered_beast");

    public static void tickCorneredBeast(Player player) {
        double bonus = TickBonusRules.corneredBeast(EquipmentEnchantments.INSTANCE, player);
        addPercentBonus(player, CORNERED_BEAST_BONUS_MODIFIER, bonus);
        setTransient(player, ALObjects.Attributes.HEALING_RECEIVED, CORNERED_HEALING_MODIFIER,
                bonus > 0 ? 0.5 : 0, ADD_MULTIPLIED_TOTAL);
    }

    public static double corneredBeast(EnchantmentLevelLookup lv, LivingEntity entity) {
        boolean active = lv.slot(entity, EnchantIds.CORNERED_BEAST, EquipmentSlot.HEAD) > 0
                && entity.getHealth() < entity.getMaxHealth() * 0.25f;
        return active ? 0.60 : 0.0;
    }

    public static double incoming(EnchantmentLevelLookup levels, LivingEntity entity) {
        return DefenseRules.cornered(entity.getHealth(), entity.getMaxHealth())
                && levels.slot(entity, EnchantIds.CORNERED_BEAST, EquipmentSlot.HEAD) > 0 ? 0.5 : 1;
    }
}
