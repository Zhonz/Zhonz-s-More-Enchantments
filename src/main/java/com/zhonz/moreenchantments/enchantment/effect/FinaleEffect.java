package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getMainHandEnchantmentLevel;
import static com.zhonz.moreenchantments.event.TransientAttributes.rl;
import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE;
import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL;
import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE;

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

    public static boolean tryFinale(LivingEntity attacker, LivingEntity defender, DamageSource source,
                                     float rawDamage, LivingIncomingDamageEvent event) {
        int finaleLevel = getMainHandEnchantmentLevel(attacker, ModEnchantments.FINALE);
        if (finaleLevel <= 0) return true;

        ItemStack mainHand = attacker.getMainHandItem();
        if (source.getDirectEntity() != attacker || !FinaleEffect.eligible(mainHand)) return true;

        if (EffectSupport.LOGGER.isDebugEnabled()) {
            EffectSupport.LOGGER.debug("[Finale] Triggered! 100000x damage");
        }
        float newDamage = rawDamage * 100000.0f;
        event.setCanceled(true);

        if (mainHand.isDamageableItem()) {
            int durabilityCost = Math.min((int) newDamage, mainHand.getMaxDamage() - mainHand.getDamageValue());
            if (durabilityCost > 0) {
                mainHand.hurtAndBreak(durabilityCost, attacker, EquipmentSlot.MAINHAND);
            }
        }
        float newHealth = Math.max(0, defender.getHealth() - newDamage);
        defender.setHealth(newHealth);
        if (newHealth <= 0) {
            defender.die(source);
        }
        return false;
    }
}
