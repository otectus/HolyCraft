package com.otectus.holycraft.faith.player;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

/**
 * Observable participation record for one mystery set: how many times it has been
 * completed, when it was last completed (world game time), and whether that last
 * completion happened inside a church site whose structure status is {@code VALID}.
 *
 * <p>Deliberately shaped like {@link PrayerRecord} and deliberately separate from it:
 * the church boolean is permitted for devotions only (docs/THEOLOGY.md as
 * amended), so it lives on the rosary's own record rather than on the record type the
 * prayer, blessing, sacrament and intention histories share.</p>
 *
 * <p>The boolean is a single overwritten value, never a per-completion series: it has no
 * coordinates to read back and no sequence to correlate, so no location or location
 * history can be reconstructed from it.</p>
 */
public final class RosaryRecord {
    private int completions;
    private long lastCompletedGameTime;
    private boolean lastCompletedInChurch;

    public RosaryRecord() {
        this(0, 0L, false);
    }

    public RosaryRecord(int completions, long lastCompletedGameTime, boolean lastCompletedInChurch) {
        this.completions = Math.max(0, completions);
        this.lastCompletedGameTime = Math.max(0, lastCompletedGameTime);
        this.lastCompletedInChurch = lastCompletedInChurch;
    }

    public int completions() {
        return this.completions;
    }

    public long lastCompletedGameTime() {
        return this.lastCompletedGameTime;
    }

    /** Whether the most recent completion was prayed in a structurally valid church. */
    public boolean lastCompletedInChurch() {
        return this.lastCompletedInChurch;
    }

    public void recordCompletion(long gameTime, boolean inChurch) {
        if (this.completions < Integer.MAX_VALUE) this.completions++;
        this.lastCompletedGameTime = gameTime;
        this.lastCompletedInChurch = inChurch;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("Completions", this.completions);
        tag.putLong("LastCompletedGameTime", this.lastCompletedGameTime);
        tag.putBoolean("LastCompletedInChurch", this.lastCompletedInChurch);
        return tag;
    }

    public static RosaryRecord load(CompoundTag tag) {
        // Schema 6 and earlier have no church boolean; those completions load as false.
        boolean inChurch = tag.contains("LastCompletedInChurch", Tag.TAG_BYTE)
                && tag.getBoolean("LastCompletedInChurch");
        return new RosaryRecord(tag.getInt("Completions"), tag.getLong("LastCompletedGameTime"), inChurch);
    }

    public RosaryRecord copy() {
        return new RosaryRecord(this.completions, this.lastCompletedGameTime, this.lastCompletedInChurch);
    }
}
