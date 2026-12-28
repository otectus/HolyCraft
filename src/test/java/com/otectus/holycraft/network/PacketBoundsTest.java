package com.otectus.holycraft.network;

import com.otectus.holycraft.faith.player.RosaryBookmark;
import com.otectus.holycraft.faith.sacrament.SacramentRecord;
import com.otectus.holycraft.network.s2c.S2CFaithProfileSync;
import com.otectus.holycraft.network.c2s.C2SScriptureHeartbeat;
import com.otectus.holycraft.network.s2c.S2CPrayerSessionSync;
import com.otectus.holycraft.network.s2c.S2CScriptureSessionSync;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import org.junit.Test;
import java.util.Map;
import java.util.Optional;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.UUID;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collections;
import static org.junit.Assert.*;

public class PacketBoundsTest {
    @Test public void rejectsCollectionBeforeAllocation() {
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            buffer.writeVarInt(Integer.MAX_VALUE);
            assertThrows(DecoderException.class,
                    () -> HolyCraftByteBufs.readListBounded(buffer, 256, FriendlyByteBuf::readUUID));
        } finally { buffer.release(); }
    }

    @Test public void rejectsDuplicateMapKeys() {
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            buffer.writeVarInt(2).writeVarInt(1).writeVarInt(4).writeVarInt(1).writeVarInt(7);
            assertThrows(DecoderException.class, () -> HolyCraftByteBufs.readMapBounded(buffer,
                    256, FriendlyByteBuf::readVarInt, FriendlyByteBuf::readVarInt));
        } finally { buffer.release(); }
    }

    @Test public void rejectsNegativeOrPastEndSessionPositions() {
        assertThrows(DecoderException.class, () -> HolyCraftByteBufs.checkPosition(-1, 2));
        assertThrows(DecoderException.class, () -> HolyCraftByteBufs.checkPosition(2, 2));
        assertThrows(DecoderException.class, () -> HolyCraftByteBufs.checkPosition(0, 0));
        HolyCraftByteBufs.checkPosition(1, 2);
    }

    @Test public void profileRoundTripPreservesPrivateBookmarkAndMana() {
        ResourceLocation set = new ResourceLocation("holycraft", "joyful");
        ResourceLocation intention = new ResourceLocation("holycraft", "for_the_sick");
        String fingerprint = "a".repeat(64);
        RosaryBookmark bookmark = new RosaryBookmark(set, 5, 60, 42L, Optional.of(intention), fingerprint);
        ResourceLocation john = new ResourceLocation("holycraft", "jhn");
        BitSet read = new BitSet();
        read.set(0);
        read.set(2);
        S2CFaithProfileSync.ScriptureProgress progress = new S2CFaithProfileSync.ScriptureProgress(2, 21, 345, read);
        S2CFaithProfileSync original = new S2CFaithProfileSync(3, Map.of(set, 3), Map.of(), bookmark,
                Map.of(), Map.of(), Map.of(), 0, 0, 0L, Optional.empty(), true, 100, 18, 4, Map.of(john, progress));
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            S2CFaithProfileSync.encode(original, buffer);
            S2CFaithProfileSync decoded = S2CFaithProfileSync.decode(buffer);
            assertEquals(fingerprint, decoded.rosaryBookmark().fingerprint());
            assertEquals(Optional.of(intention), decoded.rosaryBookmark().intentionId());
            assertEquals(18, decoded.grace());
            assertEquals(4, decoded.sin());
            assertEquals(100, decoded.manaCapacity());
            assertTrue(decoded.manaEnabled());
            assertEquals(Map.of(john, progress), decoded.scriptureProgress());
            assertTrue(decoded.scriptureProgress().get(john).read(3));
            assertFalse(decoded.scriptureProgress().get(john).read(2));
            assertEquals(0, buffer.readableBytes());
        } finally { buffer.release(); }
    }

    @Test public void scriptureHeartbeatRejectsMalformedRanges() {
        assertThrows(DecoderException.class, () -> decodeHeartbeat("holycraft:jhn", 3, 17, 16));
        assertThrows(DecoderException.class, () -> decodeHeartbeat("holycraft:jhn", 3, 0, 16));
        assertThrows(DecoderException.class, () -> decodeHeartbeat("holycraft:jhn", 151, 1, 2));
        assertThrows(DecoderException.class, () -> decodeHeartbeat("holycraft:" + "a".repeat(300), 3, 1, 2));
        assertThrows(DecoderException.class, () -> decodeHeartbeat("Not An Id", 3, 1, 2));
        C2SScriptureHeartbeat valid = decodeHeartbeat("holycraft:jhn", 3, 16, 21);
        assertEquals(new C2SScriptureHeartbeat(new ResourceLocation("holycraft", "jhn"), 3, 16, 21), valid);
    }

    @Test public void scriptureSessionSyncRoundTripsAndBoundsItsFields() {
        S2CScriptureSessionSync active = new S2CScriptureSessionSync(true, new ResourceLocation("holycraft", "psa"), 23,
                480L, 1, Optional.of(new ResourceLocation("holycraft", "consolation")), 12000, Optional.empty());
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            S2CScriptureSessionSync.encode(active, buffer);
            assertEquals(active, S2CScriptureSessionSync.decode(buffer));
            buffer.clear();
            S2CScriptureSessionSync ended = S2CScriptureSessionSync.inactive(Optional.of("holycraft.scripture.ended.moved"));
            S2CScriptureSessionSync.encode(ended, buffer);
            assertEquals(ended, S2CScriptureSessionSync.decode(buffer));
            buffer.clear();
            buffer.writeBoolean(true);
            buffer.writeUtf("holycraft:psa").writeVarInt(23).writeVarLong(0L).writeVarInt(3);
            assertThrows(DecoderException.class, () -> S2CScriptureSessionSync.decode(buffer));
        } finally { buffer.release(); }
    }

    private static C2SScriptureHeartbeat decodeHeartbeat(String book, int chapter, int first, int last) {
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            buffer.writeUtf(book).writeVarInt(chapter).writeVarInt(first).writeVarInt(last);
            return C2SScriptureHeartbeat.decode(buffer);
        } finally { buffer.release(); }
    }

    @Test public void largeProfileFitsPayloadWithoutMutatingHistoryAndIsDeterministic() {
        Map<ResourceLocation, Integer> counts = new LinkedHashMap<>();
        Map<ResourceLocation, SacramentRecord> records = new LinkedHashMap<>();
        List<UUID> sponsors = new ArrayList<>();
        for (int i = 0; i < 8; i++) sponsors.add(new UUID(0, i));
        String longName = "\u8001".repeat(256); // Three UTF-8 bytes per character: measure bytes, not characters.
        for (int i = 0; i < 5000; i++) {
            ResourceLocation id = new ResourceLocation("holycraft", "entry_" + i + "_" + "a".repeat(225));
            counts.put(id, i + 1);
            records.put(id, new SacramentRecord(1, id, id, 1, null, longName, longName,
                    sponsors, Collections.nCopies(8, longName), null, null, 1L,
                    "minecraft:overworld", Optional.empty(), Optional.of(longName)));
        }
        FriendlyByteBuf first = new FriendlyByteBuf(Unpooled.buffer());
        FriendlyByteBuf second = new FriendlyByteBuf(Unpooled.buffer());
        try {
            S2CFaithProfileSync.encode(summary(counts, records, null, Optional.empty()), first);
            assertTrue(first.readableBytes() < S2CFaithProfileSync.MAX_WIRE_BYTES);
            byte[] encoded = new byte[first.readableBytes()];
            first.getBytes(0, encoded);
            S2CFaithProfileSync decoded = S2CFaithProfileSync.decode(first);
            assertEquals(0, first.readableBytes());
            assertFalse(decoded.completionCounts().isEmpty());
            assertTrue(decoded.completionCounts().size() < counts.size());
            assertFalse(decoded.sacramentRecords().isEmpty());
            assertTrue(decoded.sacramentRecords().size() < records.size());
            assertFalse(decoded.scriptureProgress().isEmpty());
            assertTrue(decoded.scriptureProgress().size() < counts.size());
            assertEquals(5000, counts.size());
            assertEquals(5000, records.size());

            List<ResourceLocation> reversed = new ArrayList<>(counts.keySet());
            Collections.reverse(reversed);
            Map<ResourceLocation, Integer> reorderedCounts = new LinkedHashMap<>();
            Map<ResourceLocation, SacramentRecord> reorderedRecords = new LinkedHashMap<>();
            reversed.forEach(id -> { reorderedCounts.put(id, counts.get(id)); reorderedRecords.put(id, records.get(id)); });
            S2CFaithProfileSync.encode(summary(reorderedCounts, reorderedRecords, null, Optional.empty()), second);
            byte[] reordered = new byte[second.readableBytes()];
            second.readBytes(reordered);
            assertArrayEquals(encoded, reordered);
        } finally { first.release(); second.release(); }
    }

    @Test public void oversizedIdentifiersAreOmittedOnlyFromWireSummary() {
        ResourceLocation longId = new ResourceLocation("holycraft", "a".repeat(1000));
        Map<ResourceLocation, Integer> counts = Map.of(longId, 4);
        RosaryBookmark bookmark = new RosaryBookmark(longId, 0, 60, 0L);
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            S2CFaithProfileSync original = summary(counts, Map.of(), bookmark, Optional.of(longId));
            S2CFaithProfileSync.encode(original, buffer);
            S2CFaithProfileSync decoded = S2CFaithProfileSync.decode(buffer);
            assertTrue(decoded.completionCounts().isEmpty());
            assertNull(decoded.rosaryBookmark());
            assertTrue(decoded.clergyRole().isEmpty());
            assertEquals(Integer.valueOf(4), original.completionCounts().get(longId));
            assertSame(bookmark, original.rosaryBookmark());
            assertEquals(Optional.of(longId), original.clergyRole());
        } finally { buffer.release(); }
    }

    @Test public void oversizedProfilePayloadIsRejectedBeforeDecoding() {
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            buffer.writeZero(S2CFaithProfileSync.MAX_WIRE_BYTES + 1);
            assertThrows(DecoderException.class, () -> S2CFaithProfileSync.decode(buffer));
            assertEquals(0, buffer.readerIndex());
        } finally { buffer.release(); }
    }

    private static S2CFaithProfileSync summary(Map<ResourceLocation, Integer> counts,
            Map<ResourceLocation, SacramentRecord> records, RosaryBookmark bookmark, Optional<ResourceLocation> role) {
        BitSet everyChapter = new BitSet();
        everyChapter.set(0, 150);
        Map<ResourceLocation, S2CFaithProfileSync.ScriptureProgress> scripture = new LinkedHashMap<>();
        counts.keySet().forEach(id -> scripture.put(id, new S2CFaithProfileSync.ScriptureProgress(150, 150,
                Integer.MAX_VALUE, everyChapter)));
        return new S2CFaithProfileSync(100, counts, counts, bookmark, counts, counts, records,
                0, 0, 0L, role, true, 100, 18, 4, scripture);
    }
}
