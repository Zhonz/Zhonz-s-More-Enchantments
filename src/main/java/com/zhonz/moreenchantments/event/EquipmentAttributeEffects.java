package com.zhonz.moreenchantments.event;

import com.zhonz.moreenchantments.common.damage.TickBonusRules;
import com.zhonz.moreenchantments.enchantment.EquipmentEnchantments;
import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import dev.shadowsoffire.apothic_attributes.api.ALObjects;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.ShulkerBoxBlock;

import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getEnchantmentLevel;
import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getMainHandEnchantmentLevel;
import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getSlotEnchantmentLevel;
import static com.zhonz.moreenchantments.event.TransientAttributes.addPercentBonus;
import static com.zhonz.moreenchantments.event.TransientAttributes.rl;
import static com.zhonz.moreenchantments.event.TransientAttributes.setTransient;
import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE;
import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL;
import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE;

/** 无需保存到玩家 NBT 的装备属性。由主事件和测试共用同一更新顺序。 */
final class EquipmentAttributeEffects {
    private static final EquipmentSlot[] ARMOR = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };
    private static final ResourceLocation SUPREME_ART_RANGE_MODIFIER = rl("supreme_art_range");
    private static final ResourceLocation SUPREME_ART_ATTACK_SPEED_MODIFIER = rl("supreme_art_attack_speed");
    private static final ResourceLocation DIVINE_CURSE_DAMAGE_MODIFIER = rl("divine_curse_damage");
    private static final ResourceLocation DIVINE_CURSE_ATTACK_SPEED_MODIFIER = rl("divine_curse_attack_speed");
    private static final ResourceLocation DIVINE_CURSE_RANGE_MODIFIER = rl("divine_curse_range");
    private static final ResourceLocation DIVINE_CURSE_BLOCK_RANGE_MODIFIER = rl("divine_curse_block_range");
    private static final ResourceLocation DIVINE_CURSE_MINING_MODIFIER = rl("divine_curse_mining");
    private static final ResourceLocation DIVINE_CURSE_DRAW_MODIFIER = rl("divine_curse_draw");
    private static final ResourceLocation DIVINE_CURSE_COOLDOWN_MODIFIER = rl("divine_curse_cooldown");
    private static final ResourceLocation FLEET_FOOTSTEPS_SPEED_MODIFIER = rl("fleet_footsteps_speed");
    private static final ResourceLocation FLEET_FOOTSTEPS_STEP_MODIFIER = rl("fleet_footsteps_step");
    private static final ResourceLocation LUXURIOUS_PIERCE_MODIFIER = rl("luxurious_hope_pierce");
    private static final ResourceLocation LUXURIOUS_LUCK_MODIFIER = rl("luxurious_hope_luck");
    private static final ResourceLocation PHOTOPHOBE_MOVE_MODIFIER = rl("photophobe_move");
    private static final ResourceLocation PHOTOPHOBE_ATTACK_SPEED_MODIFIER = rl("photophobe_attack_speed");
    private static final ResourceLocation ETIQUETTE_DODGE_MODIFIER = rl("etiquette_dodge");
    private static final ResourceLocation ETIQUETTE_ATTACK_SPEED_MODIFIER = rl("etiquette_attack_speed");
    private static final ResourceLocation PERFUNCTORY_MOVE_MODIFIER = rl("perfunctory_move");
    private static final ResourceLocation PERFUNCTORY_ATTACK_SPEED_MODIFIER = rl("perfunctory_attack_speed");
    private static final ResourceLocation PERFUNCTORY_MINING_MODIFIER = rl("perfunctory_mining");
    private static final ResourceLocation PERFUNCTORY_DRAW_MODIFIER = rl("perfunctory_draw");
    private static final ResourceLocation GOLD_WINE_CUP_ATTACK_SPEED_MODIFIER = rl("gold_wine_cup_attack_speed");
    private static final ResourceLocation APEX_DODGE_MODIFIER = rl("apex_dodge");
    private static final ResourceLocation APEX_DAMAGE_MODIFIER = rl("apex_damage");
    private static final ResourceLocation APEX_MOVEMENT_MODIFIER = rl("apex_movement");
    private static final ResourceLocation CORNERED_HEALING_MODIFIER = rl("cornered_beast_healing");
    private static final ResourceLocation VIOLENT_ATTACK_SPEED_MODIFIER = rl("violent_pulse_attack_speed");
    private static final ResourceLocation VIOLENT_MOVEMENT_MODIFIER = rl("violent_pulse_movement");
    private static final ResourceLocation SELF_BOUND_STEP_MODIFIER = rl("self_bound_step");
    private static final ResourceLocation SELF_BOUND_DAMAGE_MODIFIER = rl("self_bound_damage");
    private static final ResourceLocation SELF_BOUND_MOVEMENT_MODIFIER = rl("self_bound_movement");
    private static final ResourceLocation RAPID_ASCENT_STEP_MODIFIER = rl("rapid_ascent_step");
    private static final ResourceLocation SUPREME_ART_BONUS_MODIFIER = rl("bonus_supreme_art");
    private static final ResourceLocation SORROWFUL_RED_BONUS_MODIFIER = rl("bonus_sorrowful_red");
    private static final ResourceLocation NEW_SUN_BONUS_MODIFIER = rl("bonus_new_sun");
    private static final ResourceLocation RAPID_ASCENT_BONUS_MODIFIER = rl("bonus_rapid_ascent");
    private static final ResourceLocation CORNERED_BEAST_BONUS_MODIFIER = rl("bonus_cornered_beast");

    private EquipmentAttributeEffects() {}

    static void tickSupremeArt(Player player) {
        int level = getMainHandEnchantmentLevel(player, ModEnchantments.SUPREME_ART);
        addPercentBonus(player, SUPREME_ART_BONUS_MODIFIER, TickBonusRules.supremeArt(EquipmentEnchantments.INSTANCE, player));
        setTransient(player, Attributes.ENTITY_INTERACTION_RANGE, SUPREME_ART_RANGE_MODIFIER, level * 2.0, ADD_VALUE);
        setTransient(player, Attributes.BLOCK_INTERACTION_RANGE, SUPREME_ART_RANGE_MODIFIER, level * 2.0, ADD_VALUE);
        setTransient(player, Attributes.ATTACK_SPEED, SUPREME_ART_ATTACK_SPEED_MODIFIER, level * 0.3, ADD_MULTIPLIED_BASE);
    }

    static void tickDivineCurse(Player player, boolean damageItems) {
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

    static void tickFleetFootsteps(Player player) {
        boolean active = getSlotEnchantmentLevel(player, ModEnchantments.FLEET_FOOTSTEPS, EquipmentSlot.FEET) > 0;
        setTransient(player, Attributes.MOVEMENT_SPEED, FLEET_FOOTSTEPS_SPEED_MODIFIER, active ? 0.5 : 0, ADD_MULTIPLIED_BASE);
        setTransient(player, Attributes.STEP_HEIGHT, FLEET_FOOTSTEPS_STEP_MODIFIER, active ? 0.5 : 0, ADD_VALUE);
    }

    static void tickApex(Player player) {
        boolean active = getMainHandEnchantmentLevel(player, ModEnchantments.APEX) > 0
                || getSlotEnchantmentLevel(player, ModEnchantments.APEX, EquipmentSlot.OFFHAND) > 0;
        setTransient(player, ALObjects.Attributes.DODGE_CHANCE, APEX_DODGE_MODIFIER, active ? 1 : 0, ADD_VALUE);
        addPercentBonus(player, APEX_DAMAGE_MODIFIER, active ? 10 : 0);
        setTransient(player, Attributes.MOVEMENT_SPEED, APEX_MOVEMENT_MODIFIER, active ? 1 : 0, ADD_MULTIPLIED_BASE);
    }

    static void tickCorneredBeast(Player player) {
        double bonus = TickBonusRules.corneredBeast(EquipmentEnchantments.INSTANCE, player);
        addPercentBonus(player, CORNERED_BEAST_BONUS_MODIFIER, bonus);
        setTransient(player, ALObjects.Attributes.HEALING_RECEIVED, CORNERED_HEALING_MODIFIER,
                bonus > 0 ? 0.5 : 0, ADD_MULTIPLIED_TOTAL);
    }

    static void tickViolentPulse(Player player) {
        boolean active = player.getHealth() < player.getMaxHealth() * 0.5F
                && getSlotEnchantmentLevel(player, ModEnchantments.VIOLENT_PULSE, EquipmentSlot.CHEST) > 0;
        setTransient(player, Attributes.ATTACK_SPEED, VIOLENT_ATTACK_SPEED_MODIFIER, active ? 0.5 : 0, ADD_MULTIPLIED_BASE);
        setTransient(player, Attributes.MOVEMENT_SPEED, VIOLENT_MOVEMENT_MODIFIER, active ? 0.3 : 0, ADD_MULTIPLIED_BASE);
    }

    static void tickSelfBound(Player player) {
        boolean active = getSlotEnchantmentLevel(player, ModEnchantments.SELF_BOUND, EquipmentSlot.LEGS) > 0;
        setTransient(player, Attributes.STEP_HEIGHT, SELF_BOUND_STEP_MODIFIER, active ? -1 : 0, ADD_VALUE);
        addPercentBonus(player, SELF_BOUND_DAMAGE_MODIFIER, active ? -0.9 : 0);
        setTransient(player, Attributes.MOVEMENT_SPEED, SELF_BOUND_MOVEMENT_MODIFIER, active ? -0.5 : 0, ADD_MULTIPLIED_BASE);
    }

    static void tickRapidAscent(Player player) {
        boolean active = getSlotEnchantmentLevel(player, ModEnchantments.RAPID_ASCENT, EquipmentSlot.FEET) > 0;
        setTransient(player, Attributes.STEP_HEIGHT, RAPID_ASCENT_STEP_MODIFIER, active ? 2 : 0, ADD_VALUE);
    }

    static void tickLuxuriousHope(Player player) {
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

    static void tickPhotophobe(Player player) {
        boolean active = getSlotEnchantmentLevel(player, ModEnchantments.PHOTOPHOBE, EquipmentSlot.HEAD) > 0;
        boolean dark = active && player.level().getMaxLocalRawBrightness(player.blockPosition()) == 0;
        setTransient(player, Attributes.MOVEMENT_SPEED, PHOTOPHOBE_MOVE_MODIFIER,
                dark ? 0.5 : active ? -0.2 : 0, ADD_MULTIPLIED_BASE);
        setTransient(player, Attributes.ATTACK_SPEED, PHOTOPHOBE_ATTACK_SPEED_MODIFIER, dark ? 0.3 : 0, ADD_MULTIPLIED_BASE);
    }

    static void tickEtiquette(Player player) {
        int count = 0;
        var holder = ModEnchantments.getHolder(ModEnchantments.ETIQUETTE);
        for (EquipmentSlot slot : ARMOR) {
            if (player.getItemBySlot(slot).getEnchantmentLevel(holder) > 0) count++;
        }
        setTransient(player, ALObjects.Attributes.DODGE_CHANCE, ETIQUETTE_DODGE_MODIFIER, count * 0.05, ADD_VALUE);
        setTransient(player, Attributes.ATTACK_SPEED, ETIQUETTE_ATTACK_SPEED_MODIFIER, count * 0.2, ADD_MULTIPLIED_BASE);
    }

    private static boolean hasCurse(ItemEnchantments enchantments) {
        if (enchantments == null) return false;
        for (var entry : enchantments.entrySet()) {
            if (entry.getKey().is(EnchantmentTags.CURSE)) return true;
        }
        return false;
    }

    static void tickPerfunctory(Player player) {
        var inventory = player.getInventory();
        int count = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            var stack = inventory.getItem(i);
            if (!stack.isEmpty() && (hasCurse(stack.get(DataComponents.ENCHANTMENTS))
                    || hasCurse(stack.get(DataComponents.STORED_ENCHANTMENTS)))) count++;
        }
        double mult = -0.2 * count;
        setTransient(player, Attributes.MOVEMENT_SPEED, PERFUNCTORY_MOVE_MODIFIER, mult, ADD_MULTIPLIED_BASE);
        setTransient(player, Attributes.ATTACK_SPEED, PERFUNCTORY_ATTACK_SPEED_MODIFIER, mult, ADD_MULTIPLIED_BASE);
        setTransient(player, ALObjects.Attributes.MINING_SPEED, PERFUNCTORY_MINING_MODIFIER, mult, ADD_MULTIPLIED_BASE);
        setTransient(player, ALObjects.Attributes.DRAW_SPEED, PERFUNCTORY_DRAW_MODIFIER, mult, ADD_MULTIPLIED_BASE);
    }

    static void tickGoldWineCup(Player player) {
        var inventory = player.getInventory();
        var cup = ModEnchantments.getHolder(ModEnchantments.GOLD_WINE_CUP);
        boolean active = false;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            var stack = inventory.getItem(i);
            if (!stack.isEmpty() && stack.getEnchantmentLevel(cup) > 0) {
                active = true;
                break;
            }
        }
        int emeralds = 0;
        if (active) {
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                var stack = inventory.getItem(i);
                if (stack.is(Items.EMERALD)) emeralds += stack.getCount();
                if (!(stack.getItem() instanceof BlockItem block)
                        || !(block.getBlock() instanceof ShulkerBoxBlock)) continue;
                var contents = stack.get(DataComponents.CONTAINER);
                if (contents == null) continue;
                for (var inner : contents.nonEmptyItems()) {
                    if (inner.is(Items.EMERALD)) emeralds += inner.getCount();
                }
            }
        }
        setTransient(player, Attributes.ATTACK_SPEED, GOLD_WINE_CUP_ATTACK_SPEED_MODIFIER,
                emeralds * 0.02, ADD_MULTIPLIED_BASE);
    }

    static void tickBonuses(Player player) {
        var levels = EquipmentEnchantments.INSTANCE;
        addPercentBonus(player, SORROWFUL_RED_BONUS_MODIFIER, TickBonusRules.sorrowfulRed(levels, player));
        addPercentBonus(player, NEW_SUN_BONUS_MODIFIER, TickBonusRules.newSun(levels, player));
        addPercentBonus(player, RAPID_ASCENT_BONUS_MODIFIER, TickBonusRules.rapidAscent(levels, player));
    }
}
