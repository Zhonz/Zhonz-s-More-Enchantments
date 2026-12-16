package com.zhonz.moreenchantments.event;

import com.zhonz.moreenchantments.command.ModTestCommands;
import com.zhonz.moreenchantments.common.damage.EnchantmentLevelLookup;
import com.zhonz.moreenchantments.common.damage.EventDamageContext;
import com.zhonz.moreenchantments.enchantment.EquipmentEnchantments;
import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import com.zhonz.moreenchantments.enchantment.effect.AcceleratedFutureEffect;
import com.zhonz.moreenchantments.enchantment.effect.ApexEffect;
import com.zhonz.moreenchantments.enchantment.effect.AreaStrikeEffect;
import com.zhonz.moreenchantments.enchantment.effect.AutoMergeEffect;
import com.zhonz.moreenchantments.enchantment.effect.BloodPathEffect;
import com.zhonz.moreenchantments.enchantment.effect.BloodWeepEffect;
import com.zhonz.moreenchantments.enchantment.effect.BoneBreakEffect;
import com.zhonz.moreenchantments.enchantment.effect.BurningDuskEffect;
import com.zhonz.moreenchantments.enchantment.effect.CeaselessHuntEffect;
import com.zhonz.moreenchantments.enchantment.effect.CityShieldEffect;
import com.zhonz.moreenchantments.enchantment.effect.CorneredBeastEffect;
import com.zhonz.moreenchantments.enchantment.effect.CrimsonHellfireEffect;
import com.zhonz.moreenchantments.enchantment.effect.DeepSeasGraceEffect;
import com.zhonz.moreenchantments.enchantment.effect.DivineCurseEffect;
import com.zhonz.moreenchantments.enchantment.effect.DivineProtectionEffect;
import com.zhonz.moreenchantments.enchantment.effect.EffectSupport;
import com.zhonz.moreenchantments.enchantment.effect.EmergencyRescueEffect;
import com.zhonz.moreenchantments.enchantment.effect.EraseMeEraseYouEffect;
import com.zhonz.moreenchantments.enchantment.effect.EternalReturnEffect;
import com.zhonz.moreenchantments.enchantment.effect.EternalStandingEffect;
import com.zhonz.moreenchantments.enchantment.effect.EtiquetteEffect;
import com.zhonz.moreenchantments.enchantment.effect.ExplosiveDawnEffect;
import com.zhonz.moreenchantments.enchantment.effect.EyeLampEffect;
import com.zhonz.moreenchantments.enchantment.effect.FarmerOverseerEffect;
import com.zhonz.moreenchantments.enchantment.effect.FerventSincereHopeEffect;
import com.zhonz.moreenchantments.enchantment.effect.FinalCountdownEffect;
import com.zhonz.moreenchantments.enchantment.effect.FinaleEffect;
import com.zhonz.moreenchantments.enchantment.effect.FishballEffect;
import com.zhonz.moreenchantments.enchantment.effect.FleetFootstepsEffect;
import com.zhonz.moreenchantments.enchantment.effect.FleetingGraceEffect;
import com.zhonz.moreenchantments.enchantment.effect.FleshSacrificeEffect;
import com.zhonz.moreenchantments.enchantment.effect.FlippingCoinEffect;
import com.zhonz.moreenchantments.enchantment.effect.FlowerBedEffect;
import com.zhonz.moreenchantments.enchantment.effect.FoolsMaskEffect;
import com.zhonz.moreenchantments.enchantment.effect.GemUmbrellaEffect;
import com.zhonz.moreenchantments.enchantment.effect.GoldWineCupEffect;
import com.zhonz.moreenchantments.enchantment.effect.GrievousWoundEffect;
import com.zhonz.moreenchantments.enchantment.effect.HaloEffect;
import com.zhonz.moreenchantments.enchantment.effect.HaltEffect;
import com.zhonz.moreenchantments.enchantment.effect.HangEffect;
import com.zhonz.moreenchantments.enchantment.effect.HarvestEffect;
import com.zhonz.moreenchantments.enchantment.effect.HeavenChainEffect;
import com.zhonz.moreenchantments.enchantment.effect.HyperthymesiaEffect;
import com.zhonz.moreenchantments.enchantment.effect.IncompleteForeknowledgeEyeEffect;
import com.zhonz.moreenchantments.enchantment.effect.KeenWillEffect;
import com.zhonz.moreenchantments.enchantment.effect.LiberatorEffect;
import com.zhonz.moreenchantments.enchantment.effect.LuxuriousHopeEffect;
import com.zhonz.moreenchantments.enchantment.effect.MercyEqualEffect;
import com.zhonz.moreenchantments.enchantment.effect.MustOpenPathEffect;
import com.zhonz.moreenchantments.enchantment.effect.MySeaDomainEffect;
import com.zhonz.moreenchantments.enchantment.effect.NewSunEffect;
import com.zhonz.moreenchantments.enchantment.effect.PaleMidnightEffect;
import com.zhonz.moreenchantments.enchantment.effect.PatienceEffect;
import com.zhonz.moreenchantments.enchantment.effect.PerfunctoryEffect;
import com.zhonz.moreenchantments.enchantment.effect.PhotophileEffect;
import com.zhonz.moreenchantments.enchantment.effect.PhotophobeEffect;
import com.zhonz.moreenchantments.enchantment.effect.PrimalSufferingEffect;
import com.zhonz.moreenchantments.enchantment.effect.ProphetsCallEffect;
import com.zhonz.moreenchantments.enchantment.effect.RapidAscentEffect;
import com.zhonz.moreenchantments.enchantment.effect.ReturnFromHellEffect;
import com.zhonz.moreenchantments.enchantment.effect.RhythmEffect;
import com.zhonz.moreenchantments.enchantment.effect.SanctionEffect;
import com.zhonz.moreenchantments.enchantment.effect.SelfBoundEffect;
import com.zhonz.moreenchantments.enchantment.effect.SelfDoubtEffect;
import com.zhonz.moreenchantments.enchantment.effect.SharpenEffect;
import com.zhonz.moreenchantments.enchantment.effect.ShatterEffect;
import com.zhonz.moreenchantments.enchantment.effect.ShellStripEffect;
import com.zhonz.moreenchantments.enchantment.effect.SmartTotemEffect;
import com.zhonz.moreenchantments.enchantment.effect.SnowSorrowEffect;
import com.zhonz.moreenchantments.enchantment.effect.SojournerEffect;
import com.zhonz.moreenchantments.enchantment.effect.SolemnMourningEffect;
import com.zhonz.moreenchantments.enchantment.effect.SorrowfulRedEffect;
import com.zhonz.moreenchantments.enchantment.effect.SuppressionEffect;
import com.zhonz.moreenchantments.enchantment.effect.SupremeArtEffect;
import com.zhonz.moreenchantments.enchantment.effect.ThePureEffect;
import com.zhonz.moreenchantments.enchantment.effect.ThirtyMillionTurnsEffect;
import com.zhonz.moreenchantments.enchantment.effect.UnyieldingFateEffect;
import com.zhonz.moreenchantments.enchantment.effect.ViolentPulseEffect;
import com.zhonz.moreenchantments.enchantment.effect.WeepingChildEffect;
import com.zhonz.moreenchantments.util.WeepingFireHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.damagesource.DamageContainer.Reduction;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.event.entity.player.AnvilRepairEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent.Post;
import static com.zhonz.moreenchantments.common.storage.EntityDataStorage.getEntityData;
import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getMainHandEnchantmentLevel;
import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getSlotEnchantmentLevel;
import static com.zhonz.moreenchantments.event.TransientAttributes.rl;

/** 只负责 NeoForge 事件分发、伤害结算阶段和每刻的执行顺序。 */
public final class ModEventHandlers {
    private ModEventHandlers() {}

    private static final net.minecraft.tags.TagKey<Item> MELEE = net.minecraft.tags.TagKey.create(
            net.minecraft.core.registries.Registries.ITEM, rl("enchantable/melee_weapon"));
    public static final EnchantmentLevelLookup LEVELS = EquipmentEnchantments.INSTANCE;

    /** 事件条件判定上下文(stage2: 等级查询/血路击杀委托平台层实现, 键与事件层共享)。 */
    private static final EventDamageContext EVENT_COND_CTX =
            new EventDamageContext(
                    LEVELS,
                    (attacker, defender) -> BloodPathEffect.getBloodPathKillCount(attacker.getMainHandItem(), BloodPathEffect.getMobTypeId(defender)),
                    EffectSupport.KEY_LIBERATOR_LAST_ATTACK, EffectSupport.KEY_FOOLS_MASK_LUCKY,
                    EffectSupport.KEY_RHYTHM_HIT_ATTACK, IncomingDamageRules.HUNT_STACKS, EffectSupport.KEY_TITAN_ELITE);

    public static void register() {
        // 平台属性通道访问注入(1.21.1 NeoForge 实现; common 引擎经接口写属性, 便于 1.20.1 复用)
        com.zhonz.moreenchantments.common.damage.UnifiedDamageEngine.install(
                new com.zhonz.moreenchantments.common.version.AttributeChannelAccess() {
                    @Override
                    public net.minecraft.world.entity.ai.attributes.AttributeModifier makeAddModifier(ResourceLocation id, double amount) {
                        return new net.minecraft.world.entity.ai.attributes.AttributeModifier(id, amount,
                                net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE);
                    }

                    @Override
                    public void removeModifier(net.minecraft.world.entity.ai.attributes.AttributeInstance inst, ResourceLocation id) {
                        inst.removeModifier(id);
                    }
                });
        NeoForge.EVENT_BUS.register(ModEventHandlers.class);
        NeoForge.EVENT_BUS.addListener(MercyAverages::finish);
        NeoForge.EVENT_BUS.addListener(RepeatDamage::finish);
        NeoForge.EVENT_BUS.addListener(EraseMeEraseYouEffect::join);
        NeoForge.EVENT_BUS.addListener(EraseMeEraseYouEffect::loadPlayer);
        NeoForge.EVENT_BUS.addListener(EraseMeEraseYouEffect::finish);
        NeoForge.EVENT_BUS.register(ModTestCommands.class);
        // 永劫回归(#59)的重建侧: 启动时(世界加载前)清理待重置的旧地形
        NeoForge.EVENT_BUS.register(EternalReturnEffect.class);
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        ModTestCommands.register(event.getDispatcher());
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingIncomingDamageEvent event) {
        LivingEntity defender = event.getEntity();
        if (defender.level().isClientSide()) return;

        if (event.isCanceled()) return;
        if (WeepingFireHelper.hasHangInInventory(defender)
                && !event.getSource().is(net.minecraft.world.damagesource.DamageTypes.GENERIC_KILL)) {
            event.setCanceled(true);
            return;
        }
        if (event.getSource() instanceof RepeatDamage || FinalCountdownEffect.isCountdown(event.getSource())) return;

        DamageSource source = event.getSource();
        Entity attackerEntity = source.getEntity();
        float rawDamage = event.getAmount();

        if (!(source instanceof FishballEffect.SharedDamage) && attackerEntity instanceof LivingEntity attacker) {
            if (source.getDirectEntity() == attacker && attacker.getMainHandItem().is(MELEE)
                    && getMainHandEnchantmentLevel(attacker, ModEnchantments.ERASE_ME_ERASE_YOU) > 0) {
                event.setCanceled(true);
                EraseMeEraseYouEffect.erase(defender);
                return;
            }
            // --- 1. 终结 Finale: melee weapon with attack-damage >= 7 deals 100000x damage ---
            if (!FinaleEffect.tryFinale(attacker, defender, source, rawDamage, event)) return;
        }

        // --- 33. 不完整的预知眼 Incomplete Foreknowledge Eye: dodge incoming attack ---
        if (IncompleteForeknowledgeEyeEffect.tryForeknowledgeDodge(defender, event)) return;

        // --- 44. 哭泣之子: 主手持有时免疫火焰伤害 ---
        WeepingChildEffect.applyWeepingChildImmunity(defender, event);
        // --- 26. 假面的愚者: 佩戴者受击时获得随机增益/减益 ---
        FoolsMaskEffect.applyFoolsMaskOnHit(defender);
        // --- 73-89 防御侧(免疫/保命/标记副作用; 易伤/减伤乘法已迁 incoming_damage 通道) ---
        UnyieldingFateEffect.applyUnyieldingFateInvuln(defender, event);
        EyeLampEffect.applyEyeLampMark(defender, event);
    }

    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOW)
    public static void harvest(LivingDamageEvent.Pre event) {
        HarvestEffect.harvest(event);
    }

    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
    public static void enforceUnyieldingFateFloor(LivingDamageEvent.Pre event) {
        UnyieldingFateEffect.enforceUnyieldingFateFloor(event);
    }

    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent.Pre event) {
        LivingEntity defender = event.getEntity();
        if (defender.level().isClientSide()) return;

        DamageSource source = event.getSource();
        Entity attackerEntity = source.getEntity();
        float amount = event.getNewDamage();

        if (source.is(net.minecraft.world.damagesource.DamageTypes.GENERIC_KILL)) return;
        boolean trueDamage = source.is(WeepingFireHelper.TRUE_DAMAGE);
        if (trueDamage) event.getContainer().addModifier(Reduction.ABSORPTION, (container, reduction) -> 0);
        if (source instanceof RepeatDamage repeat) {
            event.setNewDamage(repeat.amount());
            return;
        }
        if (FinalCountdownEffect.isCountdown(source)) return;
        float extra = RepeatDamage.takeSanction(event);
        if (amount <= 0 && extra <= 0) return;
        long now = defender.level().getGameTime();
        BoneBreakEffect.expire(defender.getMainHandItem(), now);
        if (!(source instanceof FishballEffect.SharedDamage) && attackerEntity instanceof LivingEntity attacker) {
            BoneBreakEffect.expire(attacker.getMainHandItem(), now);
            extra += ShellStripEffect.shellBonus(attacker, defender, event);
            DamageSettlement.refreshAttack(EVENT_COND_CTX, attacker);
            amount = applyAttackerEnchantments(attacker, defender, source, amount);
        }
        if (!trueDamage) {
            if (!(source instanceof FishballEffect.SharedDamage) && FishballEffect.transferFishball(defender, source, amount)) {
                amount = 0;
            } else {
                DamageSettlement.refreshIncoming(defender, IncomingDamageRules.equipment(LEVELS, defender));
                amount = DamageSettlement.incoming(defender, amount, IncomingDamageRules.onHit(LEVELS, defender, source));
            }
            if (extra > 0) {
                // 同次命中中只有普通部分可消耗黄心。后续保命钳制也不能把真伤变回普通伤害。
                float fixed = extra;
                event.getContainer().addModifier(Reduction.ABSORPTION,
                        (container, reduction) -> Math.min(reduction, Math.max(0, container.getNewDamage() - fixed)));
            }
        }
        amount += extra;
        if (EffectSupport.LOGGER.isDebugEnabled()) {
            EffectSupport.LOGGER.debug("[DamageEvent] Final amount={} (original={})", amount, event.getOriginalDamage());
        }
        event.setNewDamage(amount);

        // --- 36. 舍吾皮肉 → 37. 断汝筋骨: switch enchantment after being hit ---
        if (amount > 0) FleshSacrificeEffect.onHit(defender);
    }

    private static float applyAttackerEnchantments(LivingEntity attacker, LivingEntity defender,
                                                   DamageSource source, float amount) {
        ItemStack mainHand = attacker.getMainHandItem();

        // 预知眼:主动攻击也计入战斗时间(恢复判定用)
        if (attacker instanceof Player p && getSlotEnchantmentLevel(p, ModEnchantments.INCOMPLETE_FOREKNOWLEDGE_EYE, EquipmentSlot.HEAD) > 0) {
            getEntityData(p).putLong(EffectSupport.KEY_FOREKNOWLEDGE_LAST_COMBAT, p.level().getGameTime());
        }

        // 每次命中独立计算固定加伤。下方范围攻击会同步触发新的伤害事件。
        // 在溅射触发嵌套命中前保留给直接目标。
        double grace = FleetingGraceEffect.consumeFleetingGrace(attacker);
        MySeaDomainEffect.applyMySeaDomainMark(attacker, defender);
        AreaStrikeEffect.applyAreaStrike(attacker, defender, source, mainHand, amount);
        SelfDoubtEffect.applySelfDoubt(attacker, defender);
        BloodWeepEffect.applyBloodWeepCost(attacker);
        amount = ExplosiveDawnEffect.applyExplosiveDawn(attacker, defender, source, mainHand, amount);
        FlippingCoinEffect.applyFlippingCoin(attacker, defender);
        GrievousWoundEffect.applyGrievousWound(attacker, defender);
        double fleet = getSlotEnchantmentLevel(attacker, ModEnchantments.FLEET_FOOTSTEPS, EquipmentSlot.FEET) > 0
                ? getEntityData(attacker).getFloat(EffectSupport.KEY_FLEET_LAST_ATTACK) * 0.10D : 0;
        RhythmEffect.applyRhythm(attacker);
        WeepingChildEffect.applyWeepingChildIgnite(attacker, defender);
        BurningDuskEffect.applyBurningDusk(attacker, defender);
        ViolentPulseEffect.applyViolentPulseAttack(attacker);
        CeaselessHuntEffect.applyCeaselessHuntStack(attacker);
        NewSunEffect.applyNewSun(attacker, defender);
        HaltEffect.applyHaltSlow(attacker, defender);
        PaleMidnightEffect.applyPaleMidnightMark(attacker, defender);
        if (attacker instanceof Player p) {
            CompoundTag pdata = p.getPersistentData();
            KeenWillEffect.tickKeenWill(p, pdata, true); // 叠层并立即把基础攻击+1 同步到 ATTACK_DAMAGE
            ShatterEffect.tickShatter(p, pdata, true);
            HeavenChainEffect.tryHeavenChain(defender, source);
        }
        boolean snowCombo = SnowSorrowEffect.apply(source, attacker, defender);
        return DamageSettlement.attack(EVENT_COND_CTX, attacker, defender, amount, snowCombo,
                new DamageSettlement.FlatDamage(grace, fleet));
    }

    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
    public static void queueSanction(LivingIncomingDamageEvent event) {
        SanctionEffect.queueSanction(event);
    }

    @SubscribeEvent
    public static void afterDamage(LivingDamageEvent.Post event) {
        LivingEntity defender = event.getEntity();
        if (defender.level().isClientSide() || event.getNewDamage() <= 0) return;
        if (!(event.getSource() instanceof FishballEffect.SharedDamage)) RepeatDamage.record(event, EffectSupport.KEY_TITAN_ELITE);
        if (!(event.getSource() instanceof FishballEffect.SharedDamage) && !(event.getSource() instanceof RepeatDamage)
                && event.getSource().getEntity() instanceof LivingEntity attacker) {
            if (getSlotEnchantmentLevel(attacker, ModEnchantments.FLEET_FOOTSTEPS, EquipmentSlot.FEET) > 0) {
                getEntityData(attacker).putFloat(EffectSupport.KEY_FLEET_LAST_ATTACK, event.getNewDamage());
            }
            SuppressionEffect.applySuppression(attacker, defender, event.getSource());
            if (defender.isAlive()) FinalCountdownEffect.applyFinalCountdown(attacker, defender);
        }
        if (!defender.isAlive()) return;
        TimedCombatEffects.recordDamage(defender, event.getNewDamage());
        GemUmbrellaEffect.applyGemUmbrella(defender, event.getSource().getEntity());
        FleetingGraceEffect.recordFleetingGrace(defender, Math.max(0, event.getOriginalDamage() - event.getBlockedDamage()));
        if (defender.getHealth() + event.getNewDamage() > 5) EmergencyRescueEffect.applyEmergencyRescue(defender);
        DeepSeasGraceEffect.applyDeepSeasGrace(defender);
    }

    @SubscribeEvent
    public static void onFerventOverheal(LivingHealEvent event) {
        FerventSincereHopeEffect.onHeal(event);
    }

    @SubscribeEvent
    public static void onBlockBreak(net.neoforged.neoforge.event.level.BlockEvent.BreakEvent event) {
        FarmerOverseerEffect.onBlockBreak(event);
    }

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide()) return;

        BloodPathEffect.recordBloodPathKill(event.getSource(), entity);
        if (SmartTotemEffect.trySmartTotem(entity, event)) {
            return;
        }
        if (ReturnFromHellEffect.tryReturnFromHell(entity, event)) {
            return;
        }
        DivineProtectionEffect.tryDivineProtection(entity, event);
    }

    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
    public static void onMourningDeath(LivingDeathEvent event) {
        if (!event.isCanceled() && !event.getEntity().level().isClientSide()) RepeatDamage.burst(event);
    }

    @SubscribeEvent
    public static void onShieldBlock(LivingShieldBlockEvent event) {
        CityShieldEffect.onCityShieldBlock(event);
        DeepSeasGraceEffect.onDeepSeasGraceShieldBlock(event);
    }

    @SubscribeEvent
    public static void onAnvilRepair(AnvilRepairEvent event) {
        BloodPathEffect.onAnvilRepair(event);
    }

    @SubscribeEvent
    public static void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        ThirtyMillionTurnsEffect.onRightClick(event);
        if (!event.isCanceled()) MercyEqualEffect.onRightClick(event);
    }

    @SubscribeEvent
    public static void onLivingTick(net.neoforged.neoforge.event.tick.EntityTickEvent.Post event) {
        if (event.getEntity() instanceof LivingEntity target && !(target instanceof Player)
                && !target.level().isClientSide()) {
            long now = target.level().getGameTime();
            BoneBreakEffect.expire(target.getMainHandItem(), now);
            BoneBreakEffect.expire(target.getOffhandItem(), now);
            TimedCombatEffects.tick(target);
        } else if (event.getEntity() instanceof net.minecraft.world.entity.item.ItemEntity item && !item.level().isClientSide()) {
            BoneBreakEffect.expire(item.getItem(), item.level().getGameTime());
        }
    }

    @SubscribeEvent
    public static void onProjectileTick(net.neoforged.neoforge.event.tick.EntityTickEvent.Post event) {
        SolemnMourningEffect.onProjectileTick(event);
    }

    @SubscribeEvent
    public static void onPlayerTick(Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) return;

        BoneBreakEffect.tick(player);
        TimedCombatEffects.tick(player);
        runPlayerTick(player, true);
    }

    public static void applyTickAttributeEffects(Player player) {
        runPlayerTick(player, false);
    }

    private static void runPlayerTick(Player player, boolean live) {
        CompoundTag data = player.getPersistentData();
        int tickCount = player.tickCount;
        if (live) {
            DeepSeasGraceEffect.tickDeepSeasGrace(player, tickCount);
            LiberatorEffect.tickLiberator(player, data);
        }
        SupremeArtEffect.tickSupremeArt(player);
        if (live) {
            ThePureEffect.tickThePure(player);
            CrimsonHellfireEffect.tickCrimsonHellfire(player, tickCount);
            ProphetsCallEffect.tickProphetsCall(player, tickCount);
            FoolsMaskEffect.tickFoolsMask(player, data, tickCount);
            HangEffect.tickHang(player, tickCount);
        }
        DivineCurseEffect.tickDivineCurse(player, live && tickCount % 20 == 0);
        if (live) {
            ExplosiveDawnEffect.tickExplosiveDawn(player);
            MustOpenPathEffect.tickMustOpenPath(player, tickCount);
            IncompleteForeknowledgeEyeEffect.tickIncompleteForeknowledge(player, tickCount);
        }

        FleetFootstepsEffect.tickFleetFootsteps(player);
        ApexEffect.tickApex(player);
        CorneredBeastEffect.tickCorneredBeast(player);
        ViolentPulseEffect.tickViolentPulse(player);
        if (live) PatienceEffect.tickPatience(player, data);
        SelfBoundEffect.tickSelfBound(player);
        RapidAscentEffect.tickRapidAscent(player);
        AcceleratedFutureEffect.tickAcceleratedFuture(player, data);
        if (live) PaleMidnightEffect.tickPaleMidnight(player, tickCount);
        PrimalSufferingEffect.tickPrimalSuffering(player, data);
        LuxuriousHopeEffect.tickLuxuriousHope(player);
        if (live) PhotophileEffect.tickPhotophile(player, tickCount);
        PhotophobeEffect.tickPhotophobe(player);
        EtiquetteEffect.tickEtiquette(player);
        PerfunctoryEffect.tickPerfunctory(player);
        CriticalSetEffects.tick(player);

        if (live) {
            AutoMergeEffect.tickAutoMerge(player, tickCount);
            FlowerBedEffect.tickFlowerBed(player, tickCount);
            HaloEffect.tickHalo(player);
        }
        GoldWineCupEffect.tickGoldWineCup(player);
        KeenWillEffect.tickKeenWill(player, data, false);
        SharpenEffect.tickSharpen(player);
        HyperthymesiaEffect.tickHyperthymesia(player);
        if (live) {
            EternalStandingEffect.tickEternalStanding(player);
            SolemnMourningEffect.tickSolemnMourning(player);
            ShatterEffect.tickShatter(player, data, false);
        }
        SojournerEffect.tickSojourner(player, live);
        SorrowfulRedEffect.tickBonus(player);
        NewSunEffect.tickBonus(player);
        RapidAscentEffect.tickBonus(player);
        DamageSettlement.refreshAttack(EVENT_COND_CTX, player);
        if (live) {
            MustOpenPathEffect.tickCooldown(data, EffectSupport.KEY_MUST_OPEN_PATH_CD);
            IncomingDamageRules.expireTimedMarks(data, player.level().getGameTime());
            FlippingCoinEffect.cleanup(player, data);
        }
    }
}
