package com.zhonz.moreenchantments.enchantment.effect;

import dev.shadowsoffire.apothic_attributes.api.ALObjects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

import static com.zhonz.moreenchantments.event.TransientAttributes.rl;
import static com.zhonz.moreenchantments.event.TransientAttributes.setTransient;

public final class FrenziedBiteEffect {
    private FrenziedBiteEffect() {}

    private static final ResourceLocation FRENZIED_CRIT_DAMAGE_MODIFIER = rl("frenzied_bite_crit_damage");

    public static void tick(Player player, boolean frenzied, double scale) {
        double speed = frenzied ? player.getAttributeValue(Attributes.ATTACK_SPEED) * scale : 0;
        setTransient(player, ALObjects.Attributes.CRIT_DAMAGE, FRENZIED_CRIT_DAMAGE_MODIFIER,
                speed, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
    }
}
