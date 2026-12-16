package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.common.storage.EntityDataStorage;
import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import com.zhonz.moreenchantments.common.damage.ModDamageTypes;
import com.zhonz.moreenchantments.event.RepeatDamage;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;

import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getMainHandEnchantmentLevel;

public final class FinalCountdownEffect {
    private static final String COUNTDOWN = "zhonz_final_countdown_until";
    private static final String DAMAGE = "zhonz_final_countdown_damage";

    private FinalCountdownEffect() {}

    public static void applyFinalCountdown(LivingEntity attacker, LivingEntity defender) {
        if (getMainHandEnchantmentLevel(attacker, ModEnchantments.FINAL_COUNTDOWN) <= 0) return;
        startCountdown(defender);
    }

    public static void startCountdown(LivingEntity target) {
        CompoundTag data = EntityDataStorage.getEntityData(target);
        if (data.contains(COUNTDOWN)) return;
        data.putLong(COUNTDOWN, target.level().getGameTime() + 200);
        data.putFloat(DAMAGE, 0);
    }

    public static void recordDamage(LivingEntity target, float amount) {
        CompoundTag data = EntityDataStorage.getDataIfExists(target);
        if (data != null && data.getLong(COUNTDOWN) > target.level().getGameTime()) {
            data.putFloat(DAMAGE, data.getFloat(DAMAGE) + amount);
        }
    }

    public static void tick(LivingEntity target, CompoundTag data, long now) {
        if (data.contains(COUNTDOWN) && now >= data.getLong(COUNTDOWN)) {
            float recorded = data.getFloat(DAMAGE);
            // hurt 会同步再次派发伤害事件，必须先结束本次倒计时。
            data.remove(COUNTDOWN);
            data.remove(DAMAGE);
            if (target.level() instanceof ServerLevel level) {
                RepeatDamage.apply(level, ModDamageTypes.FINAL_COUNTDOWN,
                        new RepeatDamage.Hit(null, target, recorded * 0.1f, false));
            }
        }
    }
}
