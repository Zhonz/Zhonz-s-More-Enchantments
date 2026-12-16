package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

public final class UnyieldingFateEffect {
    private UnyieldingFateEffect() {}

    public static boolean wearsUnyieldingFate(LivingEntity entity) {
        for (var armor : entity.getArmorSlots()) {
            if (ModEnchantments.getLevel(armor, ModEnchantments.UNYIELDING_FATE) > 0) return true;
        }
        return false;
    }

    public static void applyUnyieldingFateInvuln(LivingEntity defender, LivingIncomingDamageEvent event) {
        if (!wearsUnyieldingFate(defender)) return;
        // 生命不会低于 1(允许扣到剩 1)
        if (defender.getHealth() - event.getAmount() <= 0) {
            event.setAmount(defender.getHealth() - 1.0f);
        }
    }

    public static void enforceUnyieldingFateFloor(LivingDamageEvent.Pre event) {
        LivingEntity defender = event.getEntity();
        if (defender.level().isClientSide()) return;
        if (!wearsUnyieldingFate(defender)) return;
        float floor = Math.max(0.0F, defender.getHealth() - 1.0F);
        if (event.getNewDamage() > floor) {
            if (EffectSupport.LOGGER.isDebugEnabled()) {
                EffectSupport.LOGGER.debug("[UnyieldingFate] 保命兜底: {} -> {} (health={})",
                        event.getNewDamage(), floor, defender.getHealth());
            }
            event.setNewDamage(floor);
        }
    }
}
