package com.otectus.holycraft.faith.rosary;

import com.otectus.holycraft.faith.prayer.PrayerStep;

import java.util.Optional;

/**
 * One bead of a flattened rosary. The position fields exist so the UI can say where the
 * player is ("fourth of ten, second decade") without knowing how the sequence was built.
 * {@code decadeIndex} is 0-based inside the mysteries and -1 in the opening and closing.
 *
 * <p>{@code ordinal}/{@code ordinalOf} count a repeated prayer within its run — 7 and 10
 * for the seventh Hail Mary of a decade — and are both 0 on a bead prayed once.
 * {@code meditationKey} is the line offered for this bead alone, absent when the bead
 * carries no meditation of its own.</p>
 */
public record Bead(Segment segment, PrayerType prayerType, int decadeIndex, int indexInSegment,
                   int segmentLength, int ordinal, int ordinalOf, Optional<String> meditationKey,
                   PrayerStep step) {

    public enum Segment {
        OPENING,
        MYSTERY,
        CLOSING
    }

    public static Bead opening(int indexInSegment, int segmentLength, PrayerStep step) {
        return opening(indexInSegment, segmentLength, PrayerType.MEDITATION, 0, 0, Optional.empty(), step);
    }

    public static Bead mystery(int decadeIndex, int indexInSegment, int segmentLength, PrayerStep step) {
        return mystery(decadeIndex, indexInSegment, segmentLength, PrayerType.MEDITATION, 0, 0, Optional.empty(), step);
    }

    public static Bead closing(int indexInSegment, int segmentLength, PrayerStep step) {
        return closing(indexInSegment, segmentLength, PrayerType.MEDITATION, 0, 0, Optional.empty(), step);
    }

    public static Bead opening(int indexInSegment, int segmentLength, PrayerType prayerType,
                               int ordinal, int ordinalOf, Optional<String> meditationKey, PrayerStep step) {
        return new Bead(Segment.OPENING, prayerType, -1, indexInSegment, segmentLength,
                ordinal, ordinalOf, meditationKey, step);
    }

    public static Bead mystery(int decadeIndex, int indexInSegment, int segmentLength, PrayerType prayerType,
                               int ordinal, int ordinalOf, Optional<String> meditationKey, PrayerStep step) {
        return new Bead(Segment.MYSTERY, prayerType, decadeIndex, indexInSegment, segmentLength,
                ordinal, ordinalOf, meditationKey, step);
    }

    public static Bead closing(int indexInSegment, int segmentLength, PrayerType prayerType,
                               int ordinal, int ordinalOf, Optional<String> meditationKey, PrayerStep step) {
        return new Bead(Segment.CLOSING, prayerType, -1, indexInSegment, segmentLength,
                ordinal, ordinalOf, meditationKey, step);
    }
}
