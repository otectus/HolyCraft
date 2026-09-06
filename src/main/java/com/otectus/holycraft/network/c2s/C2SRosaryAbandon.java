package com.otectus.holycraft.network.c2s;

import com.otectus.holycraft.faith.rosary.RosarySessionManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Intent packet: "set this rosary aside." Clears the bookmark and any open session. */
public record C2SRosaryAbandon() {

    public static void encode(C2SRosaryAbandon message, FriendlyByteBuf buf) {
    }

    public static C2SRosaryAbandon decode(FriendlyByteBuf buf) {
        return new C2SRosaryAbandon();
    }

    public static void handle(C2SRosaryAbandon message, Supplier<NetworkEvent.Context> context) {
        ServerPlayer sender = context.get().getSender();
        if (sender != null) {
            RosarySessionManager.abandon(sender);
        }
    }
}
