package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

public final class DivineProtectionEffect {
    private DivineProtectionEffect() {}

    public static void tryDivineProtection(LivingEntity entity, LivingDeathEvent event) {
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack armor = entity.getItemBySlot(slot);
            if (armor.getEnchantmentLevel(ModEnchantments.getHolder(ModEnchantments.DIVINE_PROTECTION)) <= 0) continue;

            if (!armor.isDamageableItem()) continue;
            event.setCanceled(true);
            ManifestEffect.applyTotemEffects(entity);
            int damage = armor.getDamageValue() + (armor.getMaxDamage() + 3) / 4;
            if (damage >= armor.getMaxDamage()) {
                entity.onEquippedItemBroken(armor.getItem(), slot);
                armor.shrink(1);
            } else {
                armor.setDamageValue(damage);
            }
            if (entity.level() instanceof ServerLevel serverLevel) {
                serverLevel.playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                        SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0f, 1.0f);
            }
            // 于此显圣: 免死生效且身上(主手/副手)持有带该附魔的不死图腾 → 触发显圣
            if (ManifestEffect.holdsManifest(entity)) {
                ManifestEffect.burst(entity);
            }
            return;
        }
    }
}
