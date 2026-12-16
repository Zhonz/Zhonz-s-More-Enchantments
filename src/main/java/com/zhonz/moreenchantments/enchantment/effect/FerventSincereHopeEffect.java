package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.common.damage.EnchantSetPieces;
import com.zhonz.moreenchantments.common.enchant.EnchantIds;
import com.zhonz.moreenchantments.enchantment.EquipmentEnchantments;
import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;

import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getSlotEnchantmentLevel;

public final class FerventSincereHopeEffect {
    private FerventSincereHopeEffect() {}

    private static final int FERVENT_ABSORPTION_TICKS = 600;

    public static void onHeal(LivingHealEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide()) return;
        if (getSlotEnchantmentLevel(entity, ModEnchantments.FERVENT_SINCERE_HOPE, EquipmentSlot.CHEST) <= 0) return;

        float amount = event.getAmount();
        if (amount <= 0) return;
        float missing = entity.getMaxHealth() - entity.getHealth();
        float overflow = amount - missing;
        if (overflow <= 0) return;

        boolean setBonus = hasSetOtherPiece(entity, EnchantIds.FERVENT_SINCERE_HOPE);
        double cap = setBonus ? Double.MAX_VALUE : entity.getMaxHealth();
        double absorp = entity.getAbsorptionAmount();
        double room = cap - absorp;
        if (room > 0) {
            double gained = Math.min(overflow, room);
            double target = absorp + gained;
            // 每级提供 4 点吸收, 向上取整保证 >= target
            int amplifier = Math.max(0, (int) Math.ceil(target / 4.0) - 1);
            entity.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, FERVENT_ABSORPTION_TICKS,
                    amplifier, false, false, false));
            entity.setAbsorptionAmount((float) target);
            if (EffectSupport.LOGGER.isDebugEnabled()) {
                EffectSupport.LOGGER.debug("[FerventHope] overflow={} -> absorption={} (amplifier={}, capRemoved={})",
                        overflow, target, amplifier, setBonus);
            }
        }

        // 只有"缺失生命"那部分真正治疗; 溢出部分已转临时生命
        float heal = Math.min(amount, missing);
        event.setAmount(heal > 0 ? heal : 0.0f);
        if (heal <= 0) event.setCanceled(true);
    }

    public static boolean hasSetOtherPiece(LivingEntity entity, String selfId) {
        return EnchantSetPieces.hasOtherPiece(entity, selfId, EquipmentEnchantments::setPieceLevel);
    }
}
