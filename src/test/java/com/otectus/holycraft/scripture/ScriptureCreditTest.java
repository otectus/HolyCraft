package com.otectus.holycraft.scripture;

import com.otectus.holycraft.faith.player.ScriptureJournal;
import com.otectus.holycraft.faith.scripture.ScriptureBookDefinition;
import com.otectus.holycraft.faith.scripture.ScriptureCredit;
import net.minecraft.resources.ResourceLocation;
import org.junit.Test;

import java.util.BitSet;
import java.util.List;

import static org.junit.Assert.*;

/** The credit rules of plan section 7.4, at the default configuration. */
public class ScriptureCreditTest {
    private static final ScriptureCredit.Settings DEFAULTS =
            new ScriptureCredit.Settings(22, 20, 40, 6000, 1.0D, 0.25D, 24000, 600);
    /** Five verses of 110 characters: 550 characters, 500 ticks at 22 per second. */
    private static final ScriptureBookDefinition.Chapter CHAPTER =
            new ScriptureBookDefinition.Chapter(List.of(110, 110, 110, 110, 110));

    @Test
    public void creditNeverExceedsElapsedTime() {
        ScriptureCredit.Reading reading = ScriptureCredit.read(DEFAULTS, CHAPTER, new BitSet(), 1, 5, 30, 0);
        assertEquals(550, reading.newChars());
        assertEquals(500, reading.expectedTicks());
        assertEquals("Skimming earns only the time spent", 30, reading.earnedTicks());
        assertEquals(500 + 40 - 30, reading.allowance());
    }

    @Test
    public void creditNeverExceedsExpectedTimeAndSlack() {
        ScriptureCredit.Reading reading = ScriptureCredit.read(DEFAULTS, CHAPTER, new BitSet(), 1, 5, 100000, 0);
        assertEquals(500 + 40, reading.earnedTicks());
        assertEquals(0, reading.allowance());
    }

    @Test
    public void aRepeatedRangeEarnsNoNewCharactersAndIdlingRunsOut() {
        BitSet credited = new BitSet();
        ScriptureCredit.Reading first = ScriptureCredit.read(DEFAULTS, CHAPTER, credited, 1, 2, 200, 0);
        assertEquals(220, first.newChars());
        // 220 characters are 200 ticks; the slack is left over for the reader still on the page.
        assertEquals(200, first.earnedTicks());
        ScriptureCredit.Reading second = ScriptureCredit.read(DEFAULTS, CHAPTER, credited, 1, 2, 200, first.allowance());
        assertEquals(0, second.newChars());
        assertTrue("A second heartbeat on the same page earns at most the slack", second.earnedTicks() <= 40);
        assertEquals(40, second.earnedTicks());
        ScriptureCredit.Reading third = ScriptureCredit.read(DEFAULTS, CHAPTER, credited, 1, 2, 200, second.allowance());
        assertEquals("A third earns nothing", 0, third.earnedTicks());
        ScriptureCredit.Reading next = ScriptureCredit.read(DEFAULTS, CHAPTER, credited, 2, 3, 400, third.allowance());
        assertEquals("Only verse 3 is new", 110, next.newChars());
        assertEquals(100 + 40, next.earnedTicks());
    }

    @Test
    public void heartbeatsInsideTheMinimumIntervalAreIgnored() {
        assertTrue(ScriptureCredit.tooSoon(19, DEFAULTS));
        assertFalse(ScriptureCredit.tooSoon(20, DEFAULTS));
    }

    @Test
    public void aChapterIsCompleteOnlyWhenEveryVerseIsCredited() {
        BitSet credited = new BitSet();
        ScriptureCredit.read(DEFAULTS, CHAPTER, credited, 1, 4, 100, 0);
        assertFalse(ScriptureCredit.chapterComplete(CHAPTER, credited));
        ScriptureCredit.read(DEFAULTS, CHAPTER, credited, 5, 9, 100, 0);
        assertTrue("A range past the last verse is clamped, not an error", ScriptureCredit.chapterComplete(CHAPTER, credited));
        assertFalse(ScriptureCredit.chapterComplete(new ScriptureBookDefinition.Chapter(List.of()), new BitSet()));
    }

    @Test
    public void tierThresholdsSitAtTheDailyAllowanceAndTwiceIt() {
        assertEquals(ScriptureCredit.FULL, ScriptureCredit.tier(0, DEFAULTS));
        assertEquals(ScriptureCredit.FULL, ScriptureCredit.tier(5999, DEFAULTS));
        assertEquals(ScriptureCredit.HALF, ScriptureCredit.tier(6000, DEFAULTS));
        assertEquals(ScriptureCredit.HALF, ScriptureCredit.tier(11999, DEFAULTS));
        assertEquals(ScriptureCredit.LOW, ScriptureCredit.tier(12000, DEFAULTS));
        assertEquals(3.0D, ScriptureCredit.multiplier(3.0D, ScriptureCredit.FULL), 0.0D);
        assertEquals(1.5D, ScriptureCredit.multiplier(3.0D, ScriptureCredit.HALF), 0.0D);
        assertEquals(0.5D, ScriptureCredit.multiplier(3.0D, ScriptureCredit.LOW), 0.0D);
    }

    @Test
    public void todaysTicksAndChaptersResetWhenTheDayStampChanges() {
        ResourceLocation john = new ResourceLocation("holycraft", "jhn");
        ScriptureJournal journal = new ScriptureJournal();
        long morning = 24000L * 5 + 100;
        journal.addReadTicks(john, 7000, morning);
        journal.markChapterComplete(john, 3, morning);
        assertEquals(7000, journal.todayTicks(john, morning + 1000));
        assertEquals(ScriptureCredit.HALF, ScriptureCredit.tier(journal.todayTicks(john, morning + 1000), DEFAULTS));
        assertTrue(journal.isChapterDoneToday(john, 3, morning + 1000));
        long nextDay = 24000L * 6;
        assertEquals("A new game day starts at the full rate again", 0, journal.todayTicks(john, nextDay));
        assertEquals(ScriptureCredit.FULL, ScriptureCredit.tier(journal.todayTicks(john, nextDay), DEFAULTS));
        assertFalse(journal.isChapterDoneToday(john, 3, nextDay));
        assertTrue("Lifetime progress survives the day", journal.isChapterDone(john, 3));
        assertEquals(7000, journal.lifetimeTicks());
        assertEquals(1, journal.chaptersDone(john));
    }

    @Test
    public void churchAndScaleMultiplyTheEarnedEffectTime() {
        assertEquals(600, ScriptureCredit.bonusTicks(200, 3.0D, ScriptureCredit.FULL, false, DEFAULTS));
        assertEquals(750, ScriptureCredit.bonusTicks(200, 3.0D, ScriptureCredit.FULL, true, DEFAULTS));
        assertEquals(300, ScriptureCredit.bonusTicks(200, 3.0D, ScriptureCredit.HALF, false, DEFAULTS));
        assertEquals(100, ScriptureCredit.bonusTicks(200, 3.0D, ScriptureCredit.LOW, false, DEFAULTS));
        ScriptureCredit.Settings off = new ScriptureCredit.Settings(22, 20, 40, 6000, 0.0D, 0.25D, 24000, 600);
        assertEquals(0, ScriptureCredit.bonusTicks(200, 3.0D, ScriptureCredit.FULL, true, off));
    }

    @Test
    public void capArithmeticIncludingTheChapterBonus() {
        ScriptureBookDefinition.ReadingEffect luck =
                new ScriptureBookDefinition.ReadingEffect(new ResourceLocation("minecraft", "luck"), 3.0D, 12000);
        ScriptureBookDefinition.ReadingEffect zeal =
                new ScriptureBookDefinition.ReadingEffect(new ResourceLocation("holycraft", "zeal"), 3.0D, 24000);
        assertEquals(12000, ScriptureCredit.cap(luck, DEFAULTS));
        ScriptureCredit.Settings tight = new ScriptureCredit.Settings(22, 20, 40, 6000, 1.0D, 0.25D, 9000, 600);
        assertEquals("The server cap wins when it is lower", 9000, ScriptureCredit.cap(zeal, tight));
        int cap = ScriptureCredit.cap(zeal, DEFAULTS);
        assertEquals(23900, ScriptureCredit.extend(23000, 900, cap));
        assertEquals(cap, ScriptureCredit.extend(23900, DEFAULTS.chapterBonusTicks(), cap));
        assertEquals("Time already there is never taken away", 30000, ScriptureCredit.extend(30000, 600, cap));
        assertEquals(cap, ScriptureCredit.extend(0, Long.MAX_VALUE, cap));
    }
}
