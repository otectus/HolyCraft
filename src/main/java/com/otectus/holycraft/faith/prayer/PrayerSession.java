package com.otectus.holycraft.faith.prayer;

import com.otectus.holycraft.faith.sacramental.blessing.BlessingContext;
import net.minecraft.resources.ResourceLocation;

import java.util.Optional;
import java.util.UUID;

/**
 * Server-side runtime state of one player's active prayer. Sessions are transient:
 * they are discarded on logout, death, timeout, or server stop, before any record is
 * written. Only the completion itself is persisted (into the FaithProfile).
 */
public final class PrayerSession {
    private final UUID playerId;
    private final ResourceLocation prayerId;
    private final PrayerDefinition definition;
    private int stepIndex;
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
        if (completed || !isLastStep()) return false;
        completed = true;
        return true;
    }
    /** Game time at which the current step started (used for pause/anti-spam enforcement). */
    private long stepStartedGameTime;
    /** Present when this prayer is being prayed as a blessing rite. */
    private final Optional<BlessingContext> blessingContext;
    /** The predefined intention this prayer is offered for, if the player chose one. */
    private final Optional<ResourceLocation> intentionId;

    public PrayerSession(UUID playerId, ResourceLocation prayerId, PrayerDefinition definition, long now) {
        this(playerId, prayerId, definition, now, Optional.empty(), Optional.empty());
    }

    public PrayerSession(UUID playerId, ResourceLocation prayerId, PrayerDefinition definition, long now,
                         Optional<BlessingContext> blessingContext, Optional<ResourceLocation> intentionId) {
        this.playerId = playerId;
        this.prayerId = prayerId;
        this.definition = definition;
        this.stepIndex = 0;
        this.stepStartedGameTime = now;
        this.blessingContext = blessingContext;
        this.intentionId = intentionId;
    }

    public Optional<BlessingContext> blessingContext() {
        return this.blessingContext;
    }

    public Optional<ResourceLocation> intentionId() {
        return this.intentionId;
    }

    public UUID playerId() {
        return this.playerId;
    }

    public ResourceLocation prayerId() {
        return this.prayerId;
    }

    public PrayerDefinition definition() {
        return this.definition;
    }

    public int stepIndex() {
        return this.stepIndex;
    }

    public long stepStartedGameTime() {
        return this.stepStartedGameTime;
    }

    public PrayerStep currentStep() {
        return this.definition.step(this.stepIndex);
    }

    public boolean isLastStep() {
        return this.stepIndex >= this.definition.stepCount() - 1;
    }

    /** Earliest game time at which the current step may be confirmed. */
    public long nextActionGameTime(int minStepIntervalTicks) {
        PrayerStep step = this.currentStep();
        int wait = Math.max(step.minimumTicks(), minStepIntervalTicks);
        return this.stepStartedGameTime + wait;
    }

    public void advance(long now) {
        if (completed || isLastStep()) return;
        this.stepIndex++;
        this.stepStartedGameTime = now;
    }
}
