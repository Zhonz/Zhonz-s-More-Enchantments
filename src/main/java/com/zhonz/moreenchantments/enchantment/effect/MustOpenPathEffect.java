package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;

import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getMainHandEnchantmentLevel;

public final class MustOpenPathEffect {
    public static final String KEY_MUST_OPEN_PATH_CD = "zhonz_must_open_path_cd";

    private MustOpenPathEffect() {}

    public static void tickMustOpenPath(Player player, int tickCount) {
        if (getMainHandEnchantmentLevel(player, ModEnchantments.MUST_OPEN_PATH) <= 0) return;
        if (tickCount % 10 != 0) return;
        if (!(player.level() instanceof ServerLevel serverLevel)) return;
        serverLevel.sendParticles(ParticleTypes.BUBBLE,
                player.getX(), player.getY() + 1, player.getZ(),
                5, 1.0, 0.5, 1.0, 0.1);
    }

    public static void tickCooldown(CompoundTag data, String key) {
        int cd = data.getInt(key);
        if (cd > 0) {
            data.putInt(key, cd - 1);
        }
    }
}
