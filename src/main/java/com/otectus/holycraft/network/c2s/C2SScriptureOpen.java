package com.otectus.holycraft.network.c2s;

import com.otectus.holycraft.faith.scripture.ScriptureSessionManager;
import com.otectus.holycraft.network.HolyCraftByteBufs;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Intent packet: "I have opened the Bible in this hand at this chapter." The server decides the rest. */
public record C2SScriptureOpen(InteractionHand hand, ResourceLocation book, int chapter) {
    public static final int MAX_ID_LENGTH = 256;
    public static final int MAX_CHAPTER = 150;

    public static void encode(C2SScriptureOpen message, FriendlyByteBuf buf) {
        buf.writeEnum(message.hand());
        buf.writeUtf(message.book().toString(), MAX_ID_LENGTH);
        buf.writeVarInt(message.chapter());
    }

    public static C2SScriptureOpen decode(FriendlyByteBuf buf) {
        return new C2SScriptureOpen(HolyCraftByteBufs.readEnumChecked(buf, InteractionHand.class),
                HolyCraftByteBufs.readId(buf, MAX_ID_LENGTH), HolyCraftByteBufs.readIntRange(buf, 1, MAX_CHAPTER));
    }

    public static void handle(C2SScriptureOpen message, Supplier<NetworkEvent.Context> context) {
        ServerPlayer sender = context.get().getSender();
        if (sender != null) ScriptureSessionManager.open(sender, message.hand(), message.book(), message.chapter());
    }
}
