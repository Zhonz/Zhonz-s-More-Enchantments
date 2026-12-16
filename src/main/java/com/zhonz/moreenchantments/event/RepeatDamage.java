package com.zhonz.moreenchantments.event;

import com.zhonz.moreenchantments.enchantment.effect.SanctionEffect;
import com.zhonz.moreenchantments.enchantment.effect.TitanEffect;
import com.zhonz.moreenchantments.util.WeepingFireHelper;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** 泰坦、庄严哀悼复用已结算的伤害。保留归属和死亡事件，不重复计算攻防倍率。 */
public final class RepeatDamage extends DamageSource {
    public record Hit(LivingEntity attacker, LivingEntity target, float amount, boolean mourning) {}

    private final float amount;
    private final boolean mourning;

    private RepeatDamage(Hit hit) {
        super(hit.target.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(WeepingFireHelper.TRUE_DAMAGE), hit.attacker);
        amount = hit.amount;
        mourning = hit.mourning;
    }

    public static void finish(LevelTickEvent.Post event) {
        if (event.getLevel() instanceof ServerLevel level) flush(level);
    }

    static void flush(ServerLevel level) {
        SanctionEffect.flush(level);
        TitanEffect.flush(level);
    }

    public static void apply(ServerLevel level, Hit hit) {
        if (hit.target.isAlive() && hit.target.level() == level) {
            hit.target.hurt(new RepeatDamage(hit), hit.amount);
        }
    }

    public boolean mourning() {
        return mourning;
    }

    float amount() {
        return amount;
    }
}
