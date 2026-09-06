package com.otectus.holycraft.network.c2s;

import com.otectus.holycraft.liturgy.mass.MassSessionManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Intent packet: "I would celebrate at this altar." The position is a claim and nothing
 * more; the engine checks the altar, the building, the distance and the authority itself,
 * so there is nothing here to re-check that it does not already re-check.
 */
public record C2SMassBegin(BlockPos altarPos) {

    public static void encode(C2SMassBegin message, FriendlyByteBuf buf) {
        buf.writeBlockPos(message.altarPos());
    }

    public static C2SMassBegin decode(FriendlyByteBuf buf) {
        return new C2SMassBegin(buf.readBlockPos());
    }

    public static void handle(C2SMassBegin message, Supplier<NetworkEvent.Context> context) {
        NetworkEvent.Context ctx = context.get();
        ctx.enqueueWork(() -> {
            ServerPlayer sender = ctx.getSender();
            if (sender == null) {
                return;
            }
            MassSessionManager.BeginResult result = MassSessionManager.begin(sender, message.altarPos());
            if (!result.messageKey().isEmpty()) {
                sender.displayClientMessage(Component.translatable(result.messageKey()), true);
            }
        });
        ctx.setPacketHandled(true);
    }
}
