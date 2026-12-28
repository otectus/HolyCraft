package com.otectus.holycraft.faith.prayer;

import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.config.HolyCraftServerConfig;
import com.otectus.holycraft.faith.advancement.PrayerCriteria;
import com.otectus.holycraft.faith.effect.EffectProfiles;
import com.otectus.holycraft.faith.player.FaithCapabilities;
import com.otectus.holycraft.faith.sacramental.blessing.BlessingContext;
import com.otectus.holycraft.faith.sacramental.blessing.BlessingManager;
import com.otectus.holycraft.network.HolyCraftNetwork;
import com.otectus.holycraft.network.s2c.S2CFaithProfileSync;
import com.otectus.holycraft.network.s2c.S2CPrayerSessionSync;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.MinecraftForge;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Server-authoritative prayer session engine. Clients only ever send intent
 * (start / confirm step / set aside); every transition is validated here.
 * Sessions are transient runtime state — only completions are persisted.
 */
public final class PrayerSessionManager {
    private static final Map<UUID, PrayerSession> SESSIONS = new HashMap<>();

    public enum StartResult {
        STARTED,
        UNAVAILABLE,
        UNKNOWN_PRAYER,
        UNKNOWN_INTENTION,
        ALREADY_PRAYING,
        ON_COOLDOWN
    }

    public enum AdvanceResult {
        ADVANCED,
        COMPLETED,
        TOO_SOON,
        NO_SESSION
    }

    public static Optional<PrayerSession> session(UUID playerId) {
        return Optional.ofNullable(SESSIONS.get(playerId));
    }

    public static boolean hasSession(UUID playerId) {
        return SESSIONS.containsKey(playerId);
    }

    public static StartResult start(ServerPlayer player, ResourceLocation prayerId) {
        return start(player, prayerId, Optional.empty(), Optional.empty());
    }

    /** Starts a prayer offered for a predefined intention, or for none if the id is absent. */
    public static StartResult start(ServerPlayer player, ResourceLocation prayerId,
                                    Optional<ResourceLocation> intentionId) {
        return start(player, prayerId, Optional.empty(), intentionId);
    }

    /**
     * Starts a prayer that is being prayed as a blessing rite. The rite conditions have
     * already been checked by {@link com.otectus.holycraft.faith.sacramental.blessing.BlessingManager};
     * everything the session does from here on is an ordinary prayer.
     */
    public static StartResult start(ServerPlayer player, ResourceLocation prayerId, BlessingContext context) {
        return start(player, prayerId, Optional.of(context), Optional.empty());
    }

    private static StartResult start(ServerPlayer player, ResourceLocation prayerId, Optional<BlessingContext> context,
                                     Optional<ResourceLocation> intentionId) {
        if (!available(player)) {
            player.displayClientMessage(Component.translatable("holycraft.devotion.unavailable"), true);
            return StartResult.UNAVAILABLE;
        }
        if (SESSIONS.containsKey(player.getUUID())) {
            player.displayClientMessage(Component.translatable("holycraft.prayer.already_praying"), true);
            return StartResult.ALREADY_PRAYING;
        }
        // A rosary in progress is also a prayer in progress; the two are mutually exclusive.
        if (com.otectus.holycraft.faith.rosary.RosarySessionManager.hasSession(player.getUUID())) {
            player.displayClientMessage(Component.translatable("holycraft.prayer.rosary_in_progress"), true);
            return StartResult.ALREADY_PRAYING;
        }
        // Nobody prays their own prayer in the middle of a rite they are taking part in.
        if (com.otectus.holycraft.faith.rite.RiteSessionManager.hasSession(player.getUUID())) {
            player.displayClientMessage(Component.translatable("holycraft.rite.busy"), true);
            return StartResult.ALREADY_PRAYING;
        }
        // Nor in the middle of a Mass: the celebration is the prayer being prayed there.
        if (com.otectus.holycraft.liturgy.mass.MassSessionManager.hasSession(player.getUUID())) {
            player.displayClientMessage(Component.translatable("holycraft.mass.join.busy"), true);
            return StartResult.ALREADY_PRAYING;
        }
        // Reading is a devotion in progress too.
        if (com.otectus.holycraft.faith.scripture.ScriptureSessionManager.hasSession(player.getUUID())) {
            player.displayClientMessage(Component.translatable("holycraft.scripture.reading_in_progress"), true);
            return StartResult.ALREADY_PRAYING;
        }

        Optional<Registry<PrayerDefinition>> registry = player.server.registryAccess()
                .registry(com.otectus.holycraft.registry.ModDataRegistries.PRAYERS);
        PrayerDefinition definition = registry.map(r -> r.get(prayerId)).orElse(null);
        if (definition == null) {
            player.displayClientMessage(Component.translatable("holycraft.prayer.unknown"), true);
            return StartResult.UNKNOWN_PRAYER;
        }

        // The set of intentions is closed: an id the datapack does not define is refused
        // rather than stored, and the id itself is never logged.
        if (intentionId.isPresent() && !intentionKnown(player, intentionId.get())) {
            player.displayClientMessage(Component.translatable("holycraft.prayer.unknown_intention"), true);
            return StartResult.UNKNOWN_INTENTION;
        }

        long now = player.serverLevel().getGameTime();

        int cooldown = definition.completion().cooldownTicks();
        if (cooldown > 0) {
            long last = player.getCapability(FaithCapabilities.FAITH_PROFILE)
                    .map(profile -> profile.prayerRecord(prayerId).lastCompletedGameTime())
                    .orElse(0L);
            boolean everCompleted = player.getCapability(FaithCapabilities.FAITH_PROFILE)
                    .map(profile -> profile.prayerRecord(prayerId).completions() > 0)
                    .orElse(false);
            if (everCompleted && now - last < cooldown) {
                player.displayClientMessage(Component.translatable("holycraft.prayer.cooldown"), true);
                return StartResult.ON_COOLDOWN;
            }
        }

        PrayerSession session = new PrayerSession(player.getUUID(), prayerId, definition, now, context, intentionId);
        session.bindOwner(player);
        SESSIONS.put(player.getUUID(), session);
        syncSession(player, session, false);
        return StartResult.STARTED;
    }

    public static AdvanceResult advance(ServerPlayer player) {
        PrayerSession session = SESSIONS.get(player.getUUID());
        if (session == null) {
            player.displayClientMessage(Component.translatable("holycraft.prayer.no_session"), true);
            return AdvanceResult.NO_SESSION;
        }
        if (!session.isOwner(player)) return AdvanceResult.NO_SESSION;
        if (!available(player) || !session.belongsTo(player)) {
            discard(player.getUUID());
            HolyCraftNetwork.sendToPlayer(S2CPrayerSessionSync.inactive(false), player);
            player.displayClientMessage(Component.translatable("holycraft.devotion.unavailable"), true);
            return AdvanceResult.NO_SESSION;
        }

        long now = player.serverLevel().getGameTime();
        int minInterval = HolyCraftServerConfig.MIN_STEP_INTERVAL_TICKS.get();
        if (now < session.nextActionGameTime(minInterval)) {
            player.displayClientMessage(Component.translatable("holycraft.prayer.too_soon"), true);
            return AdvanceResult.TOO_SOON;
        }

        if (session.isLastStep()) {
            complete(player, session, now);
            return AdvanceResult.COMPLETED;
        }

        session.advance(now);
        syncSession(player, session, false);
        return AdvanceResult.ADVANCED;
    }

    public static void cancel(ServerPlayer player) {
        PrayerSession session = SESSIONS.get(player.getUUID());
        if (session != null && !session.isOwner(player)) return;
        if (session != null) {
            SESSIONS.remove(player.getUUID(), session);
            session.cancel();
            player.displayClientMessage(Component.translatable("holycraft.prayer.set_aside"), true);
            HolyCraftNetwork.sendToPlayer(S2CPrayerSessionSync.inactive(false), player);
        }
    }

    private static void complete(ServerPlayer player, PrayerSession session, long now) {
        complete(player, session, now, HolyCraftServerConfig.STORE_INTENTIONS.get());
    }

    /** Completion with the intention-storage rule passed in, so tests can drive either setting. */
    public static void complete(ServerPlayer player, PrayerSession session, long now, boolean storeIntentions) {
        if (!available(player) || !session.belongsTo(player) || SESSIONS.get(player.getUUID()) != session
                || !session.isLastStep()
                || now < session.nextActionGameTime(HolyCraftServerConfig.MIN_STEP_INTERVAL_TICKS.get())
                || !session.claimCompletion()) return;
        SESSIONS.remove(player.getUUID(), session);
        // A rite is stamped before anything else: if the object is no longer there, the
        // prayer still completes and is still recorded as a prayer.
        session.blessingContext().ifPresent(context -> BlessingManager.applyOnCompletion(player, context, now));

        player.getCapability(FaithCapabilities.FAITH_PROFILE).ifPresent(profile -> {
            profile.recordPrayerCompletion(session.prayerId(), now);
            com.otectus.holycraft.faith.power.PowerManager.reward(player, profile, HolyCraftServerConfig.PRAYER_GRACE.get());
            if (storeIntentions) {
                session.intentionId().ifPresent(id -> profile.recordIntention(id, now));
            }
            PrayerCriteria.PRAYER_COMPLETED.trigger(player, session.prayerId(), profile.totalPrayersCompleted());
            HolyCraftNetwork.sendToPlayer(S2CFaithProfileSync.of(profile), player);
        });

        // Symbolic only, and off by default: the dispatcher itself refuses to do anything
        // unless the server opted in, and suppresses effects that come too close together.
        EffectProfiles.dispatch(player, session.definition().completion().effectProfile(), session.prayerId(), now);

        MinecraftForge.EVENT_BUS.post(new PrayerCompletedEvent(player, session.prayerId()));

        Component title = Component.translatable(session.definition().titleKey());
        player.displayClientMessage(Component.translatable("holycraft.prayer.finished", title), true);
        if (!SESSIONS.containsKey(player.getUUID())) {
            HolyCraftNetwork.sendToPlayer(S2CPrayerSessionSync.inactive(true), player);
        }
    }

    /** True when the id names an intention the loaded datapacks actually define. */
    private static boolean intentionKnown(ServerPlayer player, ResourceLocation intentionId) {
        return player.server.registryAccess()
                .registry(com.otectus.holycraft.registry.ModDataRegistries.INTENTIONS)
                .map(registry -> registry.get(intentionId) != null)
                .orElse(false);
    }

    private static void syncSession(ServerPlayer player, PrayerSession session, boolean completed) {
        int minInterval = HolyCraftServerConfig.MIN_STEP_INTERVAL_TICKS.get();
        HolyCraftNetwork.sendToPlayer(new S2CPrayerSessionSync(
                true,
                session.prayerId(),
                session.stepIndex(),
                session.definition().stepCount(),
                session.nextActionGameTime(minInterval),
                completed), player);
    }

    /** Called when a player logs out or dies: in-progress sessions are simply discarded. */
    public static void discard(UUID playerId) {
        PrayerSession session = SESSIONS.remove(playerId);
        if (session != null) session.cancel();
    }

    /** Periodic sweep that drops idle sessions (players who walked away mid-prayer). */
    public static void sweepIdleSessions(long now) {
        int timeout = HolyCraftServerConfig.SESSION_TIMEOUT_TICKS.get();
        Iterator<Map.Entry<UUID, PrayerSession>> it = SESSIONS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, PrayerSession> entry = it.next();
            if (now - entry.getValue().stepStartedGameTime() > timeout) {
                var server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
                var player = server == null ? null : server.getPlayerList().getPlayer(entry.getKey());
                entry.getValue().cancel();
                it.remove();
                if (player != null) {
                    HolyCraftNetwork.sendToPlayer(S2CPrayerSessionSync.inactive(false), player);
                    player.displayClientMessage(Component.translatable("holycraft.prayer.timed_out"), true);
                }
            }
        }
    }

    public static void clearAll() {
        SESSIONS.values().forEach(PrayerSession::cancel);
        SESSIONS.clear();
    }

    private static boolean available(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !player.hasDisconnected()
                && player.getCapability(FaithCapabilities.FAITH_PROFILE).isPresent();
    }

    private PrayerSessionManager() {
    }
}
