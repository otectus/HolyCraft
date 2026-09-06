package com.otectus.holycraft.network.s2c;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * The server asking the client to open one of the mod's own screens. It carries a screen id
 * and nothing else: the screen reads whatever state has already been synced to the client,
 * so this packet can never be a way of telling a client something it was not told properly.
 */
public record S2COpenScreen(String screenId) {

    /** A screen id is a short constant; anything longer than this is not one of ours. */
    private static final int MAX_SCREEN_ID_LENGTH = 64;

    public static void encode(S2COpenScreen message, FriendlyByteBuf buf) {
        buf.writeUtf(message.screenId());
    }

    public static S2COpenScreen decode(FriendlyByteBuf buf) {
        return new S2COpenScreen(buf.readUtf(MAX_SCREEN_ID_LENGTH));
    }

    public static void handle(S2COpenScreen message, Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.otectus.holycraft.client.ClientPacketHandlers.handleOpenScreen(message));
    }
}
