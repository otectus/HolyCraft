package com.otectus.holycraft.faith.player;

import net.minecraft.nbt.CompoundTag;

/**
 * Observable participation record for one prayer: how many times it has been completed
 * and when it was last completed (world game time). Deliberately contains no notion of
 * "quality", "efficacy", or "merit" — see THEOLOGICAL_DESIGN.md.
 */
public final class PrayerRecord {
    private int completions;
    private long lastCompletedGameTime;

    public PrayerRecord() {
        this(0, 0L);
    }

    public PrayerRecord(int completions, long lastCompletedGameTime) {
        this.completions = completions;
        this.lastCompletedGameTime = lastCompletedGameTime;
    }

    public int completions() {
        return this.completions;
    }

    public long lastCompletedGameTime() {
        return this.lastCompletedGameTime;
    }

    public void recordCompletion(long gameTime) {
        this.completions++;
        this.lastCompletedGameTime = gameTime;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Completions", this.completions);
        tag.putLong("LastCompletedGameTime", this.lastCompletedGameTime);
        return tag;
    }

    public static PrayerRecord load(CompoundTag tag) {
        return new PrayerRecord(tag.getInt("Completions"), tag.getLong("LastCompletedGameTime"));
    }

    public PrayerRecord copy() {
        return new PrayerRecord(this.completions, this.lastCompletedGameTime);
    }
}
