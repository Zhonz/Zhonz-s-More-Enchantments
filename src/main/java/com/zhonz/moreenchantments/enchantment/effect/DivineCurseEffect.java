package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import dev.shadowsoffire.apothic_attributes.api.ALObjects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getEnchantmentLevel;
import static com.zhonz.moreenchantments.event.TransientAttributes.rl;
import static com.zhonz.moreenchantments.event.TransientAttributes.setTransient;
import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL;

public final class DivineCurseEffect {
    private DivineCurseEffect() {}

    private static final ResourceLocation DIVINE_CURSE_DAMAGE_MODIFIER = rl("divine_curse_damage");
    private static final ResourceLocation DIVINE_CURSE_ATTACK_SPEED_MODIFIER = rl("divine_curse_attack_speed");
    private static final ResourceLocation DIVINE_CURSE_RANGE_MODIFIER = rl("divine_curse_range");
    private static final ResourceLocation DIVINE_CURSE_BLOCK_RANGE_MODIFIER = rl("divine_curse_block_range");
    private static final ResourceLocation DIVINE_CURSE_MINING_MODIFIER = rl("divine_curse_mining");
    private static final ResourceLocation DIVINE_CURSE_DRAW_MODIFIER = rl("divine_curse_draw");
    private static final ResourceLocation DIVINE_CURSE_COOLDOWN_MODIFIER = rl("divine_curse_cooldown");

    public static void tickDivineCurse(Player player, boolean damageItems) {
        int level = getEnchantmentLevel(player, ModEnchantments.DIVINE_CURSE);

        double mult = level > 0 ? -0.5 : 0;
        // 神咒修改攻击伤害面板，普通增伤仍只参与最终结算。
        setTransient(player, Attributes.ENTITY_INTERACTION_RANGE, DIVINE_CURSE_RANGE_MODIFIER, mult, ADD_MULTIPLIED_TOTAL);
        setTransient(player, Attributes.BLOCK_INTERACTION_RANGE, DIVINE_CURSE_BLOCK_RANGE_MODIFIER, mult, ADD_MULTIPLIED_TOTAL);
        setTransient(player, Attributes.ATTACK_DAMAGE, DIVINE_CURSE_DAMAGE_MODIFIER, mult, ADD_MULTIPLIED_TOTAL);
        setTransient(player, Attributes.ATTACK_SPEED, DIVINE_CURSE_ATTACK_SPEED_MODIFIER, mult, ADD_MULTIPLIED_TOTAL);
        setTransient(player, ALObjects.Attributes.MINING_SPEED, DIVINE_CURSE_MINING_MODIFIER, mult, ADD_MULTIPLIED_TOTAL);
        setTransient(player, ALObjects.Attributes.DRAW_SPEED, DIVINE_CURSE_DRAW_MODIFIER, mult, ADD_MULTIPLIED_TOTAL);
        setTransient(player, ALObjects.Attributes.COOLDOWN_REDUCTION, DIVINE_CURSE_COOLDOWN_MODIFIER, mult * 2, ADD_MULTIPLIED_TOTAL);
        if (level <= 0) return;

        // 1% durability loss per second on items with the curse
        if (damageItems) {
            var holder = ModEnchantments.getHolder(ModEnchantments.DIVINE_CURSE);
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                ItemStack stack = player.getItemBySlot(slot);
                if (stack.isDamageableItem() && stack.getEnchantmentLevel(holder) > 0) {
                    int durabilityToRemove = Math.max(1, (stack.getMaxDamage() - stack.getDamageValue()) / 100);
                    stack.hurtAndBreak(durabilityToRemove, player, slot);
                }
            }
        }
        // 注意: 攻击伤害/攻击速度/触摸范围/挖掘速度/蓄力速度/冷却时间均已由属性修饰实现,
        // 不再叠加 Weakness/DigSlowdown 等状态近似效果(避免双重削弱)。
        // "可破坏方块硬度减半"由 BlockBreakMixin / DivineCurseBlockBreakMixin 实现。
    }
}
