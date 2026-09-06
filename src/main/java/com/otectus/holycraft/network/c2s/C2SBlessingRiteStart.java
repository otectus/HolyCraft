package com.otectus.holycraft.network.c2s;

import com.otectus.holycraft.faith.sacramental.blessing.BlessingManager;
import com.otectus.holycraft.network.HolyCraftByteBufs;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Intent packet: "I wish to begin this rite over what I am holding." */
public record C2SBlessingRiteStart(ResourceLocation riteId, InteractionHand hand) {

    public static void encode(C2SBlessingRiteStart message, FriendlyByteBuf buf) {
        buf.writeResourceLocation(message.riteId());
        buf.writeEnum(message.hand());
    }

    public static C2SBlessingRiteStart decode(FriendlyByteBuf buf) {
        return new C2SBlessingRiteStart(buf.readResourceLocation(), HolyCraftByteBufs.readEnumChecked(buf, InteractionHand.class));
    }

    public static void handle(C2SBlessingRiteStart message, Supplier<NetworkEvent.Context> context) {
        ServerPlayer sender = context.get().getSender();
        if (sender == null) {
            return;
        }
        BlessingManager.StartResult result = BlessingManager.startRite(sender, message.riteId(), message.hand());
        if (result != BlessingManager.StartResult.STARTED) {
            sender.displayClientMessage(BlessingManager.message(result), true);
        }
    }
}
