package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.attribute.ZhonzAttributes;
import dev.shadowsoffire.apothic_attributes.api.ALObjects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;

import static com.zhonz.moreenchantments.event.TransientAttributes.rl;
import static com.zhonz.moreenchantments.event.TransientAttributes.setTransient;

public final class SelfishClearSkyEffect {
    private SelfishClearSkyEffect() {}

    private static final ResourceLocation SELFISH_HEALING_MODIFIER = rl("selfish_clear_sky_healing");

    public static void tick(Player player, boolean selfish, boolean linked) {
        double crit = selfish ? player.getAttributeValue(ALObjects.Attributes.CRIT_CHANCE) : 0;
        double healing = selfish ? crit * player.getAttributeValue(ALObjects.Attributes.CRIT_DAMAGE) : 0;
        if (selfish && linked) {
            healing *= player.getAttributeValue(ZhonzAttributes.DAMAGE_MULTIPLIER)
                    * (1.0 + player.getAttributeValue(ZhonzAttributes.BONUS_DAMAGE));
        }
        setTransient(player, ALObjects.Attributes.HEALING_RECEIVED, SELFISH_HEALING_MODIFIER,
                healing, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
    }
}
