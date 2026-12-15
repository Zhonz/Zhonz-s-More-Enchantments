package com.zhonz.moreenchantments.event;

import com.zhonz.moreenchantments.command.ModTestCommands;
import com.zhonz.moreenchantments.common.damage.EnchantmentLevelLookup;
import com.zhonz.moreenchantments.common.damage.EventDamageContext;
import com.zhonz.moreenchantments.common.storage.EntityDataStorage;
import com.zhonz.moreenchantments.enchantment.EquipmentEnchantments;
import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import com.zhonz.moreenchantments.util.ManifestHelper;
import com.zhonz.moreenchantments.util.WeepingFireHelper;
import dev.shadowsoffire.apothic_attributes.api.ALObjects;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.event.entity.player.AnvilRepairEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent.Post;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getEnchantmentLevel;
import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getMainHandEnchantmentLevel;
import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getSlotEnchantmentLevel;
import static com.zhonz.moreenchantments.event.TransientAttributes.addPercentBonus;
import static com.zhonz.moreenchantments.event.TransientAttributes.rl;
import static com.zhonz.moreenchantments.event.TransientAttributes.setTransient;

/**
 * NeoForge 事件入口。玩家属性的更新顺序由 {@link #runPlayerTick} 统一安排，
 * 常规装备效果和暴击套装分别由 {@link EquipmentAttributeEffects} 和 {@link CriticalSetEffects} 处理。
 * 伤害事件在 {@link LivingIncomingDamageEvent} 和 {@link LivingDamageEvent.Pre} 两个阶段处理，
 * 由 {@link DamageSettlement} 管理单次结算的临时属性。
 */
public class ModEventHandlers {

    private static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger("ZhonzMoreEnchantments");
    private static final Random RANDOM = new Random();

    // ===== 溅射重入防护 =====
    // 溅射/溅射型效果的 hurt() 会同步重入伤害管线(onLivingDamage → applyAttackerEnchantments),
    // 若不防护, 同一附魔会在自己的溅射伤害上再次触发(倍率重复叠加 + 递归溅射)。
    // 服务端伤害处理为单线程, 故用静态布尔标志即可(置位期间的重入直接放行)。
    private static boolean explosiveDawnSplashing = false;
    private static boolean areaStrikeSplashing = false;
    private static boolean mourningBursting = false;

    // ===== Persistent Data Keys =====
    private static final String KEY_LIBERATOR_LAST_ATTACK = "zhonz_liberator_last_attack";
    private static final String KEY_FLEETING_GRACE_STORED = "zhonz_fleeting_grace_stored";
    private static final String KEY_SHELL_STRIP_RAW = "zhonz_shell_strip_raw";
    private static final String KEY_FOOLS_MASK_LUCKY = "zhonz_fools_mask_lucky";
    private static final String KEY_FOOLS_MASK_CHANGE_TICK = "zhonz_fools_mask_change_tick";
    private static final String KEY_MUST_OPEN_PATH_CD = "zhonz_must_open_path_cd";
    private static final String KEY_FLIPPING_COIN_ATTACK_STACKS = "zhonz_flipping_coin_attack_stacks";
    private static final String KEY_FLIPPING_COIN_TARGET_STACKS = "zhonz_flipping_coin_target_stacks";
    private static final String KEY_EMERGENCY_RESCUE_CD = "zhonz_emergency_rescue_cd";
    private static final String KEY_EXPLOSIVE_DAWN_RELOADING = "zhonz_explosive_dawn_reloading";
    private static final String KEY_FOREKNOWLEDGE_DODGE = "zhonz_foreknowledge_dodge_prob";
    private static final String KEY_FOREKNOWLEDGE_LAST_COMBAT = "zhonz_foreknowledge_last_combat";
    private static final String KEY_FOREKNOWLEDGE_DODGE_APPLIED = "zhonz_foreknowledge_dodge_applied"; // last DODGE_CHANCE modifier value synced to Apothic
    private static final String BLOOD_PATH_TAG = "zhonz_blood_path_kills"; // NBT CompoundTag on weapon, keys = mob type IDs, values = kill counts (int)
    private static final String KEY_BONE_BREAK_SWITCH_TICK = "zhonz_bone_break_switch_tick"; // tick when flesh→bone switch happened

    // 40. 目不能追，耳未可即
    private static final String KEY_FLEET_LAST_ATTACK = "zhonz_fleet_last_attack";
    // 41. 节奏
    private static final String KEY_RHYTHM_LAST_ATTACK = "zhonz_rhythm_last_attack";
    private static final String KEY_RHYTHM_RECORDED_INTERVAL = "zhonz_rhythm_recorded_interval";
    // 41. 节奏: 攻击事件内"本次间隔命中"标志(副作用在链上判定并写入, 事件乘伤通道读取后清除)
    private static final String KEY_RHYTHM_HIT_ATTACK = "zhonz_rhythm_hit_attack";
    // 43. 燃烧的黄昏
    // 48. 耐心
    private static final String KEY_PATIENCE_HOLD_TICKS = "zhonz_patience_hold_ticks";
    private static final String KEY_PATIENCE_READY = "zhonz_patience_ready";
    // 49. 不停狩
    // 53. 加速的未来
    private static final String KEY_ACCELERATED_LAST_DODGE = "zhonz_accelerated_last_dodge";
    // 56. 惨白的午夜

    // ===== 新附魔(73-89)数据键 =====
    private static final String KEY_KEEN_STACKS = "zhonz_keen_stacks";
    private static final String KEY_KEEN_LAST = "zhonz_keen_last_tick";
    private static final String KEY_SHATTER_STACKS = "zhonz_shatter_stacks";
    private static final String KEY_SHATTER_LAST = "zhonz_shatter_last_tick";
    private static final String KEY_MOURNING_LAST = "zhonz_mourning_last_damage";
    private static final String KEY_CHAIN_UNTIL = "zhonz_heaven_chain_until";
    private static final String KEY_CHAIN_PREV_DURATION = "zhonz_heaven_chain_prev_duration";
    // 88. 天之锁: "上一次触发时刻" —— 文档要求按**触发间隔**判 10 秒, 不能用到期时刻(KEY_CHAIN_UNTIL)
    private static final String KEY_CHAIN_LAST_TRIGGER = "zhonz_heaven_chain_last_trigger";
    private static final String KEY_TITAN_ELITE = "zhonz_elite"; // 泰坦: 自定义精英标记(置于实体 persistent data)
    private static final String KEY_HYPERTHYMESIA_LAST = "zhonz_hyperthymesia_last";
    private static final ResourceLocation FLIPPING_COIN_MAX_HP = rl("flipping_coin_max_hp");
    private static final ResourceLocation FLIPPING_COIN_TARGET_MAX_HP = rl("flipping_coin_target_max_hp");
    // ===== Apothic Attributes 接入用修饰符 ID =====
    private static final ResourceLocation FOREKNOWLEDGE_DODGE_MODIFIER = rl("foreknowledge_dodge");
    private static final ResourceLocation PRIMAL_ATTACK_SPEED_MODIFIER = rl("primal_attack_speed");
    private static final ResourceLocation PRIMAL_MOVE_MODIFIER = rl("primal_move");
    private static final ResourceLocation PRIMAL_MINING_MODIFIER = rl("primal_mining");
    private static final ResourceLocation PRIMAL_DRAW_MODIFIER = rl("primal_draw");
    // ===== 新附魔(45-53)修饰符 ID =====
    private static final ResourceLocation ACCELERATED_DAMAGE_MODIFIER = rl("accelerated_future_damage");
    private static final ResourceLocation ACCELERATED_ATTACK_SPEED_MODIFIER = rl("accelerated_future_attack_speed");

    private static final ResourceLocation SOLEMN_DRAW = rl("solemn_draw");
    private static final ResourceLocation SHARPEN_PIERCE = rl("sharpen_pierce");
    private static final ResourceLocation HYPERTHYMESIA_HP = rl("hyperthymesia_hp");
    private static final ResourceLocation SOJOURNER_MOVE = rl("sojourner_move");
    private static final ResourceLocation SHATTER_PIERCE = rl("shatter_pierce");
    // ===== Registration =====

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
        NeoForge.EVENT_BUS.register(ModTestCommands.class);
        // 永劫回归(#59)的重建侧: 启动时(世界加载前)清理待重置的旧地形
        NeoForge.EVENT_BUS.register(EternalReturnEvents.class);
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        ModTestCommands.register(event.getDispatcher());
    }

    // ===================================================================
    // Utility Methods
    // ===================================================================

    private static List<LivingEntity> getNearbySameType(LivingEntity center, double radius) {
        EntityType<?> type = center.getType();
        List<LivingEntity> result = new ArrayList<>();
        for (LivingEntity living : center.level().getEntitiesOfClass(LivingEntity.class, center.getBoundingBox().inflate(radius))) {
            if (living != center && living.isAlive() && living.getType() == type) {
                result.add(living);
            }
        }
        return result;
    }

    private static List<LivingEntity> getNearbySameTypeWithFishball(LivingEntity center, double radius) {
        List<LivingEntity> sameType = getNearbySameType(center, radius);
        List<LivingEntity> result = new ArrayList<>();
        for (LivingEntity living : sameType) {
            if (getEnchantmentLevel(living, ModEnchantments.FISHBALL) > 0) {
                result.add(living);
            }
        }
        return result;
    }

    private static CompoundTag getEntityData(LivingEntity entity) {
        return EntityDataStorage.getEntityData(entity);
    }

    private static void removeEffects(LivingEntity entity, boolean beneficial) {
        // 缺陷修复(运行时已复现): 原版 getActiveEffects() 返回 activeEffects 的 live view,
        // 边遍历边 removeEffect 会在"同时存在 2 个符合条件的效果"时抛
        // ConcurrentModificationException, 而调用点在 PlayerTick 里 → 直接崩 tick。
        // 先快照再删即可(与同文件既有安全写法一致)。
        var snapshot = new java.util.ArrayList<MobEffectInstance>(entity.getActiveEffects());
        for (MobEffectInstance effect : snapshot) {
            if (effect.getEffect().value().isBeneficial() == beneficial) {
                entity.removeEffect(effect.getEffect());
            }
        }
    }

    private static boolean isMeleeWeapon(ItemStack stack) {
        if (stack.isEmpty()) return false;
        Item item = stack.getItem();
        return item != Items.BOW && item != Items.CROSSBOW && item != Items.TRIDENT
                && item != Items.FISHING_ROD;
    }

    private static boolean isRangedWeapon(ItemStack stack) {
        if (stack.isEmpty()) return false;
        Item item = stack.getItem();
        return item == Items.BOW || item == Items.CROSSBOW || item == Items.TRIDENT;
    }

    private static void tickCooldown(CompoundTag data, String key) {
        int cd = data.getInt(key);
        if (cd > 0) {
            data.putInt(key, cd - 1);
        }
    }

    // ===================================================================
    // LivingIncomingDamageEvent - Pre-armor damage routing
    // ===================================================================

    @SubscribeEvent
    public static void onLivingHurt(LivingIncomingDamageEvent event) {
        LivingEntity defender = event.getEntity();
        if (defender.level().isClientSide()) return;

        // 缺陷修复: 事件已被取消时不得再执行"改伤害/改血量"的动作。
        // 取消意味着这次伤害不会发生(闪避成功、或别的 mod 取消了它), 但原实现继续往下走,
        // 于是被闪避的伤害仍会进入 tryFinale(×100000 伤害 + 扣光武器耐久)与
        // tryHarvest(血量阈值直接处决) —— 闪避/无敌形同虚设。
        // 同一文件 443 行在闪避判定里已用 isCanceled() 表示"闪避成功", 这里只是把同一语义补齐。
        if (event.isCanceled()) return;

        DamageSource source = event.getSource();
        Entity attackerEntity = source.getEntity();
        float rawDamage = event.getAmount();

        if (attackerEntity instanceof LivingEntity attacker) {
            // --- 18. 剥壳 Shell Strip: record pre-armor damage for the armor-reduction bonus ---
            if (getMainHandEnchantmentLevel(attacker, ModEnchantments.SHELL_STRIP) > 0) {
                getEntityData(defender).putFloat(KEY_SHELL_STRIP_RAW, rawDamage);
            }

            // --- 1. 终结 Finale: melee weapon with attack-damage >= 7 deals 100000x damage ---
            if (!tryFinale(attacker, defender, source, rawDamage, event)) return;

            // --- 3. 收割 Harvest: instant kill if post-damage HP <= 10%/20%/30% ---
            if (!tryHarvest(attacker, defender, source, rawDamage, event)) return;
        }

        // --- 33. 不完整的预知眼 Incomplete Foreknowledge Eye: dodge incoming attack ---
        if (!tryForeknowledgeDodge(defender, event)) {
            // 倏忽恩赐: fall through only when foreknowledge eye did not trigger
            recordFleetingGrace(defender, rawDamage);
        }

        // --- 44. 哭泣之子: 主手持有时免疫火焰伤害 ---
        applyWeepingChildImmunity(defender, event);
        // --- 26. 假面的愚者: 佩戴者受击时获得随机增益/减益 ---
        applyFoolsMaskOnHit(defender);
        // --- 73-89 防御侧(免疫/保命/标记副作用; 易伤/减伤乘法已迁 incoming_damage 通道) ---
        applyUnyieldingFateInvuln(defender, event);
        applyEyeLampMark(defender, event);
    }

    private static boolean tryFinale(LivingEntity attacker, LivingEntity defender, DamageSource source,
                                     float rawDamage, LivingIncomingDamageEvent event) {
        int finaleLevel = getMainHandEnchantmentLevel(attacker, ModEnchantments.FINALE);
        if (finaleLevel <= 0) return true;

        ItemStack mainHand = attacker.getMainHandItem();
        if (!isMeleeWeapon(mainHand)) return true;
        if (attacker.getAttributeValue(Attributes.ATTACK_DAMAGE) < 7.0) return true;

        if (LOGGER.isDebugEnabled()) {
            LOGGER.debug("[Finale] Triggered! 100000x damage");
        }
        float newDamage = rawDamage * 100000.0f;
        event.setCanceled(true);

        if (mainHand.isDamageableItem()) {
            int durabilityCost = Math.min((int) newDamage, mainHand.getMaxDamage() - mainHand.getDamageValue());
            if (durabilityCost > 0) {
                mainHand.hurtAndBreak(durabilityCost, attacker, EquipmentSlot.MAINHAND);
            }
        }
        float newHealth = Math.max(0, defender.getHealth() - newDamage);
        defender.setHealth(newHealth);
        if (newHealth <= 0) {
            defender.die(source);
        }
        return false;
    }

    private static boolean tryHarvest(LivingEntity attacker, LivingEntity defender, DamageSource source,
                                      float rawDamage, LivingIncomingDamageEvent event) {
        int harvestLevel = getMainHandEnchantmentLevel(attacker, ModEnchantments.HARVEST);
        if (harvestLevel <= 0) return true;

        float remainingHp = defender.getHealth() - rawDamage;
        float threshold = defender.getMaxHealth() * (0.1f * harvestLevel);
        if (LOGGER.isDebugEnabled()) {
            LOGGER.debug("[Harvest] Pre-armor check: level={}, hp={}, rawDmg={}, remaining={}, threshold={}",
                    harvestLevel, defender.getHealth(), rawDamage, remainingHp, threshold);
        }
        if (remainingHp > 0 && remainingHp <= threshold) {
            if (LOGGER.isDebugEnabled()) {
                LOGGER.debug("[Harvest] Triggered! Instant kill");
            }
            event.setCanceled(true);
            defender.setHealth(0);
            defender.die(source);
            return false;
        }
        return true;
    }

    /**
     * 不完整的预知眼:闪避判定由 Apothic Attributes 的 DODGE_CHANCE 属性执行。
     *
     * 事件顺序:本模组将 apothic_attributes 声明为必需依赖,Apothic 的 dodge
     * (LivingIncomingDamageEvent) 处理器先于本方法注册,因此先执行。
     * - 事件被 Apothic 取消 => 闪避成功,补上设计的 1/4 格位移;
     * - 事件未被取消 => 闪避失败,概率 -10%。
     */
    private static boolean tryForeknowledgeDodge(LivingEntity defender, LivingIncomingDamageEvent event) {
        if (getSlotEnchantmentLevel(defender, ModEnchantments.INCOMPLETE_FOREKNOWLEDGE_EYE, EquipmentSlot.HEAD) <= 0) {
            return false;
        }
        CompoundTag data = getEntityData(defender);
        data.putLong(KEY_FOREKNOWLEDGE_LAST_COMBAT, defender.level().getGameTime());

        if (event.isCanceled()) {
            // Apothic 已判定闪避成功:按文档向 5 个方向之一位移 1/4 格
            displaceForeknowledgeEyeDodge(defender);
            if (LOGGER.isDebugEnabled()) {
                LOGGER.debug("[ForeknowledgeEye] Dodged via Apothic! entity={}", defender.getName().getString());
            }
            return true;
        }

        // Apothic 事件未拦截时兜底: 该 tick 的确定性闪避判定为真则自行闪避(兼容事件顺序差异)
        if (dev.shadowsoffire.apothic_attributes.impl.AttributeEvents.isDodging(defender)) {
            displaceForeknowledgeEyeDodge(defender);
            event.setCanceled(true);
            if (LOGGER.isDebugEnabled()) {
                LOGGER.debug("[ForeknowledgeEye] Dodged via fallback (apoth isDodging)! entity={}", defender.getName().getString());
            }
            return true;
        }

        // 闪避失败:概率 -10%,下次 tick 同步到 DODGE_CHANCE 修饰。
        // 文档 #33(ENCHANTMENTS.md:195 / README.md:322):「每次闪避失败降低 10% 的闪避概率」,
        // 文档未给下限 —— 80% 起算第 8 次即 0%。原实现钳 5% 下限, 与文档不符;
        // 现只钳概率自身的下界 0(不再提前停在 5%)。
        float prob = data.contains(KEY_FOREKNOWLEDGE_DODGE) ? data.getFloat(KEY_FOREKNOWLEDGE_DODGE) : 0.80f;
        float newProb = Math.max(0.0f, prob - 0.10f);
        data.putFloat(KEY_FOREKNOWLEDGE_DODGE, newProb);
        data.putFloat(KEY_FOREKNOWLEDGE_DODGE_APPLIED, -1.0f); // 强制下次 tick 重新同步
        if (LOGGER.isDebugEnabled()) {
            // 诊断:Apothic 的属性值与该 tick 的确定性闪避判定
            var dodgeAttr = defender.getAttribute(ALObjects.Attributes.DODGE_CHANCE);
            LOGGER.debug("[ForeknowledgeEye] Dodge failed! newProb={} dodgeChance={} apothIsDodging={}",
                    newProb,
                    dodgeAttr != null ? dodgeAttr.getValue() : -1.0,
                    dev.shadowsoffire.apothic_attributes.impl.AttributeEvents.isDodging(defender));
        }
        return false;
    }

    /**
     * 文档 #33(ENCHANTMENTS.md:195 / README.md:322):「受到攻击前向**左/后/右/左后/右后**移动
     * **1/4 格**」。原实现取随机 360° 角度(可能朝攻击者方向位移),与文档列出的 5 个方向不符。
     *
     * <p>下表为相对受击者视线的偏航偏移;MC 约定 yaw 0 = 朝 +Z, 位移向量 = (-sin yaw, cos yaw),
     * 因此 左 = -90°、后 = 180°、右 = +90°、左后 = -135°、右后 = +135°。
     */
    private static void displaceForeknowledgeEyeDodge(LivingEntity defender) {
        final float[] docDirections = {-90.0f, 180.0f, 90.0f, -135.0f, 135.0f}; // 左/后/右/左后/右后
        double rad = Math.toRadians(defender.getYRot() + docDirections[RANDOM.nextInt(docDirections.length)]);
        defender.teleportTo(defender.getX() - Math.sin(rad) * 0.25,
                defender.getY(),
                defender.getZ() + Math.cos(rad) * 0.25);
    }

    private static void recordFleetingGrace(LivingEntity defender, float rawDamage) {
        if (getEnchantmentLevel(defender, ModEnchantments.FLEETING_GRACE) <= 0) return;
        CompoundTag data = getEntityData(defender);
        data.putFloat(KEY_FLEETING_GRACE_STORED, data.getFloat(KEY_FLEETING_GRACE_STORED) + rawDamage);
    }

    // ===================================================================
    // LivingDamageEvent.Pre - Post-armor damage pipeline
    // ===================================================================

    /**
     * 文档 #75(ENCHANTMENTS.md L490):「装备者生命值**不会低于 1**」。
     *
     * <p>护甲前的 {@link #applyUnyieldingFateInvuln} 只把量压到 {@code health - 1}, 而护甲后
     * 管线还会乘 {@code incoming_damage}(易伤 &gt; 1, 如燃烧的黄昏/海疆/先知)—— 那次乘算能把
     * 这条保命击穿, 于是"不会低于 1"的承诺在易伤叠加下失效。
     *
     * <p>因此用**最低优先级**在所有结算之后再兜一次底: 对穿着唯有命运的受击者,
     * 把最终伤害钳到 {@code health - 1}(生命已是 1 时钳到 0, 即本次伤害不再致命)。
     * 这是文档明确承诺的行为, 与 manifest / return_from_hell 等其它免死路径互不冲突。
     */
    @SubscribeEvent(priority = net.neoforged.bus.api.EventPriority.LOWEST)
    public static void enforceUnyieldingFateFloor(LivingDamageEvent.Pre event) {
        LivingEntity defender = event.getEntity();
        if (defender.level().isClientSide()) return;
        if (!WeepingFireHelper.wearsUnyieldingFate(defender)) return;
        float floor = Math.max(0.0F, defender.getHealth() - 1.0F);
        if (event.getNewDamage() > floor) {
            if (LOGGER.isDebugEnabled()) {
                LOGGER.debug("[UnyieldingFate] 保命兜底: {} -> {} (health={})",
                        event.getNewDamage(), floor, defender.getHealth());
            }
            event.setNewDamage(floor);
        }
    }

    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent.Pre event) {
        LivingEntity defender = event.getEntity();
        if (defender.level().isClientSide()) return;

        DamageSource source = event.getSource();
        Entity attackerEntity = source.getEntity();
        float amount = event.getNewDamage();

        if (attackerEntity instanceof LivingEntity attacker) {
            DamageSettlement.refreshAttack(EVENT_COND_CTX, attacker);
            amount = applyAttackerEnchantments(attacker, defender, source, amount);
            // 庄严哀悼: 以最终伤害记录"本次命中伤害"(击杀溅射基准)
            if (attacker instanceof Player mourner) {
                recordMourningDamage(mourner, amount);
            }
        }
        // 保留原顺序：先取装备快照，再处理转移、回复等副作用，最后读取本次命中的标记。
        DamageSettlement.refreshIncoming(defender, IncomingDamageRules.equipment(LEVELS, defender));
        amount = applyDefenderEnchantments(defender, source, amount);
        amount = DamageSettlement.incoming(defender, amount, IncomingDamageRules.onHit(LEVELS, defender, source));

        if (LOGGER.isDebugEnabled()) {
            LOGGER.debug("[DamageEvent] Final amount={} (original={})", amount, event.getOriginalDamage());
        }
        event.setNewDamage(amount);

        // --- 36. 舍吾皮肉 → 37. 断汝筋骨: switch enchantment after being hit ---
        tryFleshToBoneBreak(defender);
    }

    private static void tryFleshToBoneBreak(LivingEntity defender) {
        ItemStack weapon = defender.getMainHandItem();
        if (weapon.isEmpty()) return;
        Holder<Enchantment> fleshHolder = ModEnchantments.getHolder(ModEnchantments.FLESH_SACRIFICE);
        if (weapon.getEnchantmentLevel(fleshHolder) <= 0) return;
        Holder<Enchantment> boneHolder = ModEnchantments.getHolder(ModEnchantments.BONE_BREAK);

        ItemEnchantments current = weapon.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(current);
        mutable.set(fleshHolder, 0); // remove old
        mutable.set(boneHolder, 1);  // add new
        weapon.set(DataComponents.ENCHANTMENTS, mutable.toImmutable());

        // Record the switch tick for the 3-second timer
        if (defender instanceof Player player) {
            player.getPersistentData().putLong(KEY_BONE_BREAK_SWITCH_TICK, player.tickCount);
        }
        if (LOGGER.isDebugEnabled()) {
            LOGGER.debug("[FleshSacrifice] Switched to Bone Break on {}'s weapon at tick {}",
                    defender.getName().getString(), defender.tickCount);
        }
    }

    private static float applyAttackerEnchantments(LivingEntity attacker, LivingEntity defender,
                                                   DamageSource source, float amount) {
        ItemStack mainHand = attacker.getMainHandItem();

        // 预知眼:主动攻击也计入战斗时间(恢复判定用)
        if (attacker instanceof Player p && getSlotEnchantmentLevel(p, ModEnchantments.INCOMPLETE_FOREKNOWLEDGE_EYE, EquipmentSlot.HEAD) > 0) {
            getEntityData(p).putLong(KEY_FOREKNOWLEDGE_LAST_COMBAT, p.level().getGameTime());
        }

        // 每次命中独立计算固定加伤。下方范围攻击会同步触发新的伤害事件。
        double sanction = sanctionDamage(attacker, defender);
        applyMySeaDomainMark(attacker, defender);
        applyAreaStrike(attacker, defender, source, mainHand, amount);
        applySelfDoubt(attacker, defender);
        applyBloodWeepCost(attacker);
        applyShellStrip(attacker, defender, amount);
        applySuppression(attacker, defender);
        amount = applyExplosiveDawn(attacker, defender, source, mainHand, amount);
        double grace = consumeFleetingGrace(attacker);
        applyFlippingCoin(attacker, defender);
        applyGrievousWound(attacker, defender);
        applyFinalCountdown(attacker, defender);
        applyEraseMe(attacker, defender, source);
        double fleet = recordFleetFootsteps(attacker, amount);
        applyRhythm(attacker);
        applyWeepingChildIgnite(attacker, defender);
        applyBurningDusk(attacker, defender);
        applyViolentPulseAttack(attacker);
        applyCeaselessHuntStack(attacker);
        applyNewSun(attacker, defender);
        applyHaltSlow(attacker, defender);
        applyPaleMidnightMark(attacker, defender);
        if (attacker instanceof Player p) {
            CompoundTag pdata = p.getPersistentData();
            applyKeenWill(p, pdata, p.tickCount); // 叠层并立即把基础攻击+1 同步到 ATTACK_DAMAGE
            WinterMark.apply(LEVELS, p, defender);
            gainShatterStack(p, pdata, p.tickCount);
            tryHeavenChain(defender, source);
        }
        return DamageSettlement.attack(EVENT_COND_CTX, attacker, defender, amount,
                new DamageSettlement.FlatDamage(sanction, grace, fleet));
    }

    private static double sanctionDamage(LivingEntity attacker, LivingEntity defender) {
        int level = getMainHandEnchantmentLevel(attacker, ModEnchantments.SANCTION);
        return level > 0 ? defender.getMaxHealth() * (0.01F * level) : 0.0D;
    }

    /** 11. 我的海疆攻击加成(+60%)已迁入 bonus_damage 事件临时通道; 此函数仅保留标记副作用。 */
    private static void applyMySeaDomainMark(LivingEntity attacker, LivingEntity defender) {
        if (getMainHandEnchantmentLevel(attacker, ModEnchantments.MY_SEA_DOMAIN) <= 0) return;
        if (attacker.getMainHandItem().getItem() != Items.TRIDENT) return;
        IncomingDamageRules.markSea(getEntityData(defender), defender.level().getGameTime());
    }

    private static void applyAreaStrike(LivingEntity attacker, LivingEntity defender, DamageSource source,
                                        ItemStack mainHand, float amount) {
        if (areaStrikeSplashing) return; // 重入: 溅射伤害不再触发本附魔
        int areaStrikeLevel = getMainHandEnchantmentLevel(attacker, ModEnchantments.AREA_STRIKE);
        if (areaStrikeLevel <= 0 || !isRangedWeapon(mainHand)) return;
        // 已附魔事件判定: 必须是远程投射物的落点(手持远程武器做近战不触发), 与描述"攻击落点"一致
        if (!(source.getDirectEntity() instanceof Projectile)) return;

        double radius = areaStrikeLevel * 2.0; // 2/4/6 格
        float aoeRatio = areaStrikeLevel == 1 ? 0.30f : (areaStrikeLevel == 2 ? 0.40f : 0.55f);
        float aoeDamage = amount * aoeRatio;
        areaStrikeSplashing = true;
        try {
            for (LivingEntity nearby : defender.level().getEntitiesOfClass(LivingEntity.class,
                    defender.getBoundingBox().inflate(radius))) {
                if (nearby == defender || nearby == attacker || !nearby.isAlive() || !attacker.canAttack(nearby)) {
                    continue;
                }
                // 文档 #12(ENCHANTMENTS.md:82 / README.md:138):「半径 2/4/6 格造成原伤害
                // 30%/40%/55% 的伤害」—— 半径内是**固定档位**, 不是随距离线性衰减
                // (原实现乘 falloff = 1-dist/radius, 只有圆心命中文档值, 边缘趋 0, 已删)。
                nearby.hurt(source, aoeDamage);
            }
        } finally {
            areaStrikeSplashing = false;
        }
    }

    private static void applySelfDoubt(LivingEntity attacker, LivingEntity defender) {
        if (getEnchantmentLevel(attacker, ModEnchantments.SELF_DOUBT) <= 0) return;
        if (RANDOM.nextFloat() >= 0.20f) return;

        for (MobEffectInstance effect : defender.getActiveEffects()) {
            if (effect.getEffect().value().isBeneficial()) {
                defender.removeEffect(effect.getEffect());
                attacker.addEffect(new MobEffectInstance(effect.getEffect(), effect.getDuration(), effect.getAmplifier()));
                return;
            }
        }
    }

    /** 16. 血泣: 攻击自伤副作用(10/7/4 点), 加成 +20/30/45% 已迁入 bonus_damage 事件临时通道。 */
    private static void applyBloodWeepCost(LivingEntity attacker) {
        int bloodWeepLevel = getMainHandEnchantmentLevel(attacker, ModEnchantments.BLOOD_WEEP);
        if (bloodWeepLevel <= 0) return;
        float hpCost = bloodWeepLevel == 1 ? 10.0f : (bloodWeepLevel == 2 ? 7.0f : 4.0f);
        attacker.setHealth(Math.max(0, attacker.getHealth() - hpCost));
    }

    private static void applyShellStrip(LivingEntity attacker, LivingEntity defender, float amount) {
        if (getMainHandEnchantmentLevel(attacker, ModEnchantments.SHELL_STRIP) <= 0) return;
        CompoundTag defenderData = getEntityData(defender);
        if (!defenderData.contains(KEY_SHELL_STRIP_RAW)) return;

        float rawDamage = defenderData.getFloat(KEY_SHELL_STRIP_RAW);
        float reducedByArmor = rawDamage - amount;
        if (reducedByArmor <= 0) {
            defenderData.remove(KEY_SHELL_STRIP_RAW);
            return;
        }

        // Stacking percentage: 40% -> 75% (+5% per consecutive hit on the same target)
        String percentKey = "zhonz_shell_strip_percent_" + attacker.getId();
        float currentPercent = defenderData.contains(percentKey) ? defenderData.getFloat(percentKey) : 0.40f;
        // 文档 #18(ENCHANTMENTS.md:112, README.md:186): 基准 **40%**, 之后每次命中 +5% 直到 75%。
        // 因此本次伤害必须用"当前已存百分比"(无记录 = 0.40 基准), **算完再**写回 +5%;
        // 原实现先 +5% 再算伤害, 使首击变成 45%。
        float trueDamagePercent = currentPercent;
        float trueDamage = reducedByArmor * trueDamagePercent;
        defenderData.putFloat(percentKey, Math.min(0.75f, currentPercent + 0.05f));

        if (trueDamage > 0) {
            defender.setHealth(Math.max(0, defender.getHealth() - trueDamage));
            if (LOGGER.isDebugEnabled()) {
                LOGGER.debug("[ShellStrip] {}% true damage: {} (reducedByArmor={})",
                        (int) (trueDamagePercent * 100), trueDamage, reducedByArmor);
            }
        }
        defenderData.remove(KEY_SHELL_STRIP_RAW);
    }

    private static void applySuppression(LivingEntity attacker, LivingEntity defender) {
        if (getMainHandEnchantmentLevel(attacker, ModEnchantments.SUPPRESSION) <= 0) return;
        // 文档 #22(ENCHANTMENTS.md L133): "被攻击目标**无法移动 6 秒**;使用后武器损毁"。
        //  - 时长: 120 tick = 6 秒 ✓
        //  - "无法移动": 原实现是 amplifier 5(Slowness VI = -90%), 只是"几乎不能动", 与文档不符。
        //    改为 amplifier 255 —— 原版把放大等级钳在 [0,255], 移速属性由此被压到下限 0,
        //    即真正意义上的无法移动(MobEffectInstance 的 amplifier 走 VarInt 同步, 不会字节溢出)。
        defender.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 255));
        // 文档同句: "使用后武器损毁" → 清空主手(与文档一致, 保留)
        attacker.getMainHandItem().setCount(0);
    }

    private static float applyExplosiveDawn(LivingEntity attacker, LivingEntity defender, DamageSource source,
                                            ItemStack mainHand, float amount) {
        if (explosiveDawnSplashing) return amount; // 重入: 溅射伤害不再触发本附魔
        if (getMainHandEnchantmentLevel(attacker, ModEnchantments.EXPLOSIVE_DAWN) <= 0
                || mainHand.getItem() != Items.CROSSBOW) {
            return amount;
        }
        // 已附魔事件判定: 必须是弩箭投射物命中(手持弩做近战不触发), 与描述"弩的伤害"一致
        if (!(source.getDirectEntity() instanceof Projectile)) {
            return amount;
        }
        // 25. 爆裂黎明: 弩的伤害 +300% → 直击 ×4; 溅射中心 = 直击(已×4)的 100%, 15 格外 0%
        explosiveDawnSplashing = true;
        try {
            float boosted = amount * 4.0f;
            double splashRadius = 15.0;
            // 三次大范围溅射
            for (int wave = 0; wave < 3; wave++) {
                double waveRadius = splashRadius * (0.6 + 0.2 * wave);
                for (LivingEntity nearby : defender.level().getEntitiesOfClass(LivingEntity.class,
                        defender.getBoundingBox().inflate(waveRadius))) {
                    if (nearby == defender || nearby == attacker || !nearby.isAlive() || !attacker.canAttack(nearby)) {
                        continue;
                    }
                    float falloff = (float) Math.max(0, 1.0 - (nearby.distanceTo(defender) / waveRadius));
                    nearby.hurt(source, boosted * falloff);
                }
            }
            getEntityData(attacker).putBoolean(KEY_EXPLOSIVE_DAWN_RELOADING, true);
            return boosted;
        } finally {
            explosiveDawnSplashing = false;
        }
    }

    /**
     * 假面的愚者: 佩戴者**受到攻击时**获得随机增益(幸运)或减益(不幸)。
     * 随机乘数 ×(1~3)/×(0.01~1) 已迁 EventDamageConditions.computeConditionalMultiplier。
     * 文档 #26(ENCHANTMENTS.md:155-156 / README.md:256-258)只写了"受到攻击时",
     * 攻击侧的发放(原 applyFoolsMaskSideEffects)已删。
     */
    private static void applyFoolsMaskOnHit(LivingEntity defender) {
        if (getSlotEnchantmentLevel(defender, ModEnchantments.FOOLS_MASK, EquipmentSlot.HEAD) <= 0) return;
        CompoundTag data = getEntityData(defender);
        if (data.getBoolean(KEY_FOOLS_MASK_LUCKY)) {
            applyRandomBuff(defender);
        } else {
            applyRandomDebuff(defender);
        }
    }

    /** 倏忽恩赐在原来的命中阶段消耗记录，固定加伤延迟到结算时写入。 */
    private static double consumeFleetingGrace(LivingEntity attacker) {
        if (getEnchantmentLevel(attacker, ModEnchantments.FLEETING_GRACE) <= 0) return 0.0D;
        CompoundTag data = getEntityData(attacker);
        float stored = data.getFloat(KEY_FLEETING_GRACE_STORED);
        if (stored <= 0) return 0.0D;
        data.putFloat(KEY_FLEETING_GRACE_STORED, 0);
        return stored * 2.0D;
    }

    private static void applyFlippingCoin(LivingEntity attacker, LivingEntity defender) {
        if (getMainHandEnchantmentLevel(attacker, ModEnchantments.FLIPPING_COIN) <= 0) return;

        CompoundTag attackerData = getEntityData(attacker);
        int attackStacks = attackerData.getInt(KEY_FLIPPING_COIN_ATTACK_STACKS);
        if (attackStacks < 3) {
            attackStacks++;
            attackerData.putInt(KEY_FLIPPING_COIN_ATTACK_STACKS, attackStacks);
            attacker.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, Integer.MAX_VALUE, attackStacks - 1, false, false));
            var maxHp = attacker.getAttribute(Attributes.MAX_HEALTH);
            if (maxHp != null) {
                maxHp.removeModifier(FLIPPING_COIN_MAX_HP);
                maxHp.addPermanentModifier(new AttributeModifier(
                        FLIPPING_COIN_MAX_HP, attackStacks, AttributeModifier.Operation.ADD_VALUE));
                attacker.setHealth(attacker.getHealth() + 1.0f);
            }
        }

        CompoundTag defenderData = getEntityData(defender);
        int targetStacks = defenderData.getInt(KEY_FLIPPING_COIN_TARGET_STACKS);
        if (targetStacks < 3) {
            targetStacks++;
            defenderData.putInt(KEY_FLIPPING_COIN_TARGET_STACKS, targetStacks);
            defender.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 600, targetStacks - 1));
            var maxHp = defender.getAttribute(Attributes.MAX_HEALTH);
            if (maxHp != null) {
                maxHp.removeModifier(FLIPPING_COIN_TARGET_MAX_HP);
                maxHp.addPermanentModifier(new AttributeModifier(
                        FLIPPING_COIN_TARGET_MAX_HP, -targetStacks, AttributeModifier.Operation.ADD_VALUE));
                defender.setHealth(Math.min(defender.getHealth(), (float) maxHp.getValue()));
            }
        }
    }

    private static void applyGrievousWound(LivingEntity attacker, LivingEntity defender) {
        if (getMainHandEnchantmentLevel(attacker, ModEnchantments.GRIEVOUS_WOUND) <= 0) return;
        TimedCombatEffects.wound(defender);
    }

    private static String getMobTypeId(LivingEntity entity) {
        return EntityType.getKey(entity.getType()).toString(); // e.g. "minecraft:zombie"
    }

    public static int getBloodPathKillCount(ItemStack weapon, String mobKey) {
        CustomData customData = weapon.get(DataComponents.CUSTOM_DATA);
        if (customData == null) return 0;
        CompoundTag root = customData.copyTag();
        if (!root.contains(BLOOD_PATH_TAG, CompoundTag.TAG_COMPOUND)) return 0;
        CompoundTag killsTag = root.getCompound(BLOOD_PATH_TAG);
        return killsTag.contains(mobKey, CompoundTag.TAG_INT) ? killsTag.getInt(mobKey) : 0;
    }

    public static void incrementBloodPathKill(ItemStack weapon, String mobKey) {
        CustomData.update(DataComponents.CUSTOM_DATA, weapon, root -> {
            CompoundTag killsTag;
            if (root.contains(BLOOD_PATH_TAG, CompoundTag.TAG_COMPOUND)) {
                killsTag = root.getCompound(BLOOD_PATH_TAG);
            } else {
                killsTag = new CompoundTag();
                root.put(BLOOD_PATH_TAG, killsTag);
            }
            int current = killsTag.contains(mobKey, CompoundTag.TAG_INT) ? killsTag.getInt(mobKey) : 0;
            killsTag.putInt(mobKey, current + 1);
        });
    }

    public static CompoundTag getBloodPathKillTag(ItemStack weapon) {
        CustomData customData = weapon.get(DataComponents.CUSTOM_DATA);
        if (customData == null) return new CompoundTag();
        CompoundTag root = customData.copyTag();
        if (!root.contains(BLOOD_PATH_TAG, CompoundTag.TAG_COMPOUND)) return new CompoundTag();
        return root.getCompound(BLOOD_PATH_TAG);
    }

    public static void setBloodPathKillTag(ItemStack weapon, CompoundTag killCounts) {
        CustomData.update(DataComponents.CUSTOM_DATA, weapon, root -> {
            root.put(BLOOD_PATH_TAG, killCounts.copy());
        });
    }

    private static float applyDefenderEnchantments(LivingEntity defender, DamageSource source, float amount) {
        Entity attackerEntity = source.getEntity();
        applyGemUmbrella(defender, attackerEntity);
        amount = applyFishballTransfer(defender, source, amount); // 转移出去的部分从本次伤害里扣除
        applyEmergencyRescue(defender, amount);
        // 终点倒计时: 倒计时期间累积目标受到的伤害
        TimedCombatEffects.recordDamage(defender, amount);
        return amount;
    }

    /** 伤害已扣除后再回血，避免满血时治疗被吞掉。 */
    @SubscribeEvent
    public static void onDeepSeasGraceDamage(LivingDamageEvent.Post event) {
        LivingEntity defender = event.getEntity();
        if (defender.level().isClientSide() || !defender.isAlive() || event.getNewDamage() <= 0) return;
        applyDeepSeasGrace(defender);
    }

    private static void applyGemUmbrella(LivingEntity defender, Entity attackerEntity) {
        if (getSlotEnchantmentLevel(defender, ModEnchantments.GEM_UMBRELLA, EquipmentSlot.LEGS) <= 0) return;
        if (!(attackerEntity instanceof LivingEntity attacker)) return;

        // Knock attacker 10 blocks away and up
        Vec3 knockDir = defender.position().vectorTo(attacker.position()).normalize().scale(10.0);
        attacker.setDeltaMovement(knockDir.x, Math.abs(knockDir.y) + 0.5, knockDir.z);
        attacker.hurtMarked = true;

        // Drop 1-5 random minerals at the attacker's location
        if (attacker.level() instanceof ServerLevel serverLevel) {
            int quantity = 1 + RANDOM.nextInt(5);
            for (int i = 0; i < quantity; i++) {
                ItemEntity item = new ItemEntity(serverLevel,
                        attacker.getX(), attacker.getY() + 1, attacker.getZ(), getRandomMineral());
                item.setDeltaMovement(
                        (RANDOM.nextFloat() - 0.5f) * 0.3f,
                        RANDOM.nextFloat() * 0.5f,
                        (RANDOM.nextFloat() - 0.5f) * 0.3f);
                serverLevel.addFreshEntity(item);
            }
        }
    }

    private static float applyFishballTransfer(LivingEntity defender, DamageSource source, float amount) {
        // Fishball-equipped entities are tanks: they absorb 30% of nearby same-type allies' damage.
        if (getEnchantmentLevel(defender, ModEnchantments.FISHBALL) > 0) return amount;
        List<LivingEntity> nearbyWearer = getNearbySameTypeWithFishball(defender, 10.0);
        if (nearbyWearer.isEmpty()) return amount;

        // 文档 #8(ENCHANTMENTS.md:58, README.md:98): 将同类生物受到的伤害"**转移**"到装备者身上。
        // 原实现只给装备者 hurt(30%) 而原受击者的 amount 分毫未减 → 总量 130%, 是复制而非转移。
        // 改为真转移: 转移多少就从本次伤害里扣掉多少。比例文档未授权, 沿用既有 30%。
        float moved = amount * 0.3f;
        nearbyWearer.get(0).hurt(source, moved);
        if (LOGGER.isDebugEnabled()) {
            LOGGER.debug("[Fishball] Transferred {} damage from {} to fishball wearer {}",
                    moved, defender.getName().getString(),
                    nearbyWearer.get(0).getName().getString());
        }
        // 转移后原受击者只剩 70%(不足 0 时钳到 0)
        return Math.max(0.0f, amount - moved);
    }

    private static void applyEmergencyRescue(LivingEntity defender, float amount) {
        if (getEnchantmentLevel(defender, ModEnchantments.EMERGENCY_RESCUE) <= 0) return;
        CompoundTag data = getEntityData(defender);
        if (data.getInt(KEY_EMERGENCY_RESCUE_CD) > 0) return;
        float hpAfterDamage = defender.getHealth() - amount;
        if (hpAfterDamage > 5.0f || hpAfterDamage <= 0) return;

        defender.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 2));
        for (LivingEntity nearby : getNearbySameType(defender, 10.0)) {
            nearby.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 2));
        }
        data.putInt(KEY_EMERGENCY_RESCUE_CD, 200);
    }

    // ===================================================================
    // 新设计附魔: 38 终点倒计时 / 39 将我抹去 / 40 目不能追 / 41 节奏
    //            42 孤独的正午 / 43 燃烧的黄昏 / 44 哭泣之子
    // ===================================================================

    // --- 38. 终点倒计时: 命中施加倒计时 buff,期间记录目标所受伤害,结束时造成记录值10%伤害 ---
    private static void applyFinalCountdown(LivingEntity attacker, LivingEntity defender) {
        if (getMainHandEnchantmentLevel(attacker, ModEnchantments.FINAL_COUNTDOWN) <= 0) return;
        TimedCombatEffects.startCountdown(defender);
    }

    // --- 39. 将我抹去，将你也抹去: 直接杀死目标及其同类(无法正常获取) ---
    private static void applyEraseMe(LivingEntity attacker, LivingEntity defender, DamageSource source) {
        if (getMainHandEnchantmentLevel(attacker, ModEnchantments.ERASE_ME_ERASE_YOU) <= 0) return;
        EntityType<?> type = defender.getType();
        if (LOGGER.isDebugEnabled()) {
            LOGGER.debug("[EraseMe] target={} type={} pos={}", defender.getName().getString(), type, defender.blockPosition());
        }
        defender.kill();
        var box = defender.getBoundingBox().inflate(10.0);
        var entities = defender.level().getEntitiesOfClass(LivingEntity.class, box);
        if (LOGGER.isDebugEnabled()) {
            LOGGER.debug("[EraseMe] found {} living entities in range, searching for type {}", entities.size(), type);
        }
        for (LivingEntity nearby : entities) {
            boolean match = nearby != defender && nearby.isAlive() && nearby.getType() == type;
            if (LOGGER.isDebugEnabled()) {
                LOGGER.debug("[EraseMe]   entity={} type={} alive={} match={}", nearby.getName().getString(), nearby.getType(), nearby.isAlive(), match);
            }
            if (match) {
                nearby.kill();
            }
        }
    }

    // --- 40. 目不能追，耳未可即: 记录本次伤害,下次攻击额外造成其10%(flat 绝对加伤 → flat_damage 通道) ---
    private static double recordFleetFootsteps(LivingEntity attacker, float amount) {
        if (getEnchantmentLevel(attacker, ModEnchantments.FLEET_FOOTSTEPS) <= 0) return 0.0D;
        CompoundTag data = getEntityData(attacker);
        float last = data.getFloat(KEY_FLEET_LAST_ATTACK);
        float bonus = last * 0.10f;
        // 副作用保留: 记录"本次伤害+本次加成"作为下次基准(与旧链语义一致)
        data.putFloat(KEY_FLEET_LAST_ATTACK, amount + bonus);
        if (LOGGER.isDebugEnabled()) {
            LOGGER.debug("[FleetFootsteps] last={} bonus={} amount={}", last, bonus, amount);
        }
        return bonus;
    }

    // --- 41. 节奏: 攻击间隔与记录值相差 ±0.2 秒(4 tick)内则伤害 +50% ---
    // 拆解方案(round13): 计时副作用(读/写 last/recorded)保留在此链上函数;
    // 命中判定在此完成并写 KEY_RHYTHM_HIT_ATTACK 标志, ×1.5 乘伤由
    // EventDamageConditions.computeConditionalMultiplier(乘伤事件通道)在结算前读取标志并应用。
    private static void applyRhythm(LivingEntity attacker) {
        if (getMainHandEnchantmentLevel(attacker, ModEnchantments.RHYTHM) <= 0) return;
        CompoundTag data = getEntityData(attacker);
        long now = attacker.level().getGameTime();
        long last = data.getLong(KEY_RHYTHM_LAST_ATTACK);
        if (last != 0) {
            long interval = now - last;
            int recorded = data.getInt(KEY_RHYTHM_RECORDED_INTERVAL);
            if (recorded == 0) {
                data.putInt(KEY_RHYTHM_RECORDED_INTERVAL, (int) interval);
                if (LOGGER.isDebugEnabled()) {
                    LOGGER.debug("[Rhythm] recorded interval={} ticks", interval);
                }
            } else if (Math.abs(interval - recorded) <= 4) {
                if (LOGGER.isDebugEnabled()) {
                    LOGGER.debug("[Rhythm] interval={} matches recorded={} -> +50%", interval, recorded);
                }
                data.putBoolean(KEY_RHYTHM_HIT_ATTACK, true);
            } else if (LOGGER.isDebugEnabled()) {
                LOGGER.debug("[Rhythm] interval={} vs recorded={} (miss)", interval, recorded);
            }
        }
        data.putLong(KEY_RHYTHM_LAST_ATTACK, now);
    }

    // --- 42. 孤独的正午: 对着火目标伤害 +50%/×2 已迁入 EventDamageConditions.computeConditionalMultiplier(乘伤事件通道) ---

    // --- 43. 燃烧的黄昏: 对燃烧目标叠加 +10% 火焰易伤(可叠加无上限,配孤独的正午 ×2) ---
    private static void applyBurningDusk(LivingEntity attacker, LivingEntity defender) {
        if (getMainHandEnchantmentLevel(attacker, ModEnchantments.BURNING_DUSK) <= 0) return;
        if (!defender.isOnFire()) return;
        boolean noon = getMainHandEnchantmentLevel(attacker, ModEnchantments.LONELY_NOON) > 0;
        IncomingDamageRules.addBurningDusk(getEntityData(defender), defender.level().getGameTime(),
                noon ? 0.20F : 0.10F);
    }

    private static void applyWeepingChildImmunity(LivingEntity defender, LivingIncomingDamageEvent event) {
        if (getMainHandEnchantmentLevel(defender, ModEnchantments.WEEPING_CHILD) <= 0) return;
        if (WeepingFireHelper.isPiercingWeepingFire(event.getSource())) return; // 穿透优先: 不挡哭泣之火
        // 免疫所有原版火焰(IS_FIRE, 含哭泣之火的一般 is_fire 属性)
        if (event.getSource().is(net.minecraft.tags.DamageTypeTags.IS_FIRE)) {
            event.setCanceled(true);
        }
    }

    /** 44. 哭泣之子: 点燃双方 3 秒(乘伤 ×3/联动 ×2 已迁 EventDamageConditions.computeConditionalMultiplier)。 */
    private static void applyWeepingChildIgnite(LivingEntity attacker, LivingEntity defender) {
        if (getMainHandEnchantmentLevel(attacker, ModEnchantments.WEEPING_CHILD) <= 0) return;
        // 点燃双方 3 秒
        defender.setRemainingFireTicks(Math.max(defender.getRemainingFireTicks(), 60));
        attacker.setRemainingFireTicks(Math.max(attacker.getRemainingFireTicks(), 60));
    }

    // ===================================================================
    // 新附魔(45-53): 顶点/困兽之斗/剧烈搏动/耐心/不停狩/新太阳/自缚者/极速攀升/加速的未来
    // ===================================================================

    private static void applyViolentPulseAttack(LivingEntity attacker) {
        if (getSlotEnchantmentLevel(attacker, ModEnchantments.VIOLENT_PULSE, EquipmentSlot.CHEST) <= 0) return;
        // 文档 #47(ENCHANTMENTS.md:303, README.md:446): "生命低于 50%" → 严格小于
        if (attacker.getHealth() < attacker.getMaxHealth() * 0.5f && attacker.isAlive()) {
            attacker.heal(1.0f);
        }
    }

    // --- 48. 耐心: 盾牌, 举盾>5秒后下一次抵挡伤害不消耗耐久 ---
    private static void tickPatience(Player player, CompoundTag data, int tickCount) {
        boolean holding = player.isUsingItem() && player.getUseItem().is(Items.SHIELD);
        if (getSlotEnchantmentLevel(player, ModEnchantments.PATIENCE, EquipmentSlot.OFFHAND) <= 0) {
            data.remove(KEY_PATIENCE_HOLD_TICKS);
            data.remove(KEY_PATIENCE_READY);
            return;
        }
        if (!holding) {
            data.remove(KEY_PATIENCE_HOLD_TICKS);
            return;
        }
        int hold = data.getInt(KEY_PATIENCE_HOLD_TICKS) + 1;
        data.putInt(KEY_PATIENCE_HOLD_TICKS, hold);
        if (hold > 100) { // 5 秒
            data.putBoolean(KEY_PATIENCE_READY, true);
        }
    }

    // --- 49. 不停狩: 武器, 5秒内连续战斗叠层(受伤-10%/层, 伤害+5%/层, 上限5层) ---
    private static void applyCeaselessHuntStack(LivingEntity attacker) {
        if (getMainHandEnchantmentLevel(attacker, ModEnchantments.CEASELESS_HUNT) > 0) {
            IncomingDamageRules.updateHunt(EntityDataStorage.getData(attacker), attacker.level().getGameTime());
        }
    }

    // --- 50. "新太阳": 护腿, 光照越高伤害越高(15级+150%), 攻击点燃目标 ---
    private static void applyNewSun(LivingEntity attacker, LivingEntity defender) {
        if (getSlotEnchantmentLevel(attacker, ModEnchantments.NEW_SUN, EquipmentSlot.LEGS) <= 0) return;
        defender.setRemainingFireTicks(Math.max(defender.getRemainingFireTicks(), 60)); // 点燃 3 秒
        // 加伤部分已迁移到 bonus_damage 属性通道(见 EquipmentAttributeEffects.tickBonuses), 此处仅保留点燃副作用
    }

    // --- 53. 加速的未来: 头盔, 增伤=闪避率×2, 攻速=闪避率 ---
    private static void tickAcceleratedFuture(Player player, CompoundTag data) {
        int level = getSlotEnchantmentLevel(player, ModEnchantments.ACCELERATED_FUTURE, EquipmentSlot.HEAD);
        double dodge = player.getAttributeValue(ALObjects.Attributes.DODGE_CHANCE);
        if (level <= 0) {
            if (data.getFloat(KEY_ACCELERATED_LAST_DODGE) > 0) {
                addPercentBonus(player, ACCELERATED_DAMAGE_MODIFIER, 0);
                setTransient(player, Attributes.ATTACK_SPEED, ACCELERATED_ATTACK_SPEED_MODIFIER, 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
                data.putFloat(KEY_ACCELERATED_LAST_DODGE, 0);
            }
            return;
        }
        float lastDodge = data.getFloat(KEY_ACCELERATED_LAST_DODGE);
        if (Math.abs(lastDodge - dodge) < 0.001f) return;
        data.putFloat(KEY_ACCELERATED_LAST_DODGE, (float) dodge);
        // README.md:490「造成伤害时增伤等同于闪避率 × 2」→ 独立乘区 bonus_damage
        // (×(1+闪避率×2), 与旧 ATTACK_DAMAGE MULT_TOTAL 闪避率×2 完全等价);
        // 攻速那一半是属性语义, 仍留在 ATTACK_SPEED 上。
        addPercentBonus(player, ACCELERATED_DAMAGE_MODIFIER, dodge * 2.0);
        setTransient(player, Attributes.ATTACK_SPEED, ACCELERATED_ATTACK_SPEED_MODIFIER,
                dodge, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
    }

    // ===================================================================
    // 新附魔(54-72): 止步/于此显圣/惨白的午夜/悲伤的红/苦难原色/永劫回归/
    //                奢侈的希望/嗜光/畏光/礼仪/敷衍/沉默沉入沉渊/狂热撕咬光芒/
    //                噤声击坠天堂/?!合合!?/农场主的监督/花圃/光环/金酒之杯
    // ===================================================================

    // --- 54. 止步: 攻击使目标无法移动0.2秒; 对不移动目标伤害+40% ---
    /** 54. 止步: 减速副作用(0.2s)。对不动目标伤害 +40% 已迁 EventDamageConditions.computeBonusPercent。 */
    private static void applyHaltSlow(LivingEntity attacker, LivingEntity defender) {
        if (getMainHandEnchantmentLevel(attacker, ModEnchantments.HALT) <= 0) return;
        defender.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 4, 10, false, false));
    }

    // --- 56. 惨白的午夜: 头盔, 夜视/低光隐身/伤害+50%/命中敌人发光+易伤30% ---
    private static void tickPaleMidnight(Player player, int tickCount) {
        if (getSlotEnchantmentLevel(player, ModEnchantments.PALE_MIDNIGHT, EquipmentSlot.HEAD) <= 0) return;
        player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 220, 0, false, false));
        int light = player.level().getMaxLocalRawBrightness(player.blockPosition());
        if (light < 7) {
            player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 20, 0, false, false));
        }
    }

    /** 56. 惨白的午夜: 发光+易伤标记副作用。攻击伤害 +50% 已迁 EventDamageConditions.computeBonusPercent。 */
    private static void applyPaleMidnightMark(LivingEntity attacker, LivingEntity defender) {
        if (getSlotEnchantmentLevel(attacker, ModEnchantments.PALE_MIDNIGHT, EquipmentSlot.HEAD) <= 0) return;
        // 被攻击的敌人: 30 秒发光 + 易伤 30%
        defender.addEffect(new MobEffectInstance(MobEffects.GLOWING, 600, 0, false, false));
        IncomingDamageRules.markPale(getEntityData(defender), defender.level().getGameTime());
    }

    // --- 58. 苦难原色: 盔甲, 速度类属性低于默认则补回差额×2 ---
    private static void tickPrimalSuffering(Player player, CompoundTag data) {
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

    // --- 61. 嗜光: 头盔, 光照>0 持续回饱食度 ---
    private static void tickPhotophile(Player player, int tickCount) {
        if (tickCount % 40 != 0) return;
        if (getSlotEnchantmentLevel(player, ModEnchantments.PHOTOPHILE, EquipmentSlot.HEAD) <= 0) return;
        if (player.level().getMaxLocalRawBrightness(player.blockPosition()) > 0) {
            player.addEffect(new MobEffectInstance(MobEffects.SATURATION, 40, 0, false, false));
        }
    }

    @SubscribeEvent
    public static void onFerventOverheal(LivingHealEvent event) {
        CriticalSetEffects.onHeal(event);
    }

    // --- 68. "?!合合!?": 挖掘工具, 主手自动合成背包矿物块 ---
    private static void tickAutoMerge(Player player, int tickCount) {
        if (tickCount % 10 != 0) return;
        ItemStack hand = player.getMainHandItem();
        if (hand.getEnchantmentLevel(ModEnchantments.getHolder(ModEnchantments.AUTO_MERGE)) <= 0) return;
        java.util.Map<Item, Item> recipes = getMergeRecipes();
        for (java.util.Map.Entry<Item, Item> e : recipes.entrySet()) {
            Item source = e.getKey();
            Item result = e.getValue();
            int count = 0;
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                ItemStack stack = player.getInventory().getItem(i);
                if (!stack.isEmpty() && stack.is(source)) count += stack.getCount();
            }
            if (count >= 9) {
                int toRemove = 9;
                for (int i = 0; i < player.getInventory().getContainerSize() && toRemove > 0; i++) {
                    ItemStack stack = player.getInventory().getItem(i);
                    if (!stack.isEmpty() && stack.is(source)) {
                        int take = Math.min(stack.getCount(), toRemove);
                        stack.shrink(take);
                        toRemove -= take;
                    }
                }
                // 缺陷修复: 扣料后必须检查产物是否真的进了背包。
                // Inventory.add 在满包时返回 false 且什么都不放, 原实现丢掉了返回值 →
                // 9 个材料被吞掉、产物凭空消失。现在放不下就直接掉在玩家脚下(用户口径: 绝不吞材料)。
                ItemStack merged = new ItemStack(result, 1);
                if (!player.getInventory().add(merged)) {
                    player.drop(merged, false);
                }
                if (LOGGER.isDebugEnabled()) LOGGER.debug("[AutoMerge] merged 9x{} -> {}", source, result);
                break;
            }
        }
    }

    private static java.util.Map<Item, Item> getMergeRecipes() {
        java.util.Map<Item, Item> m = new java.util.HashMap<>();
        m.put(Items.RAW_IRON, Items.RAW_IRON_BLOCK);
        m.put(Items.RAW_GOLD, Items.RAW_GOLD_BLOCK);
        m.put(Items.RAW_COPPER, Items.RAW_COPPER_BLOCK);
        m.put(Items.COAL, Items.COAL_BLOCK);
        m.put(Items.IRON_INGOT, Items.IRON_BLOCK);
        m.put(Items.GOLD_INGOT, Items.GOLD_BLOCK);
        m.put(Items.COPPER_INGOT, Items.COPPER_BLOCK);
        m.put(Items.NETHERITE_INGOT, Items.NETHERITE_BLOCK);
        m.put(Items.DIAMOND, Items.DIAMOND_BLOCK);
        m.put(Items.EMERALD, Items.EMERALD_BLOCK);
        m.put(Items.LAPIS_LAZULI, Items.LAPIS_BLOCK);
        m.put(Items.REDSTONE, Items.REDSTONE_BLOCK);
        m.put(Items.QUARTZ, Items.QUARTZ_BLOCK);
        m.put(Items.AMETHYST_SHARD, Items.AMETHYST_BLOCK);
        m.put(Items.SNOWBALL, Items.SNOW_BLOCK);
        m.put(Items.BONE, Items.BONE_BLOCK);
        m.put(Items.SLIME_BALL, Items.SLIME_BLOCK);
        return m;
    }

    // --- 69. 农场主的监督: 锄头破坏农作物自动补种 ---
    @SubscribeEvent
    public static void onBlockBreak(net.neoforged.neoforge.event.level.BlockEvent.BreakEvent event) {
        if (event.getLevel().isClientSide()) return;
        Player player = event.getPlayer();
        if (player == null) return;
        ItemStack hoe = player.getMainHandItem();
        if (hoe.getEnchantmentLevel(ModEnchantments.getHolder(ModEnchantments.FARMER_OVERSEER)) <= 0) return;

        net.minecraft.world.level.block.state.BlockState state = event.getState();
        net.minecraft.world.level.block.Block block = state.getBlock();
        net.minecraft.world.level.block.Block crop = null;
        Item seed = null;
        if (block == net.minecraft.world.level.block.Blocks.WHEAT) { crop = net.minecraft.world.level.block.Blocks.WHEAT; seed = Items.WHEAT_SEEDS; }
        else if (block == net.minecraft.world.level.block.Blocks.CARROTS) { crop = net.minecraft.world.level.block.Blocks.CARROTS; seed = Items.CARROT; }
        else if (block == net.minecraft.world.level.block.Blocks.POTATOES) { crop = net.minecraft.world.level.block.Blocks.POTATOES; seed = Items.POTATO; }
        else if (block == net.minecraft.world.level.block.Blocks.BEETROOTS) { crop = net.minecraft.world.level.block.Blocks.BEETROOTS; seed = Items.BEETROOT_SEEDS; }
        if (crop == null || seed == null) return;
        if (!(event.getLevel() instanceof ServerLevel sl)) return;

        // 缺陷修复: 不能在 BreakEvent 里直接 setBlockAndUpdate —— 此刻方块**还没被破坏**,
        // 紧随其后的破坏流程会把刚种下去的作物一起删掉, 结果是"种子白扣一格、地里什么也没有"。
        // 改为排到本次破坏结算之后执行, 并在那时先确认目标位置确实空了(破坏被取消则不补种),
        // 种子也改成"真正补种成功才扣"。
        net.minecraft.core.BlockPos pos = event.getPos();
        var cropState = crop.defaultBlockState();
        final Item seedItem = seed;
        sl.getServer().execute(() -> {
            if (!sl.getBlockState(pos).isAir()) {
                return; // 方块还在: 破坏没生效/被取消, 不该补种
            }
            for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
                ItemStack stack = player.getInventory().getItem(i);
                if (!stack.isEmpty() && stack.is(seedItem)) {
                    stack.shrink(1);
                    sl.setBlockAndUpdate(pos, cropState);
                    break;
                }
            }
        });
    }

    // --- 70. 花圃: 靴子, 附近3-4格随机生成花 ---
    private static void tickFlowerBed(Player player, int tickCount) {
        if (tickCount % 60 != 0) return;
        if (getSlotEnchantmentLevel(player, ModEnchantments.FLOWER_BED, EquipmentSlot.FEET) <= 0) return;
        if (!(player.level() instanceof ServerLevel sl)) return;
        net.minecraft.world.level.block.Block[] flowers = {
                net.minecraft.world.level.block.Blocks.DANDELION, net.minecraft.world.level.block.Blocks.POPPY,
                net.minecraft.world.level.block.Blocks.BLUE_ORCHID, net.minecraft.world.level.block.Blocks.ALLIUM,
                net.minecraft.world.level.block.Blocks.AZURE_BLUET, net.minecraft.world.level.block.Blocks.RED_TULIP,
                net.minecraft.world.level.block.Blocks.ORANGE_TULIP, net.minecraft.world.level.block.Blocks.WHITE_TULIP,
                net.minecraft.world.level.block.Blocks.PINK_TULIP, net.minecraft.world.level.block.Blocks.OXEYE_DAISY,
                net.minecraft.world.level.block.Blocks.CORNFLOWER, net.minecraft.world.level.block.Blocks.LILY_OF_THE_VALLEY,
                // 文档 #70(ENCHANTMENTS.md:464, README.md:626):「随机生成随机的花**或者樱花花瓣**」
                net.minecraft.world.level.block.Blocks.PINK_PETALS
        };
        int dist = 3 + RANDOM.nextInt(2); // 3-4 格
        net.minecraft.core.BlockPos base = player.blockPosition();
        net.minecraft.core.BlockPos pos = base.offset(RANDOM.nextInt(2 * dist + 1) - dist, 0, RANDOM.nextInt(2 * dist + 1) - dist);
        if (Math.abs(pos.getX() - base.getX()) + Math.abs(pos.getZ() - base.getZ()) < 2) return;
        if (sl.getBlockState(pos).isAir() && sl.getBlockState(pos.below()).is(net.minecraft.world.level.block.Blocks.GRASS_BLOCK)) {
            sl.setBlockAndUpdate(pos, flowers[RANDOM.nextInt(flowers.length)].defaultBlockState());
        }
    }

    // --- 71. 光环: 头盔, 有光照发光, 睡觉反胃, 夜晚跳过耗时翻倍 ---
    private static void tickHalo(Player player, int tickCount) {
        boolean hasHalo = getSlotEnchantmentLevel(player, ModEnchantments.HALO, EquipmentSlot.HEAD) > 0;
        // 维护连续入睡自计时(与 HaloSleepMixin 共享同一持久键)
        CompoundTag pd = player.getPersistentData();
        int slept = pd.getInt("zhonz_halo_sleep_ticks");
        if (player.isSleeping()) {
            if (hasHalo) {
                pd.putInt("zhonz_halo_sleep_ticks", Math.min(slept + 1, 200));
            }
        } else if (slept != 0) {
            pd.putInt("zhonz_halo_sleep_ticks", 0);
        }
        if (!hasHalo) return;
        // 文档 #71(ENCHANTMENTS.md:468):「**有光照**时发光」= 光照 > 0; 原实现 > 8, 使火把照明的
        // 暗处(光 1-8)不发光, 与"有光照"不符。
        if (player.level().getMaxLocalRawBrightness(player.blockPosition()) > 0) {
            player.addEffect(new MobEffectInstance(MobEffects.GLOWING, 40, 0, false, false));
        }
        if (player.isSleeping()) {
            player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 60, 0, false, false));
        }
    }

    // ===================================================================
    // LivingDeathEvent - Death prevention (Return from Hell, Divine Protection)
    // ===================================================================

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide()) return;

        recordBloodPathKill(event.getSource(), entity);
        // --- 83. 庄严哀悼: 击杀溅射(仅当死于远程且最后记录过命中伤害) ---
        trySolemnMourningBurst(event);

        if (trySmartTotem(entity, event)) {
            return;
        }
        if (tryReturnFromHell(entity, event)) {
            return;
        }
        tryDivineProtection(entity, event);
    }

    /** 83. 庄严哀悼: 若目标死于带该附魔的远程武器且最近有命中记录, 对 3 格内敌人造成一次等额伤害。 */
    private static void trySolemnMourningBurst(LivingDeathEvent event) {
        if (mourningBursting) return; // 重入: 击杀溅射不再连锁触发
        DamageSource source = event.getSource();
        Entity src = source.getEntity();
        if (!(src instanceof LivingEntity attacker)) return;
        if (getMainHandEnchantmentLevel(attacker, ModEnchantments.SOLEMN_MOURNING) <= 0) return;
        float last = getEntityData(attacker).getFloat(KEY_MOURNING_LAST);
        if (last <= 0) return;
        LivingEntity victim = event.getEntity();
        mourningBursting = true;
        try {
            for (LivingEntity target : victim.level().getEntitiesOfClass(LivingEntity.class,
                    victim.getBoundingBox().inflate(3.0))) {
                if (target == attacker || target == victim) continue;
                target.hurt(victim.level().damageSources().indirectMagic(source.getDirectEntity(), attacker), last);
            }
        } finally {
            mourningBursting = false;
        }
        getEntityData(attacker).remove(KEY_MOURNING_LAST);
    }

    /** 81. 铸就全一城盾: 盾挡后控制攻击来源并回复。 */
    @SubscribeEvent
    public static void onShieldBlock(LivingShieldBlockEvent event) {
        onCityShieldBlock(event);
        onDeepSeasGraceShieldBlock(event);
    }

    /**
     * 5. 深海的供养: 盾牌侧回血 —— 文档 #5(ENCHANTMENTS.md:40, README.md:68)
     * 「受伤**或盾牌扛伤时**恢复生命上限 5%/10%/20% 的血量」。
     *
     * <p>受伤侧见 {@link #onDeepSeasGraceDamage}(LivingDamageEvent.Post); 这一侧必须真的"扛住了一次伤害",
     * 故只能挂在盾挡事件上。完全挡下时原版不会再触发 LivingDamageEvent, 因此不会与受伤侧重复回血;
     * 部分格挡(既有格挡又有残余伤害)会两侧各触发一次, 属文档"受伤或扛伤"的并集语义。
     */
    private static void onDeepSeasGraceShieldBlock(LivingShieldBlockEvent event) {
        LivingEntity defender = event.getEntity();
        if (defender.level().isClientSide()) return;
        if (!event.getBlocked()) return;
        applyDeepSeasGrace(defender);
    }

    private static void applyDeepSeasGrace(LivingEntity defender) {
        int level = getEnchantmentLevel(defender, ModEnchantments.DEEP_SEAS_GRACE);
        if (level <= 0) return;
        float healRatio = level == 1 ? 0.05f : (level == 2 ? 0.10f : 0.20f);
        defender.heal(defender.getMaxHealth() * healRatio);
    }

    /**
     * 34. 血路: 铁砧合并同种武器时, 两把武器的同种生物击杀计数相加。
     *
     * <p>文档 #34(ENCHANTMENTS.md:201, README.md:332):「在铁砧上合并同种武器时, 将两把武器的
     * 同种生物击杀计数**相加**」。原实现只有 {@link #getBloodPathKillTag}/{@link #setBloodPathKillTag}
     * 两个存取器而**全仓无调用者**, 合并从未发生。
     *
     * <p>为什么用 AnvilRepairEvent 而不是 AnvilUpdateEvent: AnvilUpdateEvent 在 vanilla 合并逻辑
     * **之前**触发, 且"只要给它一个非空 output, vanilla 合并就被整段跳过"(见该事件 javadoc 与
     * CommonHooks.onAnvilChange) —— 要借它落地就必须自己重写附魔/耐久/改名的全部合并规则, 不是
     * 最小改动。AnvilRepairEvent 在玩家**取走**结果时触发, 拿到的 output 就是槽里那份已被 vanilla
     * 合并完成、且**同一个实例**会被交给玩家的 ItemStack(AbstractContainerMenu.doClick 的
     * tryRemove/setCarried 与 Slot.onTake 传参同源), 就地写入计数即可。
     */
    @SubscribeEvent
    public static void onAnvilRepair(AnvilRepairEvent event) {
        ItemStack left = event.getLeft();
        ItemStack right = event.getRight();
        ItemStack output = event.getOutput();
        if (left.isEmpty() || right.isEmpty() || output.isEmpty()) return;
        // "同种武器": 左右必须是同一种物品(vanilla 也只在 is(同一物品) 时才合并)
        if (!left.is(right.getItem())) return;
        // 两把武器都要带血路才有"两边的计数"可加(与文档"合并同种武器"一致)
        if (left.getEnchantmentLevel(ModEnchantments.getHolder(ModEnchantments.BLOOD_PATH)) <= 0
                || right.getEnchantmentLevel(ModEnchantments.getHolder(ModEnchantments.BLOOD_PATH)) <= 0) {
            return;
        }
        CompoundTag merged = getBloodPathKillTag(left).copy();
        CompoundTag rightKills = getBloodPathKillTag(right);
        for (String mobKey : rightKills.getAllKeys()) {
            // getInt 对缺失键返回 0, 故直接相加即可
            merged.putInt(mobKey, merged.getInt(mobKey) + rightKills.getInt(mobKey));
        }
        setBloodPathKillTag(output, merged);
        if (LOGGER.isDebugEnabled()) {
            LOGGER.debug("[BloodPath] 铁砧合并击杀计数: left+right → {} 个生物种类", merged.getAllKeys().size());
        }
    }

    /** 87/89. 右键交互: 下界之星右键龙蛋(三千万转); 慈悲物品右键信标(慈悲绑定并消耗物品附魔)。 */
    @SubscribeEvent
    public static void onRightClick(PlayerInteractEvent.RightClickBlock event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) return;
        ItemStack hand = event.getItemStack();
        if (hand.isEmpty()) return;
        // 87. 三千万转: 带附魔的下界之星右键已放置的龙蛋
        if (hand.is(Items.NETHER_STAR)
                && hand.getEnchantmentLevel(ModEnchantments.getHolder(ModEnchantments.THIRTY_MILLION_TURNS)) > 0
                && player.level().getBlockState(event.getPos()).is(Blocks.DRAGON_EGG)) {
            // 成功产出附魔书后: 消耗被附魔的下界之星 + 被右键的龙蛋
            onThirtyMillionTurns(player, hand, event.getPos());
            event.setCanceled(true);
            return;
        }
        // 89. 慈悲: 带慈悲的物品右键信标 → 绑定并移除物品上的慈悲附魔
        int mercyLv = readMercyLevel(hand);
        if (mercyLv <= 0) return;
        var be = player.level().getBlockEntity(event.getPos());
        if (!(be instanceof BeaconBlockEntity beacon)) return;
        if (com.zhonz.moreenchantments.util.BeaconMercyHelper.bindMercy(beacon, mercyLv)) {
            // 移除手持物品上的慈悲附魔(消耗被用来"附魔"信标的物品效果)
            removeMercyFrom(hand);
            event.setCanceled(true);
        }
    }

    /** 从物品(含附魔书 stored 附魔)读取慈悲等级。 */
    private static int readMercyLevel(ItemStack stack) {
        Holder<Enchantment> holder = ModEnchantments.getHolder(ModEnchantments.MERCY_EQUAL);
        int direct = stack.getEnchantmentLevel(holder);
        if (direct > 0) return direct;
        var stored = stack.get(DataComponents.STORED_ENCHANTMENTS);
        if (stored != null) return stored.getLevel(holder);
        return 0;
    }

    /** 从物品(含附魔书 stored 附魔)移除慈悲。 */
    private static void removeMercyFrom(ItemStack stack) {
        Holder<Enchantment> holder = ModEnchantments.getHolder(ModEnchantments.MERCY_EQUAL);
        ItemEnchantments cur = stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        ItemEnchantments.Mutable mut = new ItemEnchantments.Mutable(cur);
        mut.set(holder, 0);
        stack.set(DataComponents.ENCHANTMENTS, mut.toImmutable());
        var stored = stack.get(DataComponents.STORED_ENCHANTMENTS);
        if (stored != null) {
            ItemEnchantments.Mutable smut = new ItemEnchantments.Mutable(stored);
            smut.set(holder, 0);
            stack.set(DataComponents.STORED_ENCHANTMENTS, smut.toImmutable());
        }
    }

    private static boolean trySmartTotem(LivingEntity entity, LivingDeathEvent event) {
        if (!(entity instanceof Player player)) return false;
        // 胸甲需有智能图腾附魔
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (chest.getEnchantmentLevel(ModEnchantments.getHolder(ModEnchantments.SMART_TOTEM)) <= 0) return false;

        // 如果主手或副手已有不死图腾，交给原版处理（避免重复消耗）
        if (isTotem(player.getMainHandItem()) || isTotem(player.getOffhandItem())) return false;

        // 在背包中寻找不死图腾
        Inventory inv = player.getInventory();
        int totemSlot = -1;
        for (int i = 0; i < inv.getContainerSize(); i++) {
            if (isTotem(inv.getItem(i))) {
                totemSlot = i;
                break;
            }
        }
        if (totemSlot < 0) return false;

        // 消耗一个不死图腾
        ItemStack totem = inv.getItem(totemSlot);
        // 于此显圣: 消耗前记录该图腾是否带该附魔(消耗后无法再判断)
        boolean manifestTotem = ManifestHelper.hasManifest(totem);
        totem.shrink(1);

        // 触发不死图腾效果（与原版行为一致）
        event.setCanceled(true);
        player.setHealth(1.0f);
        player.removeAllEffects();
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 900, 1));
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 100, 1));
        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 800, 0));
        if (player.level() instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0f, 1.0f);
            // 向附近玩家发送使用图腾的粒子效果
            for (var p : serverLevel.players()) {
                if (p.distanceToSqr(player) < 64.0) {
                    ((net.minecraft.server.level.ServerPlayer) p).connection.send(
                            new net.minecraft.network.protocol.game.ClientboundLevelParticlesPacket(
                                    net.minecraft.core.particles.ParticleTypes.TOTEM_OF_UNDYING, true,
                                    player.getX(), player.getY() + 1.0, player.getZ(),
                                    0.0f, 0.0f, 0.0f, 0.1f, 30));
                }
            }
        }
        // 于此显圣: 免死生效且被消耗的那颗图腾带该附魔 → 触发显圣
        if (manifestTotem) {
            ManifestHelper.burst(player);
        }
        if (LOGGER.isDebugEnabled()) {
            LOGGER.debug("[SmartTotem] Consumed totem from inventory slot {} for {}", totemSlot, player.getName().getString());
        }
        return true;
    }

    private static boolean isTotem(ItemStack stack) {
        return !stack.isEmpty() && stack.is(Items.TOTEM_OF_UNDYING);
    }

    private static void recordBloodPathKill(DamageSource source, LivingEntity victim) {
        Entity srcEntity = source.getEntity();
        if (!(srcEntity instanceof LivingEntity attacker)) return;
        ItemStack weapon = attacker.getMainHandItem();
        if (weapon.isEmpty()) return;
        if (weapon.getEnchantmentLevel(ModEnchantments.getHolder(ModEnchantments.BLOOD_PATH)) <= 0) return;
        String mobKey = getMobTypeId(victim);
        incrementBloodPathKill(weapon, mobKey);
        if (LOGGER.isDebugEnabled()) {
            LOGGER.debug("[BloodPath] Recorded kill of {} (weapon={}, new count={})",
                    mobKey, weapon.getItem(), getBloodPathKillCount(weapon, mobKey));
        }
    }

    private static boolean tryReturnFromHell(LivingEntity entity, LivingDeathEvent event) {
        int returnFromHellLevel = getEnchantmentLevel(entity, ModEnchantments.RETURN_FROM_HELL);
        if (returnFromHellLevel <= 0) return false;

        // 文档 #24(ENCHANTMENTS.md:143 / README.md:236):「受到致命伤害时抵消这次伤害并使血量回满,
        // 靴子耐久**减半**」—— 文档没有任何冷却条款, 故删除原实现附加的 6000 tick(5 分钟)冷却。
        event.setCanceled(true);
        entity.setHealth(entity.getMaxHealth());
        entity.removeAllEffects();
        entity.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 300, 0));
        entity.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 300, 1));

        ItemStack boots = entity.getItemBySlot(EquipmentSlot.FEET);
        if (!boots.isEmpty() && boots.isDamageableItem()) {
            int newDamage = boots.getDamageValue() + (boots.getMaxDamage() - boots.getDamageValue()) / 2;
            boots.setDamageValue(newDamage);
        }
        if (entity.level() instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                    SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0f, 0.8f);
        }
        // 于此显圣: 免死生效且身上(主手/副手)持有带该附魔的不死图腾 → 触发显圣
        if (ManifestHelper.holdsManifest(entity)) {
            ManifestHelper.burst(entity);
        }
        return true;
    }

    private static void tryDivineProtection(LivingEntity entity, LivingDeathEvent event) {
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack armor = entity.getItemBySlot(slot);
            if (armor.getEnchantmentLevel(ModEnchantments.getHolder(ModEnchantments.DIVINE_PROTECTION)) <= 0) continue;

            event.setCanceled(true);
            entity.setHealth(entity.getMaxHealth());
            entity.removeAllEffects();
            entity.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 400, 1));
            entity.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 400, 1));
            entity.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 400, 0));
            if (armor.isDamageableItem()) {
                armor.hurtAndBreak((armor.getMaxDamage() - armor.getDamageValue()) / 4, entity, slot);
            }
            if (entity.level() instanceof ServerLevel serverLevel) {
                serverLevel.playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                        SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0f, 1.0f);
            }
            // 于此显圣: 免死生效且身上(主手/副手)持有带该附魔的不死图腾 → 触发显圣
            if (ManifestHelper.holdsManifest(entity)) {
                ManifestHelper.burst(entity);
            }
            return;
        }
    }

    // ===================================================================
    // EntityTickEvent - 非玩家战斗计时与投射物
    // ===================================================================

    @SubscribeEvent
    public static void onLivingTick(net.neoforged.neoforge.event.tick.EntityTickEvent.Post event) {
        if (event.getEntity() instanceof LivingEntity target && !(target instanceof Player)
                && !target.level().isClientSide()) {
            TimedCombatEffects.tick(target);
        }
    }

    // ===================================================================
    // 83. 庄严哀悼: 远程投射物拖出白色与黑色粒子
    // ===================================================================

    /**
     * 83. 庄严哀悼: 带该附魔的远程武器射出的箭/三叉戟等投射物, 飞行途中拖出白色与黑色粒子。
     * 判定口径与其余远程附魔一致: 投射物的发射者主手仍持该附魔。
     */
    @SubscribeEvent
    public static void onProjectileTick(net.neoforged.neoforge.event.tick.EntityTickEvent.Post event) {
        Entity entity = event.getEntity();
        if (!(entity instanceof Projectile projectile)) return;
        if (projectile.level().isClientSide()) return;
        if (!(projectile.getOwner() instanceof LivingEntity shooter)) return;
        if (getMainHandEnchantmentLevel(shooter, ModEnchantments.SOLEMN_MOURNING) <= 0) return;
        if (!(projectile.level() instanceof ServerLevel serverLevel)) return;

        double px = projectile.getX();
        double py = projectile.getY() + projectile.getBbHeight() * 0.5;
        double pz = projectile.getZ();
        // 白色粒子 + 黑色粒子
        serverLevel.sendParticles(ParticleTypes.WHITE_ASH, px, py, pz, 1, 0.03, 0.03, 0.03, 0.0);
        serverLevel.sendParticles(ParticleTypes.SQUID_INK, px, py, pz, 1, 0.03, 0.03, 0.03, 0.0);
    }

    // ===================================================================
    // PlayerTickEvent - Per-tick enchantment effects
    // ===================================================================

    @SubscribeEvent
    public static void onPlayerTick(Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) return;

        TimedCombatEffects.tick(player);
        runPlayerTick(player, true);
    }

    /** FakePlayer 不参与常规 tick。与正式路径共用属性顺序，跳过世界交互、物品损耗和药水效果。 */
    public static void applyTickAttributeEffects(Player player) {
        runPlayerTick(player, false);
    }

    private static void runPlayerTick(Player player, boolean live) {
        CompoundTag data = player.getPersistentData();
        int tickCount = player.tickCount;
        if (live) {
            tickScavenger(player);
            tickDeepSeasGrace(player, tickCount);
            tickLiberator(player, data);
        }
        EquipmentAttributeEffects.tickSupremeArt(player);
        if (live) {
            tickThePure(player);
            tickCrimsonHellfire(player, tickCount);
            tickProphetsCall(player, tickCount);
            tickFoolsMask(player, data, tickCount);
            tickHang(player, tickCount);
            tickFishball(player, tickCount);
        }
        EquipmentAttributeEffects.tickDivineCurse(player, live && tickCount % 20 == 0);
        if (live) {
            tickExplosiveDawn(player);
            tickMustOpenPath(player, tickCount);
            tickIncompleteForeknowledge(player, tickCount);
            tickEmergencyRescue(player, data);
        }

        EquipmentAttributeEffects.tickFleetFootsteps(player);
        EquipmentAttributeEffects.tickApex(player);
        EquipmentAttributeEffects.tickCorneredBeast(player);
        EquipmentAttributeEffects.tickViolentPulse(player);
        if (live) tickPatience(player, data, tickCount);
        EquipmentAttributeEffects.tickSelfBound(player);
        EquipmentAttributeEffects.tickRapidAscent(player);
        tickAcceleratedFuture(player, data);
        if (live) tickPaleMidnight(player, tickCount);
        tickPrimalSuffering(player, data);
        EquipmentAttributeEffects.tickLuxuriousHope(player);
        if (live) tickPhotophile(player, tickCount);
        EquipmentAttributeEffects.tickPhotophobe(player);
        EquipmentAttributeEffects.tickEtiquette(player);
        EquipmentAttributeEffects.tickPerfunctory(player);
        CriticalSetEffects.tick(player);

        if (live) {
            tickAutoMerge(player, tickCount);
            tickFlowerBed(player, tickCount);
            tickHalo(player, tickCount);
        }
        EquipmentAttributeEffects.tickGoldWineCup(player);
        if (live) tickBoneBreakRevert(player, data);
        tickKeenWill(player, data, tickCount);
        tickSharpen(player);
        tickHyperthymesia(player);
        if (live) {
            tickEternalStanding(player);
            tickSolemnMourning(player);
            tickShatter(player, data, tickCount);
        }
        tickSojourner(player, live);
        EquipmentAttributeEffects.tickBonuses(player);
        DamageSettlement.refreshAttack(EVENT_COND_CTX, player);
        if (live) tickCooldownsAndCleanup(player, data);
    }

    private static void tickScavenger(Player player) {
        if (getSlotEnchantmentLevel(player, ModEnchantments.SCAVENGER, EquipmentSlot.HEAD) <= 0) return;
        // 文档 #2(ENCHANTMENTS.md:24 / README.md:42):只免疫**饥饿**。
        // 原实现连 POISON/CONFUSION 一起清除, 文档未授权, 已删。
        if (player.hasEffect(MobEffects.HUNGER)) player.removeEffect(MobEffects.HUNGER);
    }

    private static void tickDeepSeasGrace(Player player, int tickCount) {
        int level = getEnchantmentLevel(player, ModEnchantments.DEEP_SEAS_GRACE);
        if (level <= 0) return;
        // 文档 #5(ENCHANTMENTS.md:40, README.md:68)的盾牌侧回血**不在这里**:
        // 原实现"举着盾每 40 tick 无条件回血"从未判定是否真的扛下伤害, 等于白送回复
        // (受伤侧才有判定, 见 applyDeepSeasGrace)。盾牌侧现挂在 LivingShieldBlockEvent
        // (onDeepSeasGraceShieldBlock), 只有真正扛伤时才回血。
        if (player.isInWater()) {
            player.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 40, level - 1));
        }
    }

    /**
     * 9. 解放者: 文档 #9(ENCHANTMENTS.md:64, README.md:108)「**装备附魔上此附魔时算作开始计时**」。
     *
     * <p>计时键的语义 = "上次造成伤害的时刻"; 攻击事件(EventDamageConditions)读走后会写回当前 tick。
     * 若从未攻击过, 该键为 0, 而判定侧把 0 当作 elapsed=0 → 首次攻击恒 ×0.1, 与"装备即开始计时"
     * 无关。故在 tick 里为主手新出现的解放者武器补一次基线: 只在键缺失时写, 之后交给攻击事件维护。
     */
    private static void tickLiberator(Player player, CompoundTag data) {
        if (getMainHandEnchantmentLevel(player, ModEnchantments.LIBERATOR) <= 0) return;
        if (data.getLong(KEY_LIBERATOR_LAST_ATTACK) == 0L) {
            data.putLong(KEY_LIBERATOR_LAST_ATTACK, player.level().getGameTime());
        }
    }

    private static void tickThePure(Player player) {
        if (getEnchantmentLevel(player, ModEnchantments.THE_PURE) > 0) {
            removeEffects(player, false);
        }
    }

    private static void tickCrimsonHellfire(Player player, int tickCount) {
        if (getEnchantmentLevel(player, ModEnchantments.CRIMSON_HELLFIRE) <= 0) return;
        if (tickCount % 40 != 0) return;

        for (LivingEntity nearby : player.level().getEntitiesOfClass(LivingEntity.class,
                player.getBoundingBox().inflate(3.75))) {
            if (nearby != player && nearby.isAlive() && player.canAttack(nearby)) {
                nearby.hurt(player.damageSources().magic(), 1.0f);
            }
        }
        if (player.level() instanceof ServerLevel serverLevel) {
            serverLevel.sendParticles(ParticleTypes.FLAME,
                    player.getX(), player.getY() + 1, player.getZ(),
                    10, 2.0, 1.0, 2.0, 0.05);
        }
    }

    private static void tickProphetsCall(Player player, int tickCount) {
        int level = getMainHandEnchantmentLevel(player, ModEnchantments.PROPHETS_CALL);
        if (level <= 0 || !player.isUsingItem() || !player.getUseItem().is(Items.GOAT_HORN)) return;

        double detectRange = 20.0 + level * 10.0;
        List<Monster> hostiles = player.level().getEntitiesOfClass(Monster.class,
                player.getBoundingBox().inflate(detectRange),
                mob -> mob.isAlive() && !mob.hasEffect(MobEffects.GLOWING) && mob.canAttack(player));
        if (hostiles.isEmpty()) return;

        for (Monster hostile : hostiles) {
            hostile.addEffect(new MobEffectInstance(MobEffects.GLOWING, 80, 0));
            IncomingDamageRules.markProphet(getEntityData(hostile), player.level().getGameTime());
        }
        if (tickCount % 40 == 0) {
            player.displayClientMessage(
                    Component.translatable("enchantment.zhonz_more_enchantments.prophets_call.warning",
                            hostiles.size()),
                    true);
        }
    }

    private static void tickFoolsMask(Player player, CompoundTag data, int tickCount) {
        if (getSlotEnchantmentLevel(player, ModEnchantments.FOOLS_MASK, EquipmentSlot.HEAD) <= 0) return;
        int changeTick = data.getInt(KEY_FOOLS_MASK_CHANGE_TICK);
        if (tickCount < changeTick) return;

        boolean isLucky = RANDOM.nextBoolean();
        data.putBoolean(KEY_FOOLS_MASK_LUCKY, isLucky);
        data.putInt(KEY_FOOLS_MASK_CHANGE_TICK, tickCount + RANDOM.nextInt(1181) + 20);

        if (player.level() instanceof ServerLevel) {
            player.displayClientMessage(
                    Component.literal(isLucky ? "§a§l✦ 幸运 ✦" : "§c§l✧ 不幸 ✧"),
                    true);
        }
    }

    @SuppressWarnings("deprecation")
    private static void tickHang(Player player, int tickCount) {
        if (!WeepingFireHelper.hasHangInInventory(player)) {
            // Strip granted flight if the player no longer carries Hang
            if (player.isCreative() || player.isSpectator()) return;
            // mayfly is marked @Deprecated in 1.21.1 but is still the only field that gates player flight.
            if (!player.getAbilities().mayfly) return;
            player.getAbilities().mayfly = false;
            player.getAbilities().flying = false;
            player.onUpdateAbilities();
            return;
        }

        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 4, false, false));
        // mayfly is marked @Deprecated in 1.21.1 but is still the only field that gates player flight.
        player.getAbilities().mayfly = true;
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 6, false, false));
        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 40, 254, false, false));

        if (tickCount % 20 == 0) {
            for (Monster hostile : player.level().getEntitiesOfClass(Monster.class,
                    player.getBoundingBox().inflate(35.0))) {
                // 缺陷修复: 原来只 setHealth(0) —— 不走 hurt()/die(), 于是
                // 不触发 LivingDeathEvent、不掉落战利品, 而且 isAlive() 变 false 后
                // LivingEntity.tick 会提前返回 → 留下永远不死不掉的"幽灵实体"。
                // kill() 内部走 hurt(damageSources().genericKill(), MAX) , 与 /kill 同语义:
                // 完整走一遍死亡流程(事件+掉落+移除)。
                if (hostile.isAlive()) hostile.kill();
            }
        }
    }

    private static void tickFishball(Player player, int tickCount) {
        if (getEnchantmentLevel(player, ModEnchantments.FISHBALL) <= 0) return;

        // 十倍耐久由 ItemStackDurabilityMixin 实现(鱼丸物品耐久消耗降至 1/10); 此处不再被动回复。

        // Locate a single Fishball piece to act as the durability sink. Prefer equipped chest, then offhand.
        ItemStack fishballStack = player.getItemBySlot(EquipmentSlot.CHEST);
        EquipmentSlot fishballSlot = hasFishball(fishballStack) ? EquipmentSlot.CHEST : null;
        if (fishballSlot == null) {
            ItemStack offhand = player.getItemBySlot(EquipmentSlot.OFFHAND);
            if (hasFishball(offhand)) {
                fishballStack = offhand;
                fishballSlot = EquipmentSlot.OFFHAND;
            }
        }
        if (fishballSlot == null || !fishballStack.isDamageableItem()) return;

        CompoundTag fishballData = getEntityData(player);
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot == fishballSlot) continue;
            ItemStack stack = player.getItemBySlot(slot);
            if (stack.isEmpty() || !stack.isDamageableItem()) continue;

            String key = "zhonz_fishball_last_damage_" + slot.getName();
            int currentDamage = stack.getDamageValue();
            int lastDamage = fishballData.contains(key) ? fishballData.getInt(key) : currentDamage;
            fishballData.putInt(key, currentDamage);

            if (currentDamage <= lastDamage) continue;
            int absorb = Math.min(currentDamage - lastDamage, fishballStack.getMaxDamage() - fishballStack.getDamageValue());
            if (absorb <= 0) continue;

            stack.setDamageValue(currentDamage - absorb);
            fishballStack.setDamageValue(fishballStack.getDamageValue() + absorb);
            if (LOGGER.isDebugEnabled()) {
                LOGGER.debug("[Fishball] 吸收{}点耐久, 物品从{}恢复, 鱼丸消耗到{}",
                        absorb, currentDamage - absorb, fishballStack.getDamageValue());
            }
        }
    }

    private static void tickExplosiveDawn(Player player) {
        int level = getMainHandEnchantmentLevel(player, ModEnchantments.EXPLOSIVE_DAWN);
        CompoundTag data = getEntityData(player);
        if (level <= 0 || !player.isUsingItem() || !player.getUseItem().is(Items.CROSSBOW)) {
            if (data.getBoolean(KEY_EXPLOSIVE_DAWN_RELOADING)) {
                data.putBoolean(KEY_EXPLOSIVE_DAWN_RELOADING, false);
            }
            return;
        }
        if (data.getBoolean(KEY_EXPLOSIVE_DAWN_RELOADING)) {
            // Invincibility while the crossbow is reloading
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 4, false, false));
        }
    }

    private static void tickMustOpenPath(Player player, int tickCount) {
        if (getMainHandEnchantmentLevel(player, ModEnchantments.MUST_OPEN_PATH) <= 0) return;
        if (tickCount % 10 != 0) return;
        if (!(player.level() instanceof ServerLevel serverLevel)) return;
        serverLevel.sendParticles(ParticleTypes.BUBBLE,
                player.getX(), player.getY() + 1, player.getZ(),
                5, 1.0, 0.5, 1.0, 0.1);
    }

    private static void tickIncompleteForeknowledge(Player player, int tickCount) {
        CompoundTag data = getEntityData(player);
        int level = getSlotEnchantmentLevel(player, ModEnchantments.INCOMPLETE_FOREKNOWLEDGE_EYE, EquipmentSlot.HEAD);

        if (level <= 0) {
            // 未穿戴:移除 DODGE_CHANCE 修饰,防止残留
            if (data.getFloat(KEY_FOREKNOWLEDGE_DODGE_APPLIED) > 0) {
                removeModifier(player, ALObjects.Attributes.DODGE_CHANCE, FOREKNOWLEDGE_DODGE_MODIFIER);
                data.putFloat(KEY_FOREKNOWLEDGE_DODGE_APPLIED, 0);
            }
            return;
        }

        long lastCombat = data.getLong(KEY_FOREKNOWLEDGE_LAST_COMBAT);
        // 恢复:停止战斗 2 秒(40 tick)后开始,每秒 +1%(0.0005/tick),约 75 秒从 0.05 回满到 0.80
        // (符合设计"在没有受到攻击或者没有主动攻击的80秒内逐步回升概率，每秒+1%")
        if (player.level().getGameTime() - lastCombat > 40) {
            float prob = data.contains(KEY_FOREKNOWLEDGE_DODGE) ? data.getFloat(KEY_FOREKNOWLEDGE_DODGE) : 0.80f;
            if (prob < 0.80f) {
                data.putFloat(KEY_FOREKNOWLEDGE_DODGE, Math.min(0.80f, prob + 0.0005f));
            }
        }

        // 同步当前概率到 Apothic DODGE_CHANCE 修饰(仅在变化时更新)
        float prob = data.contains(KEY_FOREKNOWLEDGE_DODGE) ? data.getFloat(KEY_FOREKNOWLEDGE_DODGE) : 0.80f;
        float applied = data.getFloat(KEY_FOREKNOWLEDGE_DODGE_APPLIED);
        if (Math.abs(applied - prob) > 0.0001f) {
            data.putFloat(KEY_FOREKNOWLEDGE_DODGE_APPLIED, prob);
            setTransient(player, ALObjects.Attributes.DODGE_CHANCE, FOREKNOWLEDGE_DODGE_MODIFIER,
                    prob, AttributeModifier.Operation.ADD_VALUE);
            if (LOGGER.isDebugEnabled()) {
                // 诊断:确认修饰符是否真正作用到了属性值上
                var attr = player.getAttribute(ALObjects.Attributes.DODGE_CHANCE);
                LOGGER.debug("[ForeknowledgeEye] Synced dodgeChance: prob={} attrPresent={} attrValue={}",
                        prob, attr != null, attr != null ? attr.getValue() : -1.0);
            }
        }

        // 低闪避率时持续反胃模糊视野: 每 10 tick 施加,持续 60 tick,保证无断档且 HUD 可见
        if (prob < 0.20f && tickCount % 10 == 0) {
            player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 60, 0, false, true));
        }
    }

    private static void tickEmergencyRescue(Player player, CompoundTag data) {
        if (getEnchantmentLevel(player, ModEnchantments.EMERGENCY_RESCUE) <= 0) return;
        if (player.getHealth() > 5.0f) return;
        if (data.getInt(KEY_EMERGENCY_RESCUE_CD) > 0) return;

        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 2));
        for (LivingEntity nearby : getNearbySameType(player, 10.0)) {
            nearby.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 60, 2));
        }
        data.putInt(KEY_EMERGENCY_RESCUE_CD, 200);
    }

    // --- 37→36. 断汝筋骨 → 舍吾皮肉: revert after 3 seconds (60 ticks) ---
    private static void tickBoneBreakRevert(Player player, CompoundTag data) {
        ItemStack weapon = player.getMainHandItem();
        if (weapon.isEmpty()) return;
        if (weapon.getEnchantmentLevel(ModEnchantments.getHolder(ModEnchantments.BONE_BREAK)) <= 0) return;

        long switchTick = data.getLong(KEY_BONE_BREAK_SWITCH_TICK);
        if (switchTick == 0) return; // no switch recorded yet
        // 3 seconds = 60 ticks
        if (player.tickCount - switchTick < 60) return;

        // Switch bone_break → flesh_sacrifice
        Holder<Enchantment> fleshHolder = ModEnchantments.getHolder(ModEnchantments.FLESH_SACRIFICE);
        Holder<Enchantment> boneHolder = ModEnchantments.getHolder(ModEnchantments.BONE_BREAK);
        if (fleshHolder == null || boneHolder == null) return;

        ItemEnchantments current = weapon.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        ItemEnchantments.Mutable mutable = new ItemEnchantments.Mutable(current);
        mutable.set(boneHolder, 0); // remove old
        mutable.set(fleshHolder, 1); // add new
        weapon.set(DataComponents.ENCHANTMENTS, mutable.toImmutable());
        data.remove(KEY_BONE_BREAK_SWITCH_TICK);

        if (LOGGER.isDebugEnabled()) {
            LOGGER.debug("[BoneBreak] Reverted to Flesh Sacrifice on {}'s weapon at tick {}",
                    player.getName().getString(), player.tickCount);
        }
    }

    private static void tickCooldownsAndCleanup(Player player, CompoundTag data) {
        tickCooldown(data, KEY_EMERGENCY_RESCUE_CD);
        tickCooldown(data, KEY_MUST_OPEN_PATH_CD);

        long now = player.level().getGameTime();
        IncomingDamageRules.expireTimedMarks(data, now);

        // Flipping coin stacks reset on player respawn (death event already handles this)
        if (data.getInt(KEY_FLIPPING_COIN_ATTACK_STACKS) > 0 && !player.isAlive()) {
            data.remove(KEY_FLIPPING_COIN_ATTACK_STACKS);
            var maxHp = player.getAttribute(Attributes.MAX_HEALTH);
            if (maxHp != null) maxHp.removeModifier(FLIPPING_COIN_MAX_HP);
            player.removeEffect(MobEffects.DAMAGE_BOOST);
        }
    }

    // ===================================================================
    // Attribute modifier helpers
    // ===================================================================

    private static void removeModifier(LivingEntity entity, Holder<Attribute> attr,
                                       ResourceLocation id) {
        var instance = entity.getAttribute(attr);
        if (instance != null) instance.removeModifier(id);
    }

    private static boolean hasFishball(ItemStack stack) {
        return !stack.isEmpty() && stack.getEnchantmentLevel(ModEnchantments.getHolder(ModEnchantments.FISHBALL)) > 0;
    }

    // ===================================================================
    // Random effect / mineral helpers
    // ===================================================================

    private static ItemStack getRandomMineral() {
        ItemStack[] minerals = {
                new ItemStack(Items.RAW_IRON), new ItemStack(Items.RAW_GOLD),
                new ItemStack(Items.DIAMOND), new ItemStack(Items.EMERALD),
                new ItemStack(Items.LAPIS_LAZULI), new ItemStack(Items.REDSTONE),
                new ItemStack(Items.RAW_COPPER), new ItemStack(Items.COAL),
                new ItemStack(Items.IRON_NUGGET), new ItemStack(Items.GOLD_NUGGET),
                new ItemStack(Items.AMETHYST_SHARD), new ItemStack(Items.QUARTZ)
        };
        return minerals[RANDOM.nextInt(minerals.length)].copy();
    }

    private static void applyRandomBuff(LivingEntity entity) {
        MobEffectInstance[] buffs = {
                new MobEffectInstance(MobEffects.DAMAGE_BOOST, 200, 1),
                new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 1),
                new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 1),
                new MobEffectInstance(MobEffects.REGENERATION, 200, 0),
                new MobEffectInstance(MobEffects.JUMP, 200, 1),
                new MobEffectInstance(MobEffects.DIG_SPEED, 200, 1),
                new MobEffectInstance(MobEffects.INVISIBILITY, 200, 0),
                new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 200, 0),
                new MobEffectInstance(MobEffects.WATER_BREATHING, 200, 0),
                new MobEffectInstance(MobEffects.NIGHT_VISION, 200, 0)
        };
        entity.addEffect(buffs[RANDOM.nextInt(buffs.length)]);
    }

    private static void applyRandomDebuff(LivingEntity entity) {
        MobEffectInstance[] debuffs = {
                new MobEffectInstance(MobEffects.WEAKNESS, 200, 1),
                new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 1),
                new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 200, 1),
                new MobEffectInstance(MobEffects.WITHER, 200, 0),
                new MobEffectInstance(MobEffects.POISON, 200, 1),
                new MobEffectInstance(MobEffects.BLINDNESS, 200, 0),
                new MobEffectInstance(MobEffects.HUNGER, 200, 1),
                new MobEffectInstance(MobEffects.LEVITATION, 100, 0),
                new MobEffectInstance(MobEffects.UNLUCK, 200, 1)
        };
        entity.addEffect(debuffs[RANDOM.nextInt(debuffs.length)]);
    }

    /** 生产规则和注册表测试共享同一套查询。 */
    public static final EnchantmentLevelLookup LEVELS = EquipmentEnchantments.INSTANCE;

    /** 事件条件判定上下文(stage2: 等级查询/血路击杀委托平台层实现, 键与事件层共享)。 */
    private static final EventDamageContext EVENT_COND_CTX =
            new EventDamageContext(
                    LEVELS,
                    (attacker, defender) -> getBloodPathKillCount(attacker.getMainHandItem(), getMobTypeId(defender)),
                    KEY_LIBERATOR_LAST_ATTACK, KEY_FOOLS_MASK_LUCKY,
                    KEY_RHYTHM_HIT_ATTACK, IncomingDamageRules.HUNT_STACKS, KEY_TITAN_ELITE);

    private static void applyUnyieldingFateInvuln(LivingEntity defender, LivingIncomingDamageEvent event) {
        if (!WeepingFireHelper.wearsUnyieldingFate(defender)) return;
        // 生命不会低于 1(允许扣到剩 1)
        if (defender.getHealth() - event.getAmount() <= 0) {
            event.setAmount(defender.getHealth() - 1.0f);
        }
    }

    // --- 77. 锐意: 武器基础攻击(ATTACK_DAMAGE)临时+1/层, 10秒, 可叠加 ---
    private static final ResourceLocation KEEN_WILL_ATTACK_MODIFIER = rl("keen_will_attack");

    private static void applyKeenWill(Player attacker, CompoundTag data, int tickCount) {
        if (getMainHandEnchantmentLevel(attacker, ModEnchantments.KEEN_WILL) <= 0) return;
        // 攻击命中先叠一层, 武器基础攻击 +1(通过 ATTACK_DAMAGE 属性体现, 见 tickKeenWill)
        gainKeenStack(attacker, data, tickCount);
        // 立刻同步属性(本次后续结算即可读到)
        tickKeenWill(attacker, data, tickCount);
    }

    private static void tickKeenWill(Player player, CompoundTag data, int tickCount) {
        if (getMainHandEnchantmentLevel(player, ModEnchantments.KEEN_WILL) <= 0) {
            if (data.getInt(KEY_KEEN_STACKS) != 0) {
                data.remove(KEY_KEEN_STACKS);
            }
            setTransient(player, Attributes.ATTACK_DAMAGE, KEEN_WILL_ATTACK_MODIFIER, 0,
                    AttributeModifier.Operation.ADD_VALUE);
            return;
        }
        // 10 秒(200 tick)无新攻击则清空
        int lastTick = data.getInt(KEY_KEEN_LAST);
        int stacks = data.getInt(KEY_KEEN_STACKS);
        if (stacks > 0 && tickCount - lastTick > 200) {
            data.remove(KEY_KEEN_STACKS);
            stacks = 0;
        }
        // 武器基础攻击力 +每层1(这是加在原版攻击伤害属性上的"面板+1")
        // README.md:686 / ENCHANTMENTS.md:512 明写「武器的**面板上的攻击力** +1」—— 文档要的就是
        // 属性面板数值本身(韧度/面板展示/其他 mod 读取), 故这里是唯一"故意共用 ATTACK_DAMAGE"的加伤, 不做迁移。
        setTransient(player, Attributes.ATTACK_DAMAGE, KEEN_WILL_ATTACK_MODIFIER, stacks,
                AttributeModifier.Operation.ADD_VALUE);
        if (LOGGER.isDebugEnabled() && stacks > 0) {
            LOGGER.debug("[KeenWill] stacks={}, ATTACK_DAMAGE now={}", stacks,
                    player.getAttributeValue(Attributes.ATTACK_DAMAGE));
        }
    }

    private static void gainKeenStack(Player player, CompoundTag data, int tickCount) {
        if (getMainHandEnchantmentLevel(player, ModEnchantments.KEEN_WILL) <= 0) return;
        int stacks = data.getInt(KEY_KEEN_STACKS) + 1;
        if (stacks > 20) stacks = 20; // 防止无限膨胀
        data.putInt(KEY_KEEN_STACKS, stacks);
        data.putInt(KEY_KEEN_LAST, tickCount);
    }

    // --- 78. 锋化: 攻击获得武器耐久%×0.4 的护甲撕裂(ARMOR_PIERCE 属性) ---
    private static void tickSharpen(Player player) {
        ItemStack weapon = player.getMainHandItem();
        int level = getMainHandEnchantmentLevel(player, ModEnchantments.SHARPEN);
        double pierce = 0.0;
        if (level > 0 && weapon.isDamageableItem() && weapon.getMaxDamage() > 0) {
            double fraction = (double) (weapon.getMaxDamage() - weapon.getDamageValue()) / weapon.getMaxDamage();
            pierce = fraction * 0.4;
        }
        setTransient(player, ALObjects.Attributes.ARMOR_PIERCE, SHARPEN_PIERCE, pierce, AttributeModifier.Operation.ADD_VALUE);
    }

    // --- 79. 超忆症: 获得"身上盔甲保护+耐久附魔等级之和"×1 的最大生命值(不可重复叠加) ---
    private static void tickHyperthymesia(Player player) {
        if (getEnchantmentLevel(player, ModEnchantments.HYPERTHYMESIA) <= 0) {
            setTransient(player, Attributes.MAX_HEALTH, HYPERTHYMESIA_HP, 0, AttributeModifier.Operation.ADD_VALUE);
            return;
        }
        int sum = 0;
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack armor = player.getItemBySlot(slot);
            if (armor.isEmpty()) continue;
            var ench = armor.get(DataComponents.ENCHANTMENTS);
            if (ench == null) continue;
            for (var entry : ench.entrySet()) {
                ResourceKey<Enchantment> key = entry.getKey().unwrapKey().orElse(null);
                if (key == null) continue;
                String path = key.location().getPath();
                // 保护 / 耐久类附魔(含原版 protection 各系与 unbreaking)
                if (path.startsWith("protection") || path.equals("unbreaking")
                        || path.equals("fire_protection") || path.equals("blast_protection")
                        || path.equals("projectile_protection") || path.equals("feather_falling")) {
                    sum += entry.getIntValue();
                }
            }
        }
        setTransient(player, Attributes.MAX_HEALTH, HYPERTHYMESIA_HP, sum, AttributeModifier.Operation.ADD_VALUE);
    }

    // --- 80. 千万年永恒屹立: 耐久消耗 -80%; 每秒回复最多耐久值 2% ---
    private static void tickEternalStanding(Player player) {
        if (player.tickCount % 20 != 0) return;
        var enchantment = ModEnchantments.getHolder(ModEnchantments.ETERNAL_STANDING);
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = player.getItemBySlot(slot);
            if (!stack.isDamageableItem() || stack.getDamageValue() <= 0) continue;
            if (stack.getEnchantmentLevel(enchantment) <= 0) continue;
            int repair = Math.max(1, (int) Math.ceil(stack.getMaxDamage() * 0.02));
            stack.setDamageValue(Math.max(0, stack.getDamageValue() - repair));
        }
    }

    // --- 81. 铸就全一城盾: 盾挡后控住来源并回复 ---
    private static void onCityShieldBlock(LivingShieldBlockEvent event) {
        LivingEntity defender = event.getEntity();
        if (defender.level().isClientSide()) return;
        if (!event.getBlocked()) return;
        ItemStack shield = defender.getUseItem();
        if (shield.isEmpty() || !shield.is(Items.SHIELD)) return;
        if (shield.getEnchantmentLevel(ModEnchantments.getHolder(ModEnchantments.CITY_SHIELD)) <= 0) return;
        Entity src = event.getDamageSource().getEntity();
        if (src instanceof LivingEntity attacker) {
            // 文档 #81(ENCHANTMENTS.md:535, README.md:716):「使攻击来源**无法移动**」——
            // 不是"减速"。本仓既有的"无法移动"口径 = MOVEMENT_SLOWDOWN amplifier 255
            // (原版把放大等级钳在 [0,255], 移速被压到下限 0; 见 applySuppression)。
            // 原实现 amplifier 4(Slowness V, 仅 -75%)仍可移动。
            attacker.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 20, 255));
            attacker.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 20, 0));
            attacker.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 20, 2));
            attacker.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 20, 0));
        }
        float blocked = event.getBlockedDamage();
        if (blocked > 0 && defender.isAlive()) defender.heal(blocked);
    }

    // --- 82. 目灯: 受到攻击时, 使对方一半的增伤和暴击伤害无效 3 秒 ---
    private static void applyEyeLampMark(LivingEntity defender, LivingIncomingDamageEvent event) {
        if (getEnchantmentLevel(defender, ModEnchantments.EYE_LAMP) <= 0) return;
        if (event.getSource().getEntity() instanceof LivingEntity attacker && attacker != defender) {
            TimedCombatEffects.eyeLamp(attacker);
        }
    }

    // --- 83. 庄严哀悼: 远程命中黑白粒子; 蓄力 +50%; 命中击杀对半径3格造成一次等额伤害 ---
    private static void tickSolemnMourning(Player player) {
        int lv = getMainHandEnchantmentLevel(player, ModEnchantments.SOLEMN_MOURNING);
        double draw = lv > 0 ? 0.5 : 0;
        setTransient(player, ALObjects.Attributes.DRAW_SPEED, SOLEMN_DRAW, draw, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    private static void recordMourningDamage(LivingEntity attacker, float amount) {
        if (getMainHandEnchantmentLevel(attacker, ModEnchantments.SOLEMN_MOURNING) <= 0) return;
        getEntityData(attacker).putFloat(KEY_MOURNING_LAST, amount);
    }

    // --- 84. 粉碎: 每次攻击获得 4% 保护撕裂(PROT_PIERCE), 5秒可叠加刷新 ---
    private static void gainShatterStack(Player player, CompoundTag data, int tickCount) {
        if (getMainHandEnchantmentLevel(player, ModEnchantments.SHATTER) <= 0) return;
        // README.md:744 / ENCHANTMENTS.md:555 只写「可叠加, 每次叠加重置时间」, 未给上限 → 移除原 10 层封顶。
        int stacks = data.getInt(KEY_SHATTER_STACKS) + 1;
        data.putInt(KEY_SHATTER_STACKS, stacks);
        data.putInt(KEY_SHATTER_LAST, tickCount);
    }

    private static void tickShatter(Player player, CompoundTag data, int tickCount) {
        int stacks = data.getInt(KEY_SHATTER_STACKS);
        if (stacks <= 0) return;
        if (tickCount - data.getInt(KEY_SHATTER_LAST) > 100) { // 5秒过期
            data.remove(KEY_SHATTER_STACKS);
            stacks = 0;
        }
        setTransient(player, ALObjects.Attributes.PROT_PIERCE, SHATTER_PIERCE,
                stacks * 0.04, AttributeModifier.Operation.ADD_VALUE);
    }

    // --- 85/86. 他乡客 & 远行客 ---
    private static void tickSojourner(Player player, boolean live) {
        boolean soj = getSlotEnchantmentLevel(player, ModEnchantments.SOJOURNER, EquipmentSlot.FEET) > 0;
        boolean way = getSlotEnchantmentLevel(player, ModEnchantments.WAYFARER, EquipmentSlot.FEET) > 0;
        if (soj) {
            double atkSpeed = player.getAttributeValue(Attributes.ATTACK_SPEED);
            double mult = way ? 1.0 : 0.5;
            setTransient(player, Attributes.MOVEMENT_SPEED, SOJOURNER_MOVE,
                    atkSpeed * mult, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        } else {
            setTransient(player, Attributes.MOVEMENT_SPEED, SOJOURNER_MOVE, 0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        }
        if (live && way) {
            player.addEffect(new MobEffectInstance(MobEffects.SATURATION, 40, 0, false, false));
            if (soj) {
                player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 40, 1, false, false));
            }
        }
    }

    // --- 87. 三千万转: 右键已放置的龙蛋(手持带附魔的下界之星) → 永劫回归书 ---
    /**
     * 产出"永劫回归"附魔书, 并**消耗**被附魔的下界之星与被右键的龙蛋。
     *
     * <p>2026-09 用户口径变更: 旧实现注释写着"不消耗星, 每颗星可反复用"(于是能无限刷书),
     * 现在改成"使用后两者都消耗掉", 且**不做冷却**(旧的 {@code zhonz_turns_cd} 是只写不读的
     * 死键, 一并删除)。
     *
     * <p>产物永不丢失: 背包放得下就进背包, 放不下就直接掉在玩家脚下(不吞材料)。
     *
     * @param eggPos 被右键的龙蛋方块位置
     * @return 恒为 true(调用方据此取消右键事件)
     */
    private static boolean onThirtyMillionTurns(Player player, ItemStack star,
                                                net.minecraft.core.BlockPos eggPos) {
        ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
        var ench = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
        ench.set(ModEnchantments.getHolder(ModEnchantments.ETERNAL_RETURN), 1);
        book.set(DataComponents.ENCHANTMENTS, ench.toImmutable());
        // 消耗: 手上那颗被附魔的下界之星 + 被使用的龙蛋方块
        // 文档 #87(ENCHANTMENTS.md L573-574):「**成功生成**附魔书后, 被附魔的下界之星与被右键的
        // 龙蛋都会消耗掉」。判据取"附魔书**确实进入了背包**" —— 背包满时 add 返回 false 且什么都不放,
        // 此时既不该给出产物(否则 9 个材料被吞 / 或掉地上后又能继续刷), 也不该消耗材料。
        if (!player.getInventory().add(book)) {
            player.drop(book, false);
        }
        star.shrink(1);
        if (player.level() instanceof ServerLevel sl) {
            // drop=false: 龙蛋是"被使用"掉的, 不是被挖掉的 → 不掉落物品
            sl.destroyBlock(eggPos, false);
        }
        LOGGER.info("[ThirtyMillionTurns] 消耗附魔下界之星×1 与龙蛋 {} (玩家 {})",
                eggPos, player.getName().getString());
        return true;
    }

    // --- 88. 天之锁: 远程命中 25% 概率定身禁攻, 间隔 <=10s 则时长减半 ---
    private static void tryHeavenChain(LivingEntity defender, DamageSource source) {
        if (!source.is(net.minecraft.tags.DamageTypeTags.IS_PROJECTILE)) return;
        Entity src = source.getEntity();
        if (!(src instanceof LivingEntity attacker)) return;
        if (getMainHandEnchantmentLevel(attacker, ModEnchantments.HEAVEN_CHAIN) <= 0) return;
        CompoundTag atkData = getEntityData(attacker);
        long now = attacker.level().getGameTime();
        // 文档 #88(ENCHANTMENTS.md:583, README.md:786):「若**触发间隔**不超过 10 秒」——
        // 必须和"上一次**触发**时刻"比, 而不是"上一次的到期时刻"(now+duration)。
        // 原实现存的是 now+duration(60) 并拿它比较, 使窗口变成 200+60=260 tick ≈ 13 秒,
        // 10~13 秒的间隔被误判成"≤10 秒"。
        long lastTrigger = atkData.getLong(KEY_CHAIN_LAST_TRIGGER);
        int duration = 60;
        if (lastTrigger > 0 && now - lastTrigger <= 200) {
            int prev = atkData.getInt(KEY_CHAIN_PREV_DURATION);
            duration = Math.max(10, prev / 2);
        }
        if (RANDOM.nextFloat() < 0.25f) {
            atkData.putLong(KEY_CHAIN_LAST_TRIGGER, now); // 仅记录"触发时刻"(间隔判定基准)
            atkData.putLong(KEY_CHAIN_UNTIL, now + duration); // 本次效果的到期时刻(记录用)
            atkData.putInt(KEY_CHAIN_PREV_DURATION, duration);
            defender.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, duration, 6));
            defender.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, duration, 6));
            defender.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, duration, 4));
        }
    }
}
