package com.otectus.holycraft.faith.scripture;

import java.util.BitSet;

/**
 * The arithmetic of reading credit, free of game state so it can be tested on its own.
 *
 * <p>The server owns time; the client only says which verses are on the page. Every newly
 * shown verse adds the time its text plausibly takes at the configured pace, plus one page's
 * slack, to an allowance. Each heartbeat is credited the wall time since the previous one,
 * never more than that allowance holds. So reading earns the time it takes, skimming earns the
 * little time it takes, and idling on a page earns its reading time and slack once, then nothing.</p>
 */
public final class ScriptureCredit {
    /** Server rules, read once per heartbeat from the {@code [scripture]} config. */
    public record Settings(int charsPerSecond, int minIntervalTicks, int pageSlackTicks, int fullRateTicksPerDay,
                           double effectScale, double churchBonus, int maxEffectTicks, int chapterBonusTicks) {
    }

    /** One heartbeat's outcome: new text, its expected ticks, the credited ticks and the allowance left. */
    public record Reading(long newChars, long expectedTicks, long earnedTicks, long allowance) {
    }

    public static final int FULL = 0;
    public static final int HALF = 1;
    public static final int LOW = 2;

    /** Heartbeats closer together than the minimum interval are ignored entirely. */
    public static boolean tooSoon(long elapsed, Settings settings) {
        return elapsed < settings.minIntervalTicks();
    }

    /** Characters of the verses in {@code first..last} not yet credited in this sitting. */
    public static long newChars(ScriptureBookDefinition.Chapter chapter, BitSet credited, int first, int last) {
        long total = 0;
        for (int verse = Math.max(1, first); verse <= Math.min(last, chapter.verseCount()); verse++) {
            if (!credited.get(verse - 1)) total += chapter.chars(verse);
        }
        return total;
    }

    /** Ticks a reader at the configured pace needs for this many characters. */
    public static long expectedTicks(long chars, Settings settings) {
        return Math.max(0L, chars) * 20L / Math.max(1, settings.charsPerSecond());
    }

    /** Credits one heartbeat and marks its verses as read in this sitting. */
    public static Reading read(Settings settings, ScriptureBookDefinition.Chapter chapter, BitSet credited,
                               int first, int last, long elapsed, long allowance) {
        long chars = newChars(chapter, credited, first, last);
        long expected = expectedTicks(chars, settings);
        long available = Math.max(0L, allowance);
        // Slack belongs to newly shown text: a page already read earns no second helping.
        if (chars > 0) available = saturatingAdd(available, expected + Math.max(0, settings.pageSlackTicks()));
        long earned = Math.max(0L, Math.min(elapsed, available));
        int from = Math.max(1, first);
        int to = Math.min(last, chapter.verseCount());
        if (from <= to) credited.set(from - 1, to);
        return new Reading(chars, expected, earned, available - earned);
    }

    /** True once every verse of the chapter has been credited in this sitting. */
    public static boolean chapterComplete(ScriptureBookDefinition.Chapter chapter, BitSet credited) {
        return chapter.verseCount() > 0 && credited.nextClearBit(0) >= chapter.verseCount();
    }

    /** Full rate below the daily allowance per book, half below twice it, a sixth beyond. */
    public static int tier(long todayTicks, Settings settings) {
        if (todayTicks < settings.fullRateTicksPerDay()) return FULL;
        if (todayTicks < 2L * settings.fullRateTicksPerDay()) return HALF;
        return LOW;
    }

    public static double multiplier(double rate, int tier) {
        return switch (tier) {
            case FULL -> rate;
            case HALF -> rate / 2.0D;
            default -> rate / 6.0D;
        };
    }

    /** Effect ticks earned by this much credited reading: rate by tier, server scale, church bonus. */
    public static long bonusTicks(long earned, double rate, int tier, boolean inChurch, Settings settings) {
        double church = inChurch ? 1.0D + settings.churchBonus() : 1.0D;
        double ticks = Math.max(0L, earned) * multiplier(rate, tier) * settings.effectScale() * church;
        return ticks <= 0.0D ? 0L : (long) Math.min(Integer.MAX_VALUE, Math.floor(ticks));
    }

    /** The lower of the book's own cap and the server's. */
    public static int cap(ScriptureBookDefinition.ReadingEffect effect, Settings settings) {
        return Math.min(effect.maxTicks(), settings.maxEffectTicks());
    }

    /** Extends a remaining duration up to the cap; time already there is never taken away. */
    public static int extend(int remaining, long bonus, int cap) {
        long extended = Math.min((long) Math.max(0, remaining) + Math.max(0L, bonus), cap);
        return (int) Math.max(Math.max(0, remaining), extended);
    }

    private static long saturatingAdd(long left, long right) {
        long sum = left + right;
        return ((left ^ sum) & (right ^ sum)) < 0 ? Long.MAX_VALUE : sum;
    }

    private ScriptureCredit() {
    }
}
