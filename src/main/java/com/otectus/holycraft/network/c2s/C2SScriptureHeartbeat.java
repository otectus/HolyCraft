package com.otectus.holycraft.network.c2s;

import com.otectus.holycraft.faith.scripture.ScriptureSessionManager;
import com.otectus.holycraft.network.HolyCraftByteBufs;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * "These verses are on the page in front of me." The only thing a reader's client ever claims;
 * the server measures the time itself and credits no more than the text could plausibly take.
 */
public record C2SScriptureHeartbeat(ResourceLocation book, int chapter, int firstVerse, int lastVerse) {
    public static final int MAX_VERSE = 200;

    public static void encode(C2SScriptureHeartbeat message, FriendlyByteBuf buf) {
        buf.writeUtf(message.book().toString(), C2SScriptureOpen.MAX_ID_LENGTH);
        buf.writeVarInt(message.chapter());
        buf.writeVarInt(message.firstVerse());
        buf.writeVarInt(message.lastVerse());
    }

    public static C2SScriptureHeartbeat decode(FriendlyByteBuf buf) {
        ResourceLocation book = HolyCraftByteBufs.readId(buf, C2SScriptureOpen.MAX_ID_LENGTH);
        int chapter = HolyCraftByteBufs.readIntRange(buf, 1, C2SScriptureOpen.MAX_CHAPTER);
        int first = HolyCraftByteBufs.readIntRange(buf, 1, MAX_VERSE);
        int last = HolyCraftByteBufs.readIntRange(buf, 1, MAX_VERSE);
        if (first > last) throw new DecoderException("Verse range runs backwards");
        return new C2SScriptureHeartbeat(book, chapter, first, last);
    }

    public static void handle(C2SScriptureHeartbeat message, Supplier<NetworkEvent.Context> context) {
        ServerPlayer sender = context.get().getSender();
        if (sender != null)
            ScriptureSessionManager.heartbeat(sender, message.book(), message.chapter(), message.firstVerse(), message.lastVerse());
    }
}
