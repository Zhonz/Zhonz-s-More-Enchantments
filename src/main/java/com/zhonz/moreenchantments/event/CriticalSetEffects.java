package com.zhonz.moreenchantments.event;

import com.zhonz.moreenchantments.common.enchant.EnchantIds;
import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import com.zhonz.moreenchantments.enchantment.effect.FerventSincereHopeEffect;
import com.zhonz.moreenchantments.enchantment.effect.FrenziedBiteEffect;
import com.zhonz.moreenchantments.enchantment.effect.SelfishClearSkyEffect;
import com.zhonz.moreenchantments.enchantment.effect.SilenceInDepthsEffect;
import com.zhonz.moreenchantments.enchantment.effect.SilencedHeavenfallEffect;
import com.zhonz.moreenchantments.enchantment.effect.SnowWoundEffect;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getMainHandEnchantmentLevel;
import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getSlotEnchantmentLevel;

final class CriticalSetEffects {
    private CriticalSetEffects() {}

    static void tick(Player player) {
        boolean silence = getMainHandEnchantmentLevel(player, ModEnchantments.SILENCE_IN_DEPTHS) > 0;
        boolean frenzied = getMainHandEnchantmentLevel(player, ModEnchantments.FRENZIED_BITE) > 0;
        boolean heavenfall = getMainHandEnchantmentLevel(player, ModEnchantments.SILENCED_HEAVENFALL) > 0;
        boolean selfish = getSlotEnchantmentLevel(player, ModEnchantments.SELFISH_CLEAR_SKY, EquipmentSlot.CHEST) > 0;

        // 两个不同成员已经生效时，它们互为联动。仅有一个时才需要检查其余六槽。
        int active = (silence ? 1 : 0) + (frenzied ? 1 : 0) + (heavenfall ? 1 : 0) + (selfish ? 1 : 0);
        boolean linked = active > 1;
        if (active == 1) {
            String id = silence ? EnchantIds.SILENCE_IN_DEPTHS
                    : frenzied ? EnchantIds.FRENZIED_BITE
                    : heavenfall ? EnchantIds.SILENCED_HEAVENFALL : EnchantIds.SELFISH_CLEAR_SKY;
            linked = FerventSincereHopeEffect.hasSetOtherPiece(player, id);
        }
        double scale = linked ? 2.0D : 1.0D;
        SilenceInDepthsEffect.tick(player, silence, scale);
        FrenziedBiteEffect.tick(player, frenzied, scale);
        SilencedHeavenfallEffect.tick(player, heavenfall, scale);
        SnowWoundEffect.tick(player);
        SelfishClearSkyEffect.tick(player, selfish, linked);
    }
}
