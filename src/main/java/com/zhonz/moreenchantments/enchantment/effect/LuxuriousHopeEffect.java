package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.common.damage.EnchantmentLevelLookup;
import com.zhonz.moreenchantments.common.enchant.EnchantIds;
import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import dev.shadowsoffire.apothic_attributes.api.ALObjects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getEnchantmentLevel;
import static com.zhonz.moreenchantments.event.TransientAttributes.rl;
import static com.zhonz.moreenchantments.event.TransientAttributes.setTransient;
import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE;

public final class LuxuriousHopeEffect {

    private LuxuriousHopeEffect() {}

    private static final ResourceLocation LUXURIOUS_PIERCE_MODIFIER = rl("luxurious_hope_pierce");
    private static final ResourceLocation LUXURIOUS_LUCK_MODIFIER = rl("luxurious_hope_luck");

    public static void tickLuxuriousHope(Player player) {
        boolean active = player.getHealth() < player.getMaxHealth()
                && getEnchantmentLevel(player, ModEnchantments.LUXURIOUS_HOPE) > 0;
        setTransient(player, ALObjects.Attributes.ARMOR_PIERCE, LUXURIOUS_PIERCE_MODIFIER, active ? 0.5 : 0, ADD_VALUE);
        var luck = player.getAttribute(Attributes.LUCK);
        if (luck == null) return;
        double bonus = 0;
        if (active) {
            // 还原其他加值和倍率，避免将上次的幸运加成计入新基数。
            double base = luck.getBaseValue(), factor = 1, total = 1;
            for (var modifier : luck.getModifiers()) {
                if (modifier.id().equals(LUXURIOUS_LUCK_MODIFIER)) continue;
                switch (modifier.operation()) {
                    case ADD_VALUE -> base += modifier.amount();
                    case ADD_MULTIPLIED_BASE -> factor += modifier.amount();
                    case ADD_MULTIPLIED_TOTAL -> total *= 1 + modifier.amount();
                }
            }
            double scale = factor * total;
            if (scale > 0) bonus = Math.max(1, base * scale * 0.2) / scale;
        }
        setTransient(player, Attributes.LUCK, LUXURIOUS_LUCK_MODIFIER, bonus, ADD_VALUE);
    }

    public static double incoming(EnchantmentLevelLookup levels, LivingEntity entity) {
        return entity.getHealth() >= entity.getMaxHealth() && levels.anySlot(entity, EnchantIds.LUXURIOUS_HOPE) > 0 ? 1.5 : 1;
    }
}
