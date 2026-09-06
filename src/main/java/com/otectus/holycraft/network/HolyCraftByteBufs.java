package com.otectus.holycraft.network;

import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;

/**
 * Buffer reads that do not trust the sender. Vanilla's {@link FriendlyByteBuf#readEnum}
 * indexes the constant array with an unchecked varint, so a hostile or broken peer can
 * make decoding throw {@code ArrayIndexOutOfBoundsException} inside the Netty pipeline.
 */
public final class HolyCraftByteBufs {

    private HolyCraftByteBufs() {
    }

    /**
     * Reads an enum the way {@link FriendlyByteBuf#writeEnum} wrote it — one varint ordinal,
     * so the wire format is identical — but rejects an out-of-range ordinal with
     * {@link DecoderException}, the same signal vanilla uses for a malformed packet. Netty
     * treats that as a protocol error and drops the offending connection cleanly.
     */
    public static <T extends Enum<T>> T readEnumChecked(FriendlyByteBuf buf, Class<T> type) {
        int ordinal = buf.readVarInt();
        T[] constants = type.getEnumConstants();
        if (ordinal < 0 || ordinal >= constants.length) {
            throw new DecoderException("Invalid ordinal " + ordinal + " for enum " + type.getName());
        }
        return constants[ordinal];
    }
}
