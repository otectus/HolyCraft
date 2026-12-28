package com.otectus.holycraft.faith.player;

import com.otectus.holycraft.faith.scripture.ScriptureCanon;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;

import java.util.Arrays;
import java.util.BitSet;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * What a player has read, per book: which chapters were read through, which of those today,
 * and reading time in total and today. Aggregates only: counts saturate, nothing is ranked,
 * and no verse-level history, place or time of day is kept. About 300 bytes for a whole Bible.
 *
 * <p>The day is the overworld game day ({@code gameTime / 24000}); a new day resets the
 * today-fields of a book the next time that book is touched.</p>
 */
public final class ScriptureJournal {
    /** Chapters beyond this are ignored on load; no book has more. */
    public static final int MAX_CHAPTERS = 150;
    private static final int MAX_BOOKS = 512;

    /** One book's entry. */
    public static final class BookEntry {
        private final BitSet chaptersDone = new BitSet();
        private final BitSet chaptersToday = new BitSet();
        private long lifetimeTicks;
        private long todayTicks;
        private long dayStamp;
        private long lastReadGameTime;

        public int chaptersDone() {
            return this.chaptersDone.cardinality();
        }

        public BitSet chaptersDoneSet() {
            return (BitSet) this.chaptersDone.clone();
        }

        public long lifetimeTicks() {
            return this.lifetimeTicks;
        }

        public long lastReadGameTime() {
            return this.lastReadGameTime;
        }

        /** Clears the today-fields once the game day has moved on; an earlier clock never resets them. */
        private void roll(long now) {
            long day = day(now);
            if (day > this.dayStamp) {
                this.dayStamp = day;
                this.todayTicks = 0L;
                this.chaptersToday.clear();
            }
        }

        private BookEntry copy() {
            BookEntry copy = new BookEntry();
            copy.chaptersDone.or(this.chaptersDone);
            copy.chaptersToday.or(this.chaptersToday);
            copy.lifetimeTicks = this.lifetimeTicks;
            copy.todayTicks = this.todayTicks;
            copy.dayStamp = this.dayStamp;
            copy.lastReadGameTime = this.lastReadGameTime;
            return copy;
        }
    }

    private final Map<ResourceLocation, BookEntry> books = new LinkedHashMap<>();

    public static long day(long gameTime) {
        return Math.max(0L, gameTime) / 24000L;
    }

    public Map<ResourceLocation, BookEntry> books() {
        return Collections.unmodifiableMap(this.books);
    }

    public boolean isEmpty() {
        return this.books.isEmpty();
    }

    /** Adds credited reading time to the book, lifetime and today, saturating. */
    public void addReadTicks(ResourceLocation book, long ticks, long now) {
        if (ticks <= 0) return;
        BookEntry entry = this.entry(book, now);
        entry.lifetimeTicks = saturatingAdd(entry.lifetimeTicks, ticks);
        entry.todayTicks = saturatingAdd(entry.todayTicks, ticks);
        entry.lastReadGameTime = Math.max(0L, now);
    }

    /** Reading time on this book today; zero once the day has turned. */
    public long todayTicks(ResourceLocation book, long now) {
        BookEntry entry = this.books.get(book);
        if (entry == null) return 0L;
        entry.roll(now);
        return entry.todayTicks;
    }

    /** Marks a 1-based chapter read through, for good and for today. */
    public void markChapterComplete(ResourceLocation book, int chapter, long now) {
        if (chapter < 1 || chapter > MAX_CHAPTERS) return;
        BookEntry entry = this.entry(book, now);
        entry.chaptersDone.set(chapter - 1);
        entry.chaptersToday.set(chapter - 1);
        entry.lastReadGameTime = Math.max(0L, now);
    }

    public boolean isChapterDoneToday(ResourceLocation book, int chapter, long now) {
        BookEntry entry = this.books.get(book);
        if (entry == null || chapter < 1) return false;
        entry.roll(now);
        return entry.chaptersToday.get(chapter - 1);
    }

    public boolean isChapterDone(ResourceLocation book, int chapter) {
        BookEntry entry = this.books.get(book);
        return entry != null && chapter >= 1 && entry.chaptersDone.get(chapter - 1);
    }

    /** Chapters of this book ever read through. */
    public int chaptersDone(ResourceLocation book) {
        BookEntry entry = this.books.get(book);
        return entry == null ? 0 : entry.chaptersDone();
    }

    /** Chapters read through across every book. */
    public int totalChaptersDone() {
        int total = 0;
        for (BookEntry entry : this.books.values()) total += entry.chaptersDone();
        return total;
    }

    public boolean isBookComplete(ResourceLocation book, int chapterCount) {
        BookEntry entry = this.books.get(book);
        return entry != null && chapterCount > 0 && entry.chaptersDone.nextClearBit(0) >= chapterCount;
    }

    /** Books of the canon whose every chapter has been read through. */
    public int booksComplete(ScriptureCanon canon) {
        int complete = 0;
        for (ScriptureCanon.Book book : canon.books()) {
            if (this.isBookComplete(book.id(), book.definition().chapterCount())) complete++;
        }
        return complete;
    }

    public long lifetimeTicks() {
        long total = 0L;
        for (BookEntry entry : this.books.values()) total = saturatingAdd(total, entry.lifetimeTicks);
        return total;
    }

    public void clear(ResourceLocation book) {
        this.books.remove(book);
    }

    public void clearAll() {
        this.books.clear();
    }

    public void copyFrom(ScriptureJournal other) {
        this.books.clear();
        other.books.forEach((id, entry) -> this.books.put(id, entry.copy()));
    }

    public ListTag save() {
        ListTag list = new ListTag();
        this.books.forEach((id, entry) -> {
            CompoundTag tag = new CompoundTag();
            tag.putString("Id", id.toString());
            tag.putByteArray("ChaptersDone", entry.chaptersDone.toByteArray());
            tag.putByteArray("ChaptersToday", entry.chaptersToday.toByteArray());
            tag.putLong("LifetimeTicks", entry.lifetimeTicks);
            tag.putLong("TodayTicks", entry.todayTicks);
            tag.putLong("DayStamp", entry.dayStamp);
            tag.putLong("LastRead", entry.lastReadGameTime);
            list.add(tag);
        });
        return list;
    }

    /** Loads defensively: unknown ids are skipped, negatives clamped, chapter bits bounded. */
    public void load(ListTag list) {
        this.books.clear();
        for (Tag element : list) {
            if (!(element instanceof CompoundTag tag) || this.books.size() >= MAX_BOOKS) continue;
            ResourceLocation id = ResourceLocation.tryParse(tag.getString("Id"));
            if (id == null) continue;
            BookEntry entry = new BookEntry();
            entry.chaptersDone.or(bounded(tag.getByteArray("ChaptersDone")));
            entry.chaptersToday.or(bounded(tag.getByteArray("ChaptersToday")));
            entry.lifetimeTicks = Math.max(0L, tag.getLong("LifetimeTicks"));
            entry.todayTicks = Math.max(0L, tag.getLong("TodayTicks"));
            entry.dayStamp = Math.max(0L, tag.getLong("DayStamp"));
            entry.lastReadGameTime = Math.max(0L, tag.getLong("LastRead"));
            this.books.put(id, entry);
        }
    }

    private BookEntry entry(ResourceLocation book, long now) {
        BookEntry entry = this.books.computeIfAbsent(book, id -> {
            BookEntry created = new BookEntry();
            created.dayStamp = day(now);
            return created;
        });
        entry.roll(now);
        return entry;
    }

    private static BitSet bounded(byte[] bytes) {
        BitSet bits = BitSet.valueOf(bytes.length > MAX_CHAPTERS / 8 + 1 ? Arrays.copyOf(bytes, MAX_CHAPTERS / 8 + 1) : bytes);
        if (bits.length() > MAX_CHAPTERS) bits.clear(MAX_CHAPTERS, bits.length());
        return bits;
    }

    private static long saturatingAdd(long left, long right) {
        long sum = left + right;
        return ((left ^ sum) & (right ^ sum)) < 0 ? Long.MAX_VALUE : sum;
    }
}
