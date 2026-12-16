package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.common.damage.EventDamageContext;
import com.zhonz.moreenchantments.common.enchant.EnchantIds;
import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.world.entity.LivingEntity;

import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getMainHandEnchantmentLevel;

public final class BloodWeepEffect {
    private BloodWeepEffect() {}

    public static void applyBloodWeepCost(LivingEntity attacker) {
        int bloodWeepLevel = getMainHandEnchantmentLevel(attacker, ModEnchantments.BLOOD_WEEP);
        if (bloodWeepLevel <= 0) return;
        float hpCost = bloodWeepLevel == 1 ? 10.0f : (bloodWeepLevel == 2 ? 7.0f : 4.0f);
        attacker.setHealth(Math.max(0, attacker.getHealth() - hpCost));
    }

    public static double bonus(EventDamageContext ctx, LivingEntity attacker, LivingEntity defender) {
        double percent = 0;
        // 16. 血泣: +20/30/45%(自伤扣血副作用保留链上)
        int bloodWeepLevel = ctx.levels.mainHand(attacker, EnchantIds.BLOOD_WEEP);
        if (bloodWeepLevel > 0) {
            percent += bloodWeepLevel == 1 ? 0.20 : (bloodWeepLevel == 2 ? 0.30 : 0.45);
        }
        return percent;
    }
}
