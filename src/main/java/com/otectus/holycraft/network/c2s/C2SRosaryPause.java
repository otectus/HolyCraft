package com.otectus.holycraft.network.c2s;

import com.otectus.holycraft.faith.rosary.RosarySessionManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Intent packet: "pause here and keep my place." The server writes the bookmark. */
public record C2SRosaryPause() {

    public static void encode(C2SRosaryPause message, FriendlyByteBuf buf) {
    }

    public static C2SRosaryPause decode(FriendlyByteBuf buf) {
        return new C2SRosaryPause();
    }

    public static void handle(C2SRosaryPause message, Supplier<NetworkEvent.Context> context) {
        ServerPlayer sender = context.get().getSender();
        if (sender != null) {
            RosarySessionManager.pause(sender);
        }
    }
}
