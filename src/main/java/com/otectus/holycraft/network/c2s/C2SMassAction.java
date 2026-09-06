package com.otectus.holycraft.network.c2s;

import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.liturgy.mass.MassClientAction;
import com.otectus.holycraft.liturgy.mass.MassSession;
import com.otectus.holycraft.liturgy.mass.MassSessionManager;
import com.otectus.holycraft.network.HolyCraftByteBufs;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

/** Intent packet: "about the celebration I am in, I answer / I am leaving / I stop it." */
public record C2SMassAction(UUID sessionId, MassClientAction action) {

    public static void encode(C2SMassAction message, FriendlyByteBuf buf) {
        buf.writeUUID(message.sessionId());
        buf.writeEnum(message.action());
    }

    public static C2SMassAction decode(FriendlyByteBuf buf) {
        return new C2SMassAction(buf.readUUID(), HolyCraftByteBufs.readEnumChecked(buf, MassClientAction.class));
    }

    /**
     * The handler proper, without a network context around it. The session id is a claim:
     * an id that is not the id of the celebration the sender is actually in is not answered
     * and not complained about either, because a spoofed id is told nothing.
     */
    public static void handle(ServerPlayer sender, UUID sessionId, MassClientAction action) {
        MassSession session = MassSessionManager.sessionOf(sender.getUUID()).orElse(null);
        if (session == null || !session.id().equals(sessionId)) {
            HolyCraft.LOGGER.debug("Ignoring mass action {} from {} naming celebration {}",
                    action, sender.getGameProfile().getName(), sessionId);
            return;
        }
        MassSessionManager.ActResult result = MassSessionManager.act(sender, action);
        if (!result.accepted() && !result.messageKey().isEmpty()) {
            sender.displayClientMessage(Component.translatable(result.messageKey()), true);
        }
    }

    public static void handle(C2SMassAction message, Supplier<NetworkEvent.Context> context) {
        NetworkEvent.Context ctx = context.get();
        ctx.enqueueWork(() -> {
            ServerPlayer sender = ctx.getSender();
            if (sender == null) {
                return;
            }
            handle(sender, message.sessionId(), message.action());
        });
        ctx.setPacketHandled(true);
    }
}
