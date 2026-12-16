package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import static com.zhonz.moreenchantments.common.storage.EntityDataStorage.getEntityData;
import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getMainHandEnchantmentLevel;

public final class ExplosiveDawnEffect {
    private ExplosiveDawnEffect() {}

    public static boolean explosiveDawnSplashing = false;
    private static final String KEY_EXPLOSIVE_DAWN_RELOADING = "zhonz_explosive_dawn_reloading";

    public static float applyExplosiveDawn(LivingEntity attacker, LivingEntity defender, DamageSource source,
                                            ItemStack mainHand, float amount) {
        if (explosiveDawnSplashing) return amount; // 重入: 溅射伤害不再触发本附魔
        if (getMainHandEnchantmentLevel(attacker, ModEnchantments.EXPLOSIVE_DAWN) <= 0
                || mainHand.getItem() != Items.CROSSBOW) {
            return amount;
        }
        // 已附魔事件判定: 必须是弩箭投射物命中(手持弩做近战不触发), 与描述"弩的伤害"一致
        if (!(source.getDirectEntity() instanceof Projectile)) {
            return amount;
        }
        // 25. 爆裂黎明: 弩的伤害 +300% → 直击 ×4; 溅射中心 = 直击(已×4)的 100%, 15 格外 0%
        explosiveDawnSplashing = true;
        try {
            float boosted = amount * 4.0f;
            double splashRadius = 15.0;
            // 三次大范围溅射
            for (int wave = 0; wave < 3; wave++) {
                double waveRadius = splashRadius * (0.6 + 0.2 * wave);
                for (LivingEntity nearby : defender.level().getEntitiesOfClass(LivingEntity.class,
                        defender.getBoundingBox().inflate(waveRadius))) {
                    if (nearby == defender || nearby == attacker || !nearby.isAlive() || !attacker.canAttack(nearby)) {
                        continue;
                    }
                    float falloff = (float) Math.max(0, 1.0 - (nearby.distanceTo(defender) / waveRadius));
                    nearby.hurt(source, boosted * falloff);
                }
            }
            getEntityData(attacker).putBoolean(KEY_EXPLOSIVE_DAWN_RELOADING, true);
            return boosted;
        } finally {
            explosiveDawnSplashing = false;
        }
    }

    public static void tickExplosiveDawn(Player player) {
        int level = getMainHandEnchantmentLevel(player, ModEnchantments.EXPLOSIVE_DAWN);
        CompoundTag data = getEntityData(player);
        if (level <= 0 || !player.isUsingItem() || !player.getUseItem().is(Items.CROSSBOW)) {
            if (data.getBoolean(KEY_EXPLOSIVE_DAWN_RELOADING)) {
                data.putBoolean(KEY_EXPLOSIVE_DAWN_RELOADING, false);
            }
            return;
        }
        if (data.getBoolean(KEY_EXPLOSIVE_DAWN_RELOADING)) {
            // Invincibility while the crossbow is reloading
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 4, false, false));
        }
    }
}
