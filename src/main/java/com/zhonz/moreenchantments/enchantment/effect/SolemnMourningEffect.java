package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.common.damage.ModDamageTypes;
import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import com.zhonz.moreenchantments.event.RepeatDamage;
import dev.shadowsoffire.apothic_attributes.api.ALObjects;
import java.util.WeakHashMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

import static com.zhonz.moreenchantments.event.TransientAttributes.rl;
import static com.zhonz.moreenchantments.event.TransientAttributes.setTransient;

public final class SolemnMourningEffect {
    private SolemnMourningEffect() {}

    private static final ResourceLocation SOLEMN_DRAW = rl("solemn_draw");

    public static void tickSolemnMourning(Player player) {
        int lv = ModEnchantments.getLevel(player.isUsingItem() ? player.getUseItem() : player.getMainHandItem(),
                ModEnchantments.SOLEMN_MOURNING);
        double draw = lv > 0 ? 0.5 : 0;
        setTransient(player, ALObjects.Attributes.DRAW_SPEED, SOLEMN_DRAW, draw, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    public static void onProjectileTick(net.neoforged.neoforge.event.tick.EntityTickEvent.Post event) {
        if (!(event.getEntity() instanceof AbstractArrow projectile)
                || !(projectile.level() instanceof ServerLevel serverLevel)
                || projectile.getDeltaMovement().lengthSqr() < 1.0e-6
                || !hasMourning(projectile)) return;

        double px = projectile.getX();
        double py = projectile.getY() + projectile.getBbHeight() * 0.5;
        double pz = projectile.getZ();
        // 白色粒子 + 黑色粒子
        serverLevel.sendParticles(ParticleTypes.WHITE_ASH, px, py, pz, 1, 0.03, 0.03, 0.03, 0.0);
        serverLevel.sendParticles(ParticleTypes.SQUID_INK, px, py, pz, 1, 0.03, 0.03, 0.03, 0.0);
    }

    public static boolean hasMourning(AbstractArrow arrow) {
        var weapon = arrow.getWeaponItem();
        return weapon != null && ModEnchantments.getLevel(weapon, ModEnchantments.SOLEMN_MOURNING) > 0;
    }

    private record FatalHit(DamageSource source, float amount) {}
    private static final WeakHashMap<LivingEntity, FatalHit> fatalHits = new WeakHashMap<>();

    public static boolean record(LivingDamageEvent.Post event) {
        var source = event.getSource();
        var target = event.getEntity();
        boolean mourning = source instanceof RepeatDamage repeat ? repeat.mourning()
                : source.getDirectEntity() instanceof AbstractArrow arrow && hasMourning(arrow);
        fatalHits.remove(target);
        if (mourning && !target.isAlive()) fatalHits.put(target, new FatalHit(source, event.getNewDamage()));
        return mourning;
    }

    public static void burst(LivingDeathEvent event) {
        var victim = event.getEntity();
        var fatal = fatalHits.remove(victim);
        if (fatal == null || fatal.source != event.getSource() || !(fatal.source.getEntity() instanceof LivingEntity attacker)) return;
        for (var other : victim.level().getEntitiesOfClass(LivingEntity.class, victim.getBoundingBox().inflate(3))) {
            if (other == victim || other == attacker || other.distanceToSqr(victim) > 9
                    || !attacker.canAttack(other) || attacker.isAlliedTo(other)) continue;
            if (other instanceof Enemy || other instanceof Player || other instanceof Mob mob && mob.getTarget() == attacker) {
                RepeatDamage.apply((ServerLevel) victim.level(), ModDamageTypes.SOLEMN_MOURNING,
                        new RepeatDamage.Hit(attacker, other, fatal.amount, false));
            }
        }
    }
}
