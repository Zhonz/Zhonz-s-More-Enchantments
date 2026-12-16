package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import java.util.WeakHashMap;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.common.damagesource.DamageContainer.Reduction;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

import com.zhonz.moreenchantments.util.WeepingFireHelper;

public final class ShellStripEffect {
    private ShellStripEffect() {}

    private record ShellHit(long tick, int percent) {}
    private static final WeakHashMap<LivingEntity, WeakHashMap<LivingEntity, ShellHit>> SHELL_HITS =
            new WeakHashMap<>();

    public static float shellBonus(LivingEntity attacker, LivingEntity defender, LivingDamageEvent.Pre event) {
        if (ModEnchantments.getLevel(WeepingFireHelper.attackWeapon(event.getSource(), attacker), ModEnchantments.SHELL_STRIP) <= 0) return 0;
        var hits = SHELL_HITS.computeIfAbsent(defender, ignored -> new WeakHashMap<>());
        var last = hits.get(attacker);
        long now = defender.level().getGameTime();
        int percent = last == null || now - last.tick() >= 200 ? 40 : Math.min(75, last.percent() + 5);
        hits.put(attacker, new ShellHit(now, percent));
        // 只返还实体防御实际减免的部分，排除盾挡和受击无敌帧。
        var damage = event.getContainer();
        float reduced = damage.getReduction(Reduction.ARMOR) + damage.getReduction(Reduction.ENCHANTMENTS)
                + damage.getReduction(Reduction.MOB_EFFECTS) + damage.getReduction(Reduction.INNATE_RESISTANCE);
        return Math.max(0, reduced) * percent / 100;
    }
}
