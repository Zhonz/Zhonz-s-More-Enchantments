package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.common.damage.ModDamageTypes;
import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import com.zhonz.moreenchantments.event.RepeatDamage;
import com.zhonz.moreenchantments.util.WeepingFireHelper;
import java.util.ArrayList;
import java.util.List;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;

public final class TitanEffect {
    public static final String KEY_TITAN_ELITE = "zhonz_elite"; // 泰坦: 自定义精英标记(置于实体 persistent data)

    private TitanEffect() {}

    public static boolean isEliteOrBoss(LivingEntity entity, String eliteTag) {
        return entity instanceof EnderDragon || entity instanceof WitherBoss
                || entity.getPersistentData().getBoolean(eliteTag)
                // 兼容 /tag @s add zhonz_elite 指令标记
                || entity.getTags().contains(eliteTag);
    }

    private static final WeakHashMap<ServerLevel, List<RepeatDamage.Hit>> pending = new WeakHashMap<>();

    public static void record(LivingDamageEvent.Post event, boolean mourning) {
        var target = event.getEntity();
        var source = event.getSource();
        if (!target.isAlive() || !(target.level() instanceof ServerLevel level)
                || !(source.getEntity() instanceof LivingEntity attacker)
                || !isEliteOrBoss(target, KEY_TITAN_ELITE)) return;
        var weapon = WeepingFireHelper.attackWeapon(source, attacker);
        if (ModEnchantments.getLevel(weapon, ModEnchantments.TITAN) <= 0) return;
        pending.computeIfAbsent(level, ignored -> new ArrayList<>())
                .add(new RepeatDamage.Hit(attacker, target, event.getNewDamage(), mourning));
    }

    public static void flush(ServerLevel level) {
        var hits = pending.remove(level);
        if (hits != null) for (var hit : hits) RepeatDamage.apply(level, ModDamageTypes.TITAN, hit);
    }
}
