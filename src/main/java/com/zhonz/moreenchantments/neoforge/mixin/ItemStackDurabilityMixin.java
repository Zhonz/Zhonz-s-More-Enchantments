package com.zhonz.moreenchantments.neoforge.mixin;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import com.zhonz.moreenchantments.common.storage.EntityDataStorage;
import com.zhonz.moreenchantments.event.TimedCombatEffects;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Mixin for ItemStack.hurtAndBreak to implement the "坚韧" (Toughness) enchantment:
 * When an item with Toughness is about to take durability damage, the single damage
 * event is capped at 49% of the item's max durability.
 *
 * Also: When the Toughness shield is broken, +20 armor and +20 toughness
 * attribute modifiers are applied temporarily.
 */
@Mixin(ItemStack.class)
public class ItemStackDurabilityMixin {

    /**
     * Modify the amount of durability damage taken and handle shield-break bonus.
     * Target: hurtAndBreak(int, LivingEntity, EquipmentSlot)
     */
    @Inject(method = "hurtAndBreak(ILnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/EquipmentSlot;)V",
            at = @At("HEAD"), cancellable = true)
    private void onHurtAndBreak(int amount, LivingEntity entity, EquipmentSlot slot, CallbackInfo ci) {
        if (amount <= 0) return;
        ItemStack self = (ItemStack)(Object)this;
        if (!self.isDamageableItem()) return;
        // 缺陷修复(与 03-E2 同类): 本注入点是 @At("HEAD"), 位于原版"非客户端才扣耐久"的判定**之前**,
        // 因此远程服务器客户端的预测路径也会进来; 而 ModEnchantments.getHolder 依赖
        // ServerLifecycleHooks.getCurrentServer() —— 远程客户端没有服务端句柄 → NPE。
        // 耐久扣减本就由服务端裁决, 所以客户端直接放行, 不参与任何附魔判定。
        if (entity == null || !(entity.level() instanceof ServerLevel level)) return;

        // 耐心: 举盾超过5秒后,下一次抵挡伤害不消耗盾牌耐久
        if (self.is(Items.SHIELD)) {
            int patienceLevel = self.getEnchantmentLevel(ModEnchantments.getHolder(ModEnchantments.PATIENCE));
            if (patienceLevel > 0) {
                CompoundTag patienceData = EntityDataStorage.getEntityData(entity);
                if (patienceData.getBoolean("zhonz_patience_ready")) {
                    patienceData.putBoolean("zhonz_patience_ready", false);
                    patienceData.remove("zhonz_patience_hold_ticks");
                    ci.cancel();
                    return;
                }
            }
        }

        // 唯有命运: 装备无法破坏 → 不消耗耐久
        if (self.getEnchantmentLevel(ModEnchantments.getHolder(ModEnchantments.UNYIELDING_FATE)) > 0) {
            ci.cancel();
            return;
        }

        // 千万年永恒屹立: 耐久消耗 -80%
        int originalAmount = amount;
        if (self.getEnchantmentLevel(ModEnchantments.getHolder(ModEnchantments.ETERNAL_STANDING)) > 0) {
            amount = Math.max(1, (int) Math.ceil(amount * 0.2));
        }

        // 鱼丸: 自身耐久变为十倍 → 耐久消耗降至 1/10
        if (self.getEnchantmentLevel(ModEnchantments.getHolder(ModEnchantments.FISHBALL)) > 0) {
            amount = Math.max(1, (int) Math.ceil(amount * 0.1));
        }

        boolean tough = self.getEnchantmentLevel(ModEnchantments.getHolder(ModEnchantments.TOUGHNESS)) > 0;
        if (tough) {
            int cap = Math.max(1, (int) (self.getMaxDamage() * 49L / 100));
            amount = Math.min(amount, cap);
        }
        boolean toughShield = tough && self.is(Items.SHIELD);
        if (!toughShield && amount == originalAmount) return;

        // 与原版三参数入口调用同一 NeoForge 重载。保留创造模式、耐久附魔、
        // 物品自定义耐久逻辑及实际破损回调，且不会重入本注入点。
        self.hurtAndBreak(amount, level, entity, item -> {
            entity.onEquippedItemBroken(item, slot);
            if (toughShield && TimedCombatEffects.triggerToughness(entity)) {
                level.playSound(null, entity.getX(), entity.getY(), entity.getZ(),
                        SoundEvents.SHIELD_BREAK, SoundSource.PLAYERS, 1.0f, 0.8f);
            }
        });
        ci.cancel();
    }
}
