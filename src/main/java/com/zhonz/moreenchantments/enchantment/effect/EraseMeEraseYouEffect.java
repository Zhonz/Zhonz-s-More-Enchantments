package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getMainHandEnchantmentLevel;
import static com.zhonz.moreenchantments.event.TransientAttributes.rl;

public final class EraseMeEraseYouEffect extends SavedData {
    private static final String MARK = "zhonz_erase_generation";
    private static final Factory<EraseMeEraseYouEffect> FACTORY = new Factory<>(
            EraseMeEraseYouEffect::new, (tag, registries) -> {
                var data = new EraseMeEraseYouEffect();
                data.generations.merge(tag.getCompound("types"));
                return data;
            }, null);
    private final CompoundTag generations = new CompoundTag();
    private final Set<LivingEntity> pending = new HashSet<>();

    public static EraseMeEraseYouEffect get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "zhonz_erase");
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put("types", generations.copy());
        return tag;
    }

    private static String type(LivingEntity target) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(target.getType()).toString();
    }

    public static void erase(LivingEntity target) {
        var server = ((ServerLevel) target.level()).getServer();
        var data = get(server);
        String key = type(target);
        long generation = data.generations.getLong(key) + 1;
        data.generations.putLong(key, generation);
        data.setDirty();
        var victims = new ArrayList<LivingEntity>();
        for (var level : server.getAllLevels()) {
            for (var entity : level.getAllEntities()) {
                if (entity instanceof LivingEntity living && living.getType() == target.getType()) victims.add(living);
            }
        }
        for (var victim : victims) {
            data.pending.remove(victim);
            victim.getPersistentData().putLong(MARK, generation);
            if (victim.isAlive()) victim.kill();
        }
    }

    // 旧存档中的玩家首次登录可能没有编号。新玩家没有读档事件。
    public static void loadPlayer(PlayerEvent.LoadFromFile event) {
        var tag = event.getEntity().getPersistentData();
        if (!tag.contains(MARK)) tag.putLong(MARK, 0);
    }

    public static void join(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof LivingEntity living)) return;
        var data = get(level.getServer());
        long generation = data.generations.getLong(type(living));
        if (generation == 0) return;
        var tag = living.getPersistentData();
        boolean loaded = event.loadedFromDisk() || living instanceof Player && tag.contains(MARK);
        if (loaded && tag.getLong(MARK) < generation) {
            // EntityJoinLevelEvent 可能在区块加载锁内，延迟到本刻结束再触发掉落和死亡。
            data.pending.add(living);
        } else {
            tag.putLong(MARK, generation);
        }
    }

    public static void finish(ServerTickEvent.Post event) {
        get(event.getServer()).flush();
    }

    public void flush() {
        if (pending.isEmpty()) return;
        var victims = new ArrayList<>(pending);
        pending.clear();
        for (var victim : victims) {
            if (!victim.isAlive() || !victim.isAddedToLevel()) continue;
            victim.getPersistentData().putLong(MARK, generations.getLong(type(victim)));
            victim.kill();
        }
    }

    private static final net.minecraft.tags.TagKey<Item> MELEE = net.minecraft.tags.TagKey.create(
            net.minecraft.core.registries.Registries.ITEM, rl("enchantable/melee_weapon"));

    public static boolean active(LivingEntity attacker, DamageSource source) {
        return source.getDirectEntity() == attacker && attacker.getMainHandItem().is(MELEE)
                && getMainHandEnchantmentLevel(attacker, ModEnchantments.ERASE_ME_ERASE_YOU) > 0;
    }
}
