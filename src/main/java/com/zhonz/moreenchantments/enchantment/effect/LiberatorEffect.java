package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.common.damage.EventDamageContext;
import com.zhonz.moreenchantments.common.enchant.EnchantIds;
import com.zhonz.moreenchantments.common.storage.EntityDataStorage;
import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getMainHandEnchantmentLevel;

public final class LiberatorEffect {
    public static final String KEY_LIBERATOR_LAST_ATTACK = "zhonz_liberator_last_attack";

    private LiberatorEffect() {}

    public static void tickLiberator(Player player, CompoundTag data) {
        if (getMainHandEnchantmentLevel(player, ModEnchantments.LIBERATOR) <= 0) return;
        if (!data.contains(KEY_LIBERATOR_LAST_ATTACK)) {
            data.putLong(KEY_LIBERATOR_LAST_ATTACK, player.level().getGameTime());
        }
    }

    public static double multiplier(EventDamageContext ctx, LivingEntity attacker, LivingEntity defender) {
        double product = 1;
        // 9. 解放者(Liberator): 距上次攻击越久倍率越高 ×(0.1~20), 乘伤通道(Q1 允许 <1)
        // 需在事件内更新 last-attack 计时(原 applyLiberator 副作用), 否则连续攻击计时不重置
        int liberatorLevel = ctx.levels.mainHand(attacker, EnchantIds.LIBERATOR);
        if (liberatorLevel > 0) {
            CompoundTag data = EntityDataStorage.getData(attacker);
            long currentTick = attacker.level().getGameTime();
            long lastAttackTick = data.getLong(ctx.keyLiberatorLastAttack);
            long elapsed = data.contains(ctx.keyLiberatorLastAttack) ? currentTick - lastAttackTick : 0;
            String until = ctx.keyLiberatorLastAttack + "_until";
            String value = ctx.keyLiberatorLastAttack + "_multiplier";
            // 固定一秒窗口。窗口内每次攻击重置下次蓄力的起点，但不延长窗口。
            if (currentTick >= data.getLong(until) || !data.contains(value) || elapsed < 0) {
                double progress = Math.clamp((elapsed - 100) / 7900.0, 0.0, 1.0);
                data.putDouble(value, 0.1 + 19.9 * progress);
                data.putLong(until, currentTick + 20);
            }
            data.putLong(ctx.keyLiberatorLastAttack, currentTick);
            product *= data.getDouble(value);
        }
        return product;
    }
}
