package com.otectus.holycraft.faith.rosary;

import com.otectus.holycraft.faith.prayer.PrayerStep;
import net.minecraft.resources.ResourceLocation;

import java.util.Optional;
import java.util.UUID;

/**
 * Server-side runtime state of one player's rosary. Unlike a prayer session this is not
 * simply discarded when it ends early: logout, death, idle timeout and server stop all
 * write the current bead into the player's bookmark first.
 */
public final class RosarySession {
    private final UUID playerId;
    private final ResourceLocation mysterySetId;
    private final RosaryDefinition definition;
    private final BeadSequence sequence;
    private int beadIndex;
    private boolean completed;
    private net.minecraft.server.level.ServerPlayer owner;
    private net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dimension;

    void bindOwner(net.minecraft.server.level.ServerPlayer player) {
        this.owner = player;
        this.dimension = player.level().dimension();
    }

    boolean belongsTo(net.minecraft.server.level.ServerPlayer player) {
        return this.owner == player && player.level().dimension().equals(this.dimension);
    }

    boolean isOwner(net.minecraft.server.level.ServerPlayer player) { return this.owner == player; }

    public void cancel() { this.completed = true; }

    public boolean claimCompletion() {
        if (completed || !isLastBead()) return false;
        completed = true;
        return true;
    }
    private long beadStartedGameTime;
    /** The predefined intention this rosary is offered for, if the player chose one. */
    private final Optional<ResourceLocation> intentionId;

    public RosarySession(UUID playerId, ResourceLocation mysterySetId, RosaryDefinition definition,
                         BeadSequence sequence, int beadIndex, long now) {
        this(playerId, mysterySetId, definition, sequence, beadIndex, now, Optional.empty());
    }

    public RosarySession(UUID playerId, ResourceLocation mysterySetId, RosaryDefinition definition,
                         BeadSequence sequence, int beadIndex, long now,
                         Optional<ResourceLocation> intentionId) {
        this.playerId = playerId;
        this.mysterySetId = mysterySetId;
        this.definition = definition;
        this.sequence = sequence;
        if (sequence.size() == 0 || beadIndex < 0 || beadIndex >= sequence.size())
            throw new IllegalArgumentException("Rosary bead index is outside the sequence");
        this.beadIndex = beadIndex;
        this.beadStartedGameTime = now;
        this.intentionId = intentionId;
    }

    public Optional<ResourceLocation> intentionId() {
        return this.intentionId;
    }

    public UUID playerId() {
        return this.playerId;
    }

    public ResourceLocation mysterySetId() {
        return this.mysterySetId;
    }

    public RosaryDefinition definition() {
        return this.definition;
    }

    public BeadSequence sequence() {
        return this.sequence;
    }

    public int beadIndex() {
        return this.beadIndex;
    }

    public int totalBeads() {
        return this.sequence.size();
    }

    public long beadStartedGameTime() {
        return this.beadStartedGameTime;
    }

    public Bead currentBead() {
        return this.sequence.bead(this.beadIndex);
    }

    public boolean isLastBead() {
        return this.beadIndex >= this.sequence.size() - 1;
    }

    /** Earliest game time at which the current bead may be confirmed. */
    public long nextActionGameTime(int minStepIntervalTicks) {
        PrayerStep step = this.currentBead().step();
        return this.beadStartedGameTime + Math.max(step.minimumTicks(), minStepIntervalTicks);
    }

    public void advance(long now) {
        if (completed || isLastBead()) return;
        this.beadIndex++;
        this.beadStartedGameTime = now;
    }
}
