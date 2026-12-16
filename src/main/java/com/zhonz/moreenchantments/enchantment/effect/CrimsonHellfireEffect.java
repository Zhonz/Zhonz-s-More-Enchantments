package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getSlotEnchantmentLevel;

public final class CrimsonHellfireEffect {
    private CrimsonHellfireEffect() {}

    public static void tickCrimsonHellfire(Player player, int tickCount) {
        if (tickCount % 40 != 0 || getSlotEnchantmentLevel(player, ModEnchantments.CRIMSON_HELLFIRE, EquipmentSlot.CHEST) <= 0) return;

        for (LivingEntity nearby : player.level().getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(3.75))) {
            if (nearby != player && nearby.isAlive() && player.canAttack(nearby) && player.distanceToSqr(nearby) <= 3.75 * 3.75) {
                nearby.hurt(player.damageSources().magic(), 1.0f);
            }
        }
        if (player.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.FLAME,
                    player.getX(), player.getY() + 1, player.getZ(),
                    10, 2.0, 1.0, 2.0, 0.05);
        }
    }
}
