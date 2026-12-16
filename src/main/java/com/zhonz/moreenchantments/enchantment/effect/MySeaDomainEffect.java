package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.common.damage.EventDamageContext;
import com.zhonz.moreenchantments.common.enchant.EnchantIds;
import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import com.zhonz.moreenchantments.event.DefenseRules;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Items;

import static com.zhonz.moreenchantments.common.storage.EntityDataStorage.getEntityData;
import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getMainHandEnchantmentLevel;

public final class MySeaDomainEffect {
    private static final String SEA_START = "zhonz_my_sea_domain_start";
    private static final String SEA_UNTIL = "zhonz_my_sea_domain_until";

    private MySeaDomainEffect() {}

    public static void applyMySeaDomainMark(LivingEntity attacker, LivingEntity defender) {
        if (getMainHandEnchantmentLevel(attacker, ModEnchantments.MY_SEA_DOMAIN) <= 0) return;
        if (attacker.getMainHandItem().getItem() != Items.TRIDENT) return;
        markSea(getEntityData(defender), defender.level().getGameTime());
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

    public static void markSea(CompoundTag data, long now) {
        if (!data.contains(SEA_START) || seaExpired(data, now)) {
            data.putLong(SEA_START, now);
        }
        data.putLong(SEA_UNTIL, now + DefenseRules.SEA_DURATION);
    }

    private static boolean seaExpired(CompoundTag data, long now) {
        return DefenseRules.seaExpired(data.getLong(SEA_START), data.getLong(SEA_UNTIL), now);
    }

    public static double incoming(CompoundTag data, long now) {
        if (!data.contains(SEA_START)) return 1;
        if (!seaExpired(data, now)) return DefenseRules.seaFactor(now - data.getLong(SEA_START));
        data.remove(SEA_START);
        data.remove(SEA_UNTIL);
        return 1;
    }
}
