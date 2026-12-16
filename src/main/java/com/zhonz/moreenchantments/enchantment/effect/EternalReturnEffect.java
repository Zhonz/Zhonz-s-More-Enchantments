package com.zhonz.moreenchantments.enchantment.effect;

import com.zhonz.moreenchantments.common.eternal.EternalReturnHelper;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;

public final class EternalReturnEffect {

    private EternalReturnEffect() {
    }

    @SubscribeEvent
    public static void onServerAboutToStart(ServerAboutToStartEvent event) {
        EternalReturnHelper.applyPendingReset(
                net.neoforged.fml.loading.FMLPaths.GAMEDIR.get().toFile());
    }


}
