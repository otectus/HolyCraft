package com.otectus.holycraft.network.s2c;

import com.otectus.holycraft.network.HolyCraftByteBufs;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import javax.annotation.Nullable;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * The reader's own session, for the reading screen's status line and the open-book sprite.
 * When {@code active} is false the session has ended (or was refused), and
 * {@code cancelReasonKey} names why when there is something to say.
 */
public record S2CScriptureSessionSync(boolean active, @Nullable ResourceLocation book, int chapter,
                                      long sessionEarnedTicks, int tierIndex, Optional<ResourceLocation> effectId,
                                      int effectRemainingTicks, Optional<String> cancelReasonKey) {
    public static final int MAX_REMAINING = 72000;
    public static final int MAX_KEY_LENGTH = 64;

    public static S2CScriptureSessionSync inactive(Optional<String> cancelReasonKey) {
        return new S2CScriptureSessionSync(false, null, 0, 0L, 0, Optional.empty(), 0, cancelReasonKey);
    }

    public static void encode(S2CScriptureSessionSync message, FriendlyByteBuf buf) {
        buf.writeBoolean(message.active() && message.book() != null);
        if (message.active() && message.book() != null) {
            buf.writeUtf(message.book().toString(), 256);
            buf.writeVarInt(message.chapter());
            buf.writeVarLong(Math.max(0L, message.sessionEarnedTicks()));
            buf.writeVarInt(message.tierIndex());
            buf.writeOptional(message.effectId().filter(id -> id.toString().length() <= 256),
                    (target, id) -> target.writeUtf(id.toString(), 256));
            buf.writeVarInt(Math.max(0, Math.min(MAX_REMAINING, message.effectRemainingTicks())));
        }
        buf.writeOptional(message.cancelReasonKey().filter(key -> key.length() <= MAX_KEY_LENGTH),
                (target, key) -> target.writeUtf(key, MAX_KEY_LENGTH));
    }

    public static S2CScriptureSessionSync decode(FriendlyByteBuf buf) {
        if (!buf.readBoolean()) return inactive(buf.readOptional(data -> data.readUtf(MAX_KEY_LENGTH)));
        ResourceLocation book = HolyCraftByteBufs.readId(buf, 256);
        int chapter = HolyCraftByteBufs.readIntRange(buf, 1, 150);
        long earned = buf.readVarLong();
        if (earned < 0) throw new DecoderException("Negative reading time");
        int tier = HolyCraftByteBufs.readIntRange(buf, 0, 2);
        Optional<ResourceLocation> effect = buf.readOptional(data -> HolyCraftByteBufs.readId(data, 256));
        int remaining = HolyCraftByteBufs.readIntRange(buf, 0, MAX_REMAINING);
        Optional<String> reason = buf.readOptional(data -> data.readUtf(MAX_KEY_LENGTH));
        return new S2CScriptureSessionSync(true, book, chapter, earned, tier, effect, remaining, reason);
    }

    public static void handle(S2CScriptureSessionSync message, Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.otectus.holycraft.client.ClientPacketHandlers.handleScriptureSessionSync(message));
    }
}
