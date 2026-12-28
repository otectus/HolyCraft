package com.otectus.holycraft.faith.rite;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * One rite in progress. Everything here is transient runtime state: a rite that is abandoned,
 * times out or is cancelled leaves nothing behind, because nothing is written until the
 * terminal server step runs.
 *
 * <p>The participants are held as the {@link ServerPlayer} instances the rite started with,
 * not as ids to be looked up later. A session never outlives its participants: logout, death
 * and dimension change all cancel it, and every action re-checks each reference.</p>
 */
public final class RiteSession {

    /** Where a session is in its life. A session that is not {@code ACTIVE} accepts nothing. */
    public enum State {
        ACTIVE,
        COMPLETED,
        CANCELLED
    }

    private final UUID id;
    private final ResourceLocation riteId;
    private final RiteDefinition definition;
    private final ServerPlayer minister;
    @Nullable
    private final ServerPlayer candidate;
    @Nullable
    private final ServerPlayer coCandidate;
    private final List<ServerPlayer> sponsors;
    private final ResourceKey<Level> dimension;
    private final BlockPos fixturePos;
    @Nullable
    private final UUID churchSiteId;

    private int stepIndex;
    private long stepStartedGameTime;
    private long lastActionGameTime;
    private final Set<UUID> confirmedThisStep = new HashSet<>();
    private final Set<UUID> affirmativeParticipants = new HashSet<>();
    private boolean completionClaimed;
    private State state = State.ACTIVE;

    public RiteSession(UUID id, ResourceLocation riteId, RiteDefinition definition,
                       ServerPlayer minister, @Nullable ServerPlayer candidate,
                       @Nullable ServerPlayer coCandidate, List<ServerPlayer> sponsors,
                       ResourceKey<Level> dimension, BlockPos fixturePos, @Nullable UUID churchSiteId,
                       long startedGameTime) {
        this.id = id;
        this.riteId = riteId;
        this.definition = definition;
        this.minister = minister;
        this.candidate = candidate;
        this.coCandidate = coCandidate;
        this.sponsors = List.copyOf(sponsors);
        this.dimension = dimension;
        this.fixturePos = fixturePos.immutable();
        this.churchSiteId = churchSiteId;
        this.stepStartedGameTime = startedGameTime;
        this.lastActionGameTime = startedGameTime;
    }

    public UUID id() {
        return this.id;
    }

    public ResourceLocation riteId() {
        return this.riteId;
    }

    public RiteDefinition definition() {
        return this.definition;
    }

    public ServerPlayer minister() {
        return this.minister;
    }

    @Nullable
    public ServerPlayer candidate() {
        return this.candidate;
    }

    /** The second person a rite is celebrated for, in the one rite that has two. */
    @Nullable
    public ServerPlayer coCandidate() {
        return this.coCandidate;
    }

    public List<ServerPlayer> sponsors() {
        return this.sponsors;
    }

    public ResourceKey<Level> dimension() {
        return this.dimension;
    }

    public BlockPos fixturePos() {
        return this.fixturePos;
    }

    @Nullable
    public UUID churchSiteId() {
        return this.churchSiteId;
    }

    public int stepIndex() {
        return this.stepIndex;
    }

    public long stepStartedGameTime() {
        return this.stepStartedGameTime;
    }

    public long lastActionGameTime() {
        return this.lastActionGameTime;
    }

    public void setLastActionGameTime(long gameTime) {
        this.lastActionGameTime = gameTime;
    }

    public State state() {
        return this.state;
    }

    public void setState(State state) {
        this.state = state;
    }

    /** Moves to the next step: a fresh clock and nobody having confirmed anything yet. */
    public void advanceTo(int index, long gameTime) {
        this.stepIndex = index;
        this.stepStartedGameTime = gameTime;
        this.lastActionGameTime = gameTime;
        this.confirmedThisStep.clear();
    }

    public RiteStep currentStep() {
        return this.definition.steps().get(this.stepIndex);
    }

    public boolean isLastStep() {
        return this.stepIndex >= this.definition.totalSteps() - 1;
    }

    /** Everyone the rite is being celebrated with, minister first. */
    public List<ServerPlayer> participants() {
        List<ServerPlayer> all = new ArrayList<>();
        all.add(this.minister);
        if (this.candidate != null) {
            all.add(this.candidate);
        }
        if (this.coCandidate != null) {
            all.add(this.coCandidate);
        }
        all.addAll(this.sponsors);
        return all;
    }

    public Optional<RiteActor> actorOf(UUID playerId) {
        if (this.minister.getUUID().equals(playerId)) {
            return Optional.of(RiteActor.MINISTER);
        }
        if (this.candidate != null && this.candidate.getUUID().equals(playerId)) {
            return Optional.of(RiteActor.CANDIDATE);
        }
        if (this.coCandidate != null && this.coCandidate.getUUID().equals(playerId)) {
            return Optional.of(RiteActor.CO_CANDIDATE);
        }
        for (ServerPlayer sponsor : this.sponsors) {
            if (sponsor.getUUID().equals(playerId)) {
                return Optional.of(RiteActor.SPONSOR);
            }
        }
        return Optional.empty();
    }

    public Optional<ServerPlayer> participant(UUID playerId) {
        for (ServerPlayer player : participants()) {
            if (player.getUUID().equals(playerId)) {
                return Optional.of(player);
            }
        }
        return Optional.empty();
    }

    public boolean isParticipant(UUID playerId) {
        return participant(playerId).isPresent();
    }

    /** Everyone whose word this step is waiting on. */
    public Set<UUID> requiredConfirmers(RiteStep step) {
        Set<UUID> required = new HashSet<>();
        switch (step.actor()) {
            case MINISTER -> required.add(this.minister.getUUID());
            case CANDIDATE -> {
                if (this.candidate != null) {
                    required.add(this.candidate.getUUID());
                }
            }
            case CO_CANDIDATE -> {
                if (this.coCandidate != null) {
                    required.add(this.coCandidate.getUUID());
                }
            }
            case SPONSOR -> this.sponsors.forEach(sponsor -> required.add(sponsor.getUUID()));
            case SERVER -> {
                // Nobody confirms a server step; it is committed, not agreed to.
            }
        }
        return required;
    }

    public void recordConfirmation(UUID playerId) {
        this.confirmedThisStep.add(playerId);
        this.affirmativeParticipants.add(playerId);
    }

    /** Only server-validated player actions count as affirmative participation. */
    public void recordParticipation(UUID playerId) {
        this.affirmativeParticipants.add(playerId);
    }

    /** A terminal handler may claim this session once, and only after every participant acted. */
    public boolean claimCompletion() {
        if (this.state != State.ACTIVE || this.completionClaimed || !isLastStep()
                || currentStep().actor() != RiteActor.SERVER
                || participants().stream().anyMatch(player -> !this.affirmativeParticipants.contains(player.getUUID()))) {
            return false;
        }
        this.completionClaimed = true;
        return true;
    }

    public Set<UUID> confirmedThisStep() {
        return Set.copyOf(this.confirmedThisStep);
    }

    /** True when everyone this step waits on has spoken. */
    public boolean stepSatisfied() {
        Set<UUID> required = requiredConfirmers(currentStep());
        return !required.isEmpty() && this.confirmedThisStep.containsAll(required);
    }
}
