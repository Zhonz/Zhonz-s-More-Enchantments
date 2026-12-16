package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getMainHandEnchantmentLevel;
import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getSlotEnchantmentLevel;

public final class PatienceEffect {
    private PatienceEffect() {}

    public static void tickPatience(Player player, CompoundTag data) {
        var shield = player.getUseItem();
        boolean holding = player.isUsingItem() && shield.is(Items.SHIELD)
                && ModEnchantments.getLevel(shield, ModEnchantments.PATIENCE) > 0;
        if (!holding && getMainHandEnchantmentLevel(player, ModEnchantments.PATIENCE) <= 0
                && getSlotEnchantmentLevel(player, ModEnchantments.PATIENCE, EquipmentSlot.OFFHAND) <= 0) {
            data.remove(EffectSupport.KEY_PATIENCE_READY);
        }
        if (!holding) {
            data.remove(EffectSupport.KEY_PATIENCE_HOLD_TICKS);
            return;
        }
        int hold = data.getInt(EffectSupport.KEY_PATIENCE_HOLD_TICKS) + 1;
        data.putInt(EffectSupport.KEY_PATIENCE_HOLD_TICKS, hold);
        if (hold > 100) { // 5 秒
            data.putBoolean(EffectSupport.KEY_PATIENCE_READY, true);
        }
    }
}
