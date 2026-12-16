package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;

import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getSlotEnchantmentLevel;

public final class HaloEffect {
    private HaloEffect() {}

    public static void tickHalo(Player player) {
        boolean hasHalo = getSlotEnchantmentLevel(player, ModEnchantments.HALO, EquipmentSlot.HEAD) > 0;
        // 维护连续入睡自计时(与 HaloSleepMixin 共享同一持久键)
        CompoundTag pd = player.getPersistentData();
        int slept = pd.getInt("zhonz_halo_sleep_ticks");
        if (hasHalo && player.isSleeping()) {
            pd.putInt("zhonz_halo_sleep_ticks", Math.min(slept + 1, 200));
            player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 60, 0, false, false));
        } else if (slept != 0) {
            pd.remove("zhonz_halo_sleep_ticks");
        }
    }
}
