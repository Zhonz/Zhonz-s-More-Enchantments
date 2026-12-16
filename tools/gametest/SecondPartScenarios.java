package com.zhonz.moreenchantments.event;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import com.zhonz.moreenchantments.enchantment.effect.BoneBreakEffect;
import com.zhonz.moreenchantments.enchantment.effect.EraseMeEraseYouEffect;
import com.zhonz.moreenchantments.common.damage.ModDamageTypes;
import com.zhonz.moreenchantments.common.storage.EntityDataStorage;
import com.zhonz.moreenchantments.enchantment.effect.BurningDuskEffect;
import com.zhonz.moreenchantments.enchantment.effect.FinalCountdownEffect;
import dev.shadowsoffire.apothic_attributes.api.ALObjects;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

final class SecondPartScenarios {
    private static ItemStack enchanted(Item item, ResourceKey<Enchantment> key) {
        var stack = new ItemStack(item);
        stack.enchant(ModEnchantments.getHolder(key), 1);
        return stack;
    }

    static void verify(GameTestHelper helper) {
        var level = helper.getLevel();
        var finale = ModEnchantments.getHolder(ModEnchantments.FINALE);
        helper.assertTrue(!new ItemStack(Items.IRON_SWORD).supportsEnchantment(finale)
                && new ItemStack(Items.DIAMOND_SWORD).supportsEnchantment(finale)
                && !new ItemStack(Items.BOW).supportsEnchantment(finale), "finale threshold");
        helper.assertTrue(new ItemStack(Items.STICK).supportsEnchantment(ModEnchantments.getHolder(ModEnchantments.HANG)),
                "hang carrier");
        var player = FakePlayerFactory.getMinecraft(level);
        var sword = enchanted(Items.IRON_SWORD, ModEnchantments.FLESH_SACRIFICE);
        player.setItemSlot(EquipmentSlot.MAINHAND, sword);
        BoneBreakEffect.start(player);
        player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        player.getInventory().setItem(13, sword);
        BoneBreakEffect.expire(sword, level.getGameTime() + 59);
        helper.assertTrue(ModEnchantments.getLevel(sword, ModEnchantments.BONE_BREAK) == 1, "bone break 59");
        BoneBreakEffect.expire(sword, level.getGameTime() + 60);
        helper.assertTrue(ModEnchantments.getLevel(sword, ModEnchantments.FLESH_SACRIFICE) == 1, "bone break 60");
        player.getInventory().clearContent();

        var attacker = helper.spawn(EntityType.COW, 1, 2, 1);
        var target = helper.spawn(EntityType.PIG, 2, 2, 2);
        var enemy = helper.spawn(EntityType.ZOMBIE, 2, 2, 3);
        var crit = attacker.getAttribute(ALObjects.Attributes.CRIT_CHANCE);
        if (crit != null) crit.setBaseValue(0);
        target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
        target.setHealth(100);
        attacker.setItemSlot(EquipmentSlot.MAINHAND, enchanted(Items.DIAMOND_SWORD, ModEnchantments.SANCTION));
        target.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 600, 2));
        target.hurt(level.damageSources().mobAttack(attacker), 2);
        helper.assertTrue(target.getHealth() == 99 && target.getAbsorptionAmount() == 10, "sanction bypass");
        target.hurt(level.damageSources().mobAttack(attacker), 2);
        RepeatDamage.flush(level);
        helper.assertTrue(target.getHealth() == 98 && target.getAbsorptionAmount() == 10, "sanction cooldown");
        helper.assertTrue(target.getLastDamageSource().is(ModDamageTypes.SANCTION), "sanction source");
        var type = level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(ModDamageTypes.TRUE_DAMAGE);
        target.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 100, 4));
        target.hurt(new DamageSource(type), 3);
        helper.assertTrue(target.getHealth() == 95 && target.getAbsorptionAmount() == 10, "true damage");
        target.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.TOTEM_OF_UNDYING));
        target.hurt(new DamageSource(type), 200);
        helper.assertTrue(target.getHealth() == 1 && target.getOffhandItem().isEmpty(), "true damage keeps totem");
        target.setHealth(95);
        target.removeAllEffects();
        target.setAbsorptionAmount(0);
        target.invulnerableTime = 0;
        attacker.setItemSlot(EquipmentSlot.MAINHAND, enchanted(Items.DIAMOND_SWORD, ModEnchantments.TITAN));
        target.addTag("zhonz_elite");
        target.hurt(level.damageSources().mobAttack(attacker), 4);
        helper.assertTrue(target.getHealth() == 91, "titan primary");
        RepeatDamage.flush(level);
        RepeatDamage.flush(level);
        helper.assertTrue(target.getHealth() == 87, "titan secondary");
        helper.assertTrue(target.getLastDamageSource().is(ModDamageTypes.TITAN), "titan source");
        target.removeTag("zhonz_elite");
        FinalCountdownEffect.startCountdown(target);
        FinalCountdownEffect.recordDamage(target, 20);
        target.invulnerableTime = 14;
        FinalCountdownEffect.tick(target, EntityDataStorage.getEntityData(target), level.getGameTime() + 200);
        helper.assertTrue(target.getHealth() == 85 && target.invulnerableTime == 14
                && target.getLastDamageSource().is(ModDamageTypes.FINAL_COUNTDOWN), "countdown isolated");
        target.hurt(level.damageSources().mobAttack(attacker), 4);
        helper.assertTrue(target.getHealth() == 85, "countdown preserves primary lastHurt");

        var registry = level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE);
        var auxFire = new DamageSource(registry.getHolderOrThrow(ALObjects.DamageTypes.FIRE_DAMAGE), attacker);
        var auxCold = new DamageSource(registry.getHolderOrThrow(ALObjects.DamageTypes.COLD_DAMAGE), attacker);
        var auxHP = new DamageSource(registry.getHolderOrThrow(ALObjects.DamageTypes.CURRENT_HP_DAMAGE), attacker);
        var combo = enchanted(Items.DIAMOND_SWORD, ModEnchantments.SANCTION);
        combo.enchant(ModEnchantments.getHolder(ModEnchantments.SNOW_WOUND), 1);
        attacker.setItemSlot(EquipmentSlot.MAINHAND, combo);
        var marks = EntityDataStorage.getEntityData(target);
        BurningDuskEffect.addBurningDusk(marks, level.getGameTime(), 0.5F);
        marks.putLong("zhonz_winter_mark_until", level.getGameTime() + 200);
        for (var aux : java.util.List.of(auxFire, auxCold, auxHP)) {
            target.invulnerableTime = 0;
            float hp = target.getHealth();
            target.hurt(aux, 4);
            RepeatDamage.flush(level);
            helper.assertTrue(aux.is(ModDamageTypes.SECONDARY) && target.getHealth() == hp - (aux == auxHP ? 4 : 6),
                    "aux type and single application " + aux + " delta=" + (hp - target.getHealth()));
        }
        helper.assertTrue(auxFire.is(ALObjects.DamageTypes.FIRE_DAMAGE) && auxCold.is(ALObjects.DamageTypes.COLD_DAMAGE)
                && auxHP.is(ALObjects.DamageTypes.CURRENT_HP_DAMAGE), "preserve original apothic types");
        attacker.setItemSlot(EquipmentSlot.MAINHAND, enchanted(Items.DIAMOND_SWORD, ModEnchantments.TITAN));
        target.invulnerableTime = 0;
        var trident = enchanted(Items.TRIDENT, ModEnchantments.SUPPRESSION);
        trident.enchant(ModEnchantments.getHolder(ModEnchantments.SOLEMN_MOURNING), 1);
        var projectile = new ThrownTrident(level, attacker, trident);
        target.setHealth(2);
        float before = enemy.getHealth();
        target.hurt(level.damageSources().trident(projectile, attacker), 3);
        helper.assertTrue(projectile.isRemoved() && attacker.getMainHandItem().is(Items.DIAMOND_SWORD), "suppression swap");
        helper.assertTrue(enemy.getHealth() == before - 3, "mourning burst");
        helper.assertTrue(enemy.getLastDamageSource().is(ModDamageTypes.SOLEMN_MOURNING), "mourning source");
        attacker.discard();
        target.discard();
        enemy.discard();

        var first = helper.spawn(EntityType.MOOSHROOM, 1, 2, 1);
        var distant = helper.spawn(EntityType.MOOSHROOM, 1, 2, 2);
        distant.setPos(first.getX() + 20, first.getY(), first.getZ());
        var nether = level.getServer().getLevel(net.minecraft.world.level.Level.NETHER);
        helper.assertTrue(nether != null, "nether available");
        var remote = EntityType.MOOSHROOM.create(nether);
        remote.setPos(0, 80, 0);
        nether.getChunk(0, 0);
        helper.assertTrue(nether.addFreshEntity(remote), "remote spawn");
        var wielder = helper.spawn(EntityType.COW, 1, 2, 3);
        wielder.setItemSlot(EquipmentSlot.MAINHAND, enchanted(Items.IRON_SWORD, ModEnchantments.ERASE_ME_ERASE_YOU));
        first.hurt(level.damageSources().mobAttack(wielder), 2);
        helper.assertTrue(!first.isAlive(), "erase melee trigger");
        helper.assertTrue(wielder.isAlive(), "erase other species spared");
        helper.assertTrue(!remote.isAlive(), "erase cross dimension, added=" + remote.isAddedToLevel()
                + " tracked=" + (nether.getEntity(remote.getUUID()) != null));
        remote.discard();
        wielder.discard();
        helper.assertTrue(!first.isAlive() && !distant.isAlive(), "erase distance");
        var fresh = helper.spawn(EntityType.MOOSHROOM, 1, 2, 2);
        var saved = helper.spawn(EntityType.MOOSHROOM, 1, 2, 3);
        saved.getPersistentData().remove("zhonz_erase_generation");
        EraseMeEraseYouEffect.join(new EntityJoinLevelEvent(saved, level, true));
        EraseMeEraseYouEffect.join(new EntityJoinLevelEvent(fresh, level, true));
        EraseMeEraseYouEffect.get(level.getServer()).flush();
        helper.assertTrue(!saved.isAlive() && fresh.isAlive(), "erase existing only");
        fresh.discard();
        first.discard();
        distant.discard();
        saved.discard();
    }
}
