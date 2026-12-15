package com.zhonz.moreenchantments.enchantment;

import com.zhonz.moreenchantments.common.damage.EnchantmentLevelLookup;
import com.zhonz.moreenchantments.common.enchant.EnchantmentKeys;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;

/** 服务端装备查询。共用规则按 id 查询，事件处理器可以直接传入注册键。 */
public enum EquipmentEnchantments implements EnchantmentLevelLookup {
    INSTANCE;

    private static final EquipmentSlot[] SLOTS = EquipmentSlot.values();

    public static int getEnchantmentLevel(LivingEntity entity, ResourceKey<Enchantment> key) {
        Holder<Enchantment> holder = ModEnchantments.getHolder(key);
        int level = 0;
        for (EquipmentSlot slot : SLOTS) {
            ItemStack item = entity.getItemBySlot(slot);
            if (!item.isEmpty()) level = Math.max(level, item.getEnchantmentLevel(holder));
        }
        return level;
    }

    public static int getMainHandEnchantmentLevel(LivingEntity entity, ResourceKey<Enchantment> key) {
        return getSlotEnchantmentLevel(entity, key, EquipmentSlot.MAINHAND);
    }

    public static int getSlotEnchantmentLevel(LivingEntity entity, ResourceKey<Enchantment> key, EquipmentSlot slot) {
        ItemStack item = entity.getItemBySlot(slot);
        return item.isEmpty() ? 0 : item.getEnchantmentLevel(ModEnchantments.getHolder(key));
    }

    /** 套装查询允许数据包未提供某件套装附魔。 */
    public static int setPieceLevel(LivingEntity entity, String id, EquipmentSlot slot) {
        ItemStack item = entity.getItemBySlot(slot);
        if (item.isEmpty()) return 0;
        Holder<Enchantment> holder = ModEnchantments.getHolderOrNull(EnchantmentKeys.byId(id));
        return holder == null ? 0 : item.getEnchantmentLevel(holder);
    }

    @Override
    public int anySlot(LivingEntity entity, String id) {
        return getEnchantmentLevel(entity, EnchantmentKeys.byId(id));
    }

    @Override
    public int mainHand(LivingEntity entity, String id) {
        return getMainHandEnchantmentLevel(entity, EnchantmentKeys.byId(id));
    }

    @Override
    public int slot(LivingEntity entity, String id, EquipmentSlot slot) {
        return getSlotEnchantmentLevel(entity, EnchantmentKeys.byId(id), slot);
    }
}
