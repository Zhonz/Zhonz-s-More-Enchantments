package com.zhonz.moreenchantments.command;

import com.zhonz.moreenchantments.enchantment.effect.BloodPathEffect;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.zhonz.moreenchantments.command.test.TestKit;
import com.zhonz.moreenchantments.command.test.TestRegistry;
import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import com.zhonz.moreenchantments.event.ModEventHandlers;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

public class ModTestCommands {

    private static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger("ZhonzTestCommands");

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(
                Commands.literal("zhonztest")
                        .requires(source -> source.hasPermission(2))

                        // ===== round-testkit: 统一测试装置 =====
                        // run <suite> [filter] / all [filter] / list / verbose <on|off>
                        // 这些子命令取代"靠日志肉眼比对"的烟雾测试, 输出逐条 PASS/FAIL/SKIP/ERROR
                        // 与机器可解析的 SUMMARY 行。
                        .then(Commands.literal("run")
                                .then(Commands.argument("suite", StringArgumentType.string())
                                        .executes(ModTestCommands::runSuite)
                                        .then(Commands.argument("filter", StringArgumentType.greedyString())
                                                .executes(ModTestCommands::runSuiteFiltered)
                                        )
                                )
                        )
                        .then(Commands.literal("all")
                                .executes(ModTestCommands::runAllSuites)
                                .then(Commands.argument("filter", StringArgumentType.greedyString())
                                        .executes(ModTestCommands::runAllSuitesFiltered)
                                )
                        )
                        .then(Commands.literal("list")
                                .executes(ModTestCommands::listSuites)
                        )
                        .then(Commands.literal("verbose")
                                .then(Commands.argument("mode", StringArgumentType.string())
                                        .executes(ModTestCommands::setVerbose)
                                )
                        )

                        // === 伤害测试 ===
                        .then(Commands.literal("damage")
                                .then(Commands.argument("target", EntityArgument.entity())
                                        .then(Commands.argument("amount", IntegerArgumentType.integer(1, 100))
                                                .executes(ModTestCommands::testDamage)
                                        )
                                )
                        )

                        // === 给假玩家装备武器并攻击 ===
                        .then(Commands.literal("attack")
                                .then(Commands.argument("target", EntityArgument.entity())
                                        .then(Commands.argument("enchant", ResourceLocationArgument.id())
                                                .then(Commands.argument("level", IntegerArgumentType.integer(1, 3))
                                                        .executes(ModTestCommands::testAttackWithEnchant)
                                                )
                                        )
                                )
                        )

                        // === 装备附魔盔甲 ===
                        .then(Commands.literal("equiparmor")
                                .then(Commands.argument("target", EntityArgument.entity())
                                        .then(Commands.argument("slot", StringArgumentType.string())
                                                .then(Commands.argument("enchant", ResourceLocationArgument.id())
                                                        .then(Commands.argument("level", IntegerArgumentType.integer(1, 3))
                                                                .executes(ModTestCommands::equipArmor)
                                                        )
                                                )
                                        )
                                )
                        )

                        // === 生成测试假人 ===
                        .then(Commands.literal("spawndummy")
                                .executes(ModTestCommands::spawnDummy)
                        )

                        // === 清除所有附近的假人 ===
                        .then(Commands.literal("cleardummies")
                                .executes(ModTestCommands::clearDummies)
                        )

                        // === 查看目标信息 ===
                        .then(Commands.literal("info")
                                .then(Commands.argument("target", EntityArgument.entity())
                                        .executes(ModTestCommands::getEntityInfo)
                                )
                        )

                        // === 附魔武器测试（直接给玩家）===
                        .then(Commands.literal("giveweapon")
                                .then(Commands.argument("enchant", ResourceLocationArgument.id())
                                        .then(Commands.argument("level", IntegerArgumentType.integer(1, 3))
                                                .executes(ModTestCommands::giveWeapon)
                                        )
                                )
                        )

                        // === 附魔盔甲测试 ===
                        .then(Commands.literal("givearmor")
                                .then(Commands.argument("slot", StringArgumentType.string())
                                        .then(Commands.argument("enchant", ResourceLocationArgument.id())
                                                .then(Commands.argument("level", IntegerArgumentType.integer(1, 3))
                                                        .executes(ModTestCommands::giveArmor)
                                                )
                                        )
                                )
                        )

                        // === 批量测试全部攻击类附魔 ===
                        .then(Commands.literal("testall")
                                .executes(ModTestCommands::testAll)
                        )

                        // === "于此显圣"(manifest) 四条免死路径验证 ===
                        .then(Commands.literal("manifesttest")
                                .executes(ModTestCommands::manifestTest)
                        )

                        // === 90/91 暴击五件套: 溢出治疗→临时生命 / 受治疗吃暴击 ===
                        .then(Commands.literal("settest")
                                .executes(ModTestCommands::setTest)
                        )

                        // === 收到伤害通道 incoming_damage: 受击侧减伤/易伤数值断言 ===
                        .then(Commands.literal("incomingtest")
                                .executes(ModTestCommands::incomingTest)
                        )

                        // === #59 永劫回归: 接线/主手口径/世界重建(非破坏) + live(真跑一次, 会停服) ===
                        .then(Commands.literal("eternaltest")
                                .executes(ModTestCommands::eternalTest)
                                .then(Commands.literal("live")
                                        .executes(ModTestCommands::eternalTestLive)
                                )
                        )

                        // === 血路拓成坦途 测试：给主手武器设置指定生物类型的击杀数 ===
                        .then(Commands.literal("bloodpath")
                                .then(Commands.argument("mobType", StringArgumentType.string())
                                        .then(Commands.argument("kills", IntegerArgumentType.integer(0, 1000000))
                                                .executes(ModTestCommands::setBloodPathKills)
                                        )
                                )
                        )
        );

        // === 独立命令: bloodpathtest <mobType> <kills> ===
        dispatcher.register(
                Commands.literal("bloodpathtest")
                        .requires(source -> source.hasPermission(2))
                        .then(Commands.argument("mobType", StringArgumentType.string())
                                .then(Commands.argument("kills", IntegerArgumentType.integer(0, 1000000))
                                        .executes(ModTestCommands::setBloodPathKills)
                                )
                        )
        );

        LOGGER.info("[TestCommands] Registered /zhonztest command and /bloodpathtest command");
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        register(event.getDispatcher());
    }

    // ============== Helpers ==============

    private static Item getTestWeapon(String enchantPath) {
        if (enchantPath.equals("area_strike")) {
            return Items.BOW; // 远程武器附魔
        }
        if (enchantPath.equals("explosive_dawn")) {
            return Items.CROSSBOW; // 弩附魔
        }
        if (enchantPath.equals("my_sea_domain") || enchantPath.equals("suppression")) {
            return Items.TRIDENT; // 三叉戟附魔
        }
        if (enchantPath.equals("solemn_mourning") || enchantPath.equals("heaven_chain")) {
            return Items.BOW; // 远程武器附魔
        }
        if (enchantPath.equals("thirty_million_turns")) {
            return Items.DRAGON_EGG;
        }
        if (enchantPath.equals("mercy_equal")) {
            return Items.ENCHANTED_BOOK; // 慈悲携带在附魔书上, 右键信标消耗
        }
        if (enchantPath.equals("city_shield")) {
            return Items.SHIELD; // 铸就全一城盾: 盾牌
        }
        return Items.DIAMOND_SWORD;
    }

    /**
     * 为盔甲部位附魔自动装备对应防具到 FakePlayer,便于服务器端测试。
     */
    private static void equipTestArmor(FakePlayer fakePlayer, String enchantPath) {
        EquipmentSlot slot = switch (enchantPath) {
            case "cornered_beast", "accelerated_future", "pale_midnight", "luxurious_hope", "etiquette", "halo", "photophile", "photophobe" -> EquipmentSlot.HEAD;
            case "violent_pulse", "sorrowful_red" -> EquipmentSlot.CHEST;
            case "new_sun", "self_bound" -> EquipmentSlot.LEGS;
            case "rapid_ascent", "fleet_footsteps", "flower_bed" -> EquipmentSlot.FEET;
            // 73-89 新增
            case "hyperthymesia", "unyielding_fate" -> EquipmentSlot.CHEST; // 仅需任一带附魔盔甲
            case "sojourner", "wayfarer", "eternal_standing" -> EquipmentSlot.FEET;
            default -> null;
        };
        if (slot == null) return;
        // 清理其他部位,避免测试甲累积导致多附魔同时生效
        for (EquipmentSlot s : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            fakePlayer.setItemSlot(s, ItemStack.EMPTY);
        }
        Holder<Enchantment> holder = ModEnchantments.getHolderOrNull(
                ResourceKey.create(net.minecraft.core.registries.Registries.ENCHANTMENT,
                        ResourceLocation.fromNamespaceAndPath(
                                com.zhonz.moreenchantments.common.CommonConstants.MODID, enchantPath)));
        if (holder == null) return;
        ItemStack armor = switch (slot) {
            case HEAD -> new ItemStack(Items.DIAMOND_HELMET);
            case CHEST -> new ItemStack(Items.DIAMOND_CHESTPLATE);
            case LEGS -> new ItemStack(Items.DIAMOND_LEGGINGS);
            default -> new ItemStack(Items.DIAMOND_BOOTS);
        };
        armor.enchant(holder, 1);
        fakePlayer.setItemSlot(slot, armor);
    }

    /**
     * Parse a slot name string into an {@link EquipmentSlot}.
     * Returns {@code null} if the name is not recognized.
     */
    private static EquipmentSlot parseEquipmentSlot(String slotName) {
        return switch (slotName.toLowerCase()) {
            case "head", "helmet"      -> EquipmentSlot.HEAD;
            case "chest", "chestplate", "body" -> EquipmentSlot.CHEST;
            case "legs", "leggings"    -> EquipmentSlot.LEGS;
            case "feet", "boots"       -> EquipmentSlot.FEET;
            case "offhand", "shield"  -> EquipmentSlot.OFFHAND;
            case "mainhand", "weapon"  -> EquipmentSlot.MAINHAND;
            default                    -> null;
        };
    }

    /**
     * Get the default item stack for an equipment slot (used for test equipment).
     */
    private static ItemStack defaultItemForSlot(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD    -> new ItemStack(Items.DIAMOND_HELMET);
            case CHEST   -> new ItemStack(Items.DIAMOND_CHESTPLATE);
            case LEGS    -> new ItemStack(Items.DIAMOND_LEGGINGS);
            case FEET    -> new ItemStack(Items.DIAMOND_BOOTS);
            case OFFHAND -> new ItemStack(Items.SHIELD);
            default      -> new ItemStack(Items.DIAMOND_SWORD);
        };
    }

    /**
     * Resolve an enchantment holder from the "enchant" command argument.
     * Sends a failure message and returns {@code null} if not found.
     */
    private static Holder<Enchantment> resolveEnchant(CommandContext<CommandSourceStack> context) {
        var enchantId = ResourceLocationArgument.getId(context, "enchant");
        ResourceKey<Enchantment> enchantKey = ResourceKey.create(
                net.minecraft.core.registries.Registries.ENCHANTMENT, enchantId);
        Holder<Enchantment> holder = ModEnchantments.getHolderOrNull(enchantKey);
        if (holder == null) {
            context.getSource().sendFailure(Component.literal("Enchantment not found: " + enchantId));
        }
        return holder;
    }

    // ============== 命令实现 ==============

    private static int testDamage(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Entity target = EntityArgument.getEntity(context, "target");
        int amount = IntegerArgumentType.getInteger(context, "amount");
        if (!(target instanceof LivingEntity livingTarget)) {
            context.getSource().sendFailure(Component.literal("Target must be a living entity!"));
            return 0;
        }
        livingTarget.invulnerableTime = 0;
        livingTarget.hurtTime = 0;
        float oldHealth = livingTarget.getHealth();
        // Use generic damage source to avoid any attacker-based enchantment side-effects
        // from previously-equipped weapons on the singleton FakePlayer.
        ServerLevel level = context.getSource().getLevel();
        boolean result = livingTarget.hurt(level.damageSources().generic(), (float) amount);
        float newHealth = livingTarget.getHealth();
        context.getSource().sendSuccess(() -> Component.literal(
                String.format("Damaged %s: %.1f -> %.1f (took %.1f damage, success=%b)",
                        livingTarget.getName().getString(), oldHealth, newHealth, oldHealth - newHealth, result)
        ), true);
        return 1;
    }

    private static int testAttackWithEnchant(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Entity target = EntityArgument.getEntity(context, "target");
        if (!(target instanceof LivingEntity livingTarget)) {
            context.getSource().sendFailure(Component.literal("Target must be a living entity!"));
            return 0;
        }

        var enchantId = ResourceLocationArgument.getId(context, "enchant");
        String enchantPath = enchantId.getPath();
        int level = IntegerArgumentType.getInteger(context, "level");
        Holder<Enchantment> enchantHolder = resolveEnchant(context);
        if (enchantHolder == null) return 0;

        ServerLevel levelObj = context.getSource().getLevel();
        FakePlayer fakePlayer = FakePlayerFactory.getMinecraft(levelObj);
        fakePlayer.setPos(target.getX(), target.getY(), target.getZ());

        // Clear stale enchantment-related data from the singleton FakePlayer
        // so that time-based enchantments (e.g. Liberator) start from a clean state.
        net.minecraft.nbt.CompoundTag fakeData = fakePlayer.getPersistentData();
        java.util.List<String> keysToRemove = new java.util.ArrayList<>();
        for (String key : fakeData.getAllKeys()) {
            if (key.startsWith("zhonz_")) {
                keysToRemove.add(key);
            }
        }
        for (String key : keysToRemove) {
            fakeData.remove(key);
        }
        // Also clear WeakHashMap data used by some enchantments (e.g. Liberator)
        // For Liberator, we must preserve the last-attack timestamp so that
        // consecutive test calls can measure elapsed time correctly.
        boolean hadData = com.zhonz.moreenchantments.common.storage.EntityDataStorage.hasData(fakePlayer);
        if (!enchantPath.equals("liberator")) {
            com.zhonz.moreenchantments.common.storage.EntityDataStorage.removeData(fakePlayer);
        } else {
            // Preserve liberator timestamp; clear everything else
            net.minecraft.nbt.CompoundTag edData = com.zhonz.moreenchantments.common.storage.EntityDataStorage.getData(fakePlayer);
            long lastAttack = edData.getLong("zhonz_liberator_last_attack");
            java.util.List<String> edKeys = new java.util.ArrayList<>(edData.getAllKeys());
            for (String k : edKeys) {
                if (!k.equals("zhonz_liberator_last_attack")) {
                    edData.remove(k);
                }
            }
            if (lastAttack != 0) {
                edData.putLong("zhonz_liberator_last_attack", lastAttack);
            }
        }
        LOGGER.info("[TestCommand] Cleared EntityDataStorage for FakePlayer: hadData={}, keysRemoved={}", hadData, keysToRemove.size());

        // 根据附魔类型自动选择合适的武器
        Item weaponItem = getTestWeapon(enchantPath);

        ItemStack weapon = new ItemStack(weaponItem);
        weapon.enchant(enchantHolder, level);
        fakePlayer.setItemSlot(EquipmentSlot.MAINHAND, weapon);

        // 为盔甲部位附魔自动装备对应防具(便于服务器端/无玩家测试)
        equipTestArmor(fakePlayer, enchantPath);

        // 生命条件类附魔(困兽之斗/剧烈搏动): 将假玩家生命设为 4/20(25%/50% 阈值之下)
        if (enchantPath.equals("cornered_beast") || enchantPath.equals("violent_pulse")) {
            fakePlayer.setHealth(4.0f);
        }

        // 设置假玩家的攻击伤害属性
        var attr = fakePlayer.getAttribute(Attributes.ATTACK_DAMAGE);
        if (attr != null) {
            attr.setBaseValue(8.0);
        }

        // 验证假玩家装备
        ItemStack mainHand = fakePlayer.getMainHandItem();
        LOGGER.info("[TestCommand] FakePlayer mainHand: {} (enchant level: {}, expected: {})",
                mainHand.getItem(), mainHand.getEnchantmentLevel(enchantHolder), level);

        float oldHealth = livingTarget.getHealth();
        livingTarget.invulnerableTime = 0;
        livingTarget.hurtTime = 0;

        // 直接使用 hurt() 方法造成伤害，以假玩家为伤害来源
        // 这样可以确保附魔事件正常触发，同时绕过攻击冷却
        DamageSource source = levelObj.damageSources().playerAttack(fakePlayer);
        boolean hurtResult = livingTarget.hurt(source, 8.0f);

        if (LOGGER.isDebugEnabled()) {
            LOGGER.debug("[TestCommand] Attack: enchant={} Lv{} -> target={} (source=playerAttack, baseDamage=8.0, hurtResult={})",
                    enchantId, level, livingTarget.getName().getString(), hurtResult);
        }

        float newHealth = livingTarget.getHealth();
        float actualDamage = oldHealth - newHealth;

        context.getSource().sendSuccess(() -> Component.literal(
                String.format("FakePlayer with %s Lv.%d attacked %s: %.1f -> %.1f (%.1f dmg)",
                        enchantId, level, livingTarget.getName().getString(),
                        oldHealth, newHealth, actualDamage)
        ), true);
        return 1;
    }

    private static int equipArmor(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Entity target = EntityArgument.getEntity(context, "target");
        if (!(target instanceof LivingEntity livingTarget)) {
            context.getSource().sendFailure(Component.literal("Target must be a living entity!"));
            return 0;
        }

        String slotName = StringArgumentType.getString(context, "slot");
        EquipmentSlot slot = parseEquipmentSlot(slotName);
        if (slot == null) {
            context.getSource().sendFailure(Component.literal("Unknown slot: " + slotName));
            return 0;
        }

        int level = IntegerArgumentType.getInteger(context, "level");
        Holder<Enchantment> enchantHolder = resolveEnchant(context);
        if (enchantHolder == null) return 0;

        ItemStack armorItem = defaultItemForSlot(slot);
        armorItem.enchant(enchantHolder, level);

        livingTarget.setItemSlot(slot, armorItem);
        context.getSource().sendSuccess(() -> Component.literal(
                "Equipped " + slotName + " with " + ResourceLocationArgument.getId(context, "enchant")
                        + " " + level + " on " + livingTarget.getName().getString()
        ), true);
        return 1;
    }

    private static int spawnDummy(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerLevel level = context.getSource().getLevel();
        Entity posEntity = context.getSource().getEntity();
        if (posEntity == null) {
            context.getSource().sendFailure(Component.literal("No position reference!"));
            return 0;
        }

        // 生成一个僵尸作为假人（带发光效果方便识别）
        var zombie = EntityType.ZOMBIE.spawn(level, posEntity.blockPosition().north(2), MobSpawnType.COMMAND);
        if (zombie != null) {
            zombie.setCustomName(Component.literal("测试假人"));
            zombie.setCustomNameVisible(true);
            zombie.addEffect(new MobEffectInstance(MobEffects.GLOWING, 999999, 0, false, false));
            zombie.setPersistenceRequired();
            context.getSource().sendSuccess(() -> Component.literal(
                    "Spawned test dummy at " + zombie.blockPosition()
            ), true);
            return 1;
        }
        context.getSource().sendFailure(Component.literal("Failed to spawn dummy"));
        return 0;
    }

    private static int clearDummies(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerLevel level = context.getSource().getLevel();
        Entity sourceEntity = context.getSource().getEntity();
        if (sourceEntity == null) return 0;

        int count = 0;
        for (var entity : level.getEntitiesOfClass(LivingEntity.class, sourceEntity.getBoundingBox().inflate(30))) {
            if (entity.getType() == EntityType.ZOMBIE && entity.hasCustomName()
                    && entity.getCustomName().getString().contains("测试假人")) {
                entity.discard();
                count++;
            }
        }
        final int finalCount = count;
        context.getSource().sendSuccess(() -> Component.literal("Cleared " + finalCount + " dummies"), true);
        return count;
    }

    private static int getEntityInfo(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        Entity target = EntityArgument.getEntity(context, "target");
        if (!(target instanceof LivingEntity livingTarget)) {
            context.getSource().sendFailure(Component.literal("Target must be a living entity!"));
            return 0;
        }
        StringBuilder sb = new StringBuilder();
        sb.append("=== ").append(livingTarget.getName().getString()).append(" ===\n");
        sb.append("Health: ").append(String.format("%.1f / %.1f\n", livingTarget.getHealth(), livingTarget.getMaxHealth()));
        sb.append("Armor: ").append(livingTarget.getArmorValue()).append("\n");

        // 检查装备
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = livingTarget.getItemBySlot(slot);
            if (!stack.isEmpty()) {
                sb.append(slot.name()).append(": ").append(stack.getItem());
                if (stack.isEnchanted()) {
                    sb.append(" [enchanted]");
                }
                if (stack.getDamageValue() > 0) {
                    sb.append(" (dur: ").append(stack.getMaxDamage() - stack.getDamageValue())
                            .append("/").append(stack.getMaxDamage()).append(")");
                }
                sb.append("\n");
            }
        }

        context.getSource().sendSuccess(() -> Component.literal(sb.toString()), true);
        return 1;
    }

    private static int giveWeapon(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        var enchantId = ResourceLocationArgument.getId(context, "enchant");
        int level = IntegerArgumentType.getInteger(context, "level");
        Holder<Enchantment> enchantHolder = resolveEnchant(context);
        if (enchantHolder == null) return 0;

        // 按附魔自动选择载体(与 testall 的 getTestWeapon 一致): 三千万转→龙蛋、
        // 慈悲→附魔书、铸就全一城盾→盾牌、远程附魔→弓/弩/三叉戟、其余→钻石剑。
        ItemStack weapon = new ItemStack(getTestWeapon(enchantId.getPath()));
        if (weapon.is(Items.ENCHANTED_BOOK)) {
            // 附魔书走 stored_enchantments(与创造模式附魔书一致), 而非直接附魔
            ItemEnchantments.Mutable mut = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
            mut.set(enchantHolder, level);
            weapon.set(DataComponents.STORED_ENCHANTMENTS, mut.toImmutable());
        } else {
            weapon.enchant(enchantHolder, level);
        }
        // 载体名必须在 add() 之前取: Inventory.add 会把来源栈搬进背包并清空它
        final Item givenItem = weapon.getItem();
        player.getInventory().add(weapon);

        context.getSource().sendSuccess(() -> Component.literal(
                "Gave " + enchantId + " " + level + " " + givenItem + " to " + player.getName().getString()
        ), true);
        return 1;
    }

    private static int giveArmor(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        String slotName = StringArgumentType.getString(context, "slot");
        var enchantId = ResourceLocationArgument.getId(context, "enchant");
        int level = IntegerArgumentType.getInteger(context, "level");

        EquipmentSlot slot = parseEquipmentSlot(slotName);
        if (slot == null) {
            context.getSource().sendFailure(Component.literal("Unknown slot: " + slotName));
            return 0;
        }

        Holder<Enchantment> enchantHolder = resolveEnchant(context);
        if (enchantHolder == null) return 0;

        ItemStack armorItem = defaultItemForSlot(slot);
        armorItem.enchant(enchantHolder, level);
        player.setItemSlot(slot, armorItem);

        context.getSource().sendSuccess(() -> Component.literal(
                "Equipped " + slotName + " with " + enchantId + " " + level + " on " + player.getName().getString()
        ), true);
        return 1;
    }

    // ============== 批量测试 ==============

    /** 攻击类可测附魔(武器/护甲/条件类)。死亡/格挡/背包类附魔需客户端验证。 */
    private static final String[] TEST_ENCHANTS = {
            "finale", "harvest", "sanction", "charger", "liberator", "supreme_art", "my_sea_domain",
            "area_strike", "self_doubt", "blood_weep", "shell_strip", "army_breaker", "suppression",
            "explosive_dawn", "fools_mask", "flipping_coin", "grievous_wound", "blood_path", "bone_break",
            "final_countdown", "erase_me_erase_you", "fleet_footsteps", "rhythm", "lonely_noon",
            "burning_dusk", "weeping_child", "apex", "cornered_beast", "violent_pulse", "ceaseless_hunt",
            "new_sun", "self_bound", "rapid_ascent", "accelerated_future", "divine_curse",
            // 54-72 攻击/属性类
            "halt", "pale_midnight", "sorrowful_red", "primal_suffering", "luxurious_hope", "etiquette",
            "perfunctory", "silence_in_depths", "frenzied_bite", "silenced_heavenfall", "gold_wine_cup",
            // 73-89 新设计(近战/护甲类可测)
            "snow_wound", "snow_sorrow", "unyielding_fate", "titan", "keen_will", "sharpen",
            "hyperthymesia", "eternal_standing", "eye_lamp", "shatter", "sojourner", "wayfarer",
            // 90-91 暴击五件套(受治疗侧, 攻击数值不变; 详细断言见 /zhonztest settest)
            "fervent_sincere_hope", "selfish_clear_sky",
            // 其余(盾/远程/功能性): 只验证数据注册不报错
            "city_shield", "solemn_mourning", "heaven_chain", "thirty_million_turns", "mercy_equal"
    };

    private static LivingEntity spawnTestDummy(ServerLevel level) {
        var dummy = EntityType.COW.spawn(level, new net.minecraft.core.BlockPos(10, 100, 10), MobSpawnType.COMMAND);
        if (dummy == null) return null;
        var maxHp = dummy.getAttribute(Attributes.MAX_HEALTH);
        if (maxHp != null) {
            maxHp.setBaseValue(100000.0);
        }
        dummy.setHealth(100000.0f);
        dummy.setPersistenceRequired();
        return dummy;
    }

    private static int testAll(CommandContext<CommandSourceStack> context) {
        ServerLevel level = context.getSource().getLevel();
        FakePlayer fakePlayer = FakePlayerFactory.getMinecraft(level);
        LivingEntity dummy = spawnTestDummy(level);
        if (dummy == null) {
            context.getSource().sendFailure(Component.literal("Failed to spawn test dummy"));
            return 0;
        }

        int tested = 0;
        int failed = 0;
        for (String path : TEST_ENCHANTS) {
            try {
                if (!dummy.isAlive()) {
                    dummy = spawnTestDummy(level);
                    if (dummy == null) break;
                }
                dummy.setHealth(100000.0f);
                dummy.invulnerableTime = 0;
                dummy.hurtTime = 0;
                // 重置目标环境状态, 避免燃烧易伤/冬痕/火焰跨轮污染(EntityDataStorage 是独立存储)
                dummy.setRemainingFireTicks(0);
                com.zhonz.moreenchantments.common.storage.EntityDataStorage.removeData(dummy);
                dummy.getPersistentData().remove("zhonz_winter_mark_until");
                // 清空 FakePlayer 残留盔甲/叠层, 避免 unyielding_fate 等跨轮生效
                for (EquipmentSlot s : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                    fakePlayer.setItemSlot(s, ItemStack.EMPTY);
                }
                getFakeData(fakePlayer).remove("zhonz_keen_stacks");
                getFakeData(fakePlayer).remove("zhonz_shatter_stacks");
                com.zhonz.moreenchantments.common.storage.EntityDataStorage.removeData(fakePlayer);

                // 装备武器
                Holder<Enchantment> holder = ModEnchantments.getHolderOrNull(
                        ResourceKey.create(net.minecraft.core.registries.Registries.ENCHANTMENT,
                                ResourceLocation.fromNamespaceAndPath(
                                        com.zhonz.moreenchantments.common.CommonConstants.MODID, path)));
                if (holder == null) {
                    LOGGER.error("[TestAll] {} NOT FOUND", path);
                    failed++;
                    continue;
                }
                ItemStack weapon = new ItemStack(getTestWeapon(path));
                weapon.enchant(holder, 1);
                fakePlayer.setItemSlot(EquipmentSlot.MAINHAND, weapon);
                equipTestArmor(fakePlayer, path);

                // 条件类附魔准备
                if (path.equals("cornered_beast") || path.equals("violent_pulse")) {
                    fakePlayer.setHealth(4.0f); // 生命 < 25%/< 50%
                }
                if (path.equals("lonely_noon") || path.equals("burning_dusk") || path.equals("weeping_child")) {
                    dummy.setRemainingFireTicks(10000); // 点燃目标
                }
                if (path.equals("harvest") || path.equals("army_breaker")) {
                    dummy.setHealth(100000.0f * 0.15f); // 目标低血
                }
                if (path.equals("blood_path")) {
                    setBloodPathKillsOn(fakePlayer, 100); // 100 击杀 +10%
                }
                if (path.equals("rhythm")) {
                    // 预置记录间隔,使本次攻击直接命中节奏判定
                    getFakeData(fakePlayer).putLong("zhonz_rhythm_last_attack", level.getGameTime() - 40);
                    getFakeData(fakePlayer).putLong("zhonz_rhythm_recorded_interval", 40);
                }
                if (path.equals("keen_will")) {
                    // 预置 1 层锐意, 验证武器基础攻击 +1
                    getFakeData(fakePlayer).putInt("zhonz_keen_stacks", 1);
                    getFakeData(fakePlayer).putLong("zhonz_keen_last_tick", level.getGameTime());
                }

                // 应用 tick 属性类附魔(顶点/自缚者/加速的未来/目不能追/神咒等)
                com.zhonz.moreenchantments.event.ModEventHandlers.applyTickAttributeEffects(fakePlayer);

                fakePlayer.setPos(dummy.getX(), dummy.getY(), dummy.getZ());
                var attr = fakePlayer.getAttribute(Attributes.ATTACK_DAMAGE);
                if (attr != null) attr.setBaseValue(8.0);
                float base = (float) fakePlayer.getAttributeValue(Attributes.ATTACK_DAMAGE);

                float before = dummy.getHealth();
                dummy.invulnerableTime = 0;
                // 群体打击/爆裂黎明是"投射物落点"效果: 必须用真实投射物伤害源(否则手持近战不触发)
                DamageSource damageSource;
                if (path.equals("area_strike") || path.equals("explosive_dawn")) {
                    var arrow = net.minecraft.world.entity.EntityType.ARROW.create(level);
                    if (arrow != null) {
                        arrow.setOwner(fakePlayer);
                        arrow.setPos(dummy.getX(), dummy.getY(), dummy.getZ());
                        level.addFreshEntity(arrow);
                        damageSource = level.damageSources().arrow(arrow, fakePlayer);
                    } else {
                        damageSource = level.damageSources().playerAttack(fakePlayer);
                    }
                } else {
                    damageSource = level.damageSources().playerAttack(fakePlayer);
                }
                boolean r = dummy.hurt(damageSource, base);
                float after = dummy.getHealth();
                LOGGER.info("[TestAll] {} => dmg={} (base={}, died={}, hurt={})",
                        path, String.format("%.2f", before - after), String.format("%.2f", base),
                        !dummy.isAlive(), r);
                tested++;
            } catch (Exception e) {
                LOGGER.error("[TestAll] {} EXCEPTION: {}", path, e.toString());
                failed++;
                if (!dummy.isAlive()) dummy = spawnTestDummy(level);
            }
        }

        if (dummy != null) dummy.discard();
        final int testedFinal = tested;
        final int failedFinal = failed;
        context.getSource().sendSuccess(() -> Component.literal(
                "TestAll finished: tested=" + testedFinal + ", failed=" + failedFinal), true);
        return tested;
    }

    // ===================================================================
    // "于此显圣"(manifest) 四条免死路径验证
    // ===================================================================

    /** 判定阈值: manifest 给自身的是抗性提升 V(amplifier 4); 神护自己只给 II(amplifier 1), 不会误判。 */
    private static final int MANIFEST_RESISTANCE_AMPLIFIER = 4;

    /** 抗性提升等级(amplifier), 无该效果返回 -1。 */
    private static int resistanceAmplifier(LivingEntity entity) {
        MobEffectInstance inst = entity.getEffect(MobEffects.DAMAGE_RESISTANCE);
        return inst == null ? -1 : inst.getAmplifier();
    }

    /** 移动缓慢等级(amplifier), 无该效果返回 -1。 */
    private static int slowdownAmplifier(LivingEntity entity) {
        MobEffectInstance inst = entity.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
        return inst == null ? -1 : inst.getAmplifier();
    }

    /**
     * 把测试僵尸重置成"干净受害者": 清空装备/背包/效果/持久数据。
     * 注意: FakePlayer 不会被 hurt() 伤害(hurt 直接返回 false), 无法走死亡管线,
     * 所以免死路径的验证一律用真实生物(僵尸)。
     */
    private static void resetVictim(LivingEntity victim) {
        for (EquipmentSlot s : EquipmentSlot.values()) {
            victim.setItemSlot(s, ItemStack.EMPTY);
        }
        victim.removeAllEffects();
        victim.invulnerableTime = 0;
        victim.hurtTime = 0;
        victim.setRemainingFireTicks(0);
        victim.setAbsorptionAmount(0.0f);
        victim.setHealth(victim.getMaxHealth());
        com.zhonz.moreenchantments.common.storage.EntityDataStorage.removeData(victim);
        net.minecraft.nbt.CompoundTag data = victim.getPersistentData();
        for (String key : new java.util.ArrayList<>(data.getAllKeys())) {
            if (key.startsWith("zhonz_")) data.remove(key);
        }
    }

    /** 带指定附魔的物品(自动选择合适载体)。 */
    private static ItemStack withEnchant(String enchantPath, Holder<Enchantment> holder) {
        ItemStack stack = new ItemStack(getTestWeapon(enchantPath));
        if (holder != null) stack.enchant(holder, 1);
        return stack;
    }

    /** 在指定位置生成一只静止的观察用僵尸(作为"周围生物"被显圣定身)。 */
    private static LivingEntity spawnWitness(ServerLevel level, double x, double y, double z) {
        LivingEntity witness = EntityType.ZOMBIE.create(level);
        if (witness == null) return null;
        witness.moveTo(x, y, z, 0.0f, 0.0f);
        witness.setInvulnerable(true);
        if (witness instanceof net.minecraft.world.entity.Mob mob) {
            mob.setNoAi(true);
            mob.setPersistenceRequired();
        }
        level.addFreshEntity(witness);
        return witness;
    }

    /**
     * 验证「于此显圣」的四条免死路径都能触发(用真实僵尸走完整死亡管线):
     * <ol>
     *   <li>{@code vanilla} —— 主手不死图腾(走原版 checkTotemDeathProtection, 由 ManifestTotemMixin 钩住)</li>
     *   <li>{@code smart_totem} —— 智能图腾(胸甲附魔 + 背包内的该附魔图腾被消耗)</li>
     *   <li>{@code return_from_hell} —— 靴子附魔, 主手/副手持该附魔图腾</li>
     *   <li>{@code divine_protection} —— 盔甲附魔, 主手/副手持该附魔图腾</li>
     * </ol>
     * 另含两项反例, 证明"必须带「于此显圣」": {@code negative_plain_totem}(普通图腾不触发)、
     * {@code negative_no_totem}(无图腾被杀, 确认击杀本身有效)。
     * 断言: 免死路径 = 存活 + 自身抗性提升 V(amplifier 4) + 旁 2 格僵尸定身(移动缓慢 XI);
     * 反例 = 预期结果(普通图腾存活但无显圣 / 无图腾直接死亡)。
     */
    private static int manifestTest(CommandContext<CommandSourceStack> context) {
        ServerLevel level = context.getSource().getLevel();
        // 固定高台: 远离出生点堆积的实体, 保证普通僵尸(未被 setInvulnerable)确实是"干净"的受害者
        double x = 0.5, y = 200.0, z = 0.5;

        Holder<Enchantment> manifestHolder = ModEnchantments.getHolderOrNull(
                ResourceKey.create(net.minecraft.core.registries.Registries.ENCHANTMENT,
                        ResourceLocation.fromNamespaceAndPath(
                                com.zhonz.moreenchantments.common.CommonConstants.MODID, "manifest")));
        if (manifestHolder == null) {
            context.getSource().sendFailure(Component.literal("[ManifestTest] manifest 附魔未找到"));
            return 0;
        }
        // 「于此显圣」附在不死图腾上(1.21 附魔是数据组件, 图腾可以带)
        java.util.function.Supplier<ItemStack> manifestTotem = () -> {
            ItemStack t = new ItemStack(Items.TOTEM_OF_UNDYING);
            t.enchant(manifestHolder, 1);
            return t;
        };

        String[] paths = {"vanilla", "return_from_hell", "divine_protection",
                          "negative_plain_totem", "negative_no_totem"};
        java.util.List<String> lines = new java.util.ArrayList<>();
        lines.add("SKIP smart_totem: 智能图腾分支仅对 Player 生效(僵尸无背包), 需真实玩家验证");
        int passed = 0;

        for (String path : paths) {
            // 观察用僵尸(被显圣定身的那只), 免死路径需要它作为"周围生物"
            LivingEntity witness = spawnWitness(level, x + 2.0, y, z);
            if (witness == null) {
                lines.add(path + ": SKIP (僵尸创建失败)");
                continue;
            }

            // 受害者: 另一只僵尸(真实生物才走死亡管线)
            LivingEntity victim = EntityType.ZOMBIE.create(level);
            if (victim == null) {
                witness.discard();
                lines.add(path + ": SKIP (受害者创建失败)");
                continue;
            }
            victim.moveTo(x, y, z, 0.0f, 0.0f);
            if (victim instanceof net.minecraft.world.entity.Mob mob) {
                mob.setNoAi(true);
                mob.setPersistenceRequired();
            }
            level.addFreshEntity(victim);
            resetVictim(victim);

            switch (path) {
                // 原版路径: 主手不死图腾 -> checkTotemDeathProtection -> mixin 钩 RETURN 触发显圣
                case "vanilla" -> victim.setItemSlot(EquipmentSlot.MAINHAND, manifestTotem.get());
                // 智能图腾路径: 胸甲附魔 + 背包内的该附魔图腾(手上不放, 否则先走原版路径)。
                // 该分支要求 Player(僵尸没有背包), 因此不在本命令覆盖范围内, 见顶部 SKIP 说明。
                // 自地狱中归来: 靴子附魔, 副手持该附魔图腾(主手必须空, 否则被原版图腾路径先接管)
                case "return_from_hell" -> {
                    victim.setItemSlot(EquipmentSlot.FEET,
                            withEnchant("return_from_hell", ModEnchantments.getHolder(ModEnchantments.RETURN_FROM_HELL)));
                    victim.setItemSlot(EquipmentSlot.OFFHAND, manifestTotem.get());
                }
                // 神护: 头盔附魔, 副手持该附魔图腾
                case "divine_protection" -> {
                    victim.setItemSlot(EquipmentSlot.HEAD,
                            withEnchant("divine_protection", ModEnchantments.getHolder(ModEnchantments.DIVINE_PROTECTION)));
                    victim.setItemSlot(EquipmentSlot.OFFHAND, manifestTotem.get());
                }
                // 反例 1: 普通图腾(不带「于此显圣」) -> 应该免死, 但不该有显圣
                case "negative_plain_totem" -> victim.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.TOTEM_OF_UNDYING));
                // 反例 2: 什么都不带 -> 应该直接死亡(证明"致死"这件事本身有效, 前面的存活不是假象)
                case "negative_no_totem" -> { }
                default -> { }
            }

            // 致死伤害: 必须用普通伤害源。注意不能用 kill() —— 它内部用 damageSources().genericKill(),
            // 该伤害带 BYPASSES_INVULNERABILITY 标签, 而 checkTotemDeathProtection 对这类伤害直接
            // 返回 false(原版语义: 图腾挡不住 /kill), 会让图腾路径出现假失败。
            victim.hurt(level.damageSources().generic(), 1000.0f);

            boolean alive = victim.isAlive();
            boolean selfBuff = resistanceAmplifier(victim) == MANIFEST_RESISTANCE_AMPLIFIER;
            boolean witnessStunned = slowdownAmplifier(witness) >= 10;

            boolean ok;
            String expect;
            if (path.startsWith("negative_")) {
                ok = path.equals("negative_plain_totem")
                        ? (alive && !selfBuff && !witnessStunned)   // 免死但不显圣
                        : (!alive);                                  // 无免死 -> 死亡
                expect = path.equals("negative_plain_totem") ? "免死但无显圣" : "直接死亡";
            } else {
                ok = alive && selfBuff && witnessStunned;
                expect = "免死+显圣(抗性V/定身)";
            }
            if (ok) passed++;

            String detail = String.format("存活=%b 自身抗性V=%b(%d) 旁观定身=%b(%d)",
                    alive, selfBuff, resistanceAmplifier(victim), witnessStunned, slowdownAmplifier(witness));
            lines.add((ok ? "PASS " : "FAIL ") + path + ": " + detail + " [期望: " + expect + "]");
            LOGGER.info("[ManifestTest] {} => {} (期望 {})", path, detail, expect);

            victim.discard();
            witness.discard();
        }

        final int passedFinal = passed;
        final String report = "ManifestTest: cases=" + paths.length + " passed=" + passedFinal
                + "\n  " + String.join("\n  ", lines);
        context.getSource().sendSuccess(() -> Component.literal(report), true);
        return passedFinal;
    }

    // ===================================================================
    // 90/91 暴击五件套: 溢出治疗→临时生命 / 受治疗吃暴击
    // ===================================================================

    /**
     * 验证 #90 热烈诚挚希望 与 #91 自私澄澈天光:
     * <ol>
     *   <li>{@code fervent_cap} —— 胸甲带 #90, 满血治疗 40 → 临时生命按"最大生命 100%"上限截断(=20)</li>
     *   <li>{@code fervent_nocap} —— 胸甲带 #90 + 头盔带其他套装附魔 → 取消上限, 40 全部转为临时生命</li>
     *   <li>{@code selfish_heal} —— 胸甲带 #91 且暴击率=1、暴击伤害=2 → 治疗量 ×(1+1×2)</li>
     *   <li>{@code selfish_none} —— 不穿 #91 → 治疗量不放大(反例)</li>
     * </ol>
     * 用 FakePlayer(可穿戴, 且 heal 会走 LivingHealEvent/Apothic 的 HEALING_RECEIVED 缩放)。
     */
    private static int setTest(CommandContext<CommandSourceStack> context) {
        ServerLevel level = context.getSource().getLevel();
        FakePlayer player = FakePlayerFactory.getMinecraft(level);
        java.util.List<String> lines = new java.util.ArrayList<>();
        int passed = 0;

        Holder<Enchantment> fervent = ModEnchantments.getHolderOrNull(ModEnchantments.FERVENT_SINCERE_HOPE);
        Holder<Enchantment> selfish = ModEnchantments.getHolderOrNull(ModEnchantments.SELFISH_CLEAR_SKY);
        Holder<Enchantment> silence = ModEnchantments.getHolderOrNull(ModEnchantments.SILENCE_IN_DEPTHS);
        if (fervent == null || selfish == null || silence == null) {
            context.getSource().sendFailure(Component.literal("[SetTest] 附魔未注册(fervent/selfish/silence)"));
            return 0;
        }

        // ---------- 1/2: #90 溢出治疗(用真实僵尸: FakePlayer 不支持吸收值) ----------
        boolean capOk = runFerventCase(level, fervent, silence, false);
        boolean nocapOk = runFerventCase(level, fervent, silence, true);
        lines.add((capOk ? "PASS " : "FAIL ") + "fervent_cap: 满血治疗40 → 临时生命=20(最大生命100%上限)");
        lines.add((nocapOk ? "PASS " : "FAIL ") + "fervent_nocap: 头盔带其他套装附魔 → 临时生命=40(上限取消)");
        if (capOk) passed++;
        if (nocapOk) passed++;

        // ---------- 3/4: #91 受治疗吃暴击 ----------
        double healedWith = healWithSelfish(player, selfish, level, true);
        double healedWithout = healWithSelfish(player, selfish, level, false);
        // 期望: 暴击率1 × 暴击伤害2 → 治疗量 ×(1+2) = 3 倍
        boolean selfishOk = Math.abs(healedWith - 3.0 * 4.0) < 0.05;
        boolean negativeOk = Math.abs(healedWithout - 4.0) < 0.05;
        lines.add((selfishOk ? "PASS " : "FAIL ") + String.format(
                "selfish_heal: 暴击1.0/暴伤2.0 时治疗4 → %.2f(期望 12.00)", healedWith));
        lines.add((negativeOk ? "PASS " : "FAIL ") + String.format(
                "selfish_none: 不穿#91 时治疗4 → %.2f(期望 4.00)", healedWithout));
        if (selfishOk) passed++;
        if (negativeOk) passed++;

        final int passedFinal = passed;
        final String report = "SetTest: cases=4 passed=" + passedFinal + "\n  " + String.join("\n  ", lines);
        context.getSource().sendSuccess(() -> Component.literal(report), true);
        return passedFinal;
    }

    /**
     * #90 单个场景(真实僵尸): 满血时治疗 40 → 溢出部分转临时生命。
     * withAlly=true 时额外戴一件其他套装附魔(头盔)验证"取消上限"。
     * 注: 必须用真实实体 —— FakePlayer 的 setAbsorptionAmount 不生效(读回恒为 0)。
     */
    private static boolean runFerventCase(ServerLevel level, Holder<Enchantment> fervent,
                                          Holder<Enchantment> ally, boolean withAlly) {
        LivingEntity victim = EntityType.ZOMBIE.create(level);
        if (victim == null) return false;
        victim.moveTo(0.5, 200.0, 0.5, 0.0f, 0.0f);
        if (victim instanceof net.minecraft.world.entity.Mob mob) {
            mob.setNoAi(true);
            mob.setPersistenceRequired();
        }
        level.addFreshEntity(victim);
        resetVictim(victim);
        victim.setAbsorptionAmount(0.0f);
        victim.setHealth(victim.getMaxHealth());

        ItemStack chest = new ItemStack(Items.DIAMOND_CHESTPLATE);
        chest.enchant(fervent, 1);
        victim.setItemSlot(EquipmentSlot.CHEST, chest);
        if (withAlly) {
            ItemStack helmet = new ItemStack(Items.DIAMOND_HELMET);
            helmet.enchant(ally, 1);
            victim.setItemSlot(EquipmentSlot.HEAD, helmet);
        }

        float maxHp = victim.getMaxHealth();
        victim.heal(40.0f);
        double absorption = victim.getAbsorptionAmount();
        double expected = withAlly ? 40.0 : maxHp;
        LOGGER.info("[SetTest] fervent withAlly={} -> absorption={} (maxHp={}, expected={})",
                withAlly, absorption, maxHp, expected);
        victim.discard();
        return Math.abs(absorption - expected) < 0.05;
    }

    /** #91 场景: 返回"从半血治疗 4 点"实际生效的治疗量。 */
    private static double healWithSelfish(FakePlayer player, Holder<Enchantment> selfish,
                                          ServerLevel level, boolean withEnchant) {
        for (EquipmentSlot s : EquipmentSlot.values()) player.setItemSlot(s, ItemStack.EMPTY);
        com.zhonz.moreenchantments.common.storage.EntityDataStorage.removeData(player);
        player.setAbsorptionAmount(0.0f);

        if (withEnchant) {
            ItemStack chest = new ItemStack(Items.DIAMOND_CHESTPLATE);
            chest.enchant(selfish, 1);
            player.setItemSlot(EquipmentSlot.CHEST, chest);
        }
        // 固定暴击参数: 暴击率 1.0(100%)、暴击伤害 2.0 → 期望治疗 ×(1 + 1×2) = 3
        var critChance = player.getAttribute(dev.shadowsoffire.apothic_attributes.api.ALObjects.Attributes.CRIT_CHANCE);
        var critDamage = player.getAttribute(dev.shadowsoffire.apothic_attributes.api.ALObjects.Attributes.CRIT_DAMAGE);
        if (critChance != null) critChance.setBaseValue(1.0);
        if (critDamage != null) critDamage.setBaseValue(2.0);

        // 刷新 91 的 HEALING_RECEIVED 修饰(该逻辑平时由玩家 tick 驱动)
        ModEventHandlers.applyTickAttributeEffects(player);

        player.setHealth(5.0f);
        player.heal(4.0f);
        double healed = player.getHealth() - 5.0f;
        double cv = critChance == null ? -1 : player.getAttributeValue(dev.shadowsoffire.apothic_attributes.api.ALObjects.Attributes.CRIT_CHANCE);
        double dv = critDamage == null ? -1 : player.getAttributeValue(dev.shadowsoffire.apothic_attributes.api.ALObjects.Attributes.CRIT_DAMAGE);
        double hr = player.getAttributeValue(dev.shadowsoffire.apothic_attributes.api.ALObjects.Attributes.HEALING_RECEIVED);
        LOGGER.info("[SetTest] selfish withEnchant={} -> healed={} (crit={}, critDmg={}, healingReceived={})",
                withEnchant, healed, cv, dv, hr);
        return healed;
    }

    private static net.minecraft.nbt.CompoundTag getFakeData(FakePlayer fakePlayer) {
        return fakePlayer.getPersistentData();
    }

    private static void setBloodPathKillsOn(FakePlayer fakePlayer, int kills) {
        ItemStack weapon = fakePlayer.getMainHandItem();
        if (weapon.isEmpty()) return;
        CustomData.update(DataComponents.CUSTOM_DATA, weapon, root -> {
            net.minecraft.nbt.CompoundTag killsTag = new net.minecraft.nbt.CompoundTag();
            killsTag.putInt("minecraft:cow", kills);
            root.put("zhonz_blood_path_kills", killsTag);
        });
    }

    private static int setBloodPathKills(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        ServerPlayer player = context.getSource().getPlayerOrException();
        String mobType = StringArgumentType.getString(context, "mobType");
        int kills = IntegerArgumentType.getInteger(context, "kills");

        ItemStack weapon = player.getMainHandItem();
        if (weapon.isEmpty()) {
            context.getSource().sendFailure(Component.literal("You must hold a weapon in your main hand!"));
            return 0;
        }

        // 如果mobType不含冒号，自动补全 minecraft: 前缀
        String mobKey = mobType.contains(":") ? mobType : "minecraft:" + mobType;

        if (weapon.getEnchantmentLevel(ModEnchantments.getHolder(ModEnchantments.BLOOD_PATH)) <= 0) {
            // 如果武器没有血路附魔，自动加上
            weapon.enchant(ModEnchantments.getHolder(ModEnchantments.BLOOD_PATH), 1);
        }

        // 设置击杀计数
        CustomData.update(DataComponents.CUSTOM_DATA, weapon, root -> {
            final String BLOOD_PATH_TAG = "zhonz_blood_path_kills";
            CompoundTag killsTag;
            if (root.contains(BLOOD_PATH_TAG, CompoundTag.TAG_COMPOUND)) {
                killsTag = root.getCompound(BLOOD_PATH_TAG);
            } else {
                killsTag = new CompoundTag();
                root.put(BLOOD_PATH_TAG, killsTag);
            }
            killsTag.putInt(mobKey, kills);
        });

        int actualCount = BloodPathEffect.getBloodPathKillCount(weapon, mobKey);
        float bonusPct = actualCount * 0.1f;
        final String finalMobKey = mobKey;
        context.getSource().sendSuccess(() -> Component.literal(
                String.format("Set Blood Path kills for %s: %d (%.1f%% damage bonus). Weapon: %s",
                        finalMobKey, actualCount, bonusPct, weapon.getItem())
        ), true);
        return 1;
    }

    // ===================================================================
    // 收到伤害通道 incoming_damage 回归(testall 全为攻击侧, 受击侧此前无自动化覆盖)
    // ===================================================================

    /**
     * 收到伤害通道 {@code incoming_damage} 回归测试: 断言"最终受到伤害 = 护甲后伤害 × incoming_damage"。
     *
     * <p>语义(用户口径, 见 MIGRATION_PLAN / SESSION_STATE): 受击侧减伤(&lt;1)与易伤(&gt;1)统一聚合到
     * {@code incoming_damage} 属性, 在所有保护附魔与护甲结算之后乘一次。本测试用真实僵尸(不能用
     * FakePlayer —— hurt() 直接返回 false), 固定最大生命 100 便于读差值, 用
     * {@code damageSources().generic()} 施加 40 点伤害。
     *
     * <p>四个用例(因子挂在头盔/靴子, 同一只僵尸即可覆盖各状态)。伤害基准取目标
     * 最大生命的 20%(随实体实际最大生命自适应, 保证受击后存活):
     * <ol>
     *   <li>{@code baseline} —— 无附魔, 满血: 基准 ×1.0(反例, 证明通道默认为 1)</li>
     *   <li>{@code luxurious_full} —— 奢侈的希望(#60)满血: 基准 ×1.5</li>
     *   <li>{@code cornered_low} —— 困兽之斗(#46)生命 &le; 25%: 基准 ×0.5</li>
     *   <li>{@code product_low} —— 困兽之斗 + 极速攀升(#52, y&lt;0 且 y&gt;-20): 严格乘积
     *       0.5 × 1.5 = 0.75(验证聚合是乘积而非加和: 加和会得 1.0 → 与 baseline 同值)。
     *       注: 不能用"困兽+奢侈"配对 —— 奢侈仅满血生效, 与困兽的低血条件互斥(不会同时成立)。</li>
     * </ol>
     */
    private static int incomingTest(CommandContext<CommandSourceStack> context) {
        ServerLevel level = context.getSource().getLevel();

        Holder<Enchantment> luxurious = ModEnchantments.getHolderOrNull(ModEnchantments.LUXURIOUS_HOPE);
        Holder<Enchantment> cornered = ModEnchantments.getHolderOrNull(ModEnchantments.CORNERED_BEAST);
        Holder<Enchantment> rapid = ModEnchantments.getHolderOrNull(ModEnchantments.RAPID_ASCENT);
        if (luxurious == null || cornered == null || rapid == null) {
            context.getSource().sendFailure(Component.literal(
                    "[IncomingTest] 附魔未注册(luxurious_hope/cornered_beast/rapid_ascent)"));
            return 0;
        }

        java.util.List<String> lines = new java.util.ArrayList<>();
        int passed = 0;

        // 1. baseline: 无任何附魔, 满血
        String r1 = runIncomingCase(level, null, null, false, 1.0f, 1.0f);
        boolean ok1 = r1 == null;
        lines.add((ok1 ? "PASS " : "FAIL ") + "baseline: 无附魔满血 → 期望 ×1.00" + (ok1 ? "" : ", " + r1));
        if (ok1) passed++;

        // 2. luxurious_hope 满血: ×1.5
        String r2 = runIncomingCase(level, luxurious, null, false, 1.5f, 1.5f);
        boolean ok2 = r2 == null;
        lines.add((ok2 ? "PASS " : "FAIL ") + "luxurious_full: 满血 → 期望 ×1.50" + (ok2 ? "" : ", " + r2));
        if (ok2) passed++;

        // 3. cornered_beast 低血(≤25%): ×0.5(困兽之斗判定在头盔槽 → 传 helmet 而非 feet)
        String r3 = runIncomingCase(level, cornered, null, true, 0.5f, 0.5f);
        boolean ok3 = r3 == null;
        lines.add((ok3 ? "PASS " : "FAIL ") + "cornered_low: 低血 → 期望 ×0.50" + (ok3 ? "" : ", " + r3));
        if (ok3) passed++;

        // 4. 困兽之斗(头盔, 低血 ×0.5) + 极速攀升(靴子, y=-5 → ×0.95): 严格乘积 0.475
        //    用 -5.0 而非贴近 0 的值: 极速攀升的因子是 ×(1 + y/100), y=-0.5 时只有 ×0.995,
        //    几乎测不出"乘积"语义; y=-5 给出 ×0.95, 且仍在安全高度(不会碰到地形/矿洞)
        String r4 = runIncomingCase(level, cornered, rapid, true, 0.475f, 0.475f, -5.0);
        boolean ok4 = r4 == null;
        lines.add((ok4 ? "PASS " : "FAIL ")
                + String.format("product_low: 困兽×0.50 + 极速攀升(y=-5)×0.95 → 期望 ×%.3f(乘积, 非加和 1.45)",
                        0.475f)
                + (ok4 ? "" : ", " + r4));
        if (ok4) passed++;

        // 5/6. #75 唯有命运: 护甲穿着时"生命不低于 1"(受击侧保命)。此前只在客户端手测过,
        //      testall 覆盖的是攻击侧(×6 真伤), 受击侧保命从未进自动化。
        Holder<Enchantment> unyielding = ModEnchantments.getHolderOrNull(ModEnchantments.UNYIELDING_FATE);
        if (unyielding == null) {
            lines.add("FAIL unyielding_survive: unyielding_fate 未注册");
        } else {
            String r5 = runUnyieldingFateCase(level, unyielding, true);
            boolean ok5 = r5 == null;
            lines.add((ok5 ? "PASS " : "FAIL ")
                    + "unyielding_survive: 胸甲带唯有命运 · 吃 10× 最大生命伤害 → 存活且生命≥1"
                    + (ok5 ? "" : ", " + r5));
            if (ok5) passed++;

            String r6 = runUnyieldingFateCase(level, unyielding, false);
            boolean ok6 = r6 == null;
            lines.add((ok6 ? "PASS " : "FAIL ")
                    + "unyielding_negative: 同款胸甲不带该附魔 → 同样伤害直接死亡(反例)"
                    + (ok6 ? "" : ", " + r6));
            if (ok6) passed++;
        }

        final int passedFinal = passed;
        final String report = "IncomingTest: cases=6 passed=" + passedFinal
                + "\n  " + String.join("\n  ", lines);
        context.getSource().sendSuccess(() -> Component.literal(report), true);
        return passedFinal;
    }

    /**
     * #75 唯有命运 受击侧: 胸甲带该附魔时, 致命伤害只能把生命打到 1(不会死)。
     *
     * @param withEnchant true = 胸甲带附魔(应存活); false = 同款胸甲(反例, 应死亡)
     * @return {@code null} = 符合预期, 否则返回失败描述
     */
    private static String runUnyieldingFateCase(ServerLevel level, Holder<Enchantment> unyielding,
                                                boolean withEnchant) {
        double x = 0.5, y = 200.0, z = 0.5;
        LivingEntity victim = EntityType.ZOMBIE.create(level);
        if (victim == null) return "僵尸创建失败";
        victim.moveTo(x, y, z, 0.0f, 0.0f);
        if (victim instanceof net.minecraft.world.entity.Mob mob) {
            mob.setNoAi(true);
            mob.setPersistenceRequired();
        }
        level.addFreshEntity(victim);
        resetVictim(victim);   // 注意: 会清空装备, 所以附魔胸甲必须在它之后穿

        ItemStack chest = new ItemStack(Items.NETHERITE_CHESTPLATE);
        if (withEnchant) chest.enchant(unyielding, 1);
        victim.setItemSlot(EquipmentSlot.CHEST, chest);

        victim.invulnerableTime = 0;
        victim.hurtTime = 0;
        float dmg = victim.getMaxHealth() * 10.0f;
        victim.hurt(level.damageSources().generic(), dmg);

        boolean alive = victim.isAlive();
        float hp = victim.getHealth();
        victim.discard();
        LOGGER.info("[IncomingTest] unyielding_fate withEnchant={} dmg={} alive={} hp={}",
                withEnchant, dmg, alive, hp);

        if (withEnchant) {
            if (!alive) return String.format("被击杀(伤害 %.1f)", dmg);
            if (hp < 1.0f) return String.format("存活但生命=%.2f < 1.0", hp);
            return null;
        }
        return alive ? String.format("反例竟然存活(hp=%.2f, 伤害 %.1f)", hp, dmg) : null;
    }

    /**
     * 单个 incoming 用例。返回 {@code null} = 通过, 否则返回失败描述。     *
     * <p><b>为什么会自己算 base</b>: 用例受击后必须存活, 否则断言无意义(死亡时血量被夹到 0,
     * 差值恰好等于剩余血量, 会伪装成"通过")。僵尸真实最大生命受多方影响(属性修饰/难度/生成规则),
     * 因此这里<b>读回真实最大生命</b>, 以它的 20% 作为伤害基准, 保证扣血后必有余量:
     * <ul>
     *   <li>满血用例: 起始 = 最大生命, 扣 20% ×因子</li>
     *   <li>低血用例: 起始 = 最大生命 × 20%(≤25% 满足困兽之斗条件), 扣 20% ×因子(最坏 ×1.5 = 30%)</li>
     * </ul>
     *
     * <p>断言口径: 实际扣血 = "设定生命 − 剩余生命"(而非事件返回值), 以覆盖护甲/吸收等中间环节。
     */
    private static String runIncomingCase(ServerLevel level, Holder<Enchantment> helmet,
                                          Holder<Enchantment> feet, boolean lowHealth,
                                          float factor, float expectedFactor) {
        // 默认最高空层(远离地形/流体): 与 y 无关的用例一律用这个位置
        return runIncomingCase(level, helmet, feet, lowHealth, factor, expectedFactor, 200.0);
    }

    private static String runIncomingCase(ServerLevel level, Holder<Enchantment> helmet,
                                          Holder<Enchantment> feet, boolean lowHealth,
                                          float factor, float expectedFactor, double y) {
        LivingEntity victim = EntityType.ZOMBIE.create(level);
        if (victim == null) return "僵尸创建失败";
        victim.moveTo(0.5, y, 0.5, 0.0f, 0.0f);
        if (victim instanceof net.minecraft.world.entity.Mob mob) {
            mob.setNoAi(true);
            mob.setPersistenceRequired();
            mob.setCanPickUpLoot(false);
        }
        level.addFreshEntity(victim);

        resetVictim(victim);
        float maxHp = victim.getMaxHealth();
        if (maxHp <= 0.0f) { victim.discard(); return "最大生命异常: " + maxHp; }
        // 伤害基准 = 最大生命 20%(低血用例起始也是 20%, 最坏 ×1.5 = 扣 30% → 必存活)
        float base = maxHp * 0.20f;
        float expected = base * expectedFactor;
        float startHealth = lowHealth ? maxHp * 0.20f : maxHp;
        victim.setHealth(startHealth);

        if (helmet != null) {
            ItemStack h = new ItemStack(Items.DIAMOND_HELMET);
            h.enchant(helmet, 1);
            victim.setItemSlot(EquipmentSlot.HEAD, h);
        }
        if (feet != null) {
            ItemStack b = new ItemStack(Items.DIAMOND_BOOTS);
            b.enchant(feet, 1);
            victim.setItemSlot(EquipmentSlot.FEET, b);
        }

        // 位置就位(极速攀升需要 y<0): 直接设定坐标, 不依赖地形/坠落
        victim.teleportTo(0.5, y, 0.5);
        victim.setDeltaMovement(0.0, 0.0, 0.0);

        // 前置条件: 受害者必须存活且生命比例符合用例意图, 否则断言无意义(直接报错而非静默失败)
        if (!victim.isAlive()) { victim.discard(); return "受害者就位前已死亡"; }
        float preHealth = victim.getHealth();
        LOGGER.info("[IncomingTest] pre: y={} x={} z={} health={}/{} lowHealth={} helmet={} feet={}",
                victim.getY(), victim.getX(), victim.getZ(), preHealth, maxHp, lowHealth,
                helmet != null, feet != null);
        if (lowHealth && preHealth > maxHp * 0.25f) {
            victim.discard();
            return String.format("前置条件不满足: 低血用例生命 %.2f > 25%%(%.2f)", preHealth, maxHp * 0.25f);
        }
        if (!lowHealth && preHealth < maxHp - 0.5f) {
            victim.discard();
            return String.format("前置条件不满足: 满血用例生命 %.2f != 最大 %.2f", preHealth, maxHp);
        }

        victim.invulnerableTime = 0;
        victim.hurtTime = 0;
        victim.setRemainingFireTicks(0);
        victim.hurt(level.damageSources().generic(), base);
        float after = victim.getHealth();
        float dealt = preHealth - after;
        double incomingAttr = victim.getAttributeValue(
                com.zhonz.moreenchantments.attribute.ZhonzAttributes.INCOMING_DAMAGE);
        LOGGER.info("[IncomingTest] y={} maxHp={} base={} lowHealth={} before={} after={} dealt={} expected={} incomingAttr={}",
                y, maxHp, base, lowHealth, preHealth, after, dealt, expected, incomingAttr);
        victim.discard();

        if (after <= 0.0f) {
            return String.format("目标被击杀(maxHp=%.1f base=%.2f, 实际扣血 %.2f, 期望 %.2f)",
                    maxHp, base, dealt, expected);
        }
        if (Math.abs(dealt - expected) > 0.05f) {
            return String.format("实际扣血 %.2f, 期望 %.2f (base=%.2f, incoming=%.4f, y=%.1f)",
                    dealt, expected, base, incomingAttr, y);
        }
        return null;
    }

    // ===================================================================
    // #59 "永劫回归"(eternal_return): 接线 / 主手口径 / 世界重建
    // ===================================================================

    /**
     * 「永劫回归」非破坏性测试 —— 覆盖"右键真的会命中这段代码"以及"重建世界保留什么"。
     *
     * <ol>
     *   <li>{@code enchant_totem} —— 图腾+该附魔 = 正例(判定正半侧); 附魔等级能被读到</li>
     *   <li>{@code wiring_mainhand} —— 打开 dry-run, 用 FakePlayer 主手图腾调
     *       {@code stack.use(...)}(右键服务端走的就是这条), 断言返回 {@code CONSUME}
     *       且 helper 命中 dry-run → <b>证明 mixin 注入点与附魔门都通</b></li>
     *   <li>{@code negative_plain_totem} —— 普通图腾: 不命中(反例, 防"没附魔也生效")</li>
     *   <li>{@code negative_offhand} —— 图腾只在副手: 不命中(文档口径是"<b>主手</b>持有")</li>
     *   <li>{@code reset_keeps_playerdata} —— 在临时目录造一个完整世界目录, 跑真正的
     *       {@link com.zhonz.moreenchantments.common.eternal.EternalReturnHelper#resetWorld}:
     *       断言 region/entities/poi/data/DIM1/DIM-1 被删, playerdata/level.dat/advancements/stats
     *       被保留且内容逐字节不变</li>
     *   <li>{@code flag_roundtrip} —— 写待重置标记 → {@code applyPendingReset} 消费:
     *       断言世界被重建、标记被销、保留份仍在(即"下次启动执行"的整条链路)</li>
     *   <li>{@code thirty_million_gives_book} / {@code thirty_million_requires_egg} ——
     *       #87 三千万转(唯一正途获取"永劫回归"): 下界之星右键**附魔龙蛋**给书, 并消耗星与龙蛋;
     *       右键普通方块不给书(反例)</li>
     * </ol>
     *
     * <p>真实停服/踢人不在本命令内跑 —— 那会毁掉测试世界。用 {@code /zhonztest eternaltest live}。
     */
    private static int eternalTest(CommandContext<CommandSourceStack> context) {
        ServerLevel level = context.getSource().getLevel();
        Holder<Enchantment> eternal = ModEnchantments.getHolderOrNull(ModEnchantments.ETERNAL_RETURN);
        if (eternal == null) {
            context.getSource().sendFailure(Component.literal("[EternalTest] eternal_return 附魔未注册"));
            return 0;
        }

        java.util.List<String> lines = new java.util.ArrayList<>();
        int passed = 0;
        FakePlayer fp = FakePlayerFactory.getMinecraft(level);

        // ---------- 1. 附魔载体判定 ----------
        ItemStack enchantedTotem = eternalTotem(eternal);
        boolean ok1 = enchantedTotem.is(Items.TOTEM_OF_UNDYING)
                && enchantedTotem.getEnchantmentLevel(eternal) == 1;
        lines.add((ok1 ? "PASS " : "FAIL ") + "enchant_totem: 图腾可承载 eternal_return, 等级=1");
        if (ok1) passed++;

        // ---------- 2/3/4. 真实 use() 路径(含 mixin 注入点) ----------
        try {
            com.zhonz.moreenchantments.common.eternal.EternalReturnHelper.dryRun = true;

            // 2. 主手带附魔图腾 → 应命中
            com.zhonz.moreenchantments.common.eternal.EternalReturnHelper.lastDryRunFired = false;
            fp.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, enchantedTotem);
            net.minecraft.world.InteractionResultHolder<ItemStack> r2 =
                    fp.getMainHandItem().use(level, fp,
                            net.minecraft.world.InteractionHand.MAIN_HAND);
            boolean ok2 = com.zhonz.moreenchantments.common.eternal.EternalReturnHelper.lastDryRunFired
                    && r2.getResult() == net.minecraft.world.InteractionResult.CONSUME;
            lines.add((ok2 ? "PASS " : "FAIL ")
                    + "wiring_mainhand: 主手附魔图腾 use() → 命中并 CONSUME(实际 " + r2.getResult() + ", 命中="
                    + com.zhonz.moreenchantments.common.eternal.EternalReturnHelper.lastDryRunFired + ")");
            if (ok2) passed++;
            String detail2 = com.zhonz.moreenchantments.common.eternal.EternalReturnHelper.lastDryRunDetail;

            // 3. 普通图腾(反例)
            com.zhonz.moreenchantments.common.eternal.EternalReturnHelper.lastDryRunFired = false;
            fp.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(Items.TOTEM_OF_UNDYING));
            net.minecraft.world.InteractionResultHolder<ItemStack> r3 =
                    fp.getMainHandItem().use(level, fp, net.minecraft.world.InteractionHand.MAIN_HAND);
            boolean ok3 = !com.zhonz.moreenchantments.common.eternal.EternalReturnHelper.lastDryRunFired
                    && r3.getResult() != net.minecraft.world.InteractionResult.CONSUME;
            lines.add((ok3 ? "PASS " : "FAIL ")
                    + "negative_plain_totem: 普通图腾不触发(实际 " + r3.getResult() + ")");
            if (ok3) passed++;

            // 4. 只在副手(反例: 文档要求主手)
            com.zhonz.moreenchantments.common.eternal.EternalReturnHelper.lastDryRunFired = false;
            fp.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            fp.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, eternalTotem(eternal));
            net.minecraft.world.InteractionResultHolder<ItemStack> r4 =
                    fp.getOffhandItem().use(level, fp, net.minecraft.world.InteractionHand.OFF_HAND);
            boolean ok4 = !com.zhonz.moreenchantments.common.eternal.EternalReturnHelper.lastDryRunFired
                    && r4.getResult() != net.minecraft.world.InteractionResult.CONSUME;
            lines.add((ok4 ? "PASS " : "FAIL ")
                    + "negative_offhand: 副手图腾不触发(实际 " + r4.getResult() + ")");
            if (ok4) passed++;
        } finally {
            com.zhonz.moreenchantments.common.eternal.EternalReturnHelper.dryRun = false;
            com.zhonz.moreenchantments.common.eternal.EternalReturnHelper.lastDryRunFired = false;
            fp.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            fp.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, ItemStack.EMPTY);
        }

        // ---------- 5. 世界重建: 该删的删、该留的留 ----------
        java.io.File gameDir = net.neoforged.fml.loading.FMLPaths.GAMEDIR.get().toFile();
        java.io.File tmpRoot = new java.io.File(gameDir, "zhonz_eternal_test_tmp");
        deleteTree(tmpRoot);
        java.io.File tmpWorld = new java.io.File(tmpRoot, "world");
        java.io.File tmpGameDir = new java.io.File(tmpRoot, "gamedir");
        try {
            buildSyntheticWorld(tmpWorld);
            com.zhonz.moreenchantments.common.eternal.EternalReturnHelper.ResetReport rep =
                    com.zhonz.moreenchantments.common.eternal.EternalReturnHelper.resetWorld(tmpWorld);
            String problem = checkResetResult(tmpWorld, rep);
            boolean ok5 = problem == null;
            lines.add((ok5 ? "PASS " : "FAIL ") + "reset_keeps_playerdata: " + (ok5 ? rep.summary() : problem));
            if (ok5) passed++;

            // ---------- 6. 标记往返 + applyPendingReset 整条链路 ----------
            buildSyntheticWorld(tmpWorld);
            com.zhonz.moreenchantments.common.eternal.EternalReturnHelper.writePendingFlag(
                    tmpGameDir, tmpWorld, 123456789L);
            boolean flagSeen = com.zhonz.moreenchantments.common.eternal.EternalReturnHelper
                    .hasPendingReset(tmpGameDir);
            java.io.File readBack = com.zhonz.moreenchantments.common.eternal.EternalReturnHelper
                    .pendingWorldRoot(tmpGameDir);
            long seedRead = com.zhonz.moreenchantments.common.eternal.EternalReturnHelper
                    .pendingSeed(tmpGameDir);
            boolean applied = com.zhonz.moreenchantments.common.eternal.EternalReturnHelper
                    .applyPendingReset(tmpGameDir);
            boolean flagGone = !com.zhonz.moreenchantments.common.eternal.EternalReturnHelper
                    .hasPendingReset(tmpGameDir);
            boolean terrainGone = !new java.io.File(tmpWorld, "region").exists()
                    && !new java.io.File(tmpWorld, "DIM-1").exists();
            boolean dataKept = new java.io.File(tmpWorld, "playerdata/aaaa-bbbb.dat").isFile()
                    && new java.io.File(tmpWorld, "level.dat").isFile();
            String problem6 = null;
            if (!flagSeen) problem6 = "标记写入后读不到";
            else if (readBack == null || !readBack.getAbsolutePath().equals(tmpWorld.getAbsolutePath())) {
                problem6 = "标记里回读的世界路径不对: " + readBack;
            } else if (seedRead != 123456789L) {
                problem6 = "标记里回读的种子不对: " + seedRead;
            } else if (!applied) problem6 = "applyPendingReset 未执行";
            else if (!flagGone) problem6 = "重置成功后标记未销";
            else if (!terrainGone) problem6 = "applyPendingReset 没有清掉地形目录";
            else if (!dataKept) problem6 = "applyPendingReset 之后玩家数据/level.dat 丢了";
            boolean ok6 = problem6 == null;
            lines.add((ok6 ? "PASS " : "FAIL ") + "flag_roundtrip: 写标记→启动时重建→销标记"
                    + (ok6 ? "(路径/种子/保留份均一致)" : ", " + problem6));
            if (ok6) passed++;
        } catch (Exception e) {
            lines.add("FAIL reset/flag 用例异常: " + e);
            LOGGER.error("[EternalTest] reset/flag 异常", e);
        } finally {
            deleteTree(tmpRoot);
        }

        // ---------- 7/8. 唯一正途获取:#87 三千万转(下界之星右键已放置的龙蛋 → 永劫回归书) ----------
        Holder<Enchantment> turns = ModEnchantments.getHolderOrNull(ModEnchantments.THIRTY_MILLION_TURNS);
        if (turns == null) {
            lines.add("FAIL thirty_million: 三千万转(thirty_million_turns)未注册");
        } else {
            boolean ok7 = thirtyMillionCase(level, fp, turns, eternal, true);
            lines.add((ok7 ? "PASS " : "FAIL ")
                    + "thirty_million_gives_book: 下界之星右键附魔龙蛋 → 获得永劫回归附魔书(星与龙蛋都被消耗)");
            if (ok7) passed++;
            boolean ok8 = thirtyMillionCase(level, fp, turns, eternal, false);
            lines.add((ok8 ? "PASS " : "FAIL ")
                    + "thirty_million_requires_egg: 同样持星右键未附魔龙蛋 → 不给书(反例)");
            if (ok8) passed++;
        }

        final int passedFinal = passed;
        final String report = "EternalTest: cases=8 passed=" + passedFinal
                + "\n  " + String.join("\n  ", lines);
        context.getSource().sendSuccess(() -> Component.literal(report), true);
        LOGGER.info("[EternalTest] {}", report.replace("\n", " | "));
        return passedFinal;
    }

    /**
     * #87 三千万转 → #59 永劫回归书。
     *
     * @param onEgg true = 目标方块是龙蛋(应给书); false = 普通方块(反例, 不该给书)
     * @return 是否符合预期
     */
    private static boolean thirtyMillionCase(ServerLevel level, FakePlayer fp,
                                             Holder<Enchantment> turns, Holder<Enchantment> eternal,
                                             boolean onEgg) {
        double x = 0.5, y = 200.0, z = 0.5;
        net.minecraft.core.BlockPos pos = net.minecraft.core.BlockPos.containing(x, y, z);
        level.setBlockAndUpdate(pos, (onEgg ? com.zhonz.moreenchantments.ZhonzMoreEnchantments.ENCHANTED_EGG.get()
                : net.minecraft.world.level.block.Blocks.DRAGON_EGG).defaultBlockState());

        fp.getInventory().clearContent();
        ItemStack star = new ItemStack(Items.NETHER_STAR);

        fp.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, star);

        net.minecraft.world.phys.BlockHitResult hit = new net.minecraft.world.phys.BlockHitResult(
                net.minecraft.world.phys.Vec3.atCenterOf(pos), net.minecraft.core.Direction.UP, pos, false);
        net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock event =
                new net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.RightClickBlock(
                        fp, net.minecraft.world.InteractionHand.MAIN_HAND, pos, hit);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(event);

        boolean gotBook = false;
        for (int i = 0; i < fp.getInventory().getContainerSize(); i++) {
            ItemStack s = fp.getInventory().getItem(i);
            if (s.is(Items.ENCHANTED_BOOK) && s.getOrDefault(net.minecraft.core.component.DataComponents.STORED_ENCHANTMENTS, net.minecraft.world.item.enchantment.ItemEnchantments.EMPTY).getLevel(eternal) > 0) {
                gotBook = true;
                break;
            }
        }
        boolean starConsumed = fp.getMainHandItem().isEmpty();
        boolean eggRemoved = level.getBlockState(pos).isAir();
        LOGGER.info("[EternalTest] thirty_million onEgg={} gotBook={} canceled={} starConsumed={} eggRemoved={}",
                onEgg, gotBook, event.isCanceled(), starConsumed, eggRemoved);

        fp.getInventory().clearContent();
        fp.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        level.removeBlock(pos, false);

        // 2026-09 口径变更(用户确认): 成功产出附魔书后, **下界之星与被右键的附魔龙蛋都被消耗**;
        // 反例(普通方块)下不该给书, 也不该消耗任何材料。
        return onEgg
                ? (gotBook && starConsumed && eggRemoved && event.isCanceled())
                : (!gotBook && !starConsumed && !event.isCanceled());
    }

    /**
     * #59 端到端实跑: 让 FakePlayer 主手拿着附魔图腾真的 {@code use()} 一次 ——
     * 于是标记被写下、玩家被踢(本测试无真人连接)、服务器停服。
     * <b>下一次启动时</b>世界会被重建(保留背包/经验), 需在服务端侧核对日志与世界目录。
     */
    private static int eternalTestLive(CommandContext<CommandSourceStack> context) {
        ServerLevel level = context.getSource().getLevel();
        Holder<Enchantment> eternal = ModEnchantments.getHolderOrNull(ModEnchantments.ETERNAL_RETURN);
        if (eternal == null) {
            context.getSource().sendFailure(Component.literal("[EternalTest] eternal_return 附魔未注册"));
            return 0;
        }
        java.io.File gameDir = net.neoforged.fml.loading.FMLPaths.GAMEDIR.get().toFile();
        java.io.File worldRoot = context.getSource().getServer()
                .getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).toFile();

        // 先造一份"玩家数据"当证据: 记录当前 playerdata 里的文件数, 重建后必须还在
        java.io.File playerdata = new java.io.File(worldRoot, "playerdata");
        int playerFilesBefore = playerdata.isDirectory() && playerdata.listFiles() != null
                ? playerdata.listFiles().length : 0;
        long levelDatBefore = new java.io.File(worldRoot, "level.dat").length();

        FakePlayer fp = FakePlayerFactory.getMinecraft(level);
        fp.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, eternalTotem(eternal));
        net.minecraft.world.InteractionResultHolder<ItemStack> r =
                fp.getMainHandItem().use(level, fp, net.minecraft.world.InteractionHand.MAIN_HAND);

        String msg = "EternalTest LIVE: 主手右键永劫回归图腾 → " + r.getResult()
                + " | 世界=" + worldRoot.getAbsolutePath()
                + " | 重置标记=" + com.zhonz.moreenchantments.common.eternal.EternalReturnHelper
                        .hasPendingReset(gameDir)
                + " | 重建前 playerdata 文件数=" + playerFilesBefore
                + " level.dat=" + levelDatBefore + "B"
                + " | 服务端将在 2 tick 后停服, 下次启动重建世界";
        context.getSource().sendSuccess(() -> Component.literal(msg), true);
        LOGGER.info("[EternalTest] {}", msg);
        return 1;
    }

    /** 图腾 + 永劫回归 1 级。 */
    private static ItemStack eternalTotem(Holder<Enchantment> eternal) {
        ItemStack t = new ItemStack(Items.TOTEM_OF_UNDYING);
        t.enchant(eternal, 1);
        return t;
    }

    /** 造一个结构完整的假世界目录(含该保留的与该删的)。 */
    private static void buildSyntheticWorld(java.io.File world) throws java.io.IOException {
        writeFile(new java.io.File(world, "level.dat"), "LEVELDAT-ORIGINAL-SEED");
        writeFile(new java.io.File(world, "level.dat_old"), "LEVELDAT-OLD");
        writeFile(new java.io.File(world, "playerdata/aaaa-bbbb.dat"), "INVENTORY+XP");
        writeFile(new java.io.File(world, "advancements/aaaa-bbbb.json"), "{}");
        writeFile(new java.io.File(world, "stats/aaaa-bbbb.json"), "{}");
        writeFile(new java.io.File(world, "datapacks/pack.mcmeta"), "{}");
        writeFile(new java.io.File(world, "serverconfig/forge-server.toml"), "x=1");
        // 以下都属于"地形/运行态", 必须被删掉
        writeFile(new java.io.File(world, "region/r.0.0.mca"), "REGION");
        writeFile(new java.io.File(world, "entities/r.0.0.mca"), "ENTITIES");
        writeFile(new java.io.File(world, "poi/r.0.0.mca"), "POI");
        writeFile(new java.io.File(world, "data/chunks.dat"), "CHUNKS");
        writeFile(new java.io.File(world, "DIM1/region/r.0.0.mca"), "END");
        writeFile(new java.io.File(world, "DIM-1/region/r.0.0.mca"), "NETHER");
        writeFile(new java.io.File(world, "session.lock"), "LOCK");
    }

    /** 断言重建结果: 该留的还在且内容不变、该删的一律没了、报告无失败项。 */
    private static String checkResetResult(java.io.File world,
                                           com.zhonz.moreenchantments.common.eternal.EternalReturnHelper.ResetReport rep) {
        if (!rep.ok()) return "有删除失败项: " + rep.summary();
        Object[][] keep = {
                {"level.dat", "LEVELDAT-ORIGINAL-SEED"},
                {"level.dat_old", "LEVELDAT-OLD"},
                {"playerdata/aaaa-bbbb.dat", "INVENTORY+XP"},
                {"advancements/aaaa-bbbb.json", "{}"},
                {"stats/aaaa-bbbb.json", "{}"},
                {"datapacks/pack.mcmeta", "{}"},
                {"serverconfig/forge-server.toml", "x=1"},
                {"session.lock", "LOCK"},
        };
        for (Object[] k : keep) {
            java.io.File f = new java.io.File(world, (String) k[0]);
            if (!f.isFile()) return "该保留的丢了: " + k[0];
            try {
                String content = new String(java.nio.file.Files.readAllBytes(f.toPath()),
                        java.nio.charset.StandardCharsets.UTF_8);
                if (!content.equals(k[1])) return "保留内容被改动: " + k[0] + " = " + content;
            } catch (java.io.IOException e) {
                return "保留文件读不出: " + k[0];
            }
        }
        String[] gone = {"region", "entities", "poi", "data", "DIM1", "DIM-1"};
        for (String g : gone) {
            if (new java.io.File(world, g).exists()) return "该删的还在: " + g;
        }
        return null;
    }

    private static void writeFile(java.io.File f, String content) throws java.io.IOException {
        java.io.File parent = f.getParentFile();
        if (parent != null && !parent.isDirectory() && !parent.mkdirs()) {
            throw new java.io.IOException("mkdirs 失败: " + parent);
        }
        java.nio.file.Files.write(f.toPath(), content.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    private static void deleteTree(java.io.File f) {
        if (f == null || !f.exists()) return;
        java.io.File[] kids = f.listFiles();
        if (kids != null) {
            for (java.io.File k : kids) deleteTree(k);
        }
        f.delete();
    }

    // ==================================================================
    // round-testkit: 统一测试装置入口
    //
    // 设计口径:
    //  - 报告同时写日志与命令反馈(日志是事后取证的唯一凭据, RCON 只反映当次回包);
    //  - SUMMARY 行机器可解析, 便于脚本判定整体 PASS/FAIL;
    //  - 默认只输出 FAIL/SKIP/ERROR, 用 verbose on 打开逐条 PASS;
    //  - 返回值 1=PASS / 0=FAIL, 便于命令块与脚本感知。
    // ==================================================================

    /** 是否逐条输出 PASS。默认关, 避免 100+ 行刷屏。 */
    private static boolean testkitVerbose = false;

    private static int runSuite(CommandContext<CommandSourceStack> context) {
        return runSelectedSuite(context, StringArgumentType.getString(context, "suite"), null);
    }

    private static int runSuiteFiltered(CommandContext<CommandSourceStack> context) {
        return runSelectedSuite(context, StringArgumentType.getString(context, "suite"),
                StringArgumentType.getString(context, "filter"));
    }

    private static int runAllSuites(CommandContext<CommandSourceStack> context) {
        return runSuiteList(context, TestRegistry.all(context.getSource().getLevel()), null);
    }

    private static int runAllSuitesFiltered(CommandContext<CommandSourceStack> context) {
        return runSuiteList(context, TestRegistry.all(context.getSource().getLevel()),
                StringArgumentType.getString(context, "filter"));
    }

    private static int runSelectedSuite(CommandContext<CommandSourceStack> context, String selector, String filter) {
        ServerLevel level = context.getSource().getLevel();
        java.util.List<TestKit.Suite> suites = TestRegistry.select(level, selector);
        if (suites.isEmpty()) {
            context.getSource().sendFailure(Component.literal("[zhonztest] 未找到套件: " + selector
                    + " | 可用: " + String.join(", ", TestRegistry.names(level))));
            return 0;
        }
        return runSuiteList(context, suites, filter);
    }

    private static int runSuiteList(CommandContext<CommandSourceStack> context,
                                    java.util.List<TestKit.Suite> suites, String filter) {
        CommandSourceStack source = context.getSource();
        // 报告出口: 同时进日志与命令反馈。sendSuccess(broadcast=false) 只回给发起者(含 RCON)。
        java.util.function.Consumer<String> sink = line -> {
            LOGGER.info(line);
            source.sendSuccess(() -> Component.literal(line), false);
        };

        TestKit.Runner runner = new TestKit.Runner(sink, source.getServer() != null)
                .verbose(testkitVerbose);
        long start = System.nanoTime();
        TestKit.Summary summary = runner.run(suites, filter);
        long millis = (System.nanoTime() - start) / 1_000_000L;

        sink.accept("[zhonztest] suites=" + suites.size() + " 耗时=" + millis + "ms " + summary.line());
        return summary.green() ? 1 : 0;
    }

    private static int listSuites(CommandContext<CommandSourceStack> context) {
        ServerLevel level = context.getSource().getLevel();
        for (TestKit.Suite suite : TestRegistry.all(level)) {
            CommandSourceStack source = context.getSource();
            String line = "[zhonztest] " + suite.name + " cases=" + suite.size() + " — " + suite.desc;
            source.sendSuccess(() -> Component.literal(line), false);
        }
        final int total = TestRegistry.totalCases(level);
        context.getSource().sendSuccess(() -> Component.literal("[zhonztest] 用例总数 " + total), false);
        return 1;
    }

    private static int setVerbose(CommandContext<CommandSourceStack> context) {
        String mode = StringArgumentType.getString(context, "mode");
        testkitVerbose = mode.equalsIgnoreCase("on") || mode.equalsIgnoreCase("true");
        final boolean verbose = testkitVerbose;
        context.getSource().sendSuccess(() -> Component.literal("[zhonztest] verbose=" + verbose), false);
        return 1;
    }
}
