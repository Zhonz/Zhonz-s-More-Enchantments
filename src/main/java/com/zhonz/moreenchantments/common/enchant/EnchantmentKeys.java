package com.zhonz.moreenchantments.common.enchant;

import com.zhonz.moreenchantments.common.CommonConstants;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.enchantment.Enchantment;

import java.util.HashMap;
import java.util.Map;

/**
 * 附魔 ResourceKey 常量(平台无关, stage2 下沉)。
 * 1.21 附魔为数据驱动: 只需 ResourceKey 引用; runtime Holder 解析
 * (需服务器 registry + 平台 hook)放在平台层 ModEnchantments(继承本类),
 * 故既有引用点(ModEnchantments.FINALE 等)零改动。
 */
public class EnchantmentKeys {

    // 只在本类初始化时登记固定键。Holder 属于当前服务器的注册表，不能跨重载缓存。
    private static final Map<String, ResourceKey<Enchantment>> BY_ID = new HashMap<>();

    private static ResourceKey<Enchantment> define(String id) {
        ResourceKey<Enchantment> key = key(id);
        if (BY_ID.putIfAbsent(id, key) != null) throw new IllegalStateException("Duplicate enchantment: " + id);
        return key;
    }

    public static ResourceKey<Enchantment> byId(String id) {
        ResourceKey<Enchantment> known = BY_ID.get(id);
        return known != null ? known : key(id);
    }

    protected static ResourceKey<Enchantment> key(String name) {
        return ResourceKey.create(Registries.ENCHANTMENT,
                ResourceLocation.fromNamespaceAndPath(CommonConstants.MODID, name));
    }

    // ===== Enchantment Resource Keys (由 ModEnchantments 键块下沉) =====
    public static final ResourceKey<Enchantment> FINALE = define(EnchantIds.FINALE);
    public static final ResourceKey<Enchantment> SCAVENGER = define(EnchantIds.SCAVENGER);
    public static final ResourceKey<Enchantment> HARVEST = define(EnchantIds.HARVEST);
    public static final ResourceKey<Enchantment> SANCTION = define(EnchantIds.SANCTION);
    public static final ResourceKey<Enchantment> DEEP_SEAS_GRACE = define(EnchantIds.DEEP_SEAS_GRACE);
    public static final ResourceKey<Enchantment> GEM_UMBRELLA = define(EnchantIds.GEM_UMBRELLA);
    public static final ResourceKey<Enchantment> CHARGER = define(EnchantIds.CHARGER);
    public static final ResourceKey<Enchantment> FISHBALL = define(EnchantIds.FISHBALL);
    public static final ResourceKey<Enchantment> LIBERATOR = define(EnchantIds.LIBERATOR);
    public static final ResourceKey<Enchantment> SUPREME_ART = define(EnchantIds.SUPREME_ART);
    public static final ResourceKey<Enchantment> MY_SEA_DOMAIN = define(EnchantIds.MY_SEA_DOMAIN);
    public static final ResourceKey<Enchantment> AREA_STRIKE = define(EnchantIds.AREA_STRIKE);
    public static final ResourceKey<Enchantment> TOUGHNESS = define(EnchantIds.TOUGHNESS);
    public static final ResourceKey<Enchantment> SELF_DOUBT = define(EnchantIds.SELF_DOUBT);
    public static final ResourceKey<Enchantment> THE_PURE = define(EnchantIds.THE_PURE);
    public static final ResourceKey<Enchantment> BLOOD_WEEP = define(EnchantIds.BLOOD_WEEP);
    public static final ResourceKey<Enchantment> GRIEVOUS_WOUND = define(EnchantIds.GRIEVOUS_WOUND);
    public static final ResourceKey<Enchantment> SHELL_STRIP = define(EnchantIds.SHELL_STRIP);
    public static final ResourceKey<Enchantment> ARMY_BREAKER = define(EnchantIds.ARMY_BREAKER);
    public static final ResourceKey<Enchantment> CRIMSON_HELLFIRE = define(EnchantIds.CRIMSON_HELLFIRE);
    public static final ResourceKey<Enchantment> EMERGENCY_RESCUE = define(EnchantIds.EMERGENCY_RESCUE);
    public static final ResourceKey<Enchantment> SUPPRESSION = define(EnchantIds.SUPPRESSION);
    public static final ResourceKey<Enchantment> PROPHETS_CALL = define(EnchantIds.PROPHETS_CALL);
    public static final ResourceKey<Enchantment> RETURN_FROM_HELL = define(EnchantIds.RETURN_FROM_HELL);
    public static final ResourceKey<Enchantment> EXPLOSIVE_DAWN = define(EnchantIds.EXPLOSIVE_DAWN);
    public static final ResourceKey<Enchantment> FOOLS_MASK = define(EnchantIds.FOOLS_MASK);
    public static final ResourceKey<Enchantment> HANG = define(EnchantIds.HANG);
    public static final ResourceKey<Enchantment> DIVINE_CURSE = define(EnchantIds.DIVINE_CURSE);
    public static final ResourceKey<Enchantment> FLEETING_GRACE = define(EnchantIds.FLEETING_GRACE);
    public static final ResourceKey<Enchantment> DIVINE_PROTECTION = define(EnchantIds.DIVINE_PROTECTION);
    public static final ResourceKey<Enchantment> FLIPPING_COIN = define(EnchantIds.FLIPPING_COIN);
    public static final ResourceKey<Enchantment> MUST_OPEN_PATH = define(EnchantIds.MUST_OPEN_PATH);
    public static final ResourceKey<Enchantment> INCOMPLETE_FOREKNOWLEDGE_EYE = define(EnchantIds.INCOMPLETE_FOREKNOWLEDGE_EYE);
    public static final ResourceKey<Enchantment> BLOOD_PATH = define(EnchantIds.BLOOD_PATH);
    public static final ResourceKey<Enchantment> SMART_TOTEM = define(EnchantIds.SMART_TOTEM);
    public static final ResourceKey<Enchantment> FLESH_SACRIFICE = define(EnchantIds.FLESH_SACRIFICE);
    public static final ResourceKey<Enchantment> BONE_BREAK = define(EnchantIds.BONE_BREAK);
    public static final ResourceKey<Enchantment> FINAL_COUNTDOWN = define(EnchantIds.FINAL_COUNTDOWN);
    public static final ResourceKey<Enchantment> ERASE_ME_ERASE_YOU = define(EnchantIds.ERASE_ME_ERASE_YOU);
    public static final ResourceKey<Enchantment> FLEET_FOOTSTEPS = define(EnchantIds.FLEET_FOOTSTEPS);
    public static final ResourceKey<Enchantment> RHYTHM = define(EnchantIds.RHYTHM);
    public static final ResourceKey<Enchantment> LONELY_NOON = define(EnchantIds.LONELY_NOON);
    public static final ResourceKey<Enchantment> BURNING_DUSK = define(EnchantIds.BURNING_DUSK);
    public static final ResourceKey<Enchantment> WEEPING_CHILD = define(EnchantIds.WEEPING_CHILD);
    public static final ResourceKey<Enchantment> APEX = define(EnchantIds.APEX);
    public static final ResourceKey<Enchantment> CORNERED_BEAST = define(EnchantIds.CORNERED_BEAST);
    public static final ResourceKey<Enchantment> VIOLENT_PULSE = define(EnchantIds.VIOLENT_PULSE);
    public static final ResourceKey<Enchantment> PATIENCE = define(EnchantIds.PATIENCE);
    public static final ResourceKey<Enchantment> CEASELESS_HUNT = define(EnchantIds.CEASELESS_HUNT);
    public static final ResourceKey<Enchantment> NEW_SUN = define(EnchantIds.NEW_SUN);
    public static final ResourceKey<Enchantment> SELF_BOUND = define(EnchantIds.SELF_BOUND);
    public static final ResourceKey<Enchantment> RAPID_ASCENT = define(EnchantIds.RAPID_ASCENT);
    public static final ResourceKey<Enchantment> ACCELERATED_FUTURE = define(EnchantIds.ACCELERATED_FUTURE);
    public static final ResourceKey<Enchantment> HALT = define(EnchantIds.HALT);
    public static final ResourceKey<Enchantment> MANIFEST = define(EnchantIds.MANIFEST);
    public static final ResourceKey<Enchantment> PALE_MIDNIGHT = define(EnchantIds.PALE_MIDNIGHT);
    public static final ResourceKey<Enchantment> SORROWFUL_RED = define(EnchantIds.SORROWFUL_RED);
    public static final ResourceKey<Enchantment> PRIMAL_SUFFERING = define(EnchantIds.PRIMAL_SUFFERING);
    public static final ResourceKey<Enchantment> ETERNAL_RETURN = define(EnchantIds.ETERNAL_RETURN);
    public static final ResourceKey<Enchantment> LUXURIOUS_HOPE = define(EnchantIds.LUXURIOUS_HOPE);
    public static final ResourceKey<Enchantment> PHOTOPHILE = define(EnchantIds.PHOTOPHILE);
    public static final ResourceKey<Enchantment> PHOTOPHOBE = define(EnchantIds.PHOTOPHOBE);
    public static final ResourceKey<Enchantment> ETIQUETTE = define(EnchantIds.ETIQUETTE);
    public static final ResourceKey<Enchantment> PERFUNCTORY = define(EnchantIds.PERFUNCTORY);
    public static final ResourceKey<Enchantment> SILENCE_IN_DEPTHS = define(EnchantIds.SILENCE_IN_DEPTHS);
    public static final ResourceKey<Enchantment> FRENZIED_BITE = define(EnchantIds.FRENZIED_BITE);
    public static final ResourceKey<Enchantment> SILENCED_HEAVENFALL = define(EnchantIds.SILENCED_HEAVENFALL);
    public static final ResourceKey<Enchantment> AUTO_MERGE = define(EnchantIds.AUTO_MERGE);
    public static final ResourceKey<Enchantment> FARMER_OVERSEER = define(EnchantIds.FARMER_OVERSEER);
    public static final ResourceKey<Enchantment> FLOWER_BED = define(EnchantIds.FLOWER_BED);
    public static final ResourceKey<Enchantment> HALO = define(EnchantIds.HALO);
    public static final ResourceKey<Enchantment> GOLD_WINE_CUP = define(EnchantIds.GOLD_WINE_CUP);
    public static final ResourceKey<Enchantment> SNOW_WOUND = define(EnchantIds.SNOW_WOUND);
    public static final ResourceKey<Enchantment> SNOW_SORROW = define(EnchantIds.SNOW_SORROW);
    public static final ResourceKey<Enchantment> UNYIELDING_FATE = define(EnchantIds.UNYIELDING_FATE);
    public static final ResourceKey<Enchantment> TITAN = define(EnchantIds.TITAN);
    public static final ResourceKey<Enchantment> KEEN_WILL = define(EnchantIds.KEEN_WILL);
    public static final ResourceKey<Enchantment> SHARPEN = define(EnchantIds.SHARPEN);
    public static final ResourceKey<Enchantment> HYPERTHYMESIA = define(EnchantIds.HYPERTHYMESIA);
    public static final ResourceKey<Enchantment> ETERNAL_STANDING = define(EnchantIds.ETERNAL_STANDING);
    public static final ResourceKey<Enchantment> CITY_SHIELD = define(EnchantIds.CITY_SHIELD);
    public static final ResourceKey<Enchantment> EYE_LAMP = define(EnchantIds.EYE_LAMP);
    public static final ResourceKey<Enchantment> SOLEMN_MOURNING = define(EnchantIds.SOLEMN_MOURNING);
    public static final ResourceKey<Enchantment> SHATTER = define(EnchantIds.SHATTER);
    public static final ResourceKey<Enchantment> SOJOURNER = define(EnchantIds.SOJOURNER);
    public static final ResourceKey<Enchantment> WAYFARER = define(EnchantIds.WAYFARER);
    public static final ResourceKey<Enchantment> THIRTY_MILLION_TURNS = define(EnchantIds.THIRTY_MILLION_TURNS);
    public static final ResourceKey<Enchantment> HEAVEN_CHAIN = define(EnchantIds.HEAVEN_CHAIN);
    public static final ResourceKey<Enchantment> MERCY_EQUAL = define(EnchantIds.MERCY_EQUAL);
    public static final ResourceKey<Enchantment> FERVENT_SINCERE_HOPE = define(EnchantIds.FERVENT_SINCERE_HOPE);
    public static final ResourceKey<Enchantment> SELFISH_CLEAR_SKY = define(EnchantIds.SELFISH_CLEAR_SKY);
}
