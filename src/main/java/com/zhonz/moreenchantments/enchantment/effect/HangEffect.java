package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

public final class HangEffect {
    private HangEffect() {}

    private static final String HANG_GRANTED_FLIGHT = "zhonz_hang_granted_flight";

    public static boolean hasHangInInventory(LivingEntity entity) {
        if (!(entity instanceof Player player)) return false;
        var inventory = player.getInventory();
        var enchantment = ModEnchantments.getHolder(ModEnchantments.HANG);
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            if (inventory.getItem(i).getEnchantmentLevel(enchantment) > 0) return true;
        }
        return false;
    }

    public static void tickHang(Player player, int tickCount) {
        var data = player.getPersistentData();
        if (!hasHangInInventory(player)) {
            if (!data.getBoolean(HANG_GRANTED_FLIGHT)) return;
            data.remove(HANG_GRANTED_FLIGHT);
            if (player.isCreative() || player.isSpectator()) return;
            // mayfly is marked @Deprecated in 1.21.1 but is still the only field that gates player flight.
            if (!player.getAbilities().mayfly) return;
            player.getAbilities().mayfly = false;
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
            return;
        }

        // mayfly is marked @Deprecated in 1.21.1 but is still the only field that gates player flight.
        if (!player.getAbilities().mayfly) {
            data.putBoolean(HANG_GRANTED_FLIGHT, true);
            player.getAbilities().mayfly = true;
            player.onUpdateAbilities();
        }
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 6, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 40, 254, false, false));

        if (tickCount % 20 == 0) {
            for (LivingEntity hostile : player.level().getEntitiesOfClass(LivingEntity.class,
                    player.getBoundingBox().inflate(35.0), e -> e instanceof net.minecraft.world.entity.monster.Enemy)) {
                // 缺陷修复: 原来只 setHealth(0) —— 不走 hurt()/die(), 于是
                // 不触发 LivingDeathEvent、不掉落战利品, 而且 isAlive() 变 false 后
                // LivingEntity.tick 会提前返回 → 留下永远不死不掉的"幽灵实体"。
                // kill() 内部走 hurt(damageSources().genericKill(), MAX) , 与 /kill 同语义:
                // 完整走一遍死亡流程(事件+掉落+移除)。
                if (hostile.isAlive() && player.distanceToSqr(hostile) <= 35 * 35) hostile.kill();
            }
        }
    }

    public static boolean protects(LivingEntity defender, DamageSource source) {
        return !source.is(net.minecraft.world.damagesource.DamageTypes.GENERIC_KILL)
                && hasHangInInventory(defender);
    }
}
