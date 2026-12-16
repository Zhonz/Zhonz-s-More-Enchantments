package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getSlotEnchantmentLevel;

public final class GemUmbrellaEffect {
    private GemUmbrellaEffect() {}

    public static void applyGemUmbrella(LivingEntity defender, Entity attackerEntity) {
        if (getSlotEnchantmentLevel(defender, ModEnchantments.GEM_UMBRELLA, EquipmentSlot.LEGS) <= 0) return;
        if (!(attackerEntity instanceof LivingEntity attacker)) return;

        // 平地约十格，仍受碰撞、地形和阻力影响。
        Vec3 direction = defender.position().vectorTo(attacker.position()).multiply(1, 0, 1).normalize();
        if (direction.lengthSqr() == 0) direction = Vec3.directionFromRotation(0, defender.getYRot());
        attacker.setDeltaMovement(direction.scale(1.4).add(0, 0.5, 0));
        attacker.hurtMarked = true;
        int quantity = 1 + EffectSupport.RANDOM.nextInt(5);
        for (int i = 0; i < quantity; i++) {
            ItemStack mineral = getRandomMineral();
            if (defender instanceof Player player && player.getInventory().add(mineral)) continue;
            defender.spawnAtLocation(mineral);
        }
    }

    private static ItemStack getRandomMineral() {
        ItemStack[] minerals = {
                new ItemStack(Items.RAW_IRON), new ItemStack(Items.RAW_GOLD),
                new ItemStack(Items.DIAMOND), new ItemStack(Items.EMERALD),
                new ItemStack(Items.LAPIS_LAZULI), new ItemStack(Items.REDSTONE),
                new ItemStack(Items.RAW_COPPER), new ItemStack(Items.COAL),
                new ItemStack(Items.IRON_NUGGET), new ItemStack(Items.GOLD_NUGGET),
                new ItemStack(Items.AMETHYST_SHARD), new ItemStack(Items.QUARTZ)
        };
        return minerals[EffectSupport.RANDOM.nextInt(minerals.length)].copy();
    }
}
