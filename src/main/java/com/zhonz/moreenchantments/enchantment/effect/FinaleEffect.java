package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getMainHandEnchantmentLevel;
import static com.zhonz.moreenchantments.event.TransientAttributes.rl;

public final class FinaleEffect {
    private FinaleEffect() {}

    public static final TagKey<Item> WEAPONS = TagKey.create(Registries.ITEM, rl("enchantable/finale_weapon"));

    /** 原版面板将主手物品的攻击力修饰符加在玩家固有的 1 点攻击力上。 */
    public static boolean eligible(ItemStack stack) {
        if (!stack.is(WEAPONS)) return false;
        double base = 1, factor = 1, total = 1;
        for (var entry : stack.getAttributeModifiers().modifiers()) {
            if (!entry.attribute().equals(Attributes.ATTACK_DAMAGE) || !entry.slot().test(EquipmentSlot.MAINHAND)) continue;
            var modifier = entry.modifier();
            switch (modifier.operation()) {
                case ADD_VALUE -> base += modifier.amount();
                case ADD_MULTIPLIED_BASE -> factor += modifier.amount();
                case ADD_MULTIPLIED_TOTAL -> total *= 1 + modifier.amount();
            }
        }
        return base * factor * total >= 7;
    }

    public static void apply(LivingEntity attacker, LivingIncomingDamageEvent event) {
        if (event.getSource().getDirectEntity() != attacker
                || getMainHandEnchantmentLevel(attacker, ModEnchantments.FINALE) <= 0) return;
        ItemStack weapon = attacker.getMainHandItem();
        if (!eligible(weapon)) return;

        // 只修改本次入射伤害，让图腾与最低生命值保护继续参与结算。
        float damage = event.getAmount() * 100000.0f;
        event.setAmount(damage);
        if (weapon.isDamageableItem()) {
            int cost = Math.min((int) damage, weapon.getMaxDamage() - weapon.getDamageValue());
            if (cost > 0) weapon.hurtAndBreak(cost, attacker, EquipmentSlot.MAINHAND);
        }
    }
}
