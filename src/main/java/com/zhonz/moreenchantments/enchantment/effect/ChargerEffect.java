package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.common.damage.EventDamageContext;
import com.zhonz.moreenchantments.common.enchant.EnchantIds;
import net.minecraft.world.entity.LivingEntity;

public final class ChargerEffect {
    private ChargerEffect() {}

    public static double bonus(EventDamageContext ctx, LivingEntity attacker, LivingEntity defender) {
        double percent = 0;
        // 7. 冲锋手: 速度越快伤害越高(移动速度加成 0.1 格/tick ≈ 走路基准, ×等级×0.5)
        int chargerLevel = ctx.levels.mainHand(attacker, EnchantIds.CHARGER);
        if (chargerLevel > 0) {
            double speed = attacker.getDeltaMovement().horizontalDistance() / 0.1;
            // 缺陷修复: 速度非有限(例如被别的 mod/命令塞入 NaN 向量)时加伤会变成 NaN,
            // 而 NaN 能穿透 UnifiedDamageEngine 的默认通道早返回判定 → 最终伤害 NaN。
            // 这里守卫成 0 加成, 保证规则层永不产出非有限值。
            if (Double.isFinite(speed)) {
                percent += speed * chargerLevel * 0.5;
            }
        }
        return percent;
    }
}
