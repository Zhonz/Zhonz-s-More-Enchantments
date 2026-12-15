package com.zhonz.moreenchantments.event;

import com.zhonz.moreenchantments.attribute.ZhonzAttributes;
import com.zhonz.moreenchantments.common.CommonConstants;
import com.zhonz.moreenchantments.common.damage.EventDamageConditions;
import com.zhonz.moreenchantments.common.damage.EventDamageContext;
import com.zhonz.moreenchantments.common.damage.UnifiedDamageEngine;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

/** 1.21.1 属性读写边界。常驻聚合保留在实体上，单次命中的修饰符只在结算期间存在。 */
final class DamageSettlement {
    private static final ResourceLocation ATTACK_BASE = id("unified_mult_aggregate");
    private static final ResourceLocation INCOMING_BASE = id("incoming_tick_aggregate");
    private static final ResourceLocation ATTACK_MULT = id("event_mult_temp");
    private static final ResourceLocation ATTACK_BONUS = id("event_bonus_temp");
    private static final ResourceLocation FLAT_SANCTION = id("event_flat_sanction");
    private static final ResourceLocation FLAT_GRACE = id("event_flat_grace");
    private static final ResourceLocation FLAT_FLEET = id("event_flat_fleet");
    private static final ResourceLocation INCOMING_MULT = id("incoming_event_mult");

    private DamageSettlement() {}

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(CommonConstants.MODID, path);
    }

    static void refreshAttack(EventDamageContext context, LivingEntity attacker) {
        double product = EventDamageConditions.tickMultiplierProduct(context, attacker);
        UnifiedDamageEngine.setDamageMultiplier(attacker.getAttribute(ZhonzAttributes.DAMAGE_MULTIPLIER),
                ATTACK_BASE, product);
    }

    static void refreshIncoming(LivingEntity defender, double product) {
        UnifiedDamageEngine.setIncomingDamage(defender.getAttribute(ZhonzAttributes.INCOMING_DAMAGE),
                INCOMING_BASE, product);
    }

    // 固定加伤按命中保存，避免溅射同步重入时读到或清掉外层的加成。
    record FlatDamage(double sanction, double grace, double fleet) {
        boolean isEmpty() {
            return sanction == 0 && grace == 0 && fleet == 0;
        }
    }

    static float attack(EventDamageContext context, LivingEntity attacker, LivingEntity defender,
                        float amount, boolean snowCombo, FlatDamage flat) {
        var multiplier = attacker.getAttribute(ZhonzAttributes.DAMAGE_MULTIPLIER);
        var bonus = attacker.getAttribute(ZhonzAttributes.BONUS_DAMAGE);
        var fixed = flat.isEmpty() ? null : attacker.getAttribute(ZhonzAttributes.FLAT_DAMAGE);
        try {
            UnifiedDamageEngine.setFlatDamage(fixed, FLAT_SANCTION, flat.sanction());
            UnifiedDamageEngine.setFlatDamage(fixed, FLAT_GRACE, flat.grace());
            UnifiedDamageEngine.setFlatDamage(fixed, FLAT_FLEET, flat.fleet());
            UnifiedDamageEngine.applyEventMultiplierTemporary(multiplier, ATTACK_MULT,
                    EventDamageConditions.computeConditionalMultiplier(context, attacker, defender, snowCombo));
            UnifiedDamageEngine.applyEventBonusTemporary(bonus, ATTACK_BONUS,
                    EventDamageConditions.computeBonusPercent(context, attacker, defender));
            return UnifiedDamageEngine.settle(attacker.getName().getString(), amount,
                    attacker.getAttributeValue(ZhonzAttributes.BONUS_DAMAGE),
                    attacker.getAttributeValue(ZhonzAttributes.DAMAGE_MULTIPLIER),
                    attacker.getAttributeValue(ZhonzAttributes.FLAT_DAMAGE));
        } finally {
            UnifiedDamageEngine.clearEventMultiplierTemporary(multiplier, ATTACK_MULT);
            UnifiedDamageEngine.clearEventBonusTemporary(bonus, ATTACK_BONUS);
            if (fixed != null) {
                fixed.removeModifier(FLAT_SANCTION);
                fixed.removeModifier(FLAT_GRACE);
                fixed.removeModifier(FLAT_FLEET);
            }
        }
    }

    static float incoming(LivingEntity defender, float amount, double factor) {
        var incoming = defender.getAttribute(ZhonzAttributes.INCOMING_DAMAGE);
        try {
            UnifiedDamageEngine.applyEventMultiplierTemporary(incoming, INCOMING_MULT, factor);
            return UnifiedDamageEngine.settleIncoming(defender.getName().getString(), amount,
                    defender.getAttributeValue(ZhonzAttributes.INCOMING_DAMAGE));
        } finally {
            UnifiedDamageEngine.clearEventMultiplierTemporary(incoming, INCOMING_MULT);
        }
    }
}
