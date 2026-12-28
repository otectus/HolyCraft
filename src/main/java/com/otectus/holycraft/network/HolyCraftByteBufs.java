package com.otectus.holycraft.network;

import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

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

    public static int readIntRange(FriendlyByteBuf buf, int min, int max) {
        int value = buf.readVarInt();
        if (value < min || value > max) throw new DecoderException("Value outside permitted packet range");
        return value;
    }

    public static <T> List<T> readListBounded(FriendlyByteBuf buf, int max, Function<FriendlyByteBuf, T> reader) {
        int size = readIntRange(buf, 0, max);
        List<T> result = new ArrayList<>(size);
        for (int i = 0; i < size; i++) result.add(reader.apply(buf));
        return List.copyOf(result);
    }

    public static <K, V> Map<K, V> readMapBounded(FriendlyByteBuf buf, int max,
            Function<FriendlyByteBuf, K> keyReader, Function<FriendlyByteBuf, V> valueReader) {
        int size = readIntRange(buf, 0, max);
        Map<K, V> result = new LinkedHashMap<>();
        for (int i = 0; i < size; i++) {
            K key = keyReader.apply(buf);
            V value = valueReader.apply(buf);
            if (result.putIfAbsent(key, value) != null) throw new DecoderException("Duplicate packet key");
        }
        return Map.copyOf(result);
    }

    /** Reads an identifier of at most {@code maxLength} characters; anything malformed is a decoder error. */
    public static ResourceLocation readId(FriendlyByteBuf buf, int maxLength) {
        ResourceLocation id = ResourceLocation.tryParse(buf.readUtf(maxLength));
        if (id == null) throw new DecoderException("Malformed identifier");
        return id;
    }

    public static void checkPosition(int index, int count) {
        if (count <= 0 || count > 65536 || index < 0 || index >= count)
            throw new DecoderException("Invalid session position");
    }
}
