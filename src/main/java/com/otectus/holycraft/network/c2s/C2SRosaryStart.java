package com.otectus.holycraft.network.c2s;

import com.otectus.holycraft.faith.rosary.RosarySessionManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.Optional;
import java.util.function.Supplier;

/**
 * Intent packet: "I wish to begin this mystery set" ({@code resume} asks to continue
 * from the bookmark instead). The server validates the set, the prayers it names, the
 * bookmark, any cooldown and the optional intention id. On a resume the bookmark's own
 * intention is kept, so the packet's is only used when a set is begun afresh.
 */
public record C2SRosaryStart(ResourceLocation mysterySetId, boolean resume,
                             Optional<ResourceLocation> intentionId) {

    public static void encode(C2SRosaryStart message, FriendlyByteBuf buf) {
        buf.writeResourceLocation(message.mysterySetId());
        buf.writeBoolean(message.resume());
        buf.writeOptional(message.intentionId(), FriendlyByteBuf::writeResourceLocation);
    }

    public static C2SRosaryStart decode(FriendlyByteBuf buf) {
        return new C2SRosaryStart(buf.readResourceLocation(), buf.readBoolean(),
                buf.readOptional(FriendlyByteBuf::readResourceLocation));
    }

    public static void handle(C2SRosaryStart message, Supplier<NetworkEvent.Context> context) {
        ServerPlayer sender = context.get().getSender();
        if (sender != null) {
            RosarySessionManager.start(sender, message.mysterySetId(), message.resume(), message.intentionId());
        }
    }
}
