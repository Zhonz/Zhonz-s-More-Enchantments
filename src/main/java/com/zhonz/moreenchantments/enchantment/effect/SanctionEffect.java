package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import com.zhonz.moreenchantments.event.RepeatDamage;
import com.zhonz.moreenchantments.util.WeepingFireHelper;
import java.util.IdentityHashMap;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

public final class SanctionEffect {
    private SanctionEffect() {}

    public static void queueSanction(LivingIncomingDamageEvent event) {
        if (event.isCanceled() || event.getSource() instanceof FishballEffect.SharedDamage
                || event.getSource() instanceof RepeatDamage || event.getAmount() <= 0
                || !(event.getEntity().level() instanceof ServerLevel level)
                || !(event.getSource().getEntity() instanceof LivingEntity attacker)) return;
        int rank = ModEnchantments.getLevel(WeepingFireHelper.attackWeapon(event.getSource(), attacker), ModEnchantments.SANCTION);
        if (rank > 0) reserveSanction(level, event, attacker, rank);
    }

    // 盾挡和受击冷却可能令原命中跳过 Pre。只对此类命中在本刻末补一次制裁。
    private static final WeakHashMap<ServerLevel, IdentityHashMap<DamageContainer, RepeatDamage.Hit>> sanctions = new WeakHashMap<>();

    private static void reserveSanction(ServerLevel level, LivingIncomingDamageEvent event, LivingEntity attacker, int rank) {
        var target = event.getEntity();
        sanctions.computeIfAbsent(level, ignored -> new IdentityHashMap<>()).put(event.getContainer(),
                new RepeatDamage.Hit(attacker, target, target.getMaxHealth() * rank * 0.01F, false));
    }

    public static float takeSanction(LivingDamageEvent.Pre event) {
        var reserved = sanctions.get(event.getEntity().level());
        RepeatDamage.Hit hit = reserved == null ? null : reserved.remove(event.getContainer());
        return hit == null ? 0 : hit.amount();
    }

    public static void flush(ServerLevel level) {
        var reserved = sanctions.remove(level);
        if (reserved == null) return;
        for (var hit : reserved.values()) RepeatDamage.apply(level, hit);
    }
}
