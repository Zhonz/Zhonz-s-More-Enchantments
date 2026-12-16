package com.zhonz.moreenchantments.event;

import com.zhonz.moreenchantments.common.damage.EventDamageConditions;
import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import com.zhonz.moreenchantments.util.WeepingFireHelper;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.IdentityHashMap;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import java.util.WeakHashMap;

/** 泰坦、庄严哀悼复用已结算的伤害。保留归属和死亡事件，不重复计算攻防倍率。 */
public final class RepeatDamage extends DamageSource {
    private record Hit(LivingEntity attacker, LivingEntity target, float amount, boolean mourning) {}
    private record FatalHit(DamageSource source, float amount) {}

    private static final WeakHashMap<ServerLevel, List<Hit>> pending = new WeakHashMap<>();
    private static final WeakHashMap<LivingEntity, FatalHit> fatalHits = new WeakHashMap<>();
    private final float amount;
    private final boolean mourning;

    private RepeatDamage(Hit hit) {
        super(hit.target.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(WeepingFireHelper.TRUE_DAMAGE), hit.attacker);
        amount = hit.amount;
        mourning = hit.mourning;
    }

    public static boolean hasMourning(AbstractArrow arrow) {
        var weapon = arrow.getWeaponItem();
        return weapon != null && ModEnchantments.getLevel(weapon, ModEnchantments.SOLEMN_MOURNING) > 0;
    }

    public static void record(LivingDamageEvent.Post event, String eliteTag) {
        var target = event.getEntity();
        var source = event.getSource();
        if (!(target.level() instanceof ServerLevel level) || !(source.getEntity() instanceof LivingEntity attacker)) return;
        boolean mourning = source instanceof RepeatDamage repeat ? repeat.mourning
                : source.getDirectEntity() instanceof AbstractArrow arrow && hasMourning(arrow);
        fatalHits.remove(target);
        if (!target.isAlive()) {
            if (mourning) fatalHits.put(target, new FatalHit(source, event.getNewDamage()));
            return;
        }
        if (source instanceof RepeatDamage || !EventDamageConditions.isEliteOrBoss(target, eliteTag)) return;
        var weapon = WeepingFireHelper.attackWeapon(source, attacker);
        if (ModEnchantments.getLevel(weapon, ModEnchantments.TITAN) <= 0) return;
        // 当前 hurt 返回后再结算第二次，避免同一目标在外层重复死亡。
        pending.computeIfAbsent(level, ignored -> new ArrayList<>())
                .add(new Hit(attacker, target, event.getNewDamage(), mourning));
    }

    // 盾挡和受击冷却可能令原命中跳过 Pre。只对此类命中在本刻末补一次制裁。
    private static final WeakHashMap<ServerLevel, IdentityHashMap<DamageContainer, Hit>> sanctions = new WeakHashMap<>();

    public static void reserveSanction(ServerLevel level, LivingIncomingDamageEvent event, LivingEntity attacker, int rank) {
        var target = event.getEntity();
        sanctions.computeIfAbsent(level, ignored -> new IdentityHashMap<>()).put(event.getContainer(),
                new Hit(attacker, target, target.getMaxHealth() * rank * 0.01F, false));
    }

    public static float takeSanction(LivingDamageEvent.Pre event) {
        var reserved = sanctions.get(event.getEntity().level());
        Hit hit = reserved == null ? null : reserved.remove(event.getContainer());
        return hit == null ? 0 : hit.amount;
    }

    public static void finish(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level) flush(level);
    }

    public static void flush(ServerLevel level) {
        var reserved = sanctions.remove(level);
        if (reserved != null) {
            for (var hit : reserved.values()) if (hit.target.isAlive() && hit.target.level() == level) apply(hit);
        }
        var hits = pending.remove(level);
        if (hits == null) return;
        for (var hit : hits) {
            if (hit.target.isAlive() && hit.target.level() == level) apply(hit);
        }
    }

    public static void burst(LivingDeathEvent event) {
        var victim = event.getEntity();
        var fatal = fatalHits.remove(victim);
        if (fatal == null || fatal.source != event.getSource() || !(fatal.source.getEntity() instanceof LivingEntity attacker)) return;
        for (var other : victim.level().getEntitiesOfClass(LivingEntity.class, victim.getBoundingBox().inflate(3))) {
            if (other == victim || other == attacker || other.distanceToSqr(victim) > 9
                    || !attacker.canAttack(other) || attacker.isAlliedTo(other)) continue;
            if (other instanceof Enemy || other instanceof Player || other instanceof Mob mob && mob.getTarget() == attacker) {
                apply(new Hit(attacker, other, fatal.amount, false));
            }
        }
    }

    private static void apply(Hit hit) {
        hit.target.hurt(new RepeatDamage(hit), hit.amount);
    }

    float amount() {
        return amount;
    }
}
