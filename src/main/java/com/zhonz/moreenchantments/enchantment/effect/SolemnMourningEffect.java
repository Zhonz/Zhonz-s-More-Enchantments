package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import com.zhonz.moreenchantments.event.RepeatDamage;
import dev.shadowsoffire.apothic_attributes.api.ALObjects;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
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
                || !RepeatDamage.hasMourning(projectile)) return;

        double px = projectile.getX();
        double py = projectile.getY() + projectile.getBbHeight() * 0.5;
        double pz = projectile.getZ();
        // 白色粒子 + 黑色粒子
        serverLevel.sendParticles(ParticleTypes.WHITE_ASH, px, py, pz, 1, 0.03, 0.03, 0.03, 0.0);
        serverLevel.sendParticles(ParticleTypes.SQUID_INK, px, py, pz, 1, 0.03, 0.03, 0.03, 0.0);
    }
}
