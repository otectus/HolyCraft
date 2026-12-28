package com.otectus.holycraft.faith.rite;

import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.church.ChurchRegistry;
import com.otectus.holycraft.church.ChurchSite;
import com.otectus.holycraft.church.ChurchStructureStatus;
import com.otectus.holycraft.config.HolyCraftServerConfig;
import com.otectus.holycraft.faith.authority.RiteAuthority;
import com.otectus.holycraft.faith.prayer.PrayerSessionManager;
import com.otectus.holycraft.faith.rosary.RosarySessionManager;
import com.otectus.holycraft.liturgy.mass.MassSessionManager;
import com.otectus.holycraft.faith.sacrament.AnointingEligibility;
import com.otectus.holycraft.network.HolyCraftNetwork;
import com.otectus.holycraft.network.s2c.S2CRiteCandidates;
import com.otectus.holycraft.network.s2c.S2CRiteSessionSync;
import com.otectus.holycraft.registry.ModDataRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Server-authoritative rite engine. Clients only ever send intent ("I confirm", "I decline",
 * "I used the font"); every transition is decided here, on the server thread, against the
 * world as it is at that moment. Sessions are transient: nothing at all is persisted until
 * the terminal server step runs, so a rite that is abandoned leaves no trace.
 */
public final class RiteSessionManager {

    private static final String KEY_STARTED = "holycraft.rite.started";
    private static final String KEY_UNKNOWN_RITE = "holycraft.rite.unknown_rite";
    private static final String KEY_CANDIDATE_REQUIRED = "holycraft.rite.candidate_required";
    private static final String KEY_CO_CANDIDATE_REQUIRED = "holycraft.rite.co_candidate_required";
    private static final String KEY_CO_CANDIDATE_NOT_ALLOWED = "holycraft.rite.co_candidate_not_allowed";
    private static final String KEY_CO_CANDIDATE_NOT_DISTINCT = "holycraft.rite.co_candidate_not_distinct";
    private static final String KEY_CANNOT_BAPTIZE_SELF = "holycraft.rite.cannot_baptize_self";
    private static final String KEY_TOO_MANY_SPONSORS = "holycraft.rite.too_many_sponsors";
    private static final String KEY_BUSY = "holycraft.rite.busy";
    private static final String KEY_TOO_SOON = "holycraft.rite.too_soon";
    private static final String KEY_NO_FONT_NEARBY = "holycraft.rite.no_font_nearby";
    private static final String KEY_NO_CANDIDATE_NEARBY = "holycraft.rite.no_candidate_nearby";
    private static final String KEY_NOT_PARTICIPANT = "holycraft.rite.not_participant";
    private static final String KEY_WRONG_ACTOR = "holycraft.rite.wrong_actor";
    private static final String KEY_WRONG_FIXTURE = "holycraft.rite.wrong_fixture";
    private static final String KEY_WRONG_HELD_ITEM = "holycraft.rite.wrong_held_item";
    private static final String KEY_AMBIGUOUS_RITE = "holycraft.rite.ambiguous_rite";
    private static final String KEY_NO_SESSION = "holycraft.rite.no_session";
    private static final String KEY_FONT_NEEDS_WATER = "holycraft.rite.font_needs_water";
    private static final String KEY_ALREADY_BAPTIZED = "holycraft.rite.candidate_already_baptized";
    private static final String KEY_NOT_PERMITTED = "holycraft.rite.minister_not_permitted";
    private static final String KEY_CANDIDATE_NOT_ALLOWED = "holycraft.rite.candidate_not_allowed";
    private static final String KEY_CANDIDATE_NOT_ELIGIBLE = "holycraft.rite.candidate_not_eligible";
    private static final String KEY_SPONSORS_NOT_ALLOWED = "holycraft.rite.sponsors_not_allowed";
    private static final String KEY_RECORD_REQUIRED = "holycraft.rite.candidate_record_required";
    private static final String KEY_NO_SITE = "holycraft.church.status.none";
    private static final String KEY_SITE_INVALID = "holycraft.church.status.invalid";
    private static final String KEY_ALREADY_DEDICATED = "holycraft.church.already_dedicated";
    private static final String KEY_STALE_STEP = "holycraft.rite.stale_step";
    private static final String KEY_ALREADY_CONFIRMED = "holycraft.rite.already_confirmed";

    private static final Map<UUID, RiteSession> SESSIONS = new HashMap<>();
    private static final Map<UUID, UUID> SESSION_BY_PLAYER = new HashMap<>();
    private static final Map<UUID, Long> INVITE_COOLDOWN_UNTIL = new HashMap<>();

    /** Test seam: a non-negative value stands in for the configured step interval. */
    private static int minStepIntervalOverride = -1;

    private RiteSessionManager() {
    }

    /** Whether a rite started, and the one line the player is told about it. */
    public record StartResult(boolean success, String messageKey, @Nullable RiteSession session) {
    }

    /**
     * Whether an action counted. An accepted action says nothing on its own: what changed is
     * carried by the session sync that follows it.
     */
    public record ActResult(boolean accepted, String messageKey) {
    }

    /** A rite celebrated for one person, or for none at all. */
    public static StartResult start(ServerPlayer minister, ResourceLocation riteId,
                                    @Nullable ServerPlayer candidate, List<ServerPlayer> sponsors,
                                    BlockPos fixturePos) {
        return start(minister, riteId, candidate, null, sponsors, fixturePos);
    }

    public static StartResult start(ServerPlayer minister, ResourceLocation riteId,
                                    @Nullable ServerPlayer candidate, @Nullable ServerPlayer coCandidate,
                                    List<ServerPlayer> sponsors, BlockPos fixturePos) {
        ServerLevel level = minister.serverLevel();
        long now = level.getGameTime();

        Registry<RiteDefinition> registry = minister.server.registryAccess()
                .registryOrThrow(ModDataRegistries.RITE);
        RiteDefinition definition = registry.get(riteId);
        if (definition == null) {
            return new StartResult(false, KEY_UNKNOWN_RITE, null);
        }

        if (definition.riteType() == RiteType.SACRAMENT_REPRESENTATION) {
            if (candidate == null) {
                return new StartResult(false, KEY_CANDIDATE_REQUIRED, null);
            }
            // Nobody ministers a sacrament to themselves in this engine.
            if (candidate.getUUID().equals(minister.getUUID())) {
                return new StartResult(false, KEY_CANNOT_BAPTIZE_SELF, null);
            }
            // Eligibility is asked once, here, and not again: a rite that began for somebody
            // in need of healing is not undone by their being healed part way through it.
            if (definition.eligibility() == CandidateEligibility.IN_NEED_OF_HEALING
                    && !AnointingEligibility.isEligible(candidate)) {
                return new StartResult(false, KEY_CANDIDATE_NOT_ELIGIBLE, null);
            }
        }

        // A rite celebrated for two people needs both of them, and a rite celebrated for one
        // will not take a second: who the rite is for is settled by the rite, not by the caller.
        if (definition.hasCoCandidate() && coCandidate == null) {
            return new StartResult(false, KEY_CO_CANDIDATE_REQUIRED, null);
        }
        if (!definition.hasCoCandidate() && coCandidate != null) {
            return new StartResult(false, KEY_CO_CANDIDATE_NOT_ALLOWED, null);
        }
        // The two people a marriage is celebrated for are two people, and neither of them is
        // the minister: nobody stands on both sides of the rite.
        if (coCandidate != null && (coCandidate.getUUID().equals(minister.getUUID())
                || (candidate != null && coCandidate.getUUID().equals(candidate.getUUID())))) {
            return new StartResult(false, KEY_CO_CANDIDATE_NOT_DISTINCT, null);
        }

        // A dedication is celebrated for a building, not for a person: it has no candidate
        // and no sponsors, and naming any is a different rite from the one that was asked for.
        if (definition.riteType() == RiteType.DEDICATION && (candidate != null || !sponsors.isEmpty())) {
            return new StartResult(false, KEY_CANDIDATE_NOT_ALLOWED, null);
        }

        // A rite that has no word for sponsors to say does not take sponsors; naming any
        // would put people in a rite that never asks them anything.
        if (!sponsors.isEmpty() && !acceptsSponsors(definition)) {
            return new StartResult(false, KEY_SPONSORS_NOT_ALLOWED, null);
        }

        // Sponsors are distinct people, none of whom is the minister or the candidate.
        Set<UUID> sponsorIds = new LinkedHashSet<>();
        List<ServerPlayer> distinctSponsors = new ArrayList<>();
        for (ServerPlayer sponsor : sponsors) {
            if (sponsor.getUUID().equals(minister.getUUID())
                    || (candidate != null && sponsor.getUUID().equals(candidate.getUUID()))
                    || (coCandidate != null && sponsor.getUUID().equals(coCandidate.getUUID()))
                    || !sponsorIds.add(sponsor.getUUID())) {
                return new StartResult(false, KEY_TOO_MANY_SPONSORS, null);
            }
            distinctSponsors.add(sponsor);
        }
        if (distinctSponsors.size() > HolyCraftServerConfig.MAX_SPONSORS.get()) {
            return new StartResult(false, KEY_TOO_MANY_SPONSORS, null);
        }

        List<ServerPlayer> participants = new ArrayList<>();
        participants.add(minister);
        if (candidate != null) {
            participants.add(candidate);
        }
        if (coCandidate != null) {
            participants.add(coCandidate);
        }
        participants.addAll(distinctSponsors);
        for (ServerPlayer participant : participants) {
            UUID id = participant.getUUID();
            if (SESSION_BY_PLAYER.containsKey(id)
                    || PrayerSessionManager.hasSession(id)
                    || RosarySessionManager.hasSession(id)
                    || MassSessionManager.hasSession(id)
                    || com.otectus.holycraft.faith.scripture.ScriptureSessionManager.hasSession(id)) {
                return new StartResult(false, KEY_BUSY, null);
            }
        }

        // Nobody may be invited into a rite over and over by the same player.
        Long cooldownUntil = INVITE_COOLDOWN_UNTIL.get(minister.getUUID());
        if (cooldownUntil != null && now < cooldownUntil) {
            return new StartResult(false, KEY_TOO_SOON, null);
        }

        if (!level.isLoaded(fixturePos)) {
            return new StartResult(false, KEY_NO_FONT_NEARBY, null);
        }
        BlockState fixture = level.getBlockState(fixturePos);
        if (!fixture.is(TagKey.create(Registries.BLOCK, definition.requiredFixtureTag()))) {
            return new StartResult(false, KEY_NO_FONT_NEARBY, null);
        }

        ChurchSite site = ChurchRegistry.siteAt(level, fixturePos).orElse(null);
        if (definition.riteType() == RiteType.DEDICATION) {
            // The altar a church is dedicated at is the one it was recognized from; any other
            // altar in the building is furniture, not the site's own anchor.
            if (site == null || !site.anchor().equals(fixturePos)) {
                return new StartResult(false, KEY_NO_SITE, null);
            }
            // A building flagged by a block change is measured now rather than left in doubt.
            if (site.structureStatus() == ChurchStructureStatus.NEEDS_REVALIDATION) {
                ChurchRegistry.revalidate(level, site);
            }
            if (site.structureStatus() != ChurchStructureStatus.VALID) {
                return new StartResult(false, KEY_SITE_INVALID, null);
            }
            if (site.dedication() != null) {
                return new StartResult(false, KEY_ALREADY_DEDICATED, null);
            }
        }

        UUID siteId = site == null ? null : site.id();
        RiteSession session = new RiteSession(UUID.randomUUID(), riteId, definition,
                minister, candidate, coCandidate, distinctSponsors, level.dimension(), fixturePos, siteId, now);

        Optional<RiteCancelReason> refused = RiteValidators.validateAll(session);
        if (refused.isPresent()) {
            return new StartResult(false, startMessageKey(refused.get()), null);
        }

        SESSIONS.put(session.id(), session);
        for (ServerPlayer participant : participants) {
            SESSION_BY_PLAYER.put(participant.getUUID(), session.id());
        }
        INVITE_COOLDOWN_UNTIL.put(minister.getUUID(),
                now + HolyCraftServerConfig.RITE_INVITE_COOLDOWN_TICKS.get());
        broadcast(session);
        return new StartResult(true, KEY_STARTED, session);
    }

    /** A confirmation, a refusal or a withdrawal from the rite the player is actually in. */
    public static ActResult act(ServerPlayer player, UUID sessionId, RiteClientAction action) {
        RiteSession session = SESSIONS.get(sessionId);
        return act(player, sessionId, action, session == null ? -1 : session.stepIndex());
    }

    /** Network actions name the exact prompt shown, so a duplicate cannot answer the next prompt. */
    public static ActResult act(ServerPlayer player, UUID sessionId, RiteClientAction action, int expectedStepIndex) {
        RiteSession session = SESSIONS.get(sessionId);
        UUID own = SESSION_BY_PLAYER.get(player.getUUID());
        if (session == null || own == null || !own.equals(sessionId)
                || session.state() != RiteSession.State.ACTIVE
                || session.participant(player.getUUID()).orElse(null) != player) {
            return new ActResult(false, KEY_NOT_PARTICIPANT);
        }

        if (action == RiteClientAction.DECLINE) {
            cancel(session, RiteCancelReason.DECLINED);
            return new ActResult(true, RiteCancelReason.DECLINED.messageKey());
        }
        if (action == RiteClientAction.CANCEL) {
            cancel(session, RiteCancelReason.CANCELLED_BY_PARTICIPANT);
            return new ActResult(true, RiteCancelReason.CANCELLED_BY_PARTICIPANT.messageKey());
        }
        if (expectedStepIndex != session.stepIndex()) {
            broadcast(session);
            return new ActResult(false, KEY_STALE_STEP);
        }
        if (session.confirmedThisStep().contains(player.getUUID())) {
            return new ActResult(false, KEY_ALREADY_CONFIRMED);
        }

        RiteStep step = session.currentStep();
        Optional<RiteActor> actor = session.actorOf(player.getUUID());
        if (step.action() != RiteAction.CONFIRM || actor.isEmpty() || actor.get() != step.actor()) {
            return new ActResult(false, KEY_WRONG_ACTOR);
        }

        long now = player.serverLevel().getGameTime();
        if (RiteValidators.tooSoon(session, now)) {
            return new ActResult(false, KEY_TOO_SOON);
        }

        Optional<RiteCancelReason> broken = RiteValidators.validateAll(session);
        if (broken.isPresent()) {
            cancel(session, broken.get());
            return new ActResult(false, broken.get().messageKey());
        }

        session.recordConfirmation(player.getUUID());
        session.setLastActionGameTime(now);
        if (session.stepSatisfied()) {
            advance(session, now);
        } else {
            broadcast(session);
        }
        return new ActResult(true, "");
    }

    /** The minister using the rite's own fixture, which is what a {@code use_fixture} step is. */
    public static ActResult useFixture(ServerPlayer player, BlockPos pos) {
        Optional<RiteSession> found = sessionOf(player.getUUID());
        if (found.isEmpty()) {
            return new ActResult(false, KEY_NO_SESSION);
        }
        RiteSession session = found.get();
        if (session.participant(player.getUUID()).orElse(null) != player) {
            return new ActResult(false, KEY_NOT_PARTICIPANT);
        }

        RiteStep step = session.currentStep();
        Optional<RiteActor> actor = session.actorOf(player.getUUID());
        if (step.action() != RiteAction.USE_FIXTURE || actor.isEmpty() || actor.get() != step.actor()) {
            return new ActResult(false, KEY_WRONG_ACTOR);
        }
        if (!pos.equals(session.fixturePos())) {
            return new ActResult(false, KEY_WRONG_FIXTURE);
        }
        if (!player.serverLevel().isLoaded(pos)
                || !player.serverLevel().getBlockState(pos).is(TagKey.create(Registries.BLOCK,
                        step.requiredFixtureTag().orElse(session.definition().requiredFixtureTag())))) {
            return new ActResult(false, KEY_WRONG_FIXTURE);
        }
        // Holding the wrong thing is a refusal and not a fault: the step simply has not been
        // taken, so the rite waits rather than being cancelled out from under everybody.
        if (step.requiredHeldItem().isPresent()
                && !step.requiredHeldItem().get().matches(player.getMainHandItem())) {
            return new ActResult(false, KEY_WRONG_HELD_ITEM);
        }

        long now = player.serverLevel().getGameTime();
        if (RiteValidators.tooSoon(session, now)) {
            return new ActResult(false, KEY_TOO_SOON);
        }

        Optional<RiteCancelReason> broken = RiteValidators.validateAll(session);
        if (broken.isPresent()) {
            cancel(session, broken.get());
            return new ActResult(false, broken.get().messageKey());
        }

        session.recordParticipation(player.getUUID());
        advance(session, now);
        return new ActResult(true, "");
    }

    /**
     * Moves the rite on one step. Reaching the server step commits the rite in this same tick,
     * through the handler its {@code record_type} names — the only place a rite writes anything.
     */
    private static void advance(RiteSession session, long now) {
        session.advanceTo(session.stepIndex() + 1, now);

        // A step whose actor is nobody in this rite — the sponsors' confirmation when the
        // rite is celebrated without sponsors — waits on a word that can never be spoken,
        // so it is passed over rather than left to time out. The terminal step is always a
        // server step, so this cannot walk off the end of the list.
        RiteStep step = session.currentStep();
        while (step.actor() != RiteActor.SERVER && session.requiredConfirmers(step).isEmpty()) {
            session.advanceTo(session.stepIndex() + 1, now);
            step = session.currentStep();
        }

        if (step.actor() != RiteActor.SERVER) {
            broadcast(session);
            return;
        }

        Optional<RiteCompletionHandler> handler = RiteCompletionHandlers.get(session.definition().recordType());
        if (handler.isEmpty()) {
            HolyCraft.LOGGER.error("Rite {} names completion record type {}, which has no handler",
                    session.riteId(), session.definition().recordType());
            cancel(session, RiteCancelReason.INTERNAL);
            return;
        }

        Optional<RiteCancelReason> refused = handler.get().complete(session);
        if (refused.isPresent()) {
            cancel(session, refused.get());
            return;
        }

        session.setState(RiteSession.State.COMPLETED);
        forget(session);
        if (session.definition().riteType() == RiteType.SACRAMENT_REPRESENTATION) {
            if (session.candidate() != null) {
                com.otectus.holycraft.faith.power.PowerManager.sacramentCompleted(session.candidate());
            }
            if (session.coCandidate() != null) {
                com.otectus.holycraft.faith.power.PowerManager.sacramentCompleted(session.coCandidate());
            }
        }
        broadcastEnd(session, null, true);
    }

    /** Stops the rite. Nothing was written before this point, so nothing has to be undone. */
    public static void cancel(RiteSession session, RiteCancelReason reason) {
        if (session.state() != RiteSession.State.ACTIVE) {
            return;
        }
        session.setState(RiteSession.State.CANCELLED);
        forget(session);
        broadcastEnd(session, reason, false);
        for (ServerPlayer participant : session.participants()) {
            if (!participant.hasDisconnected()) {
                participant.displayClientMessage(Component.translatable(reason.messageKey()), true);
            }
        }
    }

    /** Cancels whatever rite this player was in, if any. */
    public static void cancelFor(UUID playerId, RiteCancelReason reason) {
        sessionOf(playerId).ifPresent(session -> cancel(session, reason));
    }

    /** Periodic sweep that stops rites nobody is taking part in any more. */
    public static void sweepIdleSessions(long now) {
        int timeout = HolyCraftServerConfig.RITE_SESSION_TIMEOUT_TICKS.get();
        for (RiteSession session : List.copyOf(SESSIONS.values())) {
            Optional<RiteCancelReason> invalid = RiteValidators.validateAll(session);
            if (invalid.isPresent()) {
                cancel(session, invalid.get());
            } else if (now - session.lastActionGameTime() > timeout) {
                cancel(session, RiteCancelReason.TIMED_OUT);
            }
        }
        INVITE_COOLDOWN_UNTIL.values().removeIf(until -> until <= now);
    }

    public static Optional<RiteSession> sessionOf(UUID playerId) {
        UUID sessionId = SESSION_BY_PLAYER.get(playerId);
        return sessionId == null ? Optional.empty() : Optional.ofNullable(SESSIONS.get(sessionId));
    }

    public static boolean hasSession(UUID playerId) {
        return sessionOf(playerId).isPresent();
    }

    /**
     * Offers the players standing near a fixture as candidates for the named rite. The list
     * is computed here, around the fixture, and the client is only told what it may display.
     */
    public static void offerCandidates(ServerPlayer player, ResourceLocation riteId, BlockPos fontPos) {
        Registry<RiteDefinition> registry = player.server.registryAccess()
                .registryOrThrow(ModDataRegistries.RITE);
        RiteDefinition definition = registry.get(riteId);
        if (definition == null) {
            player.displayClientMessage(Component.translatable(KEY_UNKNOWN_RITE), true);
            return;
        }

        if (!player.serverLevel().isLoaded(fontPos)
                || player.distanceToSqr(Vec3.atCenterOf(fontPos)) > definition.maximumDistance() * definition.maximumDistance()
                || !player.serverLevel().getBlockState(fontPos).is(TagKey.create(Registries.BLOCK, definition.requiredFixtureTag()))) {
            player.displayClientMessage(Component.translatable(KEY_NO_FONT_NEARBY), true);
            return;
        }
        if (RiteAuthority.current().authorityFor(player, definition.authorityScope(), definition.allowedRoles()).isEmpty()) {
            player.displayClientMessage(Component.translatable(KEY_NOT_PERMITTED), true);
            return;
        }

        double maximum = definition.maximumDistance();
        Vec3 center = Vec3.atCenterOf(fontPos);
        List<S2CRiteCandidates.Candidate> candidates = new ArrayList<>();
        for (ServerPlayer nearby : player.serverLevel().getEntitiesOfClass(ServerPlayer.class,
                new AABB(fontPos).inflate(maximum))) {
            if (nearby.getUUID().equals(player.getUUID())
                    || nearby.hasDisconnected()
                    || !nearby.isAlive()
                    || hasSession(nearby.getUUID())
                    || nearby.distanceToSqr(center) > maximum * maximum) {
                continue;
            }
            candidates.add(new S2CRiteCandidates.Candidate(nearby.getUUID(), nearby.getGameProfile().getName()));
        }

        if (candidates.isEmpty()) {
            player.displayClientMessage(Component.translatable(KEY_NO_CANDIDATE_NEARBY), true);
            return;
        }
        HolyCraftNetwork.sendToPlayer(new S2CRiteCandidates(riteId, fontPos, candidates,
                definition.hasCoCandidate()), player);
    }

    /**
     * The rite a player is offering by what he is holding at a block. A rite says on its
     * {@code location.offered_with} what has to be in hand for it to be meant here, so an
     * empty hand offers nothing at all and the click falls through to whatever the block
     * already was. Returns whether the click was taken as an offer.
     */
    public static boolean offerAt(ServerPlayer player, BlockPos pos) {
        List<ResourceLocation> offered = ritesOfferedAt(player, pos, player.getMainHandItem());

        if (offered.isEmpty()) {
            return false;
        }
        if (offered.size() > 1) {
            player.displayClientMessage(Component.translatable(KEY_AMBIGUOUS_RITE), true);
            return true;
        }
        offerCandidates(player, offered.get(0), pos);
        return true;
    }

    /**
     * Every rite this player would be offering by holding this stack at this block: the fixture
     * has to be the one the rite names, the stack has to be what it asks for, and he has to be
     * able to minister it. More than one is the ambiguity {@link #offerAt} refuses.
     */
    public static List<ResourceLocation> ritesOfferedAt(ServerPlayer player, BlockPos pos, ItemStack held) {
        if (!player.serverLevel().isLoaded(pos)) {
            return List.of();
        }
        BlockState state = player.serverLevel().getBlockState(pos);
        Registry<RiteDefinition> registry = player.server.registryAccess()
                .registryOrThrow(ModDataRegistries.RITE);

        List<ResourceLocation> offered = new ArrayList<>();
        for (ResourceLocation riteId : registry.keySet()) {
            RiteDefinition definition = registry.get(riteId);
            if (definition == null || definition.offeredWith().isEmpty()) {
                continue;
            }
            if (!state.is(TagKey.create(Registries.BLOCK, definition.requiredFixtureTag()))) {
                continue;
            }
            if (!definition.offeredWith().get().matches(held)) {
                continue;
            }
            // Somebody who could not minister the rite is not offered it in the first place.
            if (RiteAuthority.current().authorityFor(player, definition.authorityScope(),
                    definition.allowedRoles()).isEmpty()) {
                continue;
            }
            offered.add(riteId);
        }
        return offered;
    }

    /** Whether a rite has a word for sponsors to say; one that has none does not take them. */
    public static boolean acceptsSponsors(RiteDefinition definition) {
        return definition.steps().stream().anyMatch(step -> step.actor() == RiteActor.SPONSOR);
    }

    /** The step interval in force, so tests can drive a rite without waiting on the clock. */
    public static int minStepIntervalTicks() {
        return minStepIntervalOverride >= 0
                ? minStepIntervalOverride
                : HolyCraftServerConfig.RITE_MIN_STEP_INTERVAL_TICKS.get();
    }

    /** Test seam: a negative value hands the interval back to the config. */
    public static void setMinStepIntervalOverride(int ticks) {
        minStepIntervalOverride = ticks;
    }

    /** Test seam: how many rites are in progress. */
    public static int activeSessionCount() {
        return SESSIONS.size();
    }

    /** Test seam: how many players the engine believes are in a rite. */
    public static int trackedPlayerCount() {
        return SESSION_BY_PLAYER.size();
    }

    public static void clearAll() {
        SESSIONS.clear();
        SESSION_BY_PLAYER.clear();
        INVITE_COOLDOWN_UNTIL.clear();
        minStepIntervalOverride = -1;
    }

    /** Drops the session from both maps; the session object itself keeps its final state. */
    private static void forget(RiteSession session) {
        SESSIONS.remove(session.id());
        SESSION_BY_PLAYER.values().removeIf(session.id()::equals);
    }

    private static void broadcast(RiteSession session) {
        for (ServerPlayer participant : session.participants()) {
            if (!participant.hasDisconnected()) {
                HolyCraftNetwork.sendToPlayer(S2CRiteSessionSync.of(session, participant), participant);
            }
        }
    }

    private static void broadcastEnd(RiteSession session, @Nullable RiteCancelReason reason, boolean justCompleted) {
        S2CRiteSessionSync message = S2CRiteSessionSync.inactive(reason, justCompleted);
        for (ServerPlayer participant : session.participants()) {
            if (!participant.hasDisconnected()) {
                HolyCraftNetwork.sendToPlayer(message, participant);
            }
        }
    }

    /**
     * What a refusal at start is called. A rite that never began is not a rite that was
     * cancelled, so the two cases that a player can actually do something about are named
     * plainly rather than reported as a cancellation.
     */
    private static String startMessageKey(RiteCancelReason reason) {
        return switch (reason) {
            case RECORD_EXISTS -> "holycraft.rite.candidate_record_exists";
            case RECORD_REQUIRED -> KEY_RECORD_REQUIRED;
            case NOT_ELIGIBLE -> KEY_CANDIDATE_NOT_ELIGIBLE;
            case NOT_PERMITTED -> KEY_NOT_PERMITTED;
            case FIXTURE_NEEDS_WATER -> KEY_FONT_NEEDS_WATER;
            case SITE_NOT_VALID -> KEY_SITE_INVALID;
            case ALREADY_DEDICATED -> KEY_ALREADY_DEDICATED;
            default -> reason.messageKey();
        };
    }
}
