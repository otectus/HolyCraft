package com.otectus.holycraft.faith.player;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.Optional;

/**
 * Where a player left off in a rosary. Unlike ordinary prayers, whose sessions are
 * transient, the rosary keeps its place across logout and death. {@code totalBeads} is
 * stored so a bookmark can be rejected if the mystery set has since changed in the
 * datapack, rather than resuming at a bead that no longer means the same thing. The
 * chosen intention travels with the place, so resuming keeps what the rosary was
 * offered for; it is stored on the player's own profile and nowhere else.
 */
public final class RosaryBookmark {
    private final ResourceLocation mysterySet;
    private final int beadIndex;
    private final int totalBeads;
    private final long savedGameTime;
    private final Optional<ResourceLocation> intentionId;

    public RosaryBookmark(ResourceLocation mysterySet, int beadIndex, int totalBeads, long savedGameTime) {
        this(mysterySet, beadIndex, totalBeads, savedGameTime, Optional.empty());
    }

    public RosaryBookmark(ResourceLocation mysterySet, int beadIndex, int totalBeads, long savedGameTime,
                          Optional<ResourceLocation> intentionId) {
        this.mysterySet = mysterySet;
        this.beadIndex = beadIndex;
        this.totalBeads = totalBeads;
        this.savedGameTime = savedGameTime;
        this.intentionId = intentionId;
    }

    public Optional<ResourceLocation> intentionId() {
        return this.intentionId;
    }

    public ResourceLocation mysterySet() {
        return this.mysterySet;
    }

    public int beadIndex() {
        return this.beadIndex;
    }

    public int totalBeads() {
        return this.totalBeads;
    }

    public long savedGameTime() {
        return this.savedGameTime;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putString("MysterySet", this.mysterySet.toString());
        tag.putInt("BeadIndex", this.beadIndex);
        tag.putInt("TotalBeads", this.totalBeads);
        tag.putLong("SavedGameTime", this.savedGameTime);
        this.intentionId.ifPresent(id -> tag.putString("Intention", id.toString()));
        return tag;
    }

    /** Returns null for a bookmark whose mystery set id no longer parses. */
    @Nullable
    public static RosaryBookmark load(CompoundTag tag) {
        ResourceLocation set = ResourceLocation.tryParse(tag.getString("MysterySet"));
        if (set == null) {
            return null;
        }
        // A bookmark written before intentions existed simply has no Intention key.
        Optional<ResourceLocation> intention = tag.contains("Intention", Tag.TAG_STRING)
                ? Optional.ofNullable(ResourceLocation.tryParse(tag.getString("Intention")))
                : Optional.empty();
        return new RosaryBookmark(set, tag.getInt("BeadIndex"), tag.getInt("TotalBeads"),
                tag.getLong("SavedGameTime"), intention);
    }

    public RosaryBookmark copy() {
        return new RosaryBookmark(this.mysterySet, this.beadIndex, this.totalBeads, this.savedGameTime,
                this.intentionId);
    }
}
