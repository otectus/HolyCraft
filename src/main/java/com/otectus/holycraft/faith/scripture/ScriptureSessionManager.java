package com.otectus.holycraft.faith.scripture;

import com.otectus.holycraft.church.ChurchRegistry;
import com.otectus.holycraft.church.ChurchStructureStatus;
import com.otectus.holycraft.config.HolyCraftServerConfig;
import com.otectus.holycraft.faith.advancement.PrayerCriteria;
import com.otectus.holycraft.faith.player.FaithCapabilities;
import com.otectus.holycraft.faith.player.FaithProfile;
import com.otectus.holycraft.faith.player.ScriptureJournal;
import com.otectus.holycraft.faith.power.PowerManager;
import com.otectus.holycraft.faith.prayer.PrayerSessionManager;
import com.otectus.holycraft.faith.rite.RiteSessionManager;
import com.otectus.holycraft.faith.rosary.RosarySessionManager;
import com.otectus.holycraft.faith.sacramental.HolyBibleItem;
import com.otectus.holycraft.faith.sacramental.blessing.BlessingRecord;
import com.otectus.holycraft.liturgy.mass.MassSessionManager;
import com.otectus.holycraft.network.HolyCraftNetwork;
import com.otectus.holycraft.network.s2c.S2CFaithProfileSync;
import com.otectus.holycraft.network.s2c.S2CScriptureSessionSync;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Server-authoritative reading sessions, shaped like {@code RosarySessionManager}. Clients send
 * intent only: a chapter opened, the verses on the page, the Bible closed. Time, light,
 * movement, the held Bible and the credit are all decided here.
 */
public final class ScriptureSessionManager {
    private static final Map<UUID, ScriptureSession> SESSIONS = new HashMap<>();
    private static final double MAX_MOVEMENT = 1.5D;

    public enum OpenResult { OPENED, SWITCHED, UNAVAILABLE, BUSY, NEED_BIBLE, UNKNOWN, TOO_DARK }

    public enum HeartbeatResult { CREDITED, TOO_SOON, NO_SESSION, MISMATCH, ENDED }

    public static Optional<ScriptureSession> session(UUID playerId) {
        return Optional.ofNullable(SESSIONS.get(playerId));
    }

    public static boolean hasSession(UUID playerId) {
        return SESSIONS.containsKey(playerId);
    }

    /**
     * Opens a reading at a chapter, or moves an open reading in the same hand to it. Refused
     * when the player cannot read now; the reason is said and sent to the reading screen.
     */
    public static OpenResult open(ServerPlayer player, InteractionHand hand, ResourceLocation book, int chapter) {
        if (!available(player)) return refuse(player, OpenResult.UNAVAILABLE, "holycraft.devotion.unavailable");
        if (busyElsewhere(player.getUUID())) return refuse(player, OpenResult.BUSY, "holycraft.scripture.busy");
        ItemStack held = player.getItemInHand(hand);
        if (!(held.getItem() instanceof HolyBibleItem)) return refuse(player, OpenResult.NEED_BIBLE, "holycraft.scripture.need_bible");
        ScriptureBookDefinition definition = ScriptureCanon.of(player.server.registryAccess()).book(book)
                .map(ScriptureCanon.Book::definition).orElse(null);
        if (definition == null || definition.verseCount(chapter) == 0)
            return refuse(player, OpenResult.UNKNOWN, "holycraft.scripture.unknown");
        if (tooDark(player)) return refuse(player, OpenResult.TOO_DARK, "holycraft.scripture.too_dark");

        ScriptureSession existing = SESSIONS.get(player.getUUID());
        if (existing != null && existing.isOwner(player) && existing.belongsTo(player) && existing.hand() == hand) {
            existing.show(book, chapter);
            sync(player, existing);
            return OpenResult.SWITCHED;
        }
        if (existing != null) end(player, ScriptureEndReason.CLOSED);
        ScriptureSession session = new ScriptureSession(player, hand, BlessingRecord.isBlessed(held), book, chapter, now(player));
        SESSIONS.put(player.getUUID(), session);
        sync(player, session);
        return OpenResult.OPENED;
    }

    /** Credits the verses on the reader's page; see {@link ScriptureCredit} for the rules. */
    public static HeartbeatResult heartbeat(ServerPlayer player, ResourceLocation book, int chapter, int firstVerse, int lastVerse) {
        return heartbeat(player, book, chapter, firstVerse, lastVerse, now(player));
    }

    /** A heartbeat at an explicit overworld game time, so tests can drive the clock. */
    public static HeartbeatResult heartbeat(ServerPlayer player, ResourceLocation book, int chapter, int firstVerse,
                                            int lastVerse, long now) {
        ScriptureSession session = SESSIONS.get(player.getUUID());
        if (session == null || !session.isOwner(player)) return HeartbeatResult.NO_SESSION;
        if (!available(player)) {
            end(player, ScriptureEndReason.UNAVAILABLE);
            return HeartbeatResult.ENDED;
        }
        if (!session.belongsTo(player)) {
            end(player, ScriptureEndReason.DIMENSION);
            return HeartbeatResult.ENDED;
        }
        // A heartbeat for the page before a chapter change is stale, not a claim.
        if (!book.equals(session.book()) || chapter != session.chapter()) return HeartbeatResult.MISMATCH;
        long elapsed = now - session.lastHeartbeatGameTime();
        ScriptureCredit.Settings settings = settings();
        if (ScriptureCredit.tooSoon(elapsed, settings)) return HeartbeatResult.TOO_SOON;
        ScriptureEndReason broken = interruption(player, session);
        if (broken != null) {
            end(player, broken);
            return HeartbeatResult.ENDED;
        }
        ScriptureBookDefinition definition = ScriptureCanon.of(player.server.registryAccess()).book(book)
                .map(ScriptureCanon.Book::definition).orElse(null);
        if (definition == null || chapter > definition.chapterCount()) {
            end(player, ScriptureEndReason.RELOAD);
            return HeartbeatResult.ENDED;
        }
        ScriptureBookDefinition.Chapter text = definition.chapters().get(chapter - 1);
        int first = Math.max(1, Math.min(firstVerse, text.verseCount()));
        int last = Math.max(first, Math.min(lastVerse, text.verseCount()));
        ScriptureCredit.Reading reading = ScriptureCredit.read(settings, text, session.credited(book, chapter),
                first, last, elapsed, session.allowance());
        session.heartbeat(now, player.position(), first, reading.earnedTicks(), reading.allowance());
        record(player, session, definition, text, reading.earnedTicks(), now, settings);
        sync(player, session, now);
        return HeartbeatResult.CREDITED;
    }

    /**
     * Writes the reading into the journal and turns it into effect time: the rate for today's
     * tier, the server scale and the church bonus, up to the cap. A chapter read through for the
     * first time today adds its bonus, Grace through the shared reward gate, and its advancement.
     */
    private static void record(ServerPlayer player, ScriptureSession session, ScriptureBookDefinition definition,
                               ScriptureBookDefinition.Chapter text, long earned, long now, ScriptureCredit.Settings settings) {
        FaithProfile profile = player.getCapability(FaithCapabilities.FAITH_PROFILE).orElse(null);
        if (profile == null) return;
        ScriptureJournal journal = profile.scriptureJournal();
        ScriptureCanon canon = ScriptureCanon.of(player.server.registryAccess());
        ResourceLocation book = session.book();
        int chapter = session.chapter();
        int tier = ScriptureCredit.tier(journal.todayTicks(book, now), settings);
        Optional<ScriptureBookDefinition.ReadingEffect> reading = definition.readingEffect();
        MobEffect effect = effect(definition);
        int cap = reading.map(found -> ScriptureCredit.cap(found, settings)).orElse(0);
        if (effect != null && earned > 0) {
            boolean inChurch = ChurchRegistry.siteAt(player.serverLevel(), player.blockPosition())
                    .map(site -> site.structureStatus() == ChurchStructureStatus.VALID).orElse(false);
            extend(player, effect, ScriptureCredit.bonusTicks(earned, reading.get().rate(), tier, inChurch, settings), cap, canon);
        }
        journal.addReadTicks(book, earned, now);

        if (!ScriptureCredit.chapterComplete(text, session.credited(book, chapter)) || journal.isChapterDoneToday(book, chapter, now))
            return;
        journal.markChapterComplete(book, chapter, now);
        if (effect != null) extend(player, effect, (long) (settings.chapterBonusTicks() * settings.effectScale()), cap, canon);
        PowerManager.reward(player, profile, HolyCraftServerConfig.CHAPTER_GRACE.get());
        PrayerCriteria.SCRIPTURE_READ.trigger(player, book, journal.chaptersDone(book), journal.totalChaptersDone(),
                journal.isBookComplete(book, definition.chapterCount()), journal.booksComplete(canon));
        MinecraftForge.EVENT_BUS.post(new ScriptureChapterReadEvent(player, book, chapter));
        player.displayClientMessage(Component.translatable("holycraft.scripture.chapter_complete",
                Component.translatable(definition.chapterHeaderKey()), chapter), true);
        HolyCraftNetwork.sendToPlayer(S2CFaithProfileSync.of(profile), player);
    }

    /** The book's effect when effects are on and it is a registered mob effect; otherwise null. */
    private static MobEffect effect(ScriptureBookDefinition definition) {
        if (!HolyCraftServerConfig.ENABLE_SCRIPTURE_EFFECTS.get() || definition.readingEffect().isEmpty()) return null;
        ResourceLocation id = definition.readingEffect().get().effect();
        return ForgeRegistries.MOB_EFFECTS.containsKey(id) ? ForgeRegistries.MOB_EFFECTS.getValue(id) : null;
    }

    /**
     * Extends a reading effect up to its cap, self-only and never above amplifier 0. A new
     * effect first makes room: past the concurrency cap, the reading effect with the least time
     * left goes, which can include Luck obtained elsewhere.
     */
    private static void extend(ServerPlayer player, MobEffect effect, long bonus, int cap, ScriptureCanon canon) {
        if (bonus <= 0 || cap <= 0) return;
        MobEffectInstance current = player.getEffect(effect);
        if (current != null && current.isInfiniteDuration()) return;
        int remaining = current == null ? 0 : current.getDuration();
        int duration = ScriptureCredit.extend(remaining, bonus, cap);
        if (duration <= remaining) return;
        if (current == null) makeRoom(player, canon);
        player.addEffect(new MobEffectInstance(effect, duration, 0, false, true, true));
    }

    private static void makeRoom(ServerPlayer player, ScriptureCanon canon) {
        int maximum = HolyCraftServerConfig.MAX_CONCURRENT_SCRIPTURE_EFFECTS.get();
        List<MobEffectInstance> reading = new ArrayList<>();
        for (MobEffectInstance instance : player.getActiveEffects()) {
            if (canon.readingEffectIds().contains(ForgeRegistries.MOB_EFFECTS.getKey(instance.getEffect()))) reading.add(instance);
        }
        reading.sort(Comparator.comparingInt(instance -> instance.isInfiniteDuration() ? Integer.MAX_VALUE : instance.getDuration()));
        for (int index = 0; index <= reading.size() - maximum; index++) player.removeEffect(reading.get(index).getEffect());
    }

    /**
     * Ends the reading where the reader closed it and lays the ribbon in the Bible in that hand.
     * A ribbon is written even when no session is open, as after the glossary or an idle timeout.
     */
    public static void close(ServerPlayer player, InteractionHand hand, ResourceLocation book, int chapter, int verse) {
        ScriptureSession session = SESSIONS.get(player.getUUID());
        if (session != null && session.isOwner(player)) {
            SESSIONS.remove(player.getUUID(), session);
            session.end();
        }
        if (available(player)) writeRibbon(player, hand, book, chapter, verse);
        HolyCraftNetwork.sendToPlayer(S2CScriptureSessionSync.inactive(Optional.empty()), player);
    }

    /** Ends a reading that was interrupted, keeping the place in the ribbon and saying why. */
    public static void end(ServerPlayer player, ScriptureEndReason reason) {
        ScriptureSession session = SESSIONS.get(player.getUUID());
        if (session == null || !session.isOwner(player)) return;
        SESSIONS.remove(player.getUUID(), session);
        session.end();
        if (session.lastVerse() > 0) writeRibbon(player, session.hand(), session.book(), session.chapter(), session.lastVerse());
        if (player.hasDisconnected() || reason == ScriptureEndReason.LEFT) return;
        Component message = Component.translatable(reason.messageKey());
        player.displayClientMessage(message, true);
        HolyCraftNetwork.sendToPlayer(S2CScriptureSessionSync.inactive(Optional.of(reason.messageKey())), player);
    }

    /** Idle sweep: a reading that has sent no heartbeat within the timeout has been put down. */
    public static void sweepIdle(long now, Iterable<ServerPlayer> players) {
        long timeout = HolyCraftServerConfig.SCRIPTURE_SESSION_TIMEOUT_TICKS.get();
        List<ServerPlayer> idle = new ArrayList<>();
        for (ServerPlayer player : players) {
            ScriptureSession session = SESSIONS.get(player.getUUID());
            if (session != null && now - session.lastHeartbeatGameTime() > timeout) idle.add(player);
        }
        idle.forEach(player -> end(player, ScriptureEndReason.TIMEOUT));
    }

    /** Ends every reading of these players, writing each ribbon first. */
    public static void endAll(Iterable<ServerPlayer> players, ScriptureEndReason reason) {
        List<ServerPlayer> reading = new ArrayList<>();
        for (ServerPlayer player : players) if (SESSIONS.containsKey(player.getUUID())) reading.add(player);
        reading.forEach(player -> end(player, reason));
    }

    public static void clearAll() {
        SESSIONS.values().forEach(ScriptureSession::end);
        SESSIONS.clear();
    }

    /** The first rule a heartbeat breaks, checked in the order a reader would notice them. */
    private static ScriptureEndReason interruption(ServerPlayer player, ScriptureSession session) {
        if (!(player.getItemInHand(session.hand()).getItem() instanceof HolyBibleItem)) return ScriptureEndReason.DROPPED;
        if (tooDark(player)) return ScriptureEndReason.DARK;
        // Reading in a boat or a minecart is allowed; walking off is not.
        if (!player.isPassenger() && player.position().distanceTo(session.lastHeartbeatPosition()) > MAX_MOVEMENT)
            return ScriptureEndReason.MOVED;
        return null;
    }

    /** Lays the ribbon in the Bible in {@code hand}, clamped to a chapter and verse the book has. */
    private static void writeRibbon(ServerPlayer player, InteractionHand hand, ResourceLocation book, int chapter, int verse) {
        ItemStack held = player.getItemInHand(hand);
        if (!(held.getItem() instanceof HolyBibleItem)) return;
        ScriptureBookDefinition definition = ScriptureCanon.of(player.server.registryAccess()).book(book)
                .map(ScriptureCanon.Book::definition).orElse(null);
        if (definition == null) return;
        int clampedChapter = Math.max(1, Math.min(chapter, definition.chapterCount()));
        int verses = definition.verseCount(clampedChapter);
        int clampedVerse = verses == 0 ? 0 : Math.max(1, Math.min(verse, verses));
        HolyBibleItem.setRibbon(held, new HolyBibleItem.Ribbon(book, clampedChapter, clampedVerse));
    }

    private static OpenResult refuse(ServerPlayer player, OpenResult result, String key) {
        player.displayClientMessage(Component.translatable(key), true);
        HolyCraftNetwork.sendToPlayer(S2CScriptureSessionSync.inactive(Optional.of(key)), player);
        return result;
    }

    private static void sync(ServerPlayer player, ScriptureSession session) {
        sync(player, session, now(player));
    }

    /** Tells the reader where the session stands: today's tier on this book and its effect's time left. */
    private static void sync(ServerPlayer player, ScriptureSession session, long now) {
        ScriptureBookDefinition definition = ScriptureCanon.of(player.server.registryAccess()).book(session.book())
                .map(ScriptureCanon.Book::definition).orElse(null);
        long today = player.getCapability(FaithCapabilities.FAITH_PROFILE)
                .map(profile -> profile.scriptureJournal().todayTicks(session.book(), now)).orElse(0L);
        MobEffect effect = definition == null ? null : effect(definition);
        MobEffectInstance active = effect == null ? null : player.getEffect(effect);
        int remaining = active == null ? 0 : active.isInfiniteDuration() ? S2CScriptureSessionSync.MAX_REMAINING : active.getDuration();
        HolyCraftNetwork.sendToPlayer(new S2CScriptureSessionSync(true, session.book(), session.chapter(),
                session.earnedTicks(), ScriptureCredit.tier(today, settings()),
                effect == null ? Optional.empty() : Optional.ofNullable(ForgeRegistries.MOB_EFFECTS.getKey(effect)),
                remaining, Optional.empty()), player);
    }

    /** The credit rules as the server is currently configured. */
    public static ScriptureCredit.Settings settings() {
        return new ScriptureCredit.Settings(
                HolyCraftServerConfig.READING_CHARS_PER_SECOND.get(),
                HolyCraftServerConfig.SCRIPTURE_HEARTBEAT_MIN_INTERVAL_TICKS.get(),
                HolyCraftServerConfig.PAGE_SLACK_TICKS.get(),
                HolyCraftServerConfig.FULL_RATE_TICKS_PER_DAY.get(),
                HolyCraftServerConfig.SCRIPTURE_EFFECT_SCALE.get(),
                HolyCraftServerConfig.CHURCH_READING_BONUS.get(),
                HolyCraftServerConfig.MAX_SCRIPTURE_EFFECT_TICKS.get(),
                HolyCraftServerConfig.CHAPTER_BONUS_TICKS.get());
    }

    private static boolean tooDark(ServerPlayer player) {
        return HolyCraftServerConfig.SCRIPTURE_REQUIRES_LIGHT.get()
                && player.level().getMaxLocalRawBrightness(BlockPos.containing(player.getEyePosition()))
                < HolyCraftServerConfig.SCRIPTURE_MINIMUM_LIGHT.get();
    }

    private static boolean busyElsewhere(UUID id) {
        return RiteSessionManager.hasSession(id) || MassSessionManager.hasSession(id)
                || PrayerSessionManager.hasSession(id) || RosarySessionManager.hasSession(id);
    }

    private static long now(ServerPlayer player) {
        return player.server.overworld().getGameTime();
    }

    private static boolean available(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator() && !player.hasDisconnected() && !(player instanceof FakePlayer)
                && player.getCapability(FaithCapabilities.FAITH_PROFILE).isPresent();
    }

    private ScriptureSessionManager() {
    }
}
