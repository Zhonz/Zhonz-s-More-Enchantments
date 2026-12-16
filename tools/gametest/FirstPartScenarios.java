package com.zhonz.moreenchantments.event;

import com.zhonz.moreenchantments.common.damage.ModDamageTypes;
import com.zhonz.moreenchantments.common.storage.EntityDataStorage;
import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import com.zhonz.moreenchantments.enchantment.effect.CeaselessHuntEffect;
import com.zhonz.moreenchantments.enchantment.effect.FinalCountdownEffect;
import com.zhonz.moreenchantments.enchantment.effect.GoldWineCupEffect;
import com.zhonz.moreenchantments.enchantment.effect.LuxuriousHopeEffect;
import com.zhonz.moreenchantments.enchantment.effect.SnowSorrowEffect;
import com.zhonz.moreenchantments.util.WeepingFireHelper;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.enchantment.Enchantment;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

final class FirstPartScenarios {
    private static ItemStack enchanted(Item item, ResourceKey<Enchantment> key) {
        ItemStack stack = new ItemStack(item);
        stack.enchant(ModEnchantments.getHolder(key), 1);
        return stack;
    }

    static void verify(GameTestHelper helper) {
        var data = new CompoundTag();
        helper.assertTrue(CeaselessHuntEffect.updateHunt(data, 0) == 0, "hunt first contact");
        for (int i = 1; i <= 12; i++) {
            helper.assertTrue(CeaselessHuntEffect.updateHunt(data, i) == i, "hunt stacks");
        }
        CeaselessHuntEffect.expireHunt(data, 111);
        helper.assertTrue(data.getInt(CeaselessHuntEffect.HUNT_STACKS) == 12, "hunt 99 ticks");
        CeaselessHuntEffect.expireHunt(data, 112);
        CeaselessHuntEffect.expireHunt(data, 112);
        helper.assertTrue(data.getInt(CeaselessHuntEffect.HUNT_STACKS) == 11, "hunt 100 ticks");
        helper.assertTrue(CeaselessHuntEffect.updateHunt(data, 312) == 9, "hunt resume");
        helper.assertTrue(CeaselessHuntEffect.updateHunt(data, 313) == 10, "hunt next hit");
        CeaselessHuntEffect.expireHunt(data, 1313);
        helper.assertTrue(data.isEmpty(), "hunt cleanup");

        var player = FakePlayerFactory.getMinecraft(helper.getLevel());
        var inventory = player.getInventory();
        var luck = player.getAttribute(Attributes.LUCK);
        double initialLuck = luck.getBaseValue();
        float health = player.getHealth();
        try {
            double speed = player.getAttributeValue(Attributes.ATTACK_SPEED);
            var cup = enchanted(Items.STICK, ModEnchantments.GOLD_WINE_CUP);
            helper.assertTrue(ModEnchantments.getHolder(ModEnchantments.GOLD_WINE_CUP).value()
                    .getSupportedItems().contains(Items.STICK.builtInRegistryHolder()), "cup carrier");
            inventory.setItem(11, cup);
            inventory.setItem(12, cup.copy());
            inventory.setItem(13, new ItemStack(Items.EMERALD, 2));
            var contents = ItemContainerContents.fromItems(List.of(new ItemStack(Items.EMERALD, 3)));
            var box = new ItemStack(Items.BLUE_SHULKER_BOX);
            box.set(DataComponents.CONTAINER, contents);
            inventory.setItem(14, box);
            var chest = new ItemStack(Items.CHEST);
            chest.set(DataComponents.CONTAINER, contents);
            inventory.setItem(15, chest);
            GoldWineCupEffect.tickGoldWineCup(player);
            helper.assertTrue(Math.abs(player.getAttributeValue(Attributes.ATTACK_SPEED) - speed * 1.1) < 1e-5,
                    "cup counts loose and shulker emeralds once");
            player.setItemSlot(EquipmentSlot.CHEST, enchanted(Items.IRON_CHESTPLATE, ModEnchantments.LUXURIOUS_HOPE));
            player.setHealth(5);
            luck.setBaseValue(0);
            LuxuriousHopeEffect.tickLuxuriousHope(player);
            helper.assertTrue(luck.getValue() == 1, "luck minimum");
            luck.setBaseValue(10);
            LuxuriousHopeEffect.tickLuxuriousHope(player);
            LuxuriousHopeEffect.tickLuxuriousHope(player);
            helper.assertTrue(luck.getValue() == 12, "luck feedback");
        } finally {
            inventory.clearContent();
            luck.setBaseValue(initialLuck);
            player.setHealth(health);
            LuxuriousHopeEffect.tickLuxuriousHope(player);
            GoldWineCupEffect.tickGoldWineCup(player);
        }

        var victim = helper.spawn(EntityType.PIG, 3, 2, 2);
        try {
            FinalCountdownEffect.startCountdown(victim);
            var state = EntityDataStorage.getData(victim);
            long now = helper.getLevel().getGameTime();
            helper.assertTrue(state.getLong("zhonz_final_countdown_until") == now + 200, "countdown duration");
            victim.hurt(victim.damageSources().generic(), 2);
            state.putLong("zhonz_final_countdown_until", now + 1);
            FinalCountdownEffect.startCountdown(victim);
            helper.assertTrue(state.getLong("zhonz_final_countdown_until") == now + 1, "countdown fixed deadline");
            victim.invulnerableTime = 0;
            victim.hurt(victim.damageSources().generic(), 3);
            victim.getAttribute(Attributes.ARMOR).setBaseValue(20);
            state.putLong("zhonz_final_countdown_until", now);
            TimedCombatEffects.tick(victim);
            TimedCombatEffects.tick(victim);
            helper.assertTrue(Math.abs(victim.getHealth() - 4.5F) < 1e-4, "countdown true damage once");

            var trident = enchanted(Items.TRIDENT, ModEnchantments.SNOW_WOUND);
            trident.enchant(ModEnchantments.getHolder(ModEnchantments.SNOW_SORROW), 1);
            var projectile = new ThrownTrident(helper.getLevel(), player, trident);
            var source = victim.damageSources().trident(projectile, player);
            helper.assertTrue(WeepingFireHelper.attackWeapon(source, player).is(Items.TRIDENT), "snow projectile weapon");
            victim.invulnerableTime = 0;
            helper.assertTrue(victim.hurt(source, 1), "snow projectile hit");
            helper.assertTrue(source.is(ModDamageTypes.FROST) && source.getDirectEntity() == projectile
                    && source.getEntity() == player, "snow projectile conversion and attribution");
            helper.assertTrue(SnowSorrowEffect.factor(state, now + 199, source) == 1.5
                    && SnowSorrowEffect.factor(state, now + 200, source) == 1, "winter mark expiry");
            helper.assertTrue(SnowSorrowEffect.apply(source, player, victim), "snow projectile combo");
            helper.getLevel().setWeatherParameters(0, 0, false, false);
        } finally {
            victim.discard();
        }

        var target = helper.spawn(EntityType.COW, 2, 2, 1);
        var a = helper.spawn(EntityType.COW, 2, 2, 2);
        var b = helper.spawn(EntityType.COW, 2, 2, 3);
        try {
            var crit = a.getAttribute(dev.shadowsoffire.apothic_attributes.api.ALObjects.Attributes.CRIT_CHANCE);
            if (crit != null) crit.setBaseValue(0);
            a.setItemSlot(EquipmentSlot.CHEST, enchanted(Items.IRON_CHESTPLATE, ModEnchantments.FLEETING_GRACE));
            a.hurt(a.damageSources().generic(), 1);
            a.invulnerableTime = 0;
            a.hurt(a.damageSources().generic(), 2);
            b.hurt(b.damageSources().mobAttack(a), 1);
            helper.assertTrue(b.getHealth() == 3, "grace accumulated");
            b.invulnerableTime = 0;
            b.hurt(b.damageSources().mobAttack(a), 1);
            helper.assertTrue(b.getHealth() == 2, "grace consumed once");
            a.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
            a.setHealth(10);
            b.setHealth(10);
            a.invulnerableTime = 0;
            b.invulnerableTime = 0;
            var shield = enchanted(Items.SHIELD, ModEnchantments.FISHBALL);
            a.setItemSlot(EquipmentSlot.OFFHAND, shield);
            b.setItemSlot(EquipmentSlot.OFFHAND, shield.copy());
            target.hurt(target.damageSources().generic(), 4);
            helper.assertTrue(target.getHealth() == 10 && a.getHealth() == 8 && b.getHealth() == 8, "fishball split");
            a.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            b.setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            target.setItemSlot(EquipmentSlot.LEGS, enchanted(Items.IRON_LEGGINGS, ModEnchantments.EMERGENCY_RESCUE));
            target.invulnerableTime = 0;
            target.hurt(target.damageSources().generic(), 5);
            helper.assertTrue(target.hasEffect(MobEffects.REGENERATION) && a.hasEffect(MobEffects.REGENERATION), "rescue");
            target.removeEffect(MobEffects.REGENERATION);
            target.invulnerableTime = 0;
            target.hurt(target.damageSources().generic(), 1);
            helper.assertTrue(!target.hasEffect(MobEffects.REGENERATION), "rescue rearm threshold");

            var helmet = enchanted(Items.IRON_HELMET, ModEnchantments.DIVINE_PROTECTION);
            helmet.setDamageValue(40);
            target.setItemSlot(EquipmentSlot.HEAD, helmet);
            target.setItemSlot(EquipmentSlot.OFFHAND, enchanted(Items.TOTEM_OF_UNDYING, ModEnchantments.MANIFEST));
            var death = new LivingDeathEvent(target, target.damageSources().generic());
            ModEventHandlers.onLivingDeath(death);
            helper.assertTrue(death.isCanceled() && target.getHealth() == 1
                    && helmet.getDamageValue() == 40 + (helmet.getMaxDamage() + 3) / 4, "divine cost");
            helper.assertTrue(target.getAbsorptionAmount() == 5 && target.hasEffect(MobEffects.FIRE_RESISTANCE)
                    && target.getEffect(MobEffects.DAMAGE_RESISTANCE).getDuration() == 600
                    && a.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "manifest absorption");
            target.removeAllEffects();
            target.setItemSlot(EquipmentSlot.FEET, enchanted(Items.IRON_BOOTS, ModEnchantments.RETURN_FROM_HELL));
            ModEventHandlers.onLivingDeath(new LivingDeathEvent(target, target.damageSources().generic()));
            helper.assertTrue(target.getHealth() == target.getMaxHealth() && target.getAbsorptionAmount() == 5,
                    "manifest return from hell");
            b.setItemSlot(EquipmentSlot.OFFHAND, enchanted(Items.TOTEM_OF_UNDYING, ModEnchantments.MANIFEST));
            b.invulnerableTime = 0;
            b.hurt(b.damageSources().generic(), 50);
            helper.assertTrue(b.getOffhandItem().isEmpty() && b.getAbsorptionAmount() == 5, "manifest vanilla");
            player.setItemSlot(EquipmentSlot.CHEST, enchanted(Items.IRON_CHESTPLATE, ModEnchantments.SMART_TOTEM));
            inventory.setItem(12, enchanted(Items.TOTEM_OF_UNDYING, ModEnchantments.MANIFEST));
            ModEventHandlers.onLivingDeath(new LivingDeathEvent(player, player.damageSources().generic()));
            helper.assertTrue(inventory.getItem(12).isEmpty() && player.getAbsorptionAmount() == player.getMaxHealth() / 2,
                    "manifest smart totem");
        } finally {
            player.removeAllEffects();
            player.setHealth(health);
            inventory.clearContent();
            target.discard();
            a.discard();
            b.discard();
        }
    }
}
