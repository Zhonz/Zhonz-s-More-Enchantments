package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getMainHandEnchantmentLevel;
import static com.zhonz.moreenchantments.event.TransientAttributes.rl;

public final class AreaStrikeEffect {
    private AreaStrikeEffect() {}

    public static boolean areaStrikeSplashing = false;
    private static final net.minecraft.tags.TagKey<Item> RANGED = net.minecraft.tags.TagKey.create(
            net.minecraft.core.registries.Registries.ITEM, rl("enchantable/ranged_weapon"));

    public static void applyAreaStrike(LivingEntity attacker, LivingEntity defender, DamageSource source,
                                        ItemStack mainHand, float amount) {
        if (areaStrikeSplashing) return; // 重入: 溅射伤害不再触发本附魔
        int areaStrikeLevel = getMainHandEnchantmentLevel(attacker, ModEnchantments.AREA_STRIKE);
        if (areaStrikeLevel <= 0 || !mainHand.is(RANGED)) return;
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
}
