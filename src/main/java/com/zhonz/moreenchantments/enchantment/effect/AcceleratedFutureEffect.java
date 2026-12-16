package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import dev.shadowsoffire.apothic_attributes.api.ALObjects;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getSlotEnchantmentLevel;
import static com.zhonz.moreenchantments.event.TransientAttributes.addPercentBonus;
import static com.zhonz.moreenchantments.event.TransientAttributes.rl;
import static com.zhonz.moreenchantments.event.TransientAttributes.setTransient;

public final class AcceleratedFutureEffect {
    private AcceleratedFutureEffect() {}

    private static final String KEY_ACCELERATED_LAST_DODGE = "zhonz_accelerated_last_dodge";
    private static final ResourceLocation ACCELERATED_DAMAGE_MODIFIER = rl("accelerated_future_damage");
    private static final ResourceLocation ACCELERATED_ATTACK_SPEED_MODIFIER = rl("accelerated_future_attack_speed");

    public static void tickAcceleratedFuture(Player player, CompoundTag data) {
        int level = getSlotEnchantmentLevel(player, ModEnchantments.ACCELERATED_FUTURE, EquipmentSlot.HEAD);
        double dodge = player.getAttributeValue(ALObjects.Attributes.DODGE_CHANCE);
        if (level <= 0) {
            if (data.getFloat(KEY_ACCELERATED_LAST_DODGE) > 0) {
                addPercentBonus(player, ACCELERATED_DAMAGE_MODIFIER, 0);
                setTransient(player, Attributes.ATTACK_SPEED, ACCELERATED_ATTACK_SPEED_MODIFIER, 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
                data.putFloat(KEY_ACCELERATED_LAST_DODGE, 0);
            }
            return;
        }
        float lastDodge = data.getFloat(KEY_ACCELERATED_LAST_DODGE);
        if (Math.abs(lastDodge - dodge) < 0.001f) return;
        data.putFloat(KEY_ACCELERATED_LAST_DODGE, (float) dodge);
        // README.md:490「造成伤害时增伤等同于闪避率 × 2」→ 独立乘区 bonus_damage
        // (×(1+闪避率×2), 与旧 ATTACK_DAMAGE MULT_TOTAL 闪避率×2 完全等价);
        // 攻速那一半是属性语义, 仍留在 ATTACK_SPEED 上。
        addPercentBonus(player, ACCELERATED_DAMAGE_MODIFIER, dodge * 2.0);
        setTransient(player, Attributes.ATTACK_SPEED, ACCELERATED_ATTACK_SPEED_MODIFIER,
                dodge, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
    }
}
