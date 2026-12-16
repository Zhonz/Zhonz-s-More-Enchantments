package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import dev.shadowsoffire.apothic_attributes.api.ALObjects;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getEnchantmentLevel;
import static com.zhonz.moreenchantments.event.TransientAttributes.rl;
import static com.zhonz.moreenchantments.event.TransientAttributes.setTransient;
import static net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE;

public final class PrimalSufferingEffect {
    private PrimalSufferingEffect() {}

    private static final ResourceLocation PRIMAL_ATTACK_SPEED_MODIFIER = rl("primal_attack_speed");
    private static final ResourceLocation PRIMAL_MOVE_MODIFIER = rl("primal_move");
    private static final ResourceLocation PRIMAL_MINING_MODIFIER = rl("primal_mining");
    private static final ResourceLocation PRIMAL_DRAW_MODIFIER = rl("primal_draw");

    public static void tickPrimalSuffering(Player player, CompoundTag data) {
        int level = getEnchantmentLevel(player, ModEnchantments.PRIMAL_SUFFERING);
        int last = data.getInt("zhonz_primal_last");
        if (level == last) return;
        data.putInt("zhonz_primal_last", level);
        if (level <= 0) {
            removeModifier(player, Attributes.ATTACK_SPEED, PRIMAL_ATTACK_SPEED_MODIFIER);
            removeModifier(player, Attributes.MOVEMENT_SPEED, PRIMAL_MOVE_MODIFIER);
            removeModifier(player, ALObjects.Attributes.MINING_SPEED, PRIMAL_MINING_MODIFIER);
            removeModifier(player, ALObjects.Attributes.DRAW_SPEED, PRIMAL_DRAW_MODIFIER);
            return;
        }
        applyPrimal(player, Attributes.ATTACK_SPEED, PRIMAL_ATTACK_SPEED_MODIFIER);
        applyPrimal(player, Attributes.MOVEMENT_SPEED, PRIMAL_MOVE_MODIFIER);
        applyPrimal(player, ALObjects.Attributes.MINING_SPEED, PRIMAL_MINING_MODIFIER);
        applyPrimal(player, ALObjects.Attributes.DRAW_SPEED, PRIMAL_DRAW_MODIFIER);
    }

    private static void applyPrimal(Player player, Holder<Attribute> attr, ResourceLocation id) {
        var instance = player.getAttribute(attr);
        if (instance == null) return;
        double base = instance.getBaseValue();
        double current = instance.getValue();
        double deficit = base - current;
        if (deficit > 0.01) {
            // 文档 #58(ENCHANTMENTS.md L380):「获得**被减免值 ×2** 的对应增益」—— 绝对增量:
            // 例 base 4.0 被减到 3.0, deficit=1.0 → 应得 3.0 + 1.0×2 = 5.0。
            // 原实现把 `deficit*2.0` 写成 ADD_MULTIPLIED_BASE → 4.0×(1+2.0)=12.0, 量纲错配放大 6 倍。
            setTransient(player, attr, id, deficit * 2.0, AttributeModifier.Operation.ADD_VALUE);
        } else {
            removeModifier(player, attr, id);
        }
    }

    public static void removeModifier(LivingEntity entity, Holder<Attribute> attr,
                                       ResourceLocation id) {
        var instance = entity.getAttribute(attr);
        if (instance != null) instance.removeModifier(id);
    }
}
