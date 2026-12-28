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
public record C2SRosaryAdvance(net.minecraft.resources.ResourceLocation mysterySetId, int expectedBeadIndex) {

    public static void encode(C2SRosaryAdvance message, FriendlyByteBuf buf) {
        buf.writeResourceLocation(message.mysterySetId());
        buf.writeVarInt(message.expectedBeadIndex());
    }

    public static C2SRosaryAdvance decode(FriendlyByteBuf buf) {
        return new C2SRosaryAdvance(buf.readResourceLocation(), buf.readVarInt());
    }

    public static void handle(C2SRosaryAdvance message, Supplier<NetworkEvent.Context> context) {
        ServerPlayer sender = context.get().getSender();
        if (sender != null && sender.isAlive() && !sender.isSpectator()
                && RosarySessionManager.session(sender.getUUID()).filter(s -> s.mysterySetId().equals(message.mysterySetId())
                && s.beadIndex() == message.expectedBeadIndex()).isPresent()) {
            RosarySessionManager.advance(sender);
        }
    }
}
