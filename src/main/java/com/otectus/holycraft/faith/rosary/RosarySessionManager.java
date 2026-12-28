package com.otectus.holycraft.faith.rosary;

import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.church.ChurchRegistry;
import com.otectus.holycraft.church.ChurchStructureStatus;
import com.otectus.holycraft.config.HolyCraftServerConfig;
import com.otectus.holycraft.faith.advancement.PrayerCriteria;
import com.otectus.holycraft.faith.effect.EffectProfiles;
import com.otectus.holycraft.faith.player.FaithCapabilities;
import com.otectus.holycraft.faith.player.FaithProfile;
import com.otectus.holycraft.faith.player.RosaryBookmark;
import com.otectus.holycraft.faith.prayer.PrayerDefinition;
import com.otectus.holycraft.faith.prayer.PrayerSessionManager;
import com.otectus.holycraft.faith.sacramental.DevotionalCandleBlockEntity;
import com.otectus.holycraft.network.HolyCraftNetwork;
import com.otectus.holycraft.network.s2c.S2CFaithProfileSync;
import com.otectus.holycraft.network.s2c.S2CRosarySessionSync;
import com.otectus.holycraft.registry.ModDataRegistries;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Server-authoritative rosary engine. Clients send intent only (begin / continue /
 * pause / set aside); every transition is validated here. The one difference from
 * {@link PrayerSessionManager} is persistence: a rosary that ends without completing
 * writes a bookmark, so the player resumes at the same bead after logout or death.
 */
public final class RosarySessionManager {
    private static final Map<UUID, RosarySession> SESSIONS = new HashMap<>();
    private static final java.util.Set<UUID> ADVANCING = new java.util.HashSet<>();

    public enum StartResult {
        STARTED,
        UNAVAILABLE,
        RESUMED,
        UNKNOWN_SET,
        UNKNOWN_PRAYER,
        UNKNOWN_INTENTION,
        ALREADY_PRAYING,
        ON_COOLDOWN,
        NO_BOOKMARK,
        BOOKMARK_STALE,
        OTHER_BOOKMARK
    }

    public enum AdvanceResult {
        ADVANCED,
        COMPLETED,
        TOO_SOON,
        NO_SESSION
    }

    public static Optional<RosarySession> session(UUID playerId) {
        return Optional.ofNullable(SESSIONS.get(playerId));
    }

    public static boolean hasSession(UUID playerId) {
        return SESSIONS.containsKey(playerId);
    }

    public static StartResult start(ServerPlayer player, ResourceLocation mysterySetId, boolean resume) {
        return start(player, mysterySetId, resume, Optional.empty());
    }

    /**
     * Starts or resumes a mystery set, offered for a predefined intention if one is given.
     * On a resume the bookmark's own intention wins: the place and what it was offered
     * for were put down together and are picked up together.
     */
    public static StartResult start(ServerPlayer player, ResourceLocation mysterySetId, boolean resume,
                                    Optional<ResourceLocation> intentionId) {
        if (!available(player)) {
            player.displayClientMessage(Component.translatable("holycraft.devotion.unavailable"), true);
            return StartResult.UNAVAILABLE;
        }
        if (SESSIONS.containsKey(player.getUUID()) || PrayerSessionManager.session(player.getUUID()).isPresent()) {
            player.displayClientMessage(Component.translatable("holycraft.rosary.already_praying"), true);
            return StartResult.ALREADY_PRAYING;
        }
        // Nobody prays their own rosary in the middle of a rite they are taking part in.
        if (com.otectus.holycraft.faith.rite.RiteSessionManager.hasSession(player.getUUID())) {
            player.displayClientMessage(Component.translatable("holycraft.rite.busy"), true);
            return StartResult.ALREADY_PRAYING;
        }
        // Nor in the middle of a Mass: the celebration is the prayer being prayed there.
        if (com.otectus.holycraft.liturgy.mass.MassSessionManager.hasSession(player.getUUID())) {
            player.displayClientMessage(Component.translatable("holycraft.mass.join.busy"), true);
            return StartResult.ALREADY_PRAYING;
        }
        // Reading is a devotion in progress too; the Bible is closed before the beads are taken up.
        if (com.otectus.holycraft.faith.scripture.ScriptureSessionManager.hasSession(player.getUUID())) {
            player.displayClientMessage(Component.translatable("holycraft.scripture.reading_in_progress"), true);
            return StartResult.ALREADY_PRAYING;
        }

        Optional<Registry<RosaryDefinition>> registry = player.server.registryAccess()
                .registry(ModDataRegistries.ROSARIES);
        RosaryDefinition definition = registry.map(r -> r.get(mysterySetId)).orElse(null);
        if (definition == null) {
            player.displayClientMessage(Component.translatable("holycraft.rosary.unknown"), true);
            return StartResult.UNKNOWN_SET;
        }

        // Prayer ids are cross-registry references, so they are resolved here rather than
        // in the codec: the two registries load independently.
        Optional<Registry<PrayerDefinition>> prayers = player.server.registryAccess()
                .registry(ModDataRegistries.PRAYERS);
        PrayerDefinition opening = prayers.map(r -> r.get(definition.openingPrayer())).orElse(null);
        PrayerDefinition closing = prayers.map(r -> r.get(definition.closingPrayer())).orElse(null);
        if (opening == null || closing == null) {
            HolyCraft.LOGGER.warn("Mystery set {} references a prayer that is not loaded ({} / {}).",
                    mysterySetId, definition.openingPrayer(), definition.closingPrayer());
            player.displayClientMessage(Component.translatable("holycraft.rosary.missing_prayer"), true);
            return StartResult.UNKNOWN_PRAYER;
        }

        // The set of intentions is closed: an id no datapack defines is refused, never
        // stored, and never written to the log.
        if (intentionId.isPresent() && !intentionKnown(player, intentionId.get())) {
            player.displayClientMessage(Component.translatable("holycraft.rosary.unknown_intention"), true);
            return StartResult.UNKNOWN_INTENTION;
        }

        BeadSequence sequence = BeadSequence.flatten(definition, opening, closing);
        long now = player.serverLevel().getGameTime();
        FaithProfile profile = player.getCapability(FaithCapabilities.FAITH_PROFILE).orElse(null);
        RosaryBookmark bookmark = profile == null ? null : profile.rosaryBookmark();

        int startBead = 0;
        Optional<ResourceLocation> intention = intentionId;
        if (resume) {
            if (bookmark == null || !bookmark.mysterySet().equals(mysterySetId)) {
                player.displayClientMessage(Component.translatable("holycraft.rosary.no_bookmark"), true);
                return StartResult.NO_BOOKMARK;
            }
            // The set was edited since the bookmark was written, so bead 34 no longer means
            // what it meant; the place is discarded rather than silently misplaced.
            if (!bookmark.compatibleWith(sequence)) {
                setBookmark(player, profile, null);
                player.displayClientMessage(Component.translatable("holycraft.rosary.bookmark_stale"), true);
                return StartResult.BOOKMARK_STALE;
            }
            startBead = Math.max(0, bookmark.beadIndex());
            intention = bookmark.intentionId();
            if (intention.isPresent() && !intentionKnown(player, intention.get())) intention = Optional.empty();
        } else {
            if (bookmark != null && !bookmark.mysterySet().equals(mysterySetId)) {
                player.displayClientMessage(Component.translatable("holycraft.rosary.other_bookmark"), true);
                return StartResult.OTHER_BOOKMARK;
            }

            // A rosary begun beside a lit candle is offered for what that candle is burning
            // for. This is recording only: the intention changes nothing about the pacing,
            // the beads, the effects, or anything that is counted.
            if (intention.isEmpty()) {
                intention = DevotionalCandleBlockEntity
                        .nearbyIntention(player.serverLevel(), player.blockPosition())
                        .filter(id -> intentionKnown(player, id));
            }

            int cooldown = definition.completion().cooldownTicks();
            if (cooldown > 0 && profile != null && profile.rosaryRecord(mysterySetId).completions() > 0
                    && now - profile.rosaryRecord(mysterySetId).lastCompletedGameTime() < cooldown) {
                player.displayClientMessage(Component.translatable("holycraft.rosary.cooldown"), true);
                return StartResult.ON_COOLDOWN;
            }
        }

        RosarySession session = new RosarySession(player.getUUID(), mysterySetId, definition, sequence, startBead,
                now, intention);
        session.bindOwner(player);
        SESSIONS.put(player.getUUID(), session);
        syncSession(player, session, false);
        return resume ? StartResult.RESUMED : StartResult.STARTED;
    }

    public static AdvanceResult advance(ServerPlayer player) {
        if (!ADVANCING.add(player.getUUID())) return AdvanceResult.TOO_SOON;
        try {
            return advanceOnce(player);
        } finally {
            ADVANCING.remove(player.getUUID());
        }
    }

    private static AdvanceResult advanceOnce(ServerPlayer player) {
        RosarySession session = SESSIONS.get(player.getUUID());
        if (session == null) {
            player.displayClientMessage(Component.translatable("holycraft.rosary.no_session"), true);
            return AdvanceResult.NO_SESSION;
        }
        if (!session.isOwner(player)) return AdvanceResult.NO_SESSION;
        if (!available(player) || !session.belongsTo(player)) {
            suspend(player);
            player.displayClientMessage(Component.translatable("holycraft.devotion.unavailable"), true);
            return AdvanceResult.NO_SESSION;
        }

        long now = player.serverLevel().getGameTime();
        int minInterval = HolyCraftServerConfig.MIN_STEP_INTERVAL_TICKS.get();
        if (now < session.nextActionGameTime(minInterval)) {
            player.displayClientMessage(Component.translatable("holycraft.prayer.too_soon"), true);
            return AdvanceResult.TOO_SOON;
        }

        // The bead is read before the session moves on: what was just prayed is what the
        // event and the decade cue are about, not the bead now in front of the player.
        Bead prayed = session.currentBead();
        int prayedIndex = session.beadIndex();
        boolean lastBead = session.isLastBead();
        if (lastBead) {
            complete(player, session, now);
            return AdvanceResult.COMPLETED;
        }
        session.advance(now);

        // Posted once for every bead, the last one included: the bead was prayed either
        // way. On the last bead this comes first and RosaryCompletedEvent follows it.
        MinecraftForge.EVENT_BUS.post(
                new RosaryBeadPrayedEvent(player, session.mysterySetId(), prayed, prayedIndex));

        if (SESSIONS.get(player.getUUID()) != session) return AdvanceResult.ADVANCED;

        // Symbolic only, and off by default; it goes through the dispatcher so the decade
        // cue inherits the same enable switch and anti-stacking interval as every other.
        if (endsDecade(prayed)) {
            EffectProfiles.dispatch(player, EffectProfiles.DECADE_CUE_ID, session.mysterySetId(), now);
        }

        syncSession(player, session, false);
        return AdvanceResult.ADVANCED;
    }

    /** True for the last bead of a decade: the point where one mystery gives way to the next. */
    private static boolean endsDecade(Bead bead) {
        return bead.segment() == Bead.Segment.MYSTERY && bead.indexInSegment() == bead.segmentLength() - 1;
    }

    /** Explicit "pause and save": the bookmark is written and the session ends. */
    public static boolean pause(ServerPlayer player) {
        RosarySession session = SESSIONS.get(player.getUUID());
        if (session == null || !session.isOwner(player)) {
            player.displayClientMessage(Component.translatable("holycraft.rosary.no_session"), true);
            return false;
        }
        suspend(player);
        player.displayClientMessage(Component.translatable("holycraft.rosary.paused"), true);
        return true;
    }

    /** Explicit "set aside": the place is given up and the bookmark cleared. */
    public static void abandon(ServerPlayer player) {
        RosarySession session = SESSIONS.get(player.getUUID());
        if (session != null && !session.isOwner(player)) return;
        SESSIONS.remove(player.getUUID(), session);
        if (session != null) session.cancel();
        player.getCapability(FaithCapabilities.FAITH_PROFILE).ifPresent(profile ->
                setBookmark(player, profile, null));
        player.displayClientMessage(Component.translatable("holycraft.rosary.set_aside"), true);
        HolyCraftNetwork.sendToPlayer(S2CRosarySessionSync.inactive(false), player);
    }

    /**
     * Ends the session while keeping the place. Used by Pause and Save, logout, death,
     * the idle sweep and server stop: the cases where the player did not give up the place.
     */
    public static void suspend(ServerPlayer player) {
        RosarySession session = SESSIONS.get(player.getUUID());
        if (session == null || !session.isOwner(player)) {
            return;
        }
        SESSIONS.remove(player.getUUID(), session);
        session.cancel();
        long now = player.serverLevel().getGameTime();
        player.getCapability(FaithCapabilities.FAITH_PROFILE).ifPresent(profile -> setBookmark(player, profile,
                new RosaryBookmark(session.mysterySetId(), session.beadIndex(), session.totalBeads(), now,
                        HolyCraftServerConfig.STORE_INTENTIONS.get() ? session.intentionId() : Optional.empty(),
                        session.sequence().fingerprint())));
        HolyCraftNetwork.sendToPlayer(S2CRosarySessionSync.inactive(false), player);
    }

    private static void complete(ServerPlayer player, RosarySession session, long now) {
        complete(player, session, now, HolyCraftServerConfig.STORE_INTENTIONS.get());
    }

    /** Completion with the intention-storage rule passed in, so tests can drive either setting. */
    public static void complete(ServerPlayer player, RosarySession session, long now, boolean storeIntentions) {
        if (!available(player) || !session.belongsTo(player) || SESSIONS.get(player.getUUID()) != session
                || !session.isLastBead()
                || now < session.nextActionGameTime(HolyCraftServerConfig.MIN_STEP_INTERVAL_TICKS.get())
                || !session.claimCompletion()) return;
        SESSIONS.remove(player.getUUID(), session);
        // The one permitted location datum: was this prayed in a church whose structure is
        // currently VALID? A stale (NEEDS_REVALIDATION) site records false exactly as open
        // ground does — never a refusal, and never a place (docs/THEOLOGY.md).
        boolean inChurch = ChurchRegistry.siteAt(player.serverLevel(), player.blockPosition())
                .map(site -> site.structureStatus() == ChurchStructureStatus.VALID)
                .orElse(false);

        player.getCapability(FaithCapabilities.FAITH_PROFILE).ifPresent(profile -> {
            profile.recordRosaryCompletion(session.mysterySetId(), now, inChurch);
            com.otectus.holycraft.faith.power.PowerManager.reward(player, profile, HolyCraftServerConfig.ROSARY_GRACE.get());
            if (storeIntentions) {
                session.intentionId().ifPresent(id -> profile.recordIntention(id, now));
            }
            profile.setRosaryBookmark(null);
            PrayerCriteria.ROSARY_COMPLETED.trigger(player, session.mysterySetId(),
                    profile.rosaryRecord(session.mysterySetId()).completions());
            HolyCraftNetwork.sendToPlayer(S2CFaithProfileSync.of(profile), player);
        });

        // Symbolic only, and off by default, exactly as for an ordinary prayer.
        EffectProfiles.dispatch(player, session.definition().completion().effectProfile(), session.mysterySetId(), now);

        MinecraftForge.EVENT_BUS.post(new RosaryBeadPrayedEvent(player, session.mysterySetId(),
                session.currentBead(), session.beadIndex()));
        MinecraftForge.EVENT_BUS.post(new RosaryCompletedEvent(player, session.mysterySetId()));

        Component title = Component.translatable(session.definition().titleKey());
        player.displayClientMessage(Component.translatable("holycraft.rosary.finished", title), true);
        if (!SESSIONS.containsKey(player.getUUID())) {
            HolyCraftNetwork.sendToPlayer(S2CRosarySessionSync.inactive(true), player);
        }
    }

    /** True when the id names an intention the loaded datapacks actually define. */
    private static boolean intentionKnown(ServerPlayer player, ResourceLocation intentionId) {
        return player.server.registryAccess()
                .registry(ModDataRegistries.INTENTIONS)
                .map(registry -> registry.get(intentionId) != null)
                .orElse(false);
    }

    private static void setBookmark(ServerPlayer player, FaithProfile profile, @Nullable RosaryBookmark bookmark) {
        profile.setRosaryBookmark(bookmark);
        HolyCraftNetwork.sendToPlayer(S2CFaithProfileSync.of(profile), player);
    }

    private static void syncSession(ServerPlayer player, RosarySession session, boolean completed) {
        int minInterval = HolyCraftServerConfig.MIN_STEP_INTERVAL_TICKS.get();
        Bead bead = session.currentBead();
        HolyCraftNetwork.sendToPlayer(new S2CRosarySessionSync(
                true,
                session.mysterySetId(),
                session.beadIndex(),
                session.totalBeads(),
                bead.segment(),
                bead.decadeIndex(),
                bead.indexInSegment(),
                bead.segmentLength(),
                bead.prayerType(),
                bead.ordinal(),
                bead.ordinalOf(),
                bead.step().textKey().orElse(""),
                bead.meditationKey().orElse(""),
                session.nextActionGameTime(minInterval),
                completed), player);
    }

    /** Idle sweep: a player who walked away keeps their place rather than losing it. */
    public static void suspendIdleSessions(long now, Iterable<ServerPlayer> players) {
        int timeout = HolyCraftServerConfig.SESSION_TIMEOUT_TICKS.get();
        List<ServerPlayer> idle = new ArrayList<>();
        for (ServerPlayer player : players) {
            RosarySession session = SESSIONS.get(player.getUUID());
            if (session != null && now - session.beadStartedGameTime() > timeout) {
                idle.add(player);
            }
        }
        idle.forEach(RosarySessionManager::suspend);
    }

    /** Server stop: every open session is written into its bookmark before the map is cleared. */
    public static void suspendAll(Iterable<ServerPlayer> players) {
        List<ServerPlayer> active = new ArrayList<>();
        for (ServerPlayer player : players) {
            if (SESSIONS.containsKey(player.getUUID())) {
                active.add(player);
            }
        }
        active.forEach(RosarySessionManager::suspend);
    }

    public static void clearAll() {
        SESSIONS.values().forEach(RosarySession::cancel);
        SESSIONS.clear();
    }

    private static boolean available(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !player.hasDisconnected()
                && player.getCapability(FaithCapabilities.FAITH_PROFILE).isPresent();
    }

    private RosarySessionManager() {
    }
}
