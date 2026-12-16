package com.zhonz.moreenchantments.event;

import com.zhonz.moreenchantments.enchantment.effect.SanctionEffect;
import com.zhonz.moreenchantments.enchantment.effect.TitanEffect;
import dev.shadowsoffire.apothic_attributes.util.AuxDmgTracker;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

/** 单独结算固定伤害。保留归属和死亡事件，不重复计算攻防倍率。 */
public final class RepeatDamage extends DamageSource {
    public record Hit(LivingEntity attacker, LivingEntity target, float amount, boolean mourning) {}

    private final float amount;
    private final boolean mourning;

    private RepeatDamage(ResourceKey<DamageType> type, Hit hit) {
        super(hit.target.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(type), hit.attacker);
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

    public static void apply(ServerLevel level, ResourceKey<DamageType> type, Hit hit) {
        if (!hit.target.isAlive() || hit.target.level() != level || hit.amount <= 0) return;
        // 借用前置的冷却快照。每次调用独立保存，防止嵌套溅射覆盖外层或神化正在使用的快照。
        var snapshot = new AuxDmgTracker();
        snapshot.start(hit.target);
        try {
            hit.target.hurt(new RepeatDamage(type, hit), hit.amount);
        } finally {
            snapshot.end(hit.target);
        }
    }

    public boolean mourning() {
        return mourning;
    }

    float amount() {
        return amount;
    }
}
