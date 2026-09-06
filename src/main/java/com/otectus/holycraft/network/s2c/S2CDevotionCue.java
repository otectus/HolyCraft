package com.otectus.holycraft.network.s2c;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * A purely cosmetic cue: "something devotional happened here". The server names the cue
 * and the place; the client decides how many particles to draw and whether to play a
 * sound at all, so accessibility settings are never overridden from the server.
 */
public record S2CDevotionCue(ResourceLocation cueId, double x, double y, double z) {

    public static void encode(S2CDevotionCue message, FriendlyByteBuf buf) {
        buf.writeResourceLocation(message.cueId());
        buf.writeDouble(message.x());
        buf.writeDouble(message.y());
        buf.writeDouble(message.z());
    }

    public static S2CDevotionCue decode(FriendlyByteBuf buf) {
        return new S2CDevotionCue(buf.readResourceLocation(), buf.readDouble(), buf.readDouble(), buf.readDouble());
    }

    public static void handle(S2CDevotionCue message, Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.otectus.holycraft.client.ClientPacketHandlers.handleDevotionCue(message));
    }
}
