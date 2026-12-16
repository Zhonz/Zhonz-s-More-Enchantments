package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.common.damage.EventDamageContext;
import com.zhonz.moreenchantments.common.enchant.EnchantIds;
import com.zhonz.moreenchantments.common.storage.EntityDataStorage;
import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import com.zhonz.moreenchantments.event.IncomingDamageRules;
import net.minecraft.world.entity.LivingEntity;
import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getMainHandEnchantmentLevel;

public final class CeaselessHuntEffect {
    private CeaselessHuntEffect() {}

    public static void applyCeaselessHuntStack(LivingEntity attacker) {
        if (getMainHandEnchantmentLevel(attacker, ModEnchantments.CEASELESS_HUNT) > 0) {
            IncomingDamageRules.updateHunt(EntityDataStorage.getData(attacker), attacker.level().getGameTime());
        }
    }

    public static double bonus(EventDamageContext ctx, LivingEntity attacker, LivingEntity defender) {
        double percent = 0;
        // 49. 不停狩(Ceaseless Hunt): 连续战斗叠层, 每层伤害 +5%(叠层副作用保留平台层链函数)
        if (ctx.levels.mainHand(attacker, EnchantIds.CEASELESS_HUNT) > 0) {
            int stacks = EntityDataStorage.getData(attacker).getInt(ctx.keyCeaselessStacks);
            percent += 0.05 * stacks;
        }
        return percent;
    }
}
