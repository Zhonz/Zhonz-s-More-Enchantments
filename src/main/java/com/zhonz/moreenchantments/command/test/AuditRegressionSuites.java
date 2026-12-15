package com.zhonz.moreenchantments.command.test;

import com.zhonz.moreenchantments.attribute.ZhonzAttributes;
import com.zhonz.moreenchantments.common.enchant.EnchantIds;
import com.zhonz.moreenchantments.common.storage.EntityDataStorage;
import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import com.zhonz.moreenchantments.event.ModEventHandlers;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.List;

/**
 * 审计发现的缺陷 → 可回归测试(round-testkit)。
 *
 * <p>这些用例断言的是<b>正确行为</b>, 因此当前会红 —— 这是刻意的:
 * 审计报告({@code graphflow-out/audit/})里的"可疑点"如果不落成测试,
 * 下次改动就没有任何东西会提醒它。用例 id 统一以 {@code defect_} 开头,
 * 修复后应转为绿, 不需要改测试。
 *
 * <p>覆盖范围说明: 这里只固化那些<b>能用运行时断言客观判定</b>的缺陷。
 * 需要构造真实客户端/真实玩家交互才能判定的(例如联机客户端 NPE、
 * 闪避后仍被秒杀、补种被当场破坏、满包吞材料)不在本套件内,
 * 仍以审计报告的静态证据为准。
 */
public final class AuditRegressionSuites {

    private AuditRegressionSuites() {
    }

    public static final String SUITE = "audit-regress";

    public static List<TestKit.Suite> all(ServerLevel level) {
        TestKit.Suite suite = new TestKit.Suite(SUITE,
                "玩家状态、减益清理、装备耐久与属性通道回归");

        // ------------------------------------------------------------------
        // 根因: 玩家存在两套互不相通的 per-entity 存储
        //   - EntityDataStorage.getData(player)      → WeakHashMap(不存档)
        //   - EntityDataStorage.getEntityData(player) → player.getPersistentData()(存档)
        //   - EntityDataStorage.getDataIfExists / hasData / removeData 只作用于 WeakHashMap
        // 生产代码里"写"与"读"分别走过这两个入口, 于是同一附魔的状态读不回来。
        // 已知受害者: fools_mask 幸运标志(写 persistentData, 读 WeakHashMap)
        //            → 幸运分支不可达, 玩家恒走 ×0.01~1 的减伤分支。
        // ------------------------------------------------------------------
        suite.addWorld("defect_player_storage_backends_must_agree",
                "[已知缺陷] 玩家的两个 per-entity 取数入口必须指向同一份数据, 否则\"写了读不回\"",
                "getData(player) 与 getEntityData(player) 返回同一份 CompoundTag",
                c -> {
                    FakePlayer player = FakePlayerFactory.getMinecraft(level);
                    player.getPersistentData().remove("zhonz_test_probe_key");
                    EntityDataStorage.removeData(player);

                    boolean sameInstance = EntityDataStorage.getData(player)
                            == EntityDataStorage.getEntityData(player);
                    c.note("getData 走 WeakHashMap, getEntityData 走 persistentData");

                    EntityDataStorage.getData(player).putBoolean("zhonz_test_probe_key", true);
                    boolean readableViaEntityData = EntityDataStorage
                            .getEntityData(player).getBoolean("zhonz_test_probe_key");
                    boolean savedWithPlayer = player.getPersistentData().getBoolean("zhonz_test_probe_key");
                    c.note("经 getData 写入后: getEntityData 读到=" + readableViaEntityData
                            + ", persistentData 里=" + savedWithPlayer);

                    c.that(sameInstance, "两个入口必须指向同一份数据");
                    c.that(readableViaEntityData, "经 getData 写入的状态必须能被 getEntityData 读到",
                            "fools_mask 等附魔正是\"写一个入口、读另一个入口\"");
                    c.that(savedWithPlayer, "经 getData 写入的玩家状态必须落在会被存档的 persistentData 里",
                            "否则每次重登都会丢失");

                    EntityDataStorage.removeData(player);
                    player.getPersistentData().remove("zhonz_test_probe_key");
                });

        // ------------------------------------------------------------------
        // 纯净(the_pure): 遍历 getActiveEffects() 的同时 removeEffect。
        // 原版 getActiveEffects() 返回 activeEffects 的 live view, 因此 >=2 个减益时
        // 会 ConcurrentModificationException, 且发生在 PlayerTick 里。
        // ------------------------------------------------------------------
        suite.addWorld("defect_the_pure_multi_debuff_must_not_crash",
                "[已知缺陷] 纯净在清除减益时不得边遍历边修改集合: 同时有 2 个减益必须在 PlayerTick 中安然通过",
                "2 个减益 + 纯净 → PlayerTickEvent.Post 不抛 ConcurrentModificationException",
                c -> {
                    FakePlayer player = FakePlayerFactory.getMinecraft(level);
                    TestWorld.stripGear(player);
                    ItemStack legs = new ItemStack(net.minecraft.world.item.Items.DIAMOND_LEGGINGS);
                    legs.enchant(ModEnchantments.getHolder(ModEnchantments.THE_PURE), 1);
                    try {
                        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 1));
                        player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 200, 1));
                        player.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200));
                        c.that(player.hasEffect(MobEffects.WEAKNESS), "穿戴前存在减益");
                        player.setItemSlot(EquipmentSlot.LEGS, legs);
                        NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(player));
                        c.that(!player.hasEffect(MobEffects.WEAKNESS) && !player.hasEffect(MobEffects.MOVEMENT_SLOWDOWN),
                                "穿上护腿后清除两种已有减益");
                        c.that(player.hasEffect(MobEffects.GLOWING), "保留中性效果");
                        c.that(!player.addEffect(new MobEffectInstance(MobEffects.POISON, 100)), "拒绝新减益");
                    } finally {
                        TestWorld.stripGear(player);
                        player.removeAllEffects();
                    }
                });

        suite.addWorld("fractional_durability",
                "单点消耗也按比例累计，鱼丸直接承接损耗", "五次消耗一点，转移十次消耗一点",
                c -> {
                    try (TestWorld world = new TestWorld(level, level.getSharedSpawnPos())) {
                        var target = world.zombie();
                        TestWorld.stripGear(target);
                        var boots = new ItemStack(net.minecraft.world.item.Items.IRON_BOOTS);
                        boots.enchant(ModEnchantments.getHolder(ModEnchantments.ETERNAL_STANDING), 1);
                        TestWorld.equip(target, EquipmentSlot.FEET, boots);
                        for (int i = 0; i < 5; i++) boots.hurtAndBreak(1, target, EquipmentSlot.FEET);
                        c.eq("永恒屹立", boots.getDamageValue(), 1);
                        var chest = new ItemStack(net.minecraft.world.item.Items.IRON_CHESTPLATE);
                        chest.enchant(ModEnchantments.getHolder(ModEnchantments.FISHBALL), 1);
                        TestWorld.equip(target, EquipmentSlot.CHEST, chest);
                        var sword = new ItemStack(net.minecraft.world.item.Items.IRON_SWORD);
                        TestWorld.mainHand(target, sword);
                        for (int i = 0; i < 10; i++) sword.hurtAndBreak(1, target, EquipmentSlot.MAINHAND);
                        c.eq("主手无损", sword.getDamageValue(), 0);
                        c.eq("鱼丸代扣", chest.getDamageValue(), 1);
                    }
                });

        suite.addWorld("toughness_actual_break",
                "坚韧限制单次耐久损耗，只在盾牌实际损坏时提供临时属性",
                "单次最多扣 49%，剩余 1 点时无加成，破损后护甲和韧性各加 20",
                c -> {
                    try (TestWorld world = new TestWorld(level, level.getSharedSpawnPos())) {
                        Zombie target = world.zombie();
                        TestWorld.stripGear(target);
                        ItemStack shield = new ItemStack(net.minecraft.world.item.Items.SHIELD);
                        shield.enchant(ModEnchantments.getHolder(ModEnchantments.TOUGHNESS), 1);
                        TestWorld.offHand(target, shield);
                        double armor = target.getAttributeValue(Attributes.ARMOR);
                        double toughness = target.getAttributeValue(Attributes.ARMOR_TOUGHNESS);
                        int max = shield.getMaxDamage();
                        shield.hurtAndBreak(max, target, EquipmentSlot.OFFHAND);
                        c.eq("单次损耗上限", shield.getDamageValue(), max * 49 / 100);
                        shield.setDamageValue(max - 2);
                        shield.hurtAndBreak(1, target, EquipmentSlot.OFFHAND);
                        c.eq("耐久剩 1 点时不提前触发", target.getAttributeValue(Attributes.ARMOR), armor, 1e-6);
                        shield.hurtAndBreak(1, target, EquipmentSlot.OFFHAND);
                        c.that(shield.isEmpty(), "盾牌已损坏");
                        c.eq("破盾护甲", target.getAttributeValue(Attributes.ARMOR), armor + 20, 1e-6);
                        c.eq("破盾韧性", target.getAttributeValue(Attributes.ARMOR_TOUGHNESS), toughness + 20, 1e-6);
                    }
                });

        suite.addWorld("tick_modifiers_reconcile",
                "属性刷新应复用未变化的修饰符，补回丢失的修饰符，并在卸装后清理",
                "至高的艺术 II 增伤 40%，测试刷新不触发神咒的耐久损耗",
                c -> {
                    FakePlayer player = FakePlayerFactory.getMinecraft(level);
                    var bonus = player.getAttribute(ZhonzAttributes.BONUS_DAMAGE);
                    c.notNull("已挂载增伤属性", bonus);
                    if (bonus == null) return;

                    var id = ZhonzAttributes.bonusModifier(EnchantIds.SUPREME_ART);
                    ItemStack tool = new ItemStack(net.minecraft.world.item.Items.IRON_SWORD);
                    tool.enchant(ModEnchantments.getHolder(ModEnchantments.SUPREME_ART), 2);
                    tool.enchant(ModEnchantments.getHolder(ModEnchantments.DIVINE_CURSE), 1);
                    ItemStack previous = player.getMainHandItem();
                    int previousTick = player.tickCount;
                    try {
                        TestWorld.mainHand(player, tool);
                        player.tickCount = 20;
                        ModEventHandlers.applyTickAttributeEffects(player);
                        var first = bonus.getModifier(id);
                        c.notNull("首次刷新写入增伤", first);
                        if (first == null) return;
                        c.eq("至高的艺术 II", first.amount(), 0.4D, 1e-6);

                        ModEventHandlers.applyTickAttributeEffects(player);
                        c.that(first == bonus.getModifier(id), "重复刷新复用同一修饰符");
                        bonus.removeModifier(id);
                        ModEventHandlers.applyTickAttributeEffects(player);
                        c.eq("装备未变时补回丢失的修饰符", bonus.getModifier(id), first);
                        c.eq("模拟刷新不损耗耐久", tool.getDamageValue(), 0);

                        TestWorld.mainHand(player, ItemStack.EMPTY);
                        ModEventHandlers.applyTickAttributeEffects(player);
                        c.that(bonus.getModifier(id) == null, "卸装清除增伤");
                    } finally {
                        player.tickCount = previousTick;
                        TestWorld.mainHand(player, previous);
                        ModEventHandlers.applyTickAttributeEffects(player);
                    }
                });

        // ------------------------------------------------------------------
        // 属性通道必须先挂到 LivingEntity, 否则所有走属性通道的附魔静默失效。
        // 这是"整族附魔"的前置条件, 值得单独断言。
        // ------------------------------------------------------------------
        suite.addWorld("attribute_channels_mounted_on_living_entities",
                "四条增伤/受击通道属性必须挂在每个 LivingEntity 上, 且默认值为 (0, 1, 0, 1)",
                "僵尸身上四个属性非空且默认值正确",
                c -> {
                    try (TestWorld world = new TestWorld(level, level.getSharedSpawnPos())) {
                        Zombie zombie = world.zombie();
                        AttributeInstance bonus = zombie.getAttribute(ZhonzAttributes.BONUS_DAMAGE);
                        AttributeInstance mult = zombie.getAttribute(ZhonzAttributes.DAMAGE_MULTIPLIER);
                        AttributeInstance flat = zombie.getAttribute(ZhonzAttributes.FLAT_DAMAGE);
                        AttributeInstance incoming = zombie.getAttribute(ZhonzAttributes.INCOMING_DAMAGE);

                        c.notNull("bonus_damage 已挂载", bonus);
                        c.notNull("damage_multiplier 已挂载", mult);
                        c.notNull("flat_damage 已挂载", flat);
                        c.notNull("incoming_damage 已挂载", incoming);

                        if (bonus != null) {
                            c.eq("bonus_damage 默认值", bonus.getValue(), 0.0D, 1.0E-9D);
                        }
                        if (mult != null) {
                            c.eq("damage_multiplier 默认值", mult.getValue(), 1.0D, 1.0E-9D);
                        }
                        if (flat != null) {
                            c.eq("flat_damage 默认值", flat.getValue(), 0.0D, 1.0E-9D);
                        }
                        if (incoming != null) {
                            c.eq("incoming_damage 默认值", incoming.getValue(), 1.0D, 1.0E-9D);
                        }
                    }
                });

        suite.addWorld("channel_ranges_clamp_hostile_values",
                "通道属性的区间必须钳住越界值: 负乘数 → 0, 负受击倍率 → 0, 超大加伤 → 上限(否则 -100% 以下的加伤会变成治疗)",
                "mult(-5)→0.0, incoming(-5)→0.0, bonus(1e12)→<=1e9",
                c -> {
                    try (TestWorld world = new TestWorld(level, level.getSharedSpawnPos())) {
                        Zombie zombie = world.zombie();
                        AttributeInstance mult = zombie.getAttribute(ZhonzAttributes.DAMAGE_MULTIPLIER);
                        AttributeInstance incoming = zombie.getAttribute(ZhonzAttributes.INCOMING_DAMAGE);
                        AttributeInstance bonus = zombie.getAttribute(ZhonzAttributes.BONUS_DAMAGE);
                        if (mult == null || incoming == null || bonus == null) {
                            c.skip("通道属性未挂载");
                            return;
                        }
                        mult.setBaseValue(-5.0D);
                        double clampedMult = mult.getValue();
                        incoming.setBaseValue(-5.0D);
                        double clampedIncoming = incoming.getValue();
                        bonus.setBaseValue(1.0E12D);
                        double clampedBonus = bonus.getValue();

                        c.note("mult(-5)=" + TestKit.fmt(clampedMult)
                                + " incoming(-5)=" + TestKit.fmt(clampedIncoming)
                                + " bonus(1e12)=" + TestKit.fmt(clampedBonus));

                        c.eq("负乘数必须钳到 0", clampedMult, 0.0D, 1.0E-9D);
                        c.eq("负受击倍率必须钳到 0", clampedIncoming, 0.0D, 1.0E-9D);
                        c.that(clampedBonus <= 1.0E9D, "加伤必须钳到上限以内",
                                "实测 " + TestKit.fmt(clampedBonus));
                    }
                });

        // ------------------------------------------------------------------
        // 未知 id 的安全性: 事件层用的是 getHolderOrThrow, 一旦 id 打错就会在伤害
        // 事件里抛异常(可能连锁到保存/踢人)。这里确认 null 安全入口可用。
        // ------------------------------------------------------------------
        suite.addWorld("holder_or_null_is_available_for_guards",
                "必须存在 null 安全的 Holder 解析入口, 供事件路径做守卫(避免 getHolderOrThrow 在事件里炸)",
                "getHolderOrNull(未知 id) == null 且 getHolderOrNull(已知 id) 非 null",
                c -> {
                    net.minecraft.resources.ResourceKey<Enchantment> unknown =
                            net.minecraft.resources.ResourceKey.create(Registries.ENCHANTMENT,
                                    net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                                            com.zhonz.moreenchantments.common.CommonConstants.MODID,
                                            "zhonz_unknown_probe"));
                    c.that(ModEnchantments.getHolderOrNull(unknown) == null, "未知 id 返回 null");
                    net.minecraft.resources.ResourceKey<Enchantment> known =
                            net.minecraft.resources.ResourceKey.create(Registries.ENCHANTMENT,
                                    net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                                            com.zhonz.moreenchantments.common.CommonConstants.MODID,
                                            EnchantIds.FINALE));
                    c.notNull("已知 id 返回非 null", ModEnchantments.getHolderOrNull(known));
                });

        suite.addWorld("sea_refresh_and_cleanup",
                "我的海疆持续刷新超过 20 秒，命中后仅移除事件倍率",
                "30 秒时 10 点伤害变 16，过期后恢复 10", c -> {
                    try (TestWorld world = new TestWorld(level, level.getSharedSpawnPos())) {
                        var target = world.cow(100);
                        var data = EntityDataStorage.getEntityData(target);
                        long now = level.getGameTime();
                        data.putLong("zhonz_my_sea_domain_start", now - 600);
                        data.putLong("zhonz_my_sea_domain_until", now + 100);
                        float before = target.getHealth();
                        target.hurt(level.damageSources().generic(), 10.0F);
                        c.eq("刷新后达到上限", before - target.getHealth(), 16.0D, 1e-4);
                        c.eq("无临时倍率残留", target.getAttributeValue(ZhonzAttributes.INCOMING_DAMAGE), 1.0D, 1e-6);
                        data.putLong("zhonz_my_sea_domain_until", now);
                        target.invulnerableTime = 0;
                        target.hurtTime = 0;
                        before = target.getHealth();
                        target.hurt(level.damageSources().generic(), 10.0F);
                        c.eq("到期后无易伤", before - target.getHealth(), 10.0D, 1e-4);
                        c.that(!data.contains("zhonz_my_sea_domain_start"), "清除过期起点");
                    }
                });

        return List.of(suite);
    }
}
