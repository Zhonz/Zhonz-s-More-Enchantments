package com.zhonz.moreenchantments.common.damage;

import com.zhonz.moreenchantments.enchantment.effect.CorneredBeastEffect;
import com.zhonz.moreenchantments.enchantment.effect.NewSunEffect;
import com.zhonz.moreenchantments.enchantment.effect.RapidAscentEffect;
import com.zhonz.moreenchantments.enchantment.effect.SorrowfulRedEffect;
import com.zhonz.moreenchantments.enchantment.effect.SupremeArtEffect;
import net.minecraft.world.entity.LivingEntity;

public final class TickBonusRules {

    private TickBonusRules() {
    }

    /** 7. 至高的艺术(主手): +20%/级。 */
    public static double supremeArt(EnchantmentLevelLookup lv, LivingEntity entity) {
        return SupremeArtEffect.supremeArt(lv, entity);
    }

    /** 50. 新太阳(护腿): +150% ×(光照/15), 0 光 = 0。 */
    public static double newSun(EnchantmentLevelLookup lv, LivingEntity entity) {
        return NewSunEffect.newSun(lv, entity);
    }

    /** 46. 困兽之斗(头盔, 生命<25%): +60%。文档/README 写"生命**低于** 25%" → 严格小于。 */
    public static double corneredBeast(EnchantmentLevelLookup lv, LivingEntity entity) {
        return CorneredBeastEffect.corneredBeast(lv, entity);
    }

    /** 52. 极速攀升(靴子): y>0 时 +y/100(y=20 → +20%)。 */
    public static double rapidAscent(EnchantmentLevelLookup lv, LivingEntity entity) {
        return RapidAscentEffect.rapidAscent(lv, entity);
    }

    /** 57. 悲伤的红(胸甲): 背包每格有物品 +10%。 */
    public static double sorrowfulRed(EnchantmentLevelLookup lv, LivingEntity entity) {
        return SorrowfulRedEffect.sorrowfulRed(lv, entity);
    }
}
