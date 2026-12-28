package com.otectus.holycraft.network.c2s;

import com.otectus.holycraft.faith.prayer.PrayerSessionManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Intent packet: "I confirm the current step." Deliberately carries no step index or
 * outcome — the server decides what the current step is and whether it may advance.
 */
public record C2SPrayerAdvance(net.minecraft.resources.ResourceLocation prayerId, int expectedStepIndex) {

    public static void encode(C2SPrayerAdvance message, FriendlyByteBuf buf) {
        buf.writeResourceLocation(message.prayerId());
        buf.writeVarInt(message.expectedStepIndex());
    }

    public static C2SPrayerAdvance decode(FriendlyByteBuf buf) {
        return new C2SPrayerAdvance(buf.readResourceLocation(), buf.readVarInt());
    }

    public static void handle(C2SPrayerAdvance message, Supplier<NetworkEvent.Context> context) {
        ServerPlayer sender = context.get().getSender();
        if (sender != null && sender.isAlive() && !sender.isSpectator()
                && PrayerSessionManager.session(sender.getUUID()).filter(s -> s.prayerId().equals(message.prayerId())
                && s.stepIndex() == message.expectedStepIndex()).isPresent()) {
            PrayerSessionManager.advance(sender);
        }
    }
}
