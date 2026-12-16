package com.zhonz.moreenchantments.common.damage;

import com.zhonz.moreenchantments.common.enchant.EnchantIds;
import com.zhonz.moreenchantments.enchantment.effect.ArmyBreakerEffect;
import com.zhonz.moreenchantments.enchantment.effect.BloodPathEffect;
import com.zhonz.moreenchantments.enchantment.effect.BloodWeepEffect;
import com.zhonz.moreenchantments.enchantment.effect.CeaselessHuntEffect;
import com.zhonz.moreenchantments.enchantment.effect.ChargerEffect;
import com.zhonz.moreenchantments.enchantment.effect.FoolsMaskEffect;
import com.zhonz.moreenchantments.enchantment.effect.HaltEffect;
import com.zhonz.moreenchantments.enchantment.effect.LiberatorEffect;
import com.zhonz.moreenchantments.enchantment.effect.LonelyNoonEffect;
import com.zhonz.moreenchantments.enchantment.effect.MySeaDomainEffect;
import com.zhonz.moreenchantments.enchantment.effect.PaleMidnightEffect;
import com.zhonz.moreenchantments.enchantment.effect.RhythmEffect;
import com.zhonz.moreenchantments.enchantment.effect.TitanEffect;
import com.zhonz.moreenchantments.enchantment.effect.WeepingChildEffect;
import net.minecraft.world.entity.LivingEntity;

public final class EventDamageConditions {


    private EventDamageConditions() {
    }

    // ===== 事件条件型乘伤总乘积 =====

    /** 事件条件型乘伤总乘积(本事件内判定)。返回 1.0 = 无贡献。 */
    public static double computeConditionalMultiplier(EventDamageContext ctx,
                                                      LivingEntity attacker, LivingEntity defender) {
        return computeConditionalMultiplier(ctx, attacker, defender,
                ctx.levels.mainHand(attacker, EnchantIds.SNOW_WOUND) > 0
                        && ctx.levels.mainHand(attacker, EnchantIds.SNOW_SORROW) > 0);
    }

    public static double computeConditionalMultiplier(EventDamageContext ctx, LivingEntity attacker,
                                                       LivingEntity defender, boolean snowCombo) {
        double product = 1.0D;
        product *= LiberatorEffect.multiplier(ctx, attacker, defender);
        product *= FoolsMaskEffect.multiplier(ctx, attacker, defender);
        product *= LonelyNoonEffect.multiplier(ctx, attacker, defender);
        product *= WeepingChildEffect.multiplier(ctx, attacker, defender);
        product *= RhythmEffect.multiplier(ctx, attacker, defender);
        // 雪天暴伤单独由 CriticalSetEffects 维护。
        if (snowCombo) product *= 1.5D;
        return product;
    }

    // ===== 事件条件型加伤总百分比 =====

    /**
     * 事件条件型加伤总百分比(本事件内判定, 与 tick 加伤严格累加进 bonus_damage)。
     * 返回 0.0 = 无贡献。迁入项均为文档 "+X%" 加伤语义:
     * 7. 冲锋手(速度×等级×0.5)、11. 我的海疆(三叉戟 +60%)、16. 血泣(+20/30/45%)、
     * 19. 破军(目标低血 +10/20/30%)、34. 血路(同种击杀数×0.1%)、54. 止步(目标不动 +40%)、
     * 56. 惨白的午夜(+50%)、49. 不停狩(叠层 +5%/层)。
     * 自伤/标记等副作用保留在平台层链函数, 此处只累计加成部分。
     */
    public static double computeBonusPercent(EventDamageContext ctx,
                                             LivingEntity attacker, LivingEntity defender) {
        double percent = 0.0D;
        percent += ChargerEffect.bonus(ctx, attacker, defender);
        percent += MySeaDomainEffect.bonus(ctx, attacker, defender);
        percent += BloodWeepEffect.bonus(ctx, attacker, defender);
        percent += ArmyBreakerEffect.bonus(ctx, attacker, defender);
        percent += BloodPathEffect.bonus(ctx, attacker, defender);
        percent += HaltEffect.bonus(ctx, attacker, defender);
        percent += PaleMidnightEffect.bonus(ctx, attacker, defender);
        percent += CeaselessHuntEffect.bonus(ctx, attacker, defender);
        return percent;
    }

    // ===== tick 可判定的乘伤聚合 =====

    /**
     * tick/事件兜底刷新用"乘伤聚合乘积"(无条件自身状态类乘伤附魔的总乘积)。
     * 目前: bone_break(主手无条件 ×6)。事件条件型(解放者等)不在此(见
     * computeConditionalMultiplier)。返回 1.0 = 无贡献。
     */
    public static double tickMultiplierProduct(EventDamageContext ctx, LivingEntity attacker) {
        double product = 1.0D;
        // 30. 骨碎(Bone Break): 主手持该武器攻击 ×6(无条件自身状态乘伤)
        if (ctx.levels.mainHand(attacker, EnchantIds.BONE_BREAK) > 0) {
            product *= 6.0D;
        }
        return product;
    }

    // ===== 纯 MC 辅助 =====

    /** 是否"雪天/雨天"判定(任意群系下雨视作下雪)。雪的伤雪天暴击伤害加成(tick 侧)亦复用此口径。 */
    public static boolean isSnowWeather(LivingEntity entity) {
        return entity.level().isRaining();
    }

    /** 是否为精英/BOSS(泰坦判定): 龙/凋灵或带精英标记(键与 /tag 一致)。 */
    public static boolean isEliteOrBoss(LivingEntity entity, String eliteTag) {
        return TitanEffect.isEliteOrBoss(entity, eliteTag);
    }
}
