package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.common.damage.EventDamageContext;
import com.zhonz.moreenchantments.common.enchant.EnchantIds;
import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.neoforge.event.entity.player.AnvilRepairEvent;

public final class BloodPathEffect {
    private BloodPathEffect() {}

    private static final String BLOOD_PATH_TAG = "zhonz_blood_path_kills"; // NBT CompoundTag on weapon, keys = mob type IDs, values = kill counts (int)

    public static String getMobTypeId(LivingEntity entity) {
        return EntityType.getKey(entity.getType()).toString(); // e.g. "minecraft:zombie"
    }

    public static int getBloodPathKillCount(ItemStack weapon, String mobKey) {
        CustomData customData = weapon.get(DataComponents.CUSTOM_DATA);
        if (customData == null) return 0;
        CompoundTag root = customData.copyTag();
        if (!root.contains(BLOOD_PATH_TAG, CompoundTag.TAG_COMPOUND)) return 0;
        CompoundTag killsTag = root.getCompound(BLOOD_PATH_TAG);
        return killsTag.contains(mobKey, CompoundTag.TAG_INT) ? killsTag.getInt(mobKey) : 0;
    }

    private static void incrementBloodPathKill(ItemStack weapon, String mobKey) {
        CustomData.update(DataComponents.CUSTOM_DATA, weapon, root -> {
            CompoundTag killsTag;
            if (root.contains(BLOOD_PATH_TAG, CompoundTag.TAG_COMPOUND)) {
                killsTag = root.getCompound(BLOOD_PATH_TAG);
            } else {
                killsTag = new CompoundTag();
                root.put(BLOOD_PATH_TAG, killsTag);
            }
            int current = killsTag.contains(mobKey, CompoundTag.TAG_INT) ? killsTag.getInt(mobKey) : 0;
            killsTag.putInt(mobKey, current + 1);
        });
    }

    private static CompoundTag getBloodPathKillTag(ItemStack weapon) {
        CustomData customData = weapon.get(DataComponents.CUSTOM_DATA);
        if (customData == null) return new CompoundTag();
        CompoundTag root = customData.copyTag();
        if (!root.contains(BLOOD_PATH_TAG, CompoundTag.TAG_COMPOUND)) return new CompoundTag();
        return root.getCompound(BLOOD_PATH_TAG);
    }

    private static void setBloodPathKillTag(ItemStack weapon, CompoundTag killCounts) {
        CustomData.update(DataComponents.CUSTOM_DATA, weapon, root -> {
            root.put(BLOOD_PATH_TAG, killCounts.copy());
        });
    }

    public static void recordBloodPathKill(DamageSource source, LivingEntity victim) {
        Entity srcEntity = source.getEntity();
        if (!(srcEntity instanceof LivingEntity attacker)) return;
        ItemStack weapon = attacker.getMainHandItem();
        if (weapon.isEmpty()) return;
        if (weapon.getEnchantmentLevel(ModEnchantments.getHolder(ModEnchantments.BLOOD_PATH)) <= 0) return;
        String mobKey = getMobTypeId(victim);
        incrementBloodPathKill(weapon, mobKey);
        if (EffectSupport.LOGGER.isDebugEnabled()) {
            EffectSupport.LOGGER.debug("[BloodPath] Recorded kill of {} (weapon={}, new count={})",
                    mobKey, weapon.getItem(), getBloodPathKillCount(weapon, mobKey));
        }
    }

    public static void onAnvilRepair(AnvilRepairEvent event) {
        ItemStack left = event.getLeft();
        ItemStack right = event.getRight();
        ItemStack output = event.getOutput();
        if (left.isEmpty() || right.isEmpty() || output.isEmpty()) return;
        // "同种武器": 左右必须是同一种物品(vanilla 也只在 is(同一物品) 时才合并)
        if (!left.is(right.getItem())) return;
        // 两把武器都要带血路才有"两边的计数"可加(与文档"合并同种武器"一致)
        if (left.getEnchantmentLevel(ModEnchantments.getHolder(ModEnchantments.BLOOD_PATH)) <= 0
                || right.getEnchantmentLevel(ModEnchantments.getHolder(ModEnchantments.BLOOD_PATH)) <= 0) {
            return;
        }
        CompoundTag merged = getBloodPathKillTag(left).copy();
        CompoundTag rightKills = getBloodPathKillTag(right);
        for (String mobKey : rightKills.getAllKeys()) {
            // getInt 对缺失键返回 0, 故直接相加即可
            merged.putInt(mobKey, merged.getInt(mobKey) + rightKills.getInt(mobKey));
        }
        setBloodPathKillTag(output, merged);
        if (EffectSupport.LOGGER.isDebugEnabled()) {
            EffectSupport.LOGGER.debug("[BloodPath] 铁砧合并击杀计数: left+right → {} 个生物种类", merged.getAllKeys().size());
        }
    }

    public static double bonus(EventDamageContext ctx, LivingEntity attacker, LivingEntity defender) {
        double percent = 0;
        // 34. 血路: 对同种生物每击杀 +0.1%(击杀计数经 ctx 平台实现读取, 避免 common 依赖 1.21 NBT API)
        if (ctx.levels.mainHand(attacker, EnchantIds.BLOOD_PATH) > 0) {
            int kills = ctx.bloodPathKills.countOf(attacker, defender);
            percent += kills * 0.001;
        }
        return percent;
    }
}
