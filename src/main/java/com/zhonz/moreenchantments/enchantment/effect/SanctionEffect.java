package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import com.zhonz.moreenchantments.event.RepeatDamage;
import com.zhonz.moreenchantments.util.WeepingFireHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

public final class SanctionEffect {
    private SanctionEffect() {}

    public static void queueSanction(LivingIncomingDamageEvent event) {
        if (event.isCanceled() || event.getSource() instanceof FishballEffect.SharedDamage
                || event.getSource() instanceof RepeatDamage || event.getAmount() <= 0
                || !(event.getEntity().level() instanceof ServerLevel level)
                || !(event.getSource().getEntity() instanceof LivingEntity attacker)) return;
        int rank = ModEnchantments.getLevel(WeepingFireHelper.attackWeapon(event.getSource(), attacker), ModEnchantments.SANCTION);
        if (rank > 0) RepeatDamage.reserveSanction(level, event, attacker, rank);
    }
}
