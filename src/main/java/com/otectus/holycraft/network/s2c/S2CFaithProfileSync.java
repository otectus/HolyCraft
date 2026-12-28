package com.otectus.holycraft.network.s2c;

import com.otectus.holycraft.faith.player.FaithProfile;
import com.otectus.holycraft.faith.player.MassParticipation;
import com.otectus.holycraft.faith.player.RosaryBookmark;
import com.otectus.holycraft.faith.scripture.ScriptureCanon;
import com.otectus.holycraft.faith.sacrament.SacramentRecord;
import com.otectus.holycraft.network.HolyCraftByteBufs;
import com.otectus.holycraft.config.HolyCraftServerConfig;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.server.ServerLifecycleHooks;

import javax.annotation.Nullable;
import java.util.BitSet;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * Client-facing summary of the player's own faith profile: prayer and rosary completion
 * counts, the rosary bookmark, charity counts, Mass participation counts, the clergy role
 * the player holds, and chapters read per book of Scripture. Capabilities are not auto-synced by
 * Forge, so this is sent on login, respawn, dimension change, and after each completion.
 * Only the owning player receives it — a bookmark is never shown to anyone else.
 */
public record S2CFaithProfileSync(
        int totalPrayersCompleted,
        Map<ResourceLocation, Integer> completionCounts,
        Map<ResourceLocation, Integer> rosaryCompletionCounts,
        @Nullable RosaryBookmark rosaryBookmark,
        Map<ResourceLocation, Integer> charityCounts,
        Map<ResourceLocation, Integer> blessingCounts,
        Map<ResourceLocation, SacramentRecord> sacramentRecords,
        int massesAttended,
        int communionsReceived,
        long lastMassGameTime,
        Optional<ResourceLocation> clergyRole,
        boolean manaEnabled, int manaCapacity, int grace, int sin,
        Map<ResourceLocation, ScriptureProgress> scriptureProgress) {

    /**
     * Reading progress in one book: lifetime chapters read (with which ones, for the contents
     * screen's chapter grid), the chapters the book has, and whole seconds of credited reading.
     */
    public record ScriptureProgress(int chaptersDone, int chaptersTotal, int readSeconds, BitSet chaptersRead) {
        public ScriptureProgress {
            chaptersRead = (BitSet) chaptersRead.clone();
        }

        @Override
        public BitSet chaptersRead() {
            return (BitSet) this.chaptersRead.clone();
        }

        /** True when a 1-based chapter has been read through. */
        public boolean read(int chapter) {
            return chapter >= 1 && this.chaptersRead.get(chapter - 1);
        }
    }

    // Minecraft 1.20.1 ClientboundCustomPayloadPacket allows 1 MiB, including the
    // Forge discriminator. Five 96 KiB maps, one 16 KiB reading summary and bounded
    // metadata stay below 512 KiB.
    public static final int MAX_WIRE_BYTES = 512 * 1024;
    private static final int MAP_BYTE_BUDGET = 96 * 1024;
    /** A whole Bible's progress is about 2 KiB; the rest is headroom for added books. */
    private static final int SCRIPTURE_BYTE_BUDGET = 16 * 1024;
    private static final int MAX_SCRIPTURE_CHAPTERS = 150;
    private static final int MAX_SCRIPTURE_BYTES = MAX_SCRIPTURE_CHAPTERS / 8 + 1;
    private static final int MAX_ENTRIES = 4096;
    private static final int MAX_TEXT_LENGTH = 256;

    public static S2CFaithProfileSync of(FaithProfile profile) {
        Map<ResourceLocation, Integer> counts = new HashMap<>();
        profile.prayerHistory().forEach((id, record) -> counts.put(id, record.completions()));
        Map<ResourceLocation, Integer> rosaries = new HashMap<>();
        profile.rosaryHistory().forEach((id, record) -> rosaries.put(id, record.completions()));
        Map<ResourceLocation, Integer> charity = new HashMap<>();
        profile.charityJournal().entries().forEach((id, entry) -> charity.put(id, entry.count()));
        Map<ResourceLocation, Integer> blessings = new HashMap<>();
        profile.blessingHistory().forEach((id, record) -> blessings.put(id, record.completions()));
        MassParticipation mass = profile.massParticipation();
        return new S2CFaithProfileSync(profile.totalPrayersCompleted(), counts, rosaries,
                profile.rosaryBookmark(), charity, blessings, new HashMap<>(profile.sacramentRecords()),
                mass.massesAttended(), mass.communionsReceived(), mass.lastMassGameTime(),
                Optional.ofNullable(profile.clergyRole()), HolyCraftServerConfig.ENABLE_MANA.get(),
                HolyCraftServerConfig.MANA_CAPACITY.get(), profile.mana().grace(), profile.mana().sin(),
                scriptureProgress(profile));
    }

    /** Chapters read per book, with the chapter count the loaded canon gives it. */
    private static Map<ResourceLocation, ScriptureProgress> scriptureProgress(FaithProfile profile) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        ScriptureCanon canon = server == null ? ScriptureCanon.EMPTY : ScriptureCanon.of(server.registryAccess());
        Map<ResourceLocation, ScriptureProgress> progress = new HashMap<>();
        profile.scriptureJournal().books().forEach((id, entry) -> {
            BitSet read = entry.chaptersDoneSet();
            int total = canon.book(id).map(book -> book.definition().chapterCount()).orElse(read.length());
            progress.put(id, new ScriptureProgress(entry.chaptersDone(), total,
                    (int) Math.min(Integer.MAX_VALUE, entry.lifetimeTicks() / 20L), read));
        });
        return progress;
    }

    public static void encode(S2CFaithProfileSync message, FriendlyByteBuf buf) {
        buf.writeVarInt(message.totalPrayersCompleted());
        writeSummary(buf, message.completionCounts(), FriendlyByteBuf::writeVarInt, count -> count >= 0);
        writeSummary(buf, message.rosaryCompletionCounts(), FriendlyByteBuf::writeVarInt, count -> count >= 0);
        RosaryBookmark bookmark = message.rosaryBookmark();
        if (bookmark != null && (!boundedId(bookmark.mysterySet())
                || !bookmark.intentionId().map(S2CFaithProfileSync::boundedId).orElse(true)
                || bookmark.fingerprint().length() > 64 || bookmark.totalBeads() > 65536
                || bookmark.beadIndex() < 0 || bookmark.beadIndex() >= bookmark.totalBeads())) bookmark = null;
        buf.writeBoolean(bookmark != null);
        if (bookmark != null) {
            buf.writeResourceLocation(bookmark.mysterySet());
            buf.writeVarInt(bookmark.beadIndex());
            buf.writeVarInt(bookmark.totalBeads());
            buf.writeVarLong(bookmark.savedGameTime());
            buf.writeOptional(bookmark.intentionId(), FriendlyByteBuf::writeResourceLocation);
            buf.writeUtf(bookmark.fingerprint(), 64);
        }
        writeSummary(buf, message.charityCounts(), FriendlyByteBuf::writeVarInt, count -> count >= 0);
        writeSummary(buf, message.blessingCounts(), FriendlyByteBuf::writeVarInt, count -> count >= 0);
        writeSummary(buf, message.sacramentRecords(), (target, record) -> record.write(target), S2CFaithProfileSync::boundedRecord);
        buf.writeVarInt(message.massesAttended());
        buf.writeVarInt(message.communionsReceived());
        buf.writeVarLong(message.lastMassGameTime());
        buf.writeOptional(message.clergyRole().filter(S2CFaithProfileSync::boundedId), FriendlyByteBuf::writeResourceLocation);
        buf.writeBoolean(message.manaEnabled());
        buf.writeVarInt(message.manaCapacity());
        buf.writeVarInt(message.grace());
        buf.writeVarInt(message.sin());
        writeSummary(buf, message.scriptureProgress(), (target, progress) -> {
            target.writeVarInt(progress.chaptersDone());
            target.writeVarInt(progress.chaptersTotal());
            target.writeVarInt(progress.readSeconds());
            target.writeByteArray(progress.chaptersRead().toByteArray());
        }, S2CFaithProfileSync::boundedProgress, SCRIPTURE_BYTE_BUDGET);
    }

    public static S2CFaithProfileSync decode(FriendlyByteBuf buf) {
        if (buf.readableBytes() > MAX_WIRE_BYTES) throw new DecoderException("Faith profile summary exceeds byte limit");
        int total = HolyCraftByteBufs.readIntRange(buf, 0, Integer.MAX_VALUE);
        Map<ResourceLocation, Integer> counts = readCounts(buf);
        Map<ResourceLocation, Integer> rosaries = readCounts(buf);
        RosaryBookmark bookmark = null;
        if (buf.readBoolean()) {
            ResourceLocation set = readId(buf);
            int bead = buf.readVarInt();
            int count = buf.readVarInt();
            HolyCraftByteBufs.checkPosition(bead, count);
            bookmark = new RosaryBookmark(set, bead, count, buf.readVarLong(),
                    buf.readOptional(S2CFaithProfileSync::readId), buf.readUtf(64));
        }
        Map<ResourceLocation, Integer> charity = readCounts(buf);
        Map<ResourceLocation, Integer> blessings = readCounts(buf);
        Map<ResourceLocation, SacramentRecord> sacraments =
                HolyCraftByteBufs.readMapBounded(buf, MAX_ENTRIES, S2CFaithProfileSync::readId, data -> {
                    SacramentRecord record = SacramentRecord.read(data);
                    if (!boundedRecord(record)) throw new DecoderException("Sacrament display record exceeds field limits");
                    return record;
                });
        int massesAttended = HolyCraftByteBufs.readIntRange(buf, 0, Integer.MAX_VALUE);
        int communionsReceived = HolyCraftByteBufs.readIntRange(buf, 0, Integer.MAX_VALUE);
        long lastMassGameTime = buf.readVarLong();
        Optional<ResourceLocation> clergyRole = buf.readOptional(S2CFaithProfileSync::readId);
        boolean manaEnabled = buf.readBoolean();
        int manaCapacity = HolyCraftByteBufs.readIntRange(buf, 1, 10000);
        int grace = HolyCraftByteBufs.readIntRange(buf, 0, 10000);
        int sin = HolyCraftByteBufs.readIntRange(buf, 0, 10000);
        Map<ResourceLocation, ScriptureProgress> scripture =
                HolyCraftByteBufs.readMapBounded(buf, MAX_ENTRIES, S2CFaithProfileSync::readId, data -> {
                    int done = HolyCraftByteBufs.readIntRange(data, 0, MAX_SCRIPTURE_CHAPTERS);
                    int chapters = HolyCraftByteBufs.readIntRange(data, 0, MAX_SCRIPTURE_CHAPTERS);
                    int seconds = HolyCraftByteBufs.readIntRange(data, 0, Integer.MAX_VALUE);
                    BitSet read = BitSet.valueOf(data.readByteArray(MAX_SCRIPTURE_BYTES));
                    if (read.length() > MAX_SCRIPTURE_CHAPTERS || read.cardinality() != done)
                        throw new DecoderException("Scripture progress disagrees with itself");
                    return new ScriptureProgress(done, chapters, seconds, read);
                });
        return new S2CFaithProfileSync(total, counts, rosaries, bookmark, charity, blessings, sacraments,
                massesAttended, communionsReceived, lastMassGameTime, clergyRole, manaEnabled, manaCapacity,
                grace, sin, scripture);
    }

    private static boolean boundedProgress(ScriptureProgress progress) {
        return progress.chaptersDone() >= 0 && progress.chaptersDone() <= MAX_SCRIPTURE_CHAPTERS
                && progress.chaptersTotal() >= 0 && progress.chaptersTotal() <= MAX_SCRIPTURE_CHAPTERS
                && progress.readSeconds() >= 0 && progress.chaptersRead().length() <= MAX_SCRIPTURE_CHAPTERS
                && progress.chaptersRead().cardinality() == progress.chaptersDone();
    }

    private static Map<ResourceLocation, Integer> readCounts(FriendlyByteBuf buf) {
        return HolyCraftByteBufs.readMapBounded(buf, MAX_ENTRIES, S2CFaithProfileSync::readId,
                data -> HolyCraftByteBufs.readIntRange(data, 0, Integer.MAX_VALUE));
    }

    /** Deterministic display-only limits; the source maps and saved server history are untouched. */
    private static <T> void writeSummary(FriendlyByteBuf target, Map<ResourceLocation, T> entries,
                                         BiConsumer<FriendlyByteBuf, T> writer, Predicate<T> admissible) {
        writeSummary(target, entries, writer, admissible, MAP_BYTE_BUDGET);
    }

    private static <T> void writeSummary(FriendlyByteBuf target, Map<ResourceLocation, T> entries,
                                         BiConsumer<FriendlyByteBuf, T> writer, Predicate<T> admissible, int budget) {
        FriendlyByteBuf data = new FriendlyByteBuf(Unpooled.buffer());
        FriendlyByteBuf entryData = new FriendlyByteBuf(Unpooled.buffer());
        int count = 0;
        try {
            for (Map.Entry<ResourceLocation, T> entry : entries.entrySet().stream()
                    .sorted(Map.Entry.comparingByKey()).toList()) {
                if (count == MAX_ENTRIES) break;
                if (!boundedId(entry.getKey()) || !admissible.test(entry.getValue())) continue;
                entryData.clear();
                entryData.writeResourceLocation(entry.getKey());
                writer.accept(entryData, entry.getValue());
                if (data.readableBytes() + entryData.readableBytes() > budget) break;
                data.writeBytes(entryData);
                count++;
            }
            target.writeVarInt(count);
            target.writeBytes(data);
        } finally {
            entryData.release();
            data.release();
        }
    }

    private static ResourceLocation readId(FriendlyByteBuf buf) {
        return new ResourceLocation(buf.readUtf(MAX_TEXT_LENGTH));
    }

    private static boolean boundedId(ResourceLocation id) {
        return id.toString().length() <= MAX_TEXT_LENGTH;
    }

    private static boolean boundedText(@Nullable String text) {
        return text == null || text.length() <= MAX_TEXT_LENGTH;
    }

    private static boolean boundedRecord(SacramentRecord record) {
        return boundedId(record.sacrament()) && boundedId(record.rite())
                && boundedText(record.ministerName()) && boundedText(record.authority())
                && boundedText(record.dimension()) && record.counterpartName().map(S2CFaithProfileSync::boundedText).orElse(true)
                && record.sponsorUuids().size() <= 8 && record.sponsorNames().size() <= 8
                && record.sponsorNames().stream().allMatch(S2CFaithProfileSync::boundedText);
    }

    public static void handle(S2CFaithProfileSync message, Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.otectus.holycraft.client.ClientPacketHandlers.handleProfileSync(message));
    }
}
