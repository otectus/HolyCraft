package com.otectus.holycraft.faith.player;

import net.minecraft.nbt.CompoundTag;

/**
 * Record of a player's part in celebrations the game can actually observe: how many were
 * attended, how many communions were received, and when the last one was. It is a journal,
 * never a score: nothing here is compared between players, ranked, or spent — see
 * docs/THEOLOGY.md.
 */
public final class MassParticipation {
    private int massesAttended;
    private int communionsReceived;
    private long lastMassGameTime;

    public int massesAttended() {
        return this.massesAttended;
    }

    public int communionsReceived() {
        return this.communionsReceived;
    }

    public long lastMassGameTime() {
        return this.lastMassGameTime;
    }

    public void recordAttendance(long gameTime) {
        if (this.massesAttended < Integer.MAX_VALUE) this.massesAttended++;
        this.lastMassGameTime = gameTime;
    }

    public void recordCommunion() {
        if (this.communionsReceived < Integer.MAX_VALUE) this.communionsReceived++;
    }

    public void reset() {
        this.massesAttended = 0;
        this.communionsReceived = 0;
        this.lastMassGameTime = 0L;
    }

    public void copyFrom(MassParticipation other) {
        this.massesAttended = other.massesAttended;
        this.communionsReceived = other.communionsReceived;
        this.lastMassGameTime = other.lastMassGameTime;
    }

    public MassParticipation copy() {
        MassParticipation copy = new MassParticipation();
        copy.copyFrom(this);
        return copy;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("MassesAttended", this.massesAttended);
        tag.putInt("CommunionsReceived", this.communionsReceived);
        tag.putLong("LastMassGameTime", this.lastMassGameTime);
        return tag;
    }

    public void load(CompoundTag tag) {
        this.massesAttended = Math.max(0, tag.getInt("MassesAttended"));
        this.communionsReceived = Math.max(0, tag.getInt("CommunionsReceived"));
        this.lastMassGameTime = Math.max(0, tag.getLong("LastMassGameTime"));
    }
}
