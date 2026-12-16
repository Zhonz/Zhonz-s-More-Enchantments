package com.zhonz.moreenchantments.common.damage;

import com.zhonz.moreenchantments.common.CommonConstants;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageType;

/** 类型标识伤害来源，标签决定减免、元素联动和是否触发新一轮攻击。 */
public final class ModDamageTypes {
    private ModDamageTypes() {}

    public static final ResourceKey<DamageType> WEEPING_FIRE = type("weeping_fire");
    public static final ResourceKey<DamageType> FROST = type("frost");
    public static final ResourceKey<DamageType> TRUE_DAMAGE = type("true_damage");
    public static final ResourceKey<DamageType> SANCTION = type("sanction");
    public static final ResourceKey<DamageType> TITAN = type("titan");
    public static final ResourceKey<DamageType> SOLEMN_MOURNING = type("solemn_mourning");
    public static final ResourceKey<DamageType> FINAL_COUNTDOWN = type("final_countdown");

    public static final TagKey<DamageType> IS_TRUE_DAMAGE = tag("is_true_damage");
    public static final TagKey<DamageType> FIXED_DAMAGE = tag("fixed_damage");
    public static final TagKey<DamageType> SECONDARY = tag("secondary");
    public static final TagKey<DamageType> IS_FIRE = tag("is_fire");
    public static final TagKey<DamageType> IS_FROST = tag("is_frost");

    private static ResourceKey<DamageType> type(String path) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(CommonConstants.MODID, path));
    }

    private static TagKey<DamageType> tag(String path) {
        return TagKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(CommonConstants.MODID, path));
    }
}
