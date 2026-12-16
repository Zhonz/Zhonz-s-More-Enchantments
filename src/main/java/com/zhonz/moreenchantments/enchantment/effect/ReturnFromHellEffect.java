package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getSlotEnchantmentLevel;

public final class ReturnFromHellEffect {
    private ReturnFromHellEffect() {}

    public static boolean tryReturnFromHell(LivingEntity entity, LivingDeathEvent event) {
        int returnFromHellLevel = getSlotEnchantmentLevel(entity, ModEnchantments.RETURN_FROM_HELL, EquipmentSlot.FEET);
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
            int cost = (boots.getMaxDamage() - boots.getDamageValue() + 1) / 2;
            boots.hurtAndBreak(cost, entity, EquipmentSlot.FEET);
        }
        if (entity.level() instanceof ServerLevel serverLevel) {
            serverLevel.playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                    SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0f, 0.8f);
        }
        // 于此显圣: 免死生效且身上(主手/副手)持有带该附魔的不死图腾 → 触发显圣
        if (ManifestEffect.holdsManifest(entity)) {
            ManifestEffect.burst(entity);
        }
        return true;
    }
}
