package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.util.WeepingFireHelper;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

public final class UnyieldingFateEffect {
    private UnyieldingFateEffect() {}

    public static void applyUnyieldingFateInvuln(LivingEntity defender, LivingIncomingDamageEvent event) {
        if (!WeepingFireHelper.wearsUnyieldingFate(defender)) return;
        // 生命不会低于 1(允许扣到剩 1)
        if (defender.getHealth() - event.getAmount() <= 0) {
            event.setAmount(defender.getHealth() - 1.0f);
        }
    }

    public static void enforceUnyieldingFateFloor(LivingDamageEvent.Pre event) {
        LivingEntity defender = event.getEntity();
        if (defender.level().isClientSide()) return;
        if (!WeepingFireHelper.wearsUnyieldingFate(defender)) return;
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
