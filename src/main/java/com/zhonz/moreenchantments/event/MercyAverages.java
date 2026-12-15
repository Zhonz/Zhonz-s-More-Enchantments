package com.zhonz.moreenchantments.event;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE;

/** 同一维度的信标统一结算，重叠范围内有共同生物时合为一组。 */
public final class MercyAverages {
    private static final ResourceLocation ID = TransientAttributes.rl("mercy_average");
    private static final Map<ServerLevel, MercyAverages> LEVELS = new WeakHashMap<>();
    private final List<AABB> zones = new ArrayList<>();
    private final Set<AttributeInstance> applied = java.util.Collections.newSetFromMap(new WeakHashMap<>());

    MercyAverages() {}

    public static void collect(ServerLevel level, BlockPos pos, int tiers) {
        if (tiers < 1) return;
        LEVELS.computeIfAbsent(level, ignored -> new MercyAverages()).zones.add(
                new AABB(pos).inflate(10 + tiers * 10).expandTowards(0, level.getHeight(), 0));
    }

    public static void finish(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.getGameTime() % 80 != 0) return;
        var state = LEVELS.get(level);
        if (state == null) return;
        // 先整体撤销，避免把上次的均值当成本次输入。信标已拆除或关闭也会经过此处。
        state.clear();
        if (state.zones.isEmpty()) {
            LEVELS.remove(level);
            return;
        }
        List<Set<LivingEntity>> groups = new ArrayList<>();
        for (var zone : state.zones) {
            Set<LivingEntity> group = new HashSet<>(level.getEntitiesOfClass(LivingEntity.class, zone,
                    e -> e.isAlive() && !e.isSpectator()));
            if (group.size() < 2) continue;
            groups.removeIf(other -> {
                if (java.util.Collections.disjoint(group, other)) return false;
                group.addAll(other);
                return true;
            });
            groups.add(group);
        }
        state.zones.clear();
        for (var group : groups) state.average(group);
    }

    void clear() {
        for (var instance : applied) instance.removeModifier(ID);
        applied.clear();
    }

    void average(Set<LivingEntity> group) {
        // 属性在各物种间并不齐全。只统计实际具备此属性的生物。
        var instances = new ArrayList<AttributeInstance>(group.size());
        for (var attribute : BuiltInRegistries.ATTRIBUTE.holders().toList()) {
            instances.clear();
            double sum = 0;
            for (var entity : group) {
                var instance = entity.getAttribute(attribute);
                if (instance == null) continue;
                instances.add(instance);
                sum += instance.getValue();
            }
            if (instances.size() < 2) continue;
            double mean = sum / instances.size();
            for (var instance : instances) {
                if (Math.abs(instance.getValue() - mean) < 1e-8) continue;
                // Minecraft 先加后乘。反推所需加值，保留装备等来源的倍率与基础值。
                double base = instance.getBaseValue(), factor = 1, total = 1;
                for (var modifier : instance.getModifiers()) {
                    switch (modifier.operation()) {
                        case ADD_VALUE -> base += modifier.amount();
                        case ADD_MULTIPLIED_BASE -> factor += modifier.amount();
                        case ADD_MULTIPLIED_TOTAL -> total *= 1 + modifier.amount();
                    }
                }
                double delta = mean / (factor * total) - base;
                if (!Double.isFinite(delta)) continue;
                instance.addTransientModifier(new AttributeModifier(ID, delta, ADD_VALUE));
                applied.add(instance);
            }
        }
    }
}
