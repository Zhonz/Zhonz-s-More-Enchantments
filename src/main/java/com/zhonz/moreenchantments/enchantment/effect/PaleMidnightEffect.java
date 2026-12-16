package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.common.damage.EventDamageContext;
import com.zhonz.moreenchantments.common.enchant.EnchantIds;
import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import static com.zhonz.moreenchantments.common.storage.EntityDataStorage.getEntityData;
import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getSlotEnchantmentLevel;

public final class PaleMidnightEffect {
    private static final String PALE_UNTIL = "zhonz_pale_midnight_vuln_until";

    private PaleMidnightEffect() {}

    public static void tickPaleMidnight(Player player, int tickCount) {
        if (getSlotEnchantmentLevel(player, ModEnchantments.PALE_MIDNIGHT, EquipmentSlot.HEAD) <= 0) return;
        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 220, 0, false, false));
        int light = player.level().getMaxLocalRawBrightness(player.blockPosition());
        if (light < 7) {
            player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 20, 0, false, false));
        }
    }

    public static void applyPaleMidnightMark(LivingEntity attacker, LivingEntity defender) {
        if (getSlotEnchantmentLevel(attacker, ModEnchantments.PALE_MIDNIGHT, EquipmentSlot.HEAD) <= 0) return;
        // 被攻击的敌人: 30 秒发光 + 易伤 30%
        defender.addEffect(new MobEffectInstance(MobEffects.GLOWING, 600, 0, false, false));
        markPale(getEntityData(defender), defender.level().getGameTime());
    }

    public static double bonus(EventDamageContext ctx, LivingEntity attacker, LivingEntity defender) {
        double percent = 0;
        // 56. 惨白的午夜(Pale Midnight, 头盔): 攻击伤害 +50%(无条件, 发光/易伤副作用保留链上)
        if (ctx.levels.slot(attacker, EnchantIds.PALE_MIDNIGHT, EquipmentSlot.HEAD) > 0) {
            percent += 0.50;
        }
        return percent;
    }

    public static void markPale(CompoundTag data, long now) {
        data.putLong(PALE_UNTIL, now + 600);
    }

    public static void expire(CompoundTag data, long now) {
        if (data.contains(PALE_UNTIL) && now >= data.getLong(PALE_UNTIL)) data.remove(PALE_UNTIL);
    }

    public static double incoming(CompoundTag data) {
        return data.contains(PALE_UNTIL) ? 1.3 : 1;
    }
}
