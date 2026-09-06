package com.otectus.holycraft.network.c2s;

import com.otectus.holycraft.faith.prayer.PrayerSessionManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Intent packet: "I set this prayer aside." No record is made of an unfinished prayer. */
public record C2SPrayerCancel() {

    public static void encode(C2SPrayerCancel message, FriendlyByteBuf buf) {
    }

    public static C2SPrayerCancel decode(FriendlyByteBuf buf) {
        return new C2SPrayerCancel();
    }

    public static void handle(C2SPrayerCancel message, Supplier<NetworkEvent.Context> context) {
        ServerPlayer sender = context.get().getSender();
        if (sender != null) {
            PrayerSessionManager.cancel(sender);
        }
    }
}
