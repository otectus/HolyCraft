package com.otectus.holycraft.network.c2s;

import com.otectus.holycraft.faith.scripture.ScriptureSessionManager;
import com.otectus.holycraft.network.HolyCraftByteBufs;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * "I have closed the Bible in this hand; put the ribbon here." Ends the reading and writes the
 * ribbon into the held Bible. Verse 0 names a chapter without numbered verses, the glossary's.
 */
public record C2SScriptureClose(InteractionHand hand, ResourceLocation book, int chapter, int verse) {

    public static void encode(C2SScriptureClose message, FriendlyByteBuf buf) {
        buf.writeEnum(message.hand());
        buf.writeUtf(message.book().toString(), C2SScriptureOpen.MAX_ID_LENGTH);
        buf.writeVarInt(message.chapter());
        buf.writeVarInt(message.verse());
    }

    public static C2SScriptureClose decode(FriendlyByteBuf buf) {
        return new C2SScriptureClose(HolyCraftByteBufs.readEnumChecked(buf, InteractionHand.class),
                HolyCraftByteBufs.readId(buf, C2SScriptureOpen.MAX_ID_LENGTH),
                HolyCraftByteBufs.readIntRange(buf, 1, C2SScriptureOpen.MAX_CHAPTER),
                HolyCraftByteBufs.readIntRange(buf, 0, C2SScriptureHeartbeat.MAX_VERSE));
    }

    public static void handle(C2SScriptureClose message, Supplier<NetworkEvent.Context> context) {
        ServerPlayer sender = context.get().getSender();
        if (sender != null)
            ScriptureSessionManager.close(sender, message.hand(), message.book(), message.chapter(), message.verse());
    }
}
