package com.zhonz.moreenchantments.enchantment.effect;

import dev.shadowsoffire.apothic_attributes.api.ALObjects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;

import static com.zhonz.moreenchantments.event.TransientAttributes.addPercentBonus;
import static com.zhonz.moreenchantments.event.TransientAttributes.rl;
import static com.zhonz.moreenchantments.event.TransientAttributes.setTransient;

public final class SilencedHeavenfallEffect {
    private SilencedHeavenfallEffect() {}

    private static final ResourceLocation HEAVENFALL_CRIT_DAMAGE_MODIFIER = rl("heavenfall_crit_damage");
    private static final ResourceLocation HEAVENFALL_DAMAGE_MODIFIER = rl("heavenfall_damage");

    public static void tick(Player player, boolean heavenfall, double scale) {
        double crit = heavenfall ? player.getAttributeValue(ALObjects.Attributes.CRIT_CHANCE) : 0;
        double bonus = heavenfall ? crit * scale : 0;
        setTransient(player, ALObjects.Attributes.CRIT_DAMAGE, HEAVENFALL_CRIT_DAMAGE_MODIFIER,
                bonus, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        addPercentBonus(player, HEAVENFALL_DAMAGE_MODIFIER, bonus);
    }
}
