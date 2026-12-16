package com.zhonz.moreenchantments.enchantment.effect;

import dev.shadowsoffire.apothic_attributes.api.ALObjects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

import static com.zhonz.moreenchantments.event.TransientAttributes.rl;
import static com.zhonz.moreenchantments.event.TransientAttributes.setTransient;

public final class SilenceInDepthsEffect {
    private SilenceInDepthsEffect() {}

    private static final ResourceLocation SILENCE_CRIT_CHANCE_MODIFIER = rl("silence_in_depths_crit");

    public static void tick(Player player, boolean silence, double scale) {
        double chance = silence ? player.getAttributeValue(Attributes.MAX_HEALTH) * 0.02 * scale : 0;
        setTransient(player, ALObjects.Attributes.CRIT_CHANCE, SILENCE_CRIT_CHANCE_MODIFIER,
                chance, AttributeModifier.Operation.ADD_VALUE);
    }
}
