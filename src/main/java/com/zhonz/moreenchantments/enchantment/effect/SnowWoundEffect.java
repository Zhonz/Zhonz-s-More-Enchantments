package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.common.damage.EventDamageConditions;
import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import dev.shadowsoffire.apothic_attributes.api.ALObjects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;

import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getMainHandEnchantmentLevel;
import static com.zhonz.moreenchantments.event.TransientAttributes.rl;
import static com.zhonz.moreenchantments.event.TransientAttributes.setTransient;

public final class SnowWoundEffect {
    private SnowWoundEffect() {}

    private static final ResourceLocation SNOW_WOUND_CRIT_DAMAGE_MODIFIER = rl("snow_wound_crit_damage");

    public static void tick(Player player) {
        // Apothic 在护甲前掷暴击，雪天暴伤必须在玩家 tick 内维护。
        boolean snow = getMainHandEnchantmentLevel(player, ModEnchantments.SNOW_WOUND) > 0
                && EventDamageConditions.isSnowWeather(player);
        setTransient(player, ALObjects.Attributes.CRIT_DAMAGE, SNOW_WOUND_CRIT_DAMAGE_MODIFIER,
                snow ? 0.5 : 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
    }
}
