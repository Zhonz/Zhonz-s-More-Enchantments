package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import static com.zhonz.moreenchantments.common.storage.EntityDataStorage.getEntityData;
import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getMainHandEnchantmentLevel;

public final class HeavenChainEffect {
    private HeavenChainEffect() {}

    private static final String KEY_CHAIN_UNTIL = "zhonz_heaven_chain_until";
    private static final String KEY_CHAIN_PREV_DURATION = "zhonz_heaven_chain_prev_duration";
    private static final String KEY_CHAIN_LAST_TRIGGER = "zhonz_heaven_chain_last_trigger";

    public static void tryHeavenChain(LivingEntity defender, DamageSource source) {
        if (!source.is(net.minecraft.tags.DamageTypeTags.IS_PROJECTILE)) return;
        Entity src = source.getEntity();
        if (!(src instanceof LivingEntity attacker)) return;
        if (getMainHandEnchantmentLevel(attacker, ModEnchantments.HEAVEN_CHAIN) <= 0) return;
        CompoundTag atkData = getEntityData(attacker);
        long now = attacker.level().getGameTime();
        // 文档 #88(ENCHANTMENTS.md:583, README.md:786):「若**触发间隔**不超过 10 秒」——
        // 必须和"上一次**触发**时刻"比, 而不是"上一次的到期时刻"(now+duration)。
        // 原实现存的是 now+duration(60) 并拿它比较, 使窗口变成 200+60=260 tick ≈ 13 秒,
        // 10~13 秒的间隔被误判成"≤10 秒"。
        long lastTrigger = atkData.getLong(KEY_CHAIN_LAST_TRIGGER);
        int duration = 60;
        if (lastTrigger > 0 && now - lastTrigger <= 200) {
            int prev = atkData.getInt(KEY_CHAIN_PREV_DURATION);
            duration = Math.max(10, prev / 2);
        }
        if (EffectSupport.RANDOM.nextFloat() < 0.25f) {
            atkData.putLong(KEY_CHAIN_LAST_TRIGGER, now); // 仅记录"触发时刻"(间隔判定基准)
            atkData.putLong(KEY_CHAIN_UNTIL, now + duration); // 本次效果的到期时刻(记录用)
            atkData.putInt(KEY_CHAIN_PREV_DURATION, duration);
            defender.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, duration, 6));
            defender.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, duration, 6));
            defender.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, duration, 4));
        }
    }
}
