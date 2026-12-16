package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.enchantment.ModEnchantments;
import com.zhonz.moreenchantments.event.IncomingDamageRules;
import java.util.List;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import static com.zhonz.moreenchantments.common.storage.EntityDataStorage.getEntityData;
import static com.zhonz.moreenchantments.enchantment.EquipmentEnchantments.getMainHandEnchantmentLevel;

public final class ProphetsCallEffect {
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
            IncomingDamageRules.markProphet(getEntityData(hostile), player.level().getGameTime());
        }
        if (tickCount % 40 == 0) {
            player.displayClientMessage(
                    Component.translatable("enchantment.zhonz_more_enchantments.prophets_call.warning",
                            hostiles.size()),
                    true);
        }
    }
}
