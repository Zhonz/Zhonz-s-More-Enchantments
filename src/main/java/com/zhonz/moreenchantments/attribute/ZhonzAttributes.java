package com.zhonz.moreenchantments.attribute;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import static com.zhonz.moreenchantments.ZhonzMoreEnchantments.MODID;

/**
 * 所有 LivingEntity 共用的四条伤害属性通道。
 *
 * <p>攻击方按 {@code amount × (1 + bonus_damage) × damage_multiplier + flat_damage}
 * 结算。百分比增伤按小数累加（0.2 表示 +20%），独立倍率相乘，最后加固定点数。
 * 受击方在护甲结算后乘以 {@link #INCOMING_DAMAGE}。
 */
public final class ZhonzAttributes {

    public static final DeferredRegister<Attribute> ATTRIBUTES =
            DeferredRegister.create(Registries.ATTRIBUTE, MODID);

    public static final DeferredHolder<Attribute, Attribute> BONUS_DAMAGE = ATTRIBUTES.register("bonus_damage",
            () -> new RangedAttribute("attribute." + MODID + ".bonus_damage", 0.0D, -1.0E9D, 1.0E9D)
                    .setSyncable(true));

    public static final DeferredHolder<Attribute, Attribute> DAMAGE_MULTIPLIER = ATTRIBUTES.register("damage_multiplier",
            () -> new RangedAttribute("attribute." + MODID + ".damage_multiplier", 1.0D, 0.0D, 1.0E9D)
                    .setSyncable(true));

    /** 固定点加伤通道(default 0, ADD_VALUE 绝对量): flat 绝对加伤(如 fleet_footsteps/floating_grace)。 */
    public static final DeferredHolder<Attribute, Attribute> FLAT_DAMAGE = ATTRIBUTES.register("flat_damage",
            () -> new RangedAttribute("attribute." + MODID + ".flat_damage", 0.0D, -1.0E9D, 1.0E9D)
                    .setSyncable(true));

    /**
     * 收到伤害通道(defender 侧, default 1): 最终受到伤害 = 护甲结算后伤害 × incoming_damage。
     * 易伤(&gt;1, 如燃烧黄昏火焰易伤/冬痕/先知标记)与减伤(&lt;1, 如困兽-50%/急速攀升)统一写此属性;
     * 各乘数经独立 modifier 乘积聚合(默认 1, ADD_VALUE 写 mult-1), 结算一次乘。
     */
    public static final DeferredHolder<Attribute, Attribute> INCOMING_DAMAGE = ATTRIBUTES.register("incoming_damage",
            () -> new RangedAttribute("attribute." + MODID + ".incoming_damage", 1.0D, 0.0D, 1.0E9D)
                    .setSyncable(true));

    private ZhonzAttributes() {
    }

    public static ResourceLocation bonusModifier(String enchantId) {
        return ResourceLocation.fromNamespaceAndPath(MODID, "bonus_" + enchantId);
    }

    public static ResourceLocation multModifier(String enchantId) {
        return ResourceLocation.fromNamespaceAndPath(MODID, "mult_" + enchantId);
    }
}
