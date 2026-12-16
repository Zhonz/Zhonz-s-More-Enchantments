package com.zhonz.moreenchantments.event;

import com.zhonz.moreenchantments.attribute.ZhonzAttributes;
import com.zhonz.moreenchantments.common.storage.EntityDataStorage;
import dev.shadowsoffire.apothic_attributes.api.ALObjects;
import com.zhonz.moreenchantments.util.WeepingFireHelper;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;

import static com.zhonz.moreenchantments.event.TransientAttributes.rl;
import static com.zhonz.moreenchantments.event.TransientAttributes.setTransient;
import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL;
import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE;

/**
 * 战斗效果按游戏时间到期。TickTask 的时间戳表示任务提交时间，不能指定延迟。
 * 只在施加时创建状态，刷新时以同一截止时间覆盖旧值，不保留对目标的强引用。
 */
public final class TimedCombatEffects {
    private static final String WOUND = "zhonz_grievous_wound_until";
    private static final String LAMP = "zhonz_eye_lamp_mark_until";
    private static final String TOUGHNESS = "zhonz_toughness_until";
    private static final String COUNTDOWN = "zhonz_final_countdown_until";
    private static final String DAMAGE = "zhonz_final_countdown_damage";
    private static final ResourceLocation HEALING = rl("grievous_wound_healing");
    private static final ResourceLocation CRIT = rl("eye_lamp_crit_half");
    private static final ResourceLocation BONUS = rl("eye_lamp_bonus_half");
    private static final ResourceLocation MULT = rl("eye_lamp_mult_half");
    private static final ResourceLocation ARMOR = rl("toughness_armor");
    private static final ResourceLocation ARMOR_TOUGHNESS = rl("toughness_toughness");
    private static final int TOUGHNESS_TICKS = 400;

    private TimedCombatEffects() {}

    public static void wound(LivingEntity target) {
        EntityDataStorage.getEntityData(target).putLong(WOUND, target.level().getGameTime() + 100);
        setWound(target, true);
    }

    private static void setWound(LivingEntity target, boolean active) {
        setTransient(target, ALObjects.Attributes.HEALING_RECEIVED, HEALING, active ? -0.3 : 0, ADD_MULTIPLIED_TOTAL);
    }

    public static void eyeLamp(LivingEntity target) {
        EntityDataStorage.getEntityData(target).putLong(LAMP, target.level().getGameTime() + 60);
        setLamp(target, true);
    }

    private static void setLamp(LivingEntity target, boolean active) {
        double amount = active ? -0.5 : 0;
        setTransient(target, ALObjects.Attributes.CRIT_DAMAGE, CRIT, amount, ADD_MULTIPLIED_TOTAL);
        setTransient(target, ZhonzAttributes.BONUS_DAMAGE, BONUS, amount, ADD_MULTIPLIED_TOTAL);
        setTransient(target, ZhonzAttributes.DAMAGE_MULTIPLIER, MULT, amount, ADD_MULTIPLIED_TOTAL);
    }

    /** 两个破盾入口共用一组 +20 修饰符，同一刻只播放一次音效。 */
    public static boolean triggerToughness(LivingEntity target) {
        if (target == null || target.level().isClientSide()) return false;
        CompoundTag data = EntityDataStorage.getEntityData(target);
        long until = target.level().getGameTime() + TOUGHNESS_TICKS;
        if (data.getLong(TOUGHNESS) == until) return false;
        data.putLong(TOUGHNESS, until);
        setToughness(target, true);
        return true;
    }

    private static void setToughness(LivingEntity target, boolean active) {
        double amount = active ? 20 : 0;
        setTransient(target, Attributes.ARMOR, ARMOR, amount, ADD_VALUE);
        setTransient(target, Attributes.ARMOR_TOUGHNESS, ARMOR_TOUGHNESS, amount, ADD_VALUE);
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

    private static boolean active(CompoundTag data, String key, long now) {
        if (now < data.getLong(key)) return true;
        data.remove(key);
        return false;
    }

    public static void tick(LivingEntity target) {
        CompoundTag data = EntityDataStorage.getDataIfExists(target);
        if (data == null) return;
        long now = target.level().getGameTime();
        IncomingDamageRules.expireHunt(data, now);
        // 玩家可以在效果期间重登，按截止时间恢复或清除瞬时属性。
        if (data.contains(WOUND)) setWound(target, active(data, WOUND, now));
        if (data.contains(LAMP)) setLamp(target, active(data, LAMP, now));
        if (data.contains(TOUGHNESS)) setToughness(target, active(data, TOUGHNESS, now));
        if (data.contains(COUNTDOWN) && now >= data.getLong(COUNTDOWN)) {
            float recorded = data.getFloat(DAMAGE);
            // hurt 会同步再次派发伤害事件，必须先结束本次倒计时。
            data.remove(COUNTDOWN);
            data.remove(DAMAGE);
            if (recorded <= 0 || !target.isAlive()) return;
            var type = target.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                    .getHolderOrThrow(WeepingFireHelper.TRUE_DAMAGE);
            int cooldown = target.invulnerableTime;
            try {
                target.invulnerableTime = 0;
                target.hurt(new DamageSource(type), recorded * 0.1f);
            } finally {
                target.invulnerableTime = cooldown;
            }
        }
    }
}
