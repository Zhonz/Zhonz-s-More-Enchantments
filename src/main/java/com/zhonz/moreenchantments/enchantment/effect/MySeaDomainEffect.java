package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.common.damage.EventDamageContext;
import com.zhonz.moreenchantments.common.enchant.EnchantIds;
import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import com.zhonz.moreenchantments.event.IncomingDamageRules;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;
import static com.zhonz.moreenchantments.common.storage.EntityDataStorage.getEntityData;
import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getMainHandEnchantmentLevel;

public final class MySeaDomainEffect {
    private MySeaDomainEffect() {}

    public static void applyMySeaDomainMark(LivingEntity attacker, LivingEntity defender) {
        if (getMainHandEnchantmentLevel(attacker, ModEnchantments.MY_SEA_DOMAIN) <= 0) return;
        if (attacker.getMainHandItem().getItem() != Items.TRIDENT) return;
        IncomingDamageRules.markSea(getEntityData(defender), defender.level().getGameTime());
    }

    public static double bonus(EventDamageContext ctx, LivingEntity attacker, LivingEntity defender) {
        double percent = 0;
        // 11. 我的海疆: 三叉戟攻击额外 +60%
        if (ctx.levels.mainHand(attacker, EnchantIds.MY_SEA_DOMAIN) > 0
                && attacker.getMainHandItem().getItem() == Items.TRIDENT) {
            percent += 0.60;
        }
        return percent;
    }
}
