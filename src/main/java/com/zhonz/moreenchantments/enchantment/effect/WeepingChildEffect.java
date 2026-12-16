package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.common.damage.EventDamageContext;
import com.zhonz.moreenchantments.common.enchant.EnchantIds;
import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import com.zhonz.moreenchantments.util.WeepingFireHelper;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getMainHandEnchantmentLevel;

public final class WeepingChildEffect {
    private WeepingChildEffect() {}

    public static void applyWeepingChildImmunity(LivingEntity defender, LivingIncomingDamageEvent event) {
        if (getMainHandEnchantmentLevel(defender, ModEnchantments.WEEPING_CHILD) <= 0) return;
        if (WeepingFireHelper.isPiercingWeepingFire(event.getSource())) return; // 穿透优先: 不挡哭泣之火
        // 免疫所有原版火焰(IS_FIRE, 含哭泣之火的一般 is_fire 属性)
        if (event.getSource().is(net.minecraft.tags.DamageTypeTags.IS_FIRE)) {
            event.setCanceled(true);
        }
    }

    public static void applyWeepingChildIgnite(LivingEntity attacker, LivingEntity defender) {
        if (getMainHandEnchantmentLevel(attacker, ModEnchantments.WEEPING_CHILD) <= 0) return;
        // 点燃双方 3 秒
        defender.setRemainingFireTicks(Math.max(defender.getRemainingFireTicks(), 60));
        attacker.setRemainingFireTicks(Math.max(attacker.getRemainingFireTicks(), 60));
    }

    public static double multiplier(EventDamageContext ctx, LivingEntity attacker, LivingEntity defender) {
        double product = 1;
        // 44. 哭泣之子(Weeping Child): 点燃双方后, 自身燃烧 → ×3(Q2 乘伤);
        // 同时附魔孤独的正午+燃烧的黄昏 → 再 ×2(原逻辑, 点燃副作用在链上已先执行)
        if (ctx.levels.mainHand(attacker, EnchantIds.WEEPING_CHILD) > 0 && attacker.isOnFire()) {
            double wc = 3.0D;
            if (ctx.levels.mainHand(attacker, EnchantIds.LONELY_NOON) > 0
                    && ctx.levels.mainHand(attacker, EnchantIds.BURNING_DUSK) > 0) {
                wc *= 2.0D;
            }
            product *= wc;
        }
        return product;
    }
}
