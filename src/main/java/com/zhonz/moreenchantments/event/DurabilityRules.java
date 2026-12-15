package com.zhonz.moreenchantments.event;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;

/** 按物品保存不足一点的损耗，避免每次损耗一点时减免永远无效。 */
public final class DurabilityRules {
    private static final String REMAINDER = "zhonz_durability_fiftieths";

    private DurabilityRules() {}

    private static int remainder(ItemStack stack) {
        var data = stack.get(DataComponents.CUSTOM_DATA);
        return data == null ? 0 : Math.floorMod(data.copyTag().getInt(REMAINDER), 50);
    }

    private static int unitsPerPoint(ItemStack stack, boolean fishball) {
        int units = fishball ? 5 : 50;
        return ModEnchantments.getLevel(stack, ModEnchantments.ETERNAL_STANDING) > 0 ? units / 5 : units;
    }

    public static int cost(ItemStack stack, LivingEntity owner, int amount) {
        boolean fishball = ModEnchantments.getLevel(stack, ModEnchantments.FISHBALL) > 0;
        int units = unitsPerPoint(stack, fishball);
        if (units < 50) {
            long total = (long) amount * units + remainder(stack);
            int carry = (int) (total % 50);
            CustomData.update(DataComponents.CUSTOM_DATA, stack, tag -> {
                if (carry == 0) tag.remove(REMAINDER);
                else tag.putInt(REMAINDER, carry);
            });
            amount = (int) (total / 50);
        }
        // 鱼丸自身不再转移，避免多件装备间循环。实际扣减时处理，换装不会被当作损耗。
        if (fishball || amount == 0) return amount;
        amount = transfer(owner, EquipmentSlot.CHEST, amount);
        if (amount > 0) amount = transfer(owner, EquipmentSlot.OFFHAND, amount);
        return amount > 0 ? transfer(owner, EquipmentSlot.MAINHAND, amount) : 0;
    }

    private static int transfer(LivingEntity owner, EquipmentSlot slot, int amount) {
        ItemStack sink = owner.getItemBySlot(slot);
        if (slot != EquipmentSlot.CHEST && !sink.is(Items.SHIELD)) return amount;
        if (!sink.isDamageableItem() || ModEnchantments.getLevel(sink, ModEnchantments.FISHBALL) <= 0) return amount;
        long available = (sink.getMaxDamage() - sink.getDamageValue()) * 50L - remainder(sink);
        int absorbed = (int) Math.min(amount, Math.max(0, available / unitsPerPoint(sink, true)));
        if (absorbed > 0) sink.hurtAndBreak(absorbed, owner, slot);
        return amount - absorbed;
    }
}
