package com.otectus.holycraft.client;

import com.otectus.holycraft.faith.rosary.Bead;
import com.otectus.holycraft.faith.rosary.PrayerType;
import com.otectus.holycraft.network.s2c.S2CRosarySessionSync;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;

/**
 * Client-side mirror of the server-authoritative rosary session. Display only: the
 * server re-validates every bead regardless of what the client believes.
 */
public final class ClientRosaryState {
    private static boolean active;
    @Nullable
    private static ResourceLocation mysterySetId;
    private static int beadIndex;
    private static int totalBeads;
    private static Bead.Segment segment = Bead.Segment.OPENING;
    private static int decadeIndex = -1;
    private static int indexInSegment;
    private static int segmentLength;
    private static PrayerType prayerType = PrayerType.MEDITATION;
    private static int ordinal;
    private static int ordinalOf;
    private static String textKey = "";
    private static String meditationKey = "";
    private static long nextActionGameTime;
    private static boolean justCompleted;

    public static void apply(S2CRosarySessionSync sync) {
        active = sync.active();
        mysterySetId = sync.mysterySetId();
        beadIndex = sync.beadIndex();
        totalBeads = sync.totalBeads();
        segment = sync.segment();
        decadeIndex = sync.decadeIndex();
        indexInSegment = sync.indexInSegment();
        segmentLength = sync.segmentLength();
        prayerType = sync.prayerType();
        ordinal = sync.ordinal();
        ordinalOf = sync.ordinalOf();
        textKey = sync.textKey();
        meditationKey = sync.meditationKey();
        nextActionGameTime = sync.nextActionGameTime();
        justCompleted = sync.justCompleted();
    }

    public static void reset() {
        active = false;
        mysterySetId = null;
        beadIndex = 0;
        totalBeads = 0;
        segment = Bead.Segment.OPENING;
        decadeIndex = -1;
        indexInSegment = 0;
        segmentLength = 0;
        prayerType = PrayerType.MEDITATION;
        ordinal = 0;
        ordinalOf = 0;
        textKey = "";
        meditationKey = "";
        nextActionGameTime = 0L;
        justCompleted = false;
    }

    public static boolean active() {
        return active;
    }

    @Nullable
    public static ResourceLocation mysterySetId() {
        return mysterySetId;
    }

    public static int beadIndex() {
        return beadIndex;
    }

    public static int totalBeads() {
        return totalBeads;
    }

    public static Bead.Segment segment() {
        return segment;
    }

    public static int decadeIndex() {
        return decadeIndex;
    }

    public static int indexInSegment() {
        return indexInSegment;
    }

    public static int segmentLength() {
        return segmentLength;
    }

    public static PrayerType prayerType() {
        return prayerType;
    }

    /** 1-based place of this bead within a repeated run, or 0 on a bead prayed once. */
    public static int ordinal() {
        return ordinal;
    }

    public static int ordinalOf() {
        return ordinalOf;
    }

    /** The prayer body's translation key, empty when the server sent none. */
    public static String textKey() {
        return textKey;
    }

    /** This bead's own meditation key, empty when the bead carries no meditation. */
    public static String meditationKey() {
        return meditationKey;
    }

    public static long nextActionGameTime() {
        return nextActionGameTime;
    }

    public static boolean justCompleted() {
        return justCompleted;
    }

    public static void clearJustCompleted() {
        justCompleted = false;
    }

    private ClientRosaryState() {
    }
}
