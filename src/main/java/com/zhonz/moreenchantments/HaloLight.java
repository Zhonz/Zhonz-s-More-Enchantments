package com.zhonz.moreenchantments;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.lighting.LayerLightEventListener;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.HashSet;
import java.util.Set;

/** 只更新客户端方块光。集成服务器使用独立的光照引擎，不影响刷怪和融雪。 */
public final class HaloLight {
    private record Sources(LayerLightEventListener engine, Set<Long> positions) {}
    private static volatile Sources sources = new Sources(null, Set.of());

    private HaloLight() {}

    public static boolean wearsHalo(LivingEntity entity) {
        return ModEnchantments.getLevel(entity.getItemBySlot(EquipmentSlot.HEAD), ModEnchantments.HALO) > 0;
    }

    public static boolean emits(Object engine, long position) {
        Sources current = sources;
        return current.engine == engine && current.positions.contains(position);
    }

    static void tick(ClientTickEvent.Post event) {
        var level = Minecraft.getInstance().level;
        if (level == null) {
            if (sources.engine != null) sources = new Sources(null, Set.of());
            return;
        }
        var lighting = level.getLightEngine();
        var engine = lighting.getLayerListener(LightLayer.BLOCK);
        var next = new HashSet<Long>();
        for (var player : level.players()) {
            if (player.isAlive() && !player.isSpectator() && wearsHalo(player)) {
                next.add(BlockPos.containing(player.getEyePosition()).asLong());
            }
        }
        Set<Long> previous = engine == sources.engine ? sources.positions : Set.of();
        if (engine == sources.engine && previous.equals(next)) return;
        sources = new Sources(engine, Set.copyOf(next));
        for (long pos : previous) if (!next.contains(pos)) lighting.checkBlock(BlockPos.of(pos));
        for (long pos : next) if (!previous.contains(pos)) lighting.checkBlock(BlockPos.of(pos));
    }
}
