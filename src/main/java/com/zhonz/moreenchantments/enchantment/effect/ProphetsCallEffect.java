package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;

import static com.zhonz.moreenchantments.common.storage.EntityDataStorage.getEntityData;
import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getMainHandEnchantmentLevel;

public final class ProphetsCallEffect {
    private static final String PROPHET_ACTIVE = "zhonz_prophets_call_active";
    private static final String PROPHET_UNTIL = "zhonz_prophets_call_until";

    private ProphetsCallEffect() {}

    public static void tickProphetsCall(Player player, int tickCount) {
        int level = getMainHandEnchantmentLevel(player, ModEnchantments.PROPHETS_CALL);
        if (level <= 0 || !player.isUsingItem() || !player.getUseItem().is(Items.GOAT_HORN)) return;

        double detectRange = 20.0 + level * 10.0;
        List<Monster> hostiles = player.level().getEntitiesOfClass(Monster.class,
                player.getBoundingBox().inflate(detectRange),
                mob -> mob.isAlive() && !mob.hasEffect(MobEffects.GLOWING) && mob.canAttack(player));
        if (hostiles.isEmpty()) return;

        for (Monster hostile : hostiles) {
            hostile.addEffect(new MobEffectInstance(MobEffects.GLOWING, 80, 0));
            markProphet(getEntityData(hostile), player.level().getGameTime());
        }
        if (tickCount % 40 == 0) {
            player.displayClientMessage(
                    Component.translatable("enchantment.zhonz_more_enchantments.prophets_call.warning",
                            hostiles.size()),
                    true);
        }
    }

    public static void markProphet(CompoundTag data, long now) {
        data.putBoolean(PROPHET_ACTIVE, true);
        data.putLong(PROPHET_UNTIL, now + 80);
    }

    public static double incoming(CompoundTag data, long now) {
        if (!data.getBoolean(PROPHET_ACTIVE)) return 1;
        if (now < data.getLong(PROPHET_UNTIL)) return 2.7;
        data.remove(PROPHET_ACTIVE);
        data.remove(PROPHET_UNTIL);
        return 1;
    }
}
