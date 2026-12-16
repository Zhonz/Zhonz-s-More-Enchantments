package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.attribute.ZhonzAttributes;
import com.zhonz.moreenchantments.common.storage.EntityDataStorage;
import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import com.zhonz.moreenchantments.event.TimedCombatEffects;
import dev.shadowsoffire.apothic_attributes.api.ALObjects;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getEnchantmentLevel;
import static com.zhonz.moreenchantments.event.TransientAttributes.rl;
import static com.zhonz.moreenchantments.event.TransientAttributes.setTransient;
import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL;

public final class EyeLampEffect {
    private static final String LAMP = "zhonz_eye_lamp_mark_until";
    private static final ResourceLocation CRIT = rl("eye_lamp_crit_half");
    private static final ResourceLocation BONUS = rl("eye_lamp_bonus_half");
    private static final ResourceLocation MULT = rl("eye_lamp_mult_half");

    private EyeLampEffect() {}

    public static void applyEyeLampMark(LivingEntity defender, LivingIncomingDamageEvent event) {
        if (getEnchantmentLevel(defender, ModEnchantments.EYE_LAMP) <= 0) return;
        if (event.getSource().getEntity() instanceof LivingEntity attacker && attacker != defender) {
            eyeLamp(attacker);
        }
    }

    public static void eyeLamp(LivingEntity target) {
        EntityDataStorage.getEntityData(target).putLong(LAMP, target.level().getGameTime() + 60);
        setLamp(target, true);
    }

    private static void setLamp(LivingEntity target, boolean active) {
        double amount = active ? -0.5 : 0;
        setTransient(target, ALObjects.Attributes.CRIT_DAMAGE, CRIT, amount, ADD_MULTIPLIED_TOTAL);
        setTransient(target, ZhonzAttributes.BONUS_DAMAGE, BONUS, amount, ADD_MULTIPLIED_TOTAL);
        setTransient(target, ZhonzAttributes.DAMAGE_MULTIPLIER, MULT, amount, ADD_MULTIPLIED_TOTAL);
    }

    public static void tick(LivingEntity target, CompoundTag data, long now) {
        if (data.contains(LAMP)) setLamp(target, TimedCombatEffects.active(data, LAMP, now));
    }
}
