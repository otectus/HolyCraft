package com.otectus.holycraft.liturgy.mass;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * One celebration in progress. Everything here is transient runtime state except the two
 * things the altar itself carries — the species laid on it and the id of the celebration
 * standing at it — because a celebration that is abandoned must leave an altar that can be
 * cleared rather than one that is stuck.
 *
 * <p>The participants are held as the {@link ServerPlayer} instances they joined with, as a
 * rite holds its own: a celebration never outlives its people, and logout, death and
 * dimension change all take them out of it.</p>
 */
public final class MassSession {

    /**
     * Where a celebration is in its life. {@code GATHERING} is the assembly still coming
     * together, before the first step has been taken; nothing but {@code ACTIVE} accepts a
     * step, and nothing at all is accepted once it is over.
     */
    public enum State {
        GATHERING,
        ACTIVE,
        COMPLETED,
        CANCELLED
    }

    private final UUID id;
    private final ResourceLocation liturgyId;
    private final MassDefinition definition;
    /**
     * The flattened order of celebration. A definition rebuilds this list on every call, so
     * it is taken once here and walked from then on.
     */
    private final List<MassStep> steps;
    private final ServerPlayer celebrant;
    private final Map<UUID, Congregant> congregation = new LinkedHashMap<>();
    private final ResourceKey<Level> dimension;
    private final BlockPos altarPos;
    @Nullable
    private final UUID churchSiteId;

    private int stepIndex;
    private long stepStartedGameTime;
    private long lastActionGameTime;
    private final Set<UUID> received = new HashSet<>();
    private State state = State.GATHERING;

    public MassSession(UUID id, ResourceLocation liturgyId, MassDefinition definition,
                       ServerPlayer celebrant, ResourceKey<Level> dimension, BlockPos altarPos,
                       @Nullable UUID churchSiteId, long startedGameTime) {
        this.id = id;
        this.liturgyId = liturgyId;
        this.definition = definition;
        this.steps = definition.steps();
        this.celebrant = celebrant;
        this.dimension = dimension;
        this.altarPos = altarPos.immutable();
        this.churchSiteId = churchSiteId;
        this.stepStartedGameTime = startedGameTime;
        this.lastActionGameTime = startedGameTime;
    }

    public UUID id() {
        return this.id;
    }

    public ResourceLocation liturgyId() {
        return this.liturgyId;
    }

    public MassDefinition definition() {
        return this.definition;
    }

    public List<MassStep> steps() {
        return this.steps;
    }

    public ServerPlayer celebrant() {
        return this.celebrant;
    }

    public UUID celebrantId() {
        return this.celebrant.getUUID();
    }

    public ResourceKey<Level> dimension() {
        return this.dimension;
    }

    public BlockPos altarPos() {
        return this.altarPos;
    }

    /** The altar this celebration stands at, as it is keyed in the session manager. */
    public GlobalPos altarKey() {
        return GlobalPos.of(this.dimension, this.altarPos);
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

    /** Moves to the next step: a fresh clock and nobody having answered anything yet. */
    public void advanceTo(int index, long gameTime) {
        this.stepIndex = index;
        this.stepStartedGameTime = gameTime;
        this.lastActionGameTime = gameTime;
        this.congregation.values().forEach(congregant -> congregant.setRespondedThisStep(false));
    }

    public MassStep currentStep() {
        return this.steps.get(this.stepIndex);
    }

    /**
     * The part of the celebration it has reached. An assembly still coming together is in
     * the gathering, whatever the first step of the definition happens to belong to.
     */
    public MassPhase currentPhase() {
        return this.state == State.GATHERING ? MassPhase.GATHERING : this.definition.phaseOf(this.stepIndex);
    }

    public boolean isCelebrant(UUID playerId) {
        return this.celebrant.getUUID().equals(playerId);
    }

    public Collection<Congregant> congregation() {
        return this.congregation.values();
    }

    public int congregationSize() {
        return this.congregation.size();
    }

    @Nullable
    public Congregant congregant(UUID playerId) {
        return this.congregation.get(playerId);
    }

    public void join(ServerPlayer player, long gameTime) {
        this.congregation.put(player.getUUID(), new Congregant(player, gameTime));
    }

    /** Takes somebody out of the celebration. True when they were in it to begin with. */
    public boolean leave(UUID playerId) {
        return this.congregation.remove(playerId) != null;
    }

    /** Everyone taking part, the celebrant first. */
    public List<ServerPlayer> participants() {
        List<ServerPlayer> all = new ArrayList<>();
        all.add(this.celebrant);
        this.congregation.values().forEach(congregant -> all.add(congregant.player()));
        return all;
    }

    public Optional<ServerPlayer> participant(UUID playerId) {
        if (isCelebrant(playerId)) {
            return Optional.of(this.celebrant);
        }
        Congregant congregant = this.congregation.get(playerId);
        return congregant == null ? Optional.empty() : Optional.of(congregant.player());
    }

    public boolean isParticipant(UUID playerId) {
        return participant(playerId).isPresent();
    }

    /**
     * Which part somebody has in this celebration. Everybody who is not the celebrant is
     * the assembly; the communicant is not a standing part but a turn taken at communion,
     * so it is not answered here.
     */
    public Optional<MassActor> actorOf(UUID playerId) {
        if (isCelebrant(playerId)) {
            return Optional.of(MassActor.CELEBRANT);
        }
        return this.congregation.containsKey(playerId)
                ? Optional.of(MassActor.CONGREGATION)
                : Optional.empty();
    }

    public boolean hasReceived(UUID playerId) {
        return this.received.contains(playerId);
    }

    public void markReceived(UUID playerId) {
        this.received.add(playerId);
    }
}
