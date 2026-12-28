package com.otectus.holycraft.network.c2s;

import com.otectus.holycraft.faith.prayer.PrayerSessionManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * Intent packet: "I wish to begin this prayer." The server validates everything,
 * including the optional intention id, which must name a loaded intention.
 */
public record C2SPrayerStart(ResourceLocation prayerId, Optional<ResourceLocation> intentionId) {

    public static void encode(C2SPrayerStart message, FriendlyByteBuf buf) {
        buf.writeResourceLocation(message.prayerId());
        buf.writeOptional(message.intentionId(), FriendlyByteBuf::writeResourceLocation);
    }

    public static C2SPrayerStart decode(FriendlyByteBuf buf) {
        return new C2SPrayerStart(buf.readResourceLocation(),
                buf.readOptional(FriendlyByteBuf::readResourceLocation));
    }

    public static void handle(C2SPrayerStart message, Supplier<NetworkEvent.Context> context) {
        ServerPlayer sender = context.get().getSender();
        if (sender != null) {
            PrayerSessionManager.start(sender, message.prayerId(), message.intentionId());
        }
    }
}
