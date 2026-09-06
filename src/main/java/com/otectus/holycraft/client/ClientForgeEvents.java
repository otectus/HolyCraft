package com.otectus.holycraft.client;

import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.client.keymap.HolyCraftKeyMappings;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = HolyCraft.MOD_ID, value = Dist.CLIENT)
public final class ClientForgeEvents {

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        while (HolyCraftKeyMappings.OPEN_PRAYER_BOOK.consumeClick()) {
            if (Minecraft.getInstance().level != null) {
                ClientHooks.openLiturgyScreen();
            }
        }
    }

    @SubscribeEvent
    public static void onClientDisconnect(ClientPlayerNetworkEvent.LoggingOut event) {
        ClientPrayerState.reset();
        ClientRosaryState.reset();
        ClientMassState.clear();
    }

    private ClientForgeEvents() {
    }
}
