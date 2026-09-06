package com.otectus.holycraft.network.c2s;

import com.otectus.holycraft.faith.rite.RiteClientAction;
import com.otectus.holycraft.faith.rite.RiteSessionManager;
import com.otectus.holycraft.network.HolyCraftByteBufs;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

/** Intent packet: "about the rite I am in, I confirm / I decline / I withdraw." */
public record C2SRiteAction(UUID sessionId, RiteClientAction action) {

    public static void encode(C2SRiteAction message, FriendlyByteBuf buf) {
        buf.writeUUID(message.sessionId());
        buf.writeEnum(message.action());
    }

    public static C2SRiteAction decode(FriendlyByteBuf buf) {
        return new C2SRiteAction(buf.readUUID(), HolyCraftByteBufs.readEnumChecked(buf, RiteClientAction.class));
    }

    public static void handle(C2SRiteAction message, Supplier<NetworkEvent.Context> context) {
        NetworkEvent.Context ctx = context.get();
        ctx.enqueueWork(() -> {
            ServerPlayer sender = ctx.getSender();
            if (sender == null) {
                return;
            }
            // The session id is a claim, not a fact: the manager checks it against the
            // session the sender is actually in before anything happens.
            RiteSessionManager.ActResult result =
                    RiteSessionManager.act(sender, message.sessionId(), message.action());
            if (!result.accepted() && !result.messageKey().isEmpty()) {
                sender.displayClientMessage(Component.translatable(result.messageKey()), true);
            }
        });
        ctx.setPacketHandled(true);
    }
}
