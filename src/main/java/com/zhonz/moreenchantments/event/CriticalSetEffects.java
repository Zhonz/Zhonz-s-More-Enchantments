package com.zhonz.moreenchantments.event;

import com.zhonz.moreenchantments.attribute.ZhonzAttributes;
import com.zhonz.moreenchantments.common.damage.EnchantSetPieces;
import com.zhonz.moreenchantments.common.damage.EventDamageConditions;
import com.zhonz.moreenchantments.common.enchant.EnchantIds;
import com.zhonz.moreenchantments.enchantment.EquipmentEnchantments;
import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import dev.shadowsoffire.apothic_attributes.api.ALObjects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getMainHandEnchantmentLevel;
import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getSlotEnchantmentLevel;
import static com.zhonz.moreenchantments.event.TransientAttributes.addPercentBonus;
import static com.zhonz.moreenchantments.event.TransientAttributes.rl;
import static com.zhonz.moreenchantments.event.TransientAttributes.setTransient;

/** 暴击五件套与雪的伤。先更新暴击率，再计算暴伤、增伤和受治疗倍率。 */
final class CriticalSetEffects {
    private static final Logger LOGGER = LoggerFactory.getLogger("ZhonzMoreEnchantments");
    private static final ResourceLocation SILENCE_CRIT_CHANCE_MODIFIER = rl("silence_in_depths_crit");
    private static final ResourceLocation FRENZIED_CRIT_DAMAGE_MODIFIER = rl("frenzied_bite_crit_damage");
    private static final ResourceLocation HEAVENFALL_CRIT_DAMAGE_MODIFIER = rl("heavenfall_crit_damage");
    /** 73. 雪的伤: 雪天冰霜伤害的暴击伤害 +50%(Apothic CRIT_DAMAGE 通道)。 */
    private static final ResourceLocation SNOW_WOUND_CRIT_DAMAGE_MODIFIER = rl("snow_wound_crit_damage");
    private static final ResourceLocation HEAVENFALL_DAMAGE_MODIFIER = rl("heavenfall_damage");
    /** 91. 自私澄澈天光: 受治疗量经 HEALING_RECEIVED 吃到暴击/暴伤(套装时另加增伤)。 */
    private static final ResourceLocation SELFISH_HEALING_MODIFIER = rl("selfish_clear_sky_healing");
    /** 90. 热烈诚挚希望: 临时生命(黄心)时长——30 秒。 */
    private static final int FERVENT_ABSORPTION_TICKS = 600;

    private CriticalSetEffects() {}

    private static boolean hasSetOtherPiece(LivingEntity entity, String selfId) {
        return EnchantSetPieces.hasOtherPiece(entity, selfId, EquipmentEnchantments::setPieceLevel);
    }

    static void tick(Player player) {
        boolean silence = getMainHandEnchantmentLevel(player, ModEnchantments.SILENCE_IN_DEPTHS) > 0;
        boolean frenzied = getMainHandEnchantmentLevel(player, ModEnchantments.FRENZIED_BITE) > 0;
        boolean heavenfall = getMainHandEnchantmentLevel(player, ModEnchantments.SILENCED_HEAVENFALL) > 0;
        boolean selfish = getSlotEnchantmentLevel(player, ModEnchantments.SELFISH_CLEAR_SKY, EquipmentSlot.CHEST) > 0;

        // 两个不同成员已经生效时，它们互为联动。仅有一个时才需要检查其余六槽。
        int active = (silence ? 1 : 0) + (frenzied ? 1 : 0) + (heavenfall ? 1 : 0) + (selfish ? 1 : 0);
        boolean linked = active > 1;
        if (active == 1) {
            String id = silence ? EnchantIds.SILENCE_IN_DEPTHS
                    : frenzied ? EnchantIds.FRENZIED_BITE
                    : heavenfall ? EnchantIds.SILENCED_HEAVENFALL : EnchantIds.SELFISH_CLEAR_SKY;
            linked = hasSetOtherPiece(player, id);
        }
        double scale = linked ? 2.0D : 1.0D;
        double chance = silence ? player.getAttributeValue(Attributes.MAX_HEALTH) * 0.02 * scale : 0;
        setTransient(player, ALObjects.Attributes.CRIT_CHANCE, SILENCE_CRIT_CHANCE_MODIFIER,
                chance, AttributeModifier.Operation.ADD_VALUE);
        double speed = frenzied ? player.getAttributeValue(Attributes.ATTACK_SPEED) * scale : 0;
        setTransient(player, ALObjects.Attributes.CRIT_DAMAGE, FRENZIED_CRIT_DAMAGE_MODIFIER,
                speed, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);

        double crit = heavenfall || selfish ? player.getAttributeValue(ALObjects.Attributes.CRIT_CHANCE) : 0;
        double bonus = heavenfall ? crit * scale : 0;
        setTransient(player, ALObjects.Attributes.CRIT_DAMAGE, HEAVENFALL_CRIT_DAMAGE_MODIFIER,
                bonus, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
        addPercentBonus(player, HEAVENFALL_DAMAGE_MODIFIER, bonus);

        // Apothic 在护甲前掷暴击，雪天暴伤必须在玩家 tick 内维护。
        boolean snow = getMainHandEnchantmentLevel(player, ModEnchantments.SNOW_WOUND) > 0
                && EventDamageConditions.isSnowWeather(player);
        setTransient(player, ALObjects.Attributes.CRIT_DAMAGE, SNOW_WOUND_CRIT_DAMAGE_MODIFIER,
                snow ? 0.5 : 0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);

        double healing = selfish ? crit * player.getAttributeValue(ALObjects.Attributes.CRIT_DAMAGE) : 0;
        if (selfish && linked) {
            healing *= player.getAttributeValue(ZhonzAttributes.DAMAGE_MULTIPLIER)
                    * (1.0 + player.getAttributeValue(ZhonzAttributes.BONUS_DAMAGE));
        }
        setTransient(player, ALObjects.Attributes.HEALING_RECEIVED, SELFISH_HEALING_MODIFIER,
                healing, AttributeModifier.Operation.ADD_MULTIPLIED_BASE);
    }

    // --- 90. 热烈诚挚希望: 溢出治疗转临时生命(黄心) ---
    /**
     * 溢出治疗 → 临时生命。口径: 治疗量超过"缺失生命"的部分转为吸收值(黄心)。
     * 上限为最大生命值的 100%; 六槽位存在其他套装附魔时取消上限。
     *
     * <p>实现要点: 吸收值必须由「伤害吸收」效果承载 —— 原版 {@code LivingEntity.tick}
     * 在没有该效果时会把吸收值重置为 0(原版不死图腾同样给自己挂 ABSORPTION)。
     * 效果等级按当前吸收量换算(每级 4 点), 时长 30 秒即"每次获得刷新持续时间"。
     */
    static void onHeal(LivingHealEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide()) return;
        if (getSlotEnchantmentLevel(entity, ModEnchantments.FERVENT_SINCERE_HOPE, EquipmentSlot.CHEST) <= 0) return;

        float amount = event.getAmount();
        if (amount <= 0) return;
        float missing = entity.getMaxHealth() - entity.getHealth();
        float overflow = amount - missing;
        if (overflow <= 0) return;

        boolean setBonus = hasSetOtherPiece(entity, EnchantIds.FERVENT_SINCERE_HOPE);
        double cap = setBonus ? Double.MAX_VALUE : entity.getMaxHealth();
        double absorp = entity.getAbsorptionAmount();
        double room = cap - absorp;
        if (room > 0) {
            double gained = Math.min(overflow, room);
            double target = absorp + gained;
            // 每级提供 4 点吸收, 向上取整保证 >= target
            int amplifier = Math.max(0, (int) Math.ceil(target / 4.0) - 1);
            entity.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, FERVENT_ABSORPTION_TICKS,
                    amplifier, false, false, false));
            entity.setAbsorptionAmount((float) target);
            if (LOGGER.isDebugEnabled()) {
                LOGGER.debug("[FerventHope] overflow={} -> absorption={} (amplifier={}, capRemoved={})",
                        overflow, target, amplifier, setBonus);
            }
        }

        // 只有"缺失生命"那部分真正治疗; 溢出部分已转临时生命
        float heal = Math.min(amount, missing);
        event.setAmount(heal > 0 ? heal : 0.0f);
        if (heal <= 0) event.setCanceled(true);
    }
}
