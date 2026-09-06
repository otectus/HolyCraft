package com.otectus.holycraft.network.c2s;

import com.otectus.holycraft.faith.rosary.RosarySessionManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Intent packet: "I have finished this bead." Carries no bead index — the server owns
 * which bead is current and whether enough time has passed to leave it.
 */
public record C2SRosaryAdvance() {

    public static void encode(C2SRosaryAdvance message, FriendlyByteBuf buf) {
    }

    public static C2SRosaryAdvance decode(FriendlyByteBuf buf) {
        return new C2SRosaryAdvance();
    }

    public static void handle(C2SRosaryAdvance message, Supplier<NetworkEvent.Context> context) {
        ServerPlayer sender = context.get().getSender();
        if (sender != null) {
            RosarySessionManager.advance(sender);
        }
    }
}
