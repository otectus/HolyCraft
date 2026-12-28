package com.otectus.holycraft.gametest;

import com.mojang.authlib.GameProfile;
import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.config.HolyCraftServerConfig;
import com.otectus.holycraft.events.CommonEvents;
import com.otectus.holycraft.faith.player.FaithCapabilities;
import com.otectus.holycraft.faith.player.FaithProfile;
import com.otectus.holycraft.faith.player.ScriptureJournal;
import com.otectus.holycraft.faith.power.PowerManager;
import com.otectus.holycraft.faith.prayer.PrayerSessionManager;
import com.otectus.holycraft.faith.sacramental.HolyBibleItem;
import com.otectus.holycraft.faith.sacramental.blessing.BlessingRecord;
import com.otectus.holycraft.faith.scripture.ScriptureBookDefinition;
import com.otectus.holycraft.faith.scripture.ScriptureCanon;
import com.otectus.holycraft.faith.scripture.ScriptureCredit;
import com.otectus.holycraft.faith.scripture.ScriptureEndReason;
import com.otectus.holycraft.faith.scripture.ScriptureSession;
import com.otectus.holycraft.faith.scripture.ScriptureSessionManager;
import com.otectus.holycraft.registry.ModEffects;
import com.otectus.holycraft.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.OnDatapackSyncEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import javax.annotation.Nullable;
import java.util.List;
import java.util.UUID;

/**
 * Reading sessions on the dedicated test server with a real {@link ServerPlayer}; only outbound
 * transport is replaced. Heartbeats pass explicit game times, as the Mass tests do, so credit is
 * measured against known elapsed time without touching the world clock.
 */
@GameTestHolder(HolyCraft.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ScriptureGameTests {
    private static final String BATCH = "holycraft_scripture";
    private static final String LIGHT_BATCH = "holycraft_scripture_light";
    private static final ResourceLocation JOHN = id("jhn");
    private static final ResourceLocation OBADIAH = id("oba");
    private static final ResourceLocation JUDE = id("jud");
    private static final ResourceLocation RUTH = id("rut");
    private static final ResourceLocation PSALMS = id("psa");

    private static ResourceLocation id(String path) {
        return new ResourceLocation("holycraft", path);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new IllegalStateException(message);
    }

    /** Records the last action-bar message and the last chat line; sends nothing anywhere. */
    private static final class PacketSink extends Connection {
        @Nullable
        private Component lastOverlay;
        @Nullable
        private Component lastChat;

        private PacketSink() {
            super(PacketFlow.SERVERBOUND);
        }

        @Override
        public boolean isConnected() {
            return true;
        }

        @Override
        public void send(Packet<?> packet, @Nullable PacketSendListener callback) {
            if (packet instanceof ClientboundSystemChatPacket chat) {
                if (chat.overlay()) this.lastOverlay = chat.content();
                else this.lastChat = chat.content();
            }
            if (callback != null) callback.onSuccess();
        }

        String overlayKey() {
            return key(this.lastOverlay);
        }

        String chatKey() {
            return key(this.lastChat);
        }

        private static String key(@Nullable Component component) {
            return component != null && component.getContents() instanceof TranslatableContents contents ? contents.getKey() : "";
        }
    }

    private static final class Fixture implements AutoCloseable {
        private final boolean effects = HolyCraftServerConfig.ENABLE_SCRIPTURE_EFFECTS.get();
        private final double scale = HolyCraftServerConfig.SCRIPTURE_EFFECT_SCALE.get();
        private final int pace = HolyCraftServerConfig.READING_CHARS_PER_SECOND.get();
        private final int interval = HolyCraftServerConfig.SCRIPTURE_HEARTBEAT_MIN_INTERVAL_TICKS.get();
        private final int timeout = HolyCraftServerConfig.SCRIPTURE_SESSION_TIMEOUT_TICKS.get();
        private final int slack = HolyCraftServerConfig.PAGE_SLACK_TICKS.get();
        private final int fullRate = HolyCraftServerConfig.FULL_RATE_TICKS_PER_DAY.get();
        private final int maxEffect = HolyCraftServerConfig.MAX_SCRIPTURE_EFFECT_TICKS.get();
        private final int concurrent = HolyCraftServerConfig.MAX_CONCURRENT_SCRIPTURE_EFFECTS.get();
        private final double church = HolyCraftServerConfig.CHURCH_READING_BONUS.get();
        private final boolean light = HolyCraftServerConfig.SCRIPTURE_REQUIRES_LIGHT.get();
        private final int minimumLight = HolyCraftServerConfig.SCRIPTURE_MINIMUM_LIGHT.get();
        private final int chapterGrace = HolyCraftServerConfig.CHAPTER_GRACE.get();
        private final int chapterBonus = HolyCraftServerConfig.CHAPTER_BONUS_TICKS.get();
        private final boolean mana = HolyCraftServerConfig.ENABLE_MANA.get();
        private final int capacity = HolyCraftServerConfig.MANA_CAPACITY.get();
        private final int rewardInterval = HolyCraftServerConfig.MANA_REWARD_INTERVAL_TICKS.get();
        private final GameTestHelper helper;
        private final ServerPlayer player;
        private final FaithProfile profile;
        private final PacketSink packets = new PacketSink();

        private Fixture(GameTestHelper helper) {
            this(helper, new BlockPos(1, 1, 1));
        }

        private Fixture(GameTestHelper helper, BlockPos relative) {
            this.helper = helper;
            this.player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(),
                    new GameProfile(UUID.randomUUID(), "ScriptureReader"));
            new ServerGamePacketListenerImpl(this.player.server, this.packets, this.player);
            BlockPos pos = helper.absolutePos(relative);
            this.player.moveTo(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 0.5D);
            this.profile = this.player.getCapability(FaithCapabilities.FAITH_PROFILE).resolve().orElseThrow();
            // The designed defaults, set explicitly so a changed server config cannot move a result.
            HolyCraftServerConfig.ENABLE_SCRIPTURE_EFFECTS.set(true);
            HolyCraftServerConfig.SCRIPTURE_EFFECT_SCALE.set(1.0D);
            HolyCraftServerConfig.READING_CHARS_PER_SECOND.set(22);
            HolyCraftServerConfig.SCRIPTURE_HEARTBEAT_MIN_INTERVAL_TICKS.set(20);
            HolyCraftServerConfig.SCRIPTURE_SESSION_TIMEOUT_TICKS.set(200);
            HolyCraftServerConfig.PAGE_SLACK_TICKS.set(40);
            HolyCraftServerConfig.FULL_RATE_TICKS_PER_DAY.set(6000);
            HolyCraftServerConfig.MAX_SCRIPTURE_EFFECT_TICKS.set(24000);
            HolyCraftServerConfig.MAX_CONCURRENT_SCRIPTURE_EFFECTS.set(2);
            HolyCraftServerConfig.CHURCH_READING_BONUS.set(0.25D);
            // Daylight depends on the test world's clock; light is tested on its own, sealed.
            HolyCraftServerConfig.SCRIPTURE_REQUIRES_LIGHT.set(false);
            HolyCraftServerConfig.SCRIPTURE_MINIMUM_LIGHT.set(7);
            HolyCraftServerConfig.CHAPTER_GRACE.set(4);
            HolyCraftServerConfig.CHAPTER_BONUS_TICKS.set(600);
            HolyCraftServerConfig.ENABLE_MANA.set(true);
            HolyCraftServerConfig.MANA_CAPACITY.set(100);
            HolyCraftServerConfig.MANA_REWARD_INTERVAL_TICKS.set(1200);
            this.profile.mana().restore(0, 0, 0, 0);
            this.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.HOLY_BIBLE.get()));
        }

        private ScriptureSessionManager.OpenResult open(ResourceLocation book, int chapter) {
            return ScriptureSessionManager.open(this.player, InteractionHand.MAIN_HAND, book, chapter);
        }

        private ScriptureSession session() {
            return ScriptureSessionManager.session(this.player.getUUID())
                    .orElseThrow(() -> new IllegalStateException("No reading session is open"));
        }

        private ScriptureSessionManager.HeartbeatResult heartbeat(ResourceLocation book, int chapter, int first, int last, long now) {
            return ScriptureSessionManager.heartbeat(this.player, book, chapter, first, last, now);
        }

        private boolean reading() {
            return ScriptureSessionManager.hasSession(this.player.getUUID());
        }

        private ScriptureBookDefinition definition(ResourceLocation book) {
            return ScriptureCanon.of(this.helper.getLevel().registryAccess()).book(book).orElseThrow().definition();
        }

        /** Ticks the default pace needs for verses {@code first..last} of a chapter. */
        private long expected(ResourceLocation book, int chapter, int first, int last) {
            ScriptureBookDefinition.Chapter text = this.definition(book).chapters().get(chapter - 1);
            long chars = 0;
            for (int verse = first; verse <= last; verse++) chars += text.chars(verse);
            return chars * 20L / 22L;
        }

        @Override
        public void close() {
            ScriptureSessionManager.end(this.player, ScriptureEndReason.CLOSED);
            PrayerSessionManager.discard(this.player.getUUID());
            HolyCraftServerConfig.ENABLE_SCRIPTURE_EFFECTS.set(this.effects);
            HolyCraftServerConfig.SCRIPTURE_EFFECT_SCALE.set(this.scale);
            HolyCraftServerConfig.READING_CHARS_PER_SECOND.set(this.pace);
            HolyCraftServerConfig.SCRIPTURE_HEARTBEAT_MIN_INTERVAL_TICKS.set(this.interval);
            HolyCraftServerConfig.SCRIPTURE_SESSION_TIMEOUT_TICKS.set(this.timeout);
            HolyCraftServerConfig.PAGE_SLACK_TICKS.set(this.slack);
            HolyCraftServerConfig.FULL_RATE_TICKS_PER_DAY.set(this.fullRate);
            HolyCraftServerConfig.MAX_SCRIPTURE_EFFECT_TICKS.set(this.maxEffect);
            HolyCraftServerConfig.MAX_CONCURRENT_SCRIPTURE_EFFECTS.set(this.concurrent);
            HolyCraftServerConfig.CHURCH_READING_BONUS.set(this.church);
            HolyCraftServerConfig.SCRIPTURE_REQUIRES_LIGHT.set(this.light);
            HolyCraftServerConfig.SCRIPTURE_MINIMUM_LIGHT.set(this.minimumLight);
            HolyCraftServerConfig.CHAPTER_GRACE.set(this.chapterGrace);
            HolyCraftServerConfig.CHAPTER_BONUS_TICKS.set(this.chapterBonus);
            HolyCraftServerConfig.ENABLE_MANA.set(this.mana);
            HolyCraftServerConfig.MANA_CAPACITY.set(this.capacity);
            HolyCraftServerConfig.MANA_REWARD_INTERVAL_TICKS.set(this.rewardInterval);
            this.player.getAdvancements().stopListening();
            this.player.getTextFilter().leave();
            this.player.discard();
        }
    }

    @GameTest(batch = BATCH, template = "empty")
    public static void openRequiresHeldBible(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            f.player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            check(f.open(JOHN, 3) == ScriptureSessionManager.OpenResult.NEED_BIBLE, "An empty hand opened a reading");
            check(f.packets.overlayKey().equals("holycraft.scripture.need_bible"), "The refusal was not explained");
            check(!f.reading(), "A refused open left a session behind");
            f.player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(ModItems.HOLY_BIBLE.get()));
            check(f.open(JOHN, 3) == ScriptureSessionManager.OpenResult.NEED_BIBLE,
                    "A Bible in the other hand was accepted for the empty one");
            check(ScriptureSessionManager.open(f.player, InteractionHand.OFF_HAND, JOHN, 99)
                    == ScriptureSessionManager.OpenResult.UNKNOWN, "A chapter John does not have was opened");
            check(ScriptureSessionManager.open(f.player, InteractionHand.OFF_HAND, JOHN, 3)
                    == ScriptureSessionManager.OpenResult.OPENED, "The Bible in the named hand was refused");
            check(f.session().hand() == InteractionHand.OFF_HAND && f.session().chapter() == 3, "The session names the wrong place");
        }
        helper.succeed();
    }

    @GameTest(batch = BATCH, template = "empty")
    public static void openRefusedWhileBusy(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            check(PrayerSessionManager.start(f.player, id("morning_offering")) == PrayerSessionManager.StartResult.STARTED,
                    "The prayer fixture did not start");
            check(f.open(JOHN, 3) == ScriptureSessionManager.OpenResult.BUSY, "Reading opened in the middle of a prayer");
            check(f.packets.overlayKey().equals("holycraft.scripture.busy"), "The busy refusal was not explained");
            PrayerSessionManager.discard(f.player.getUUID());
            check(f.open(JOHN, 3) == ScriptureSessionManager.OpenResult.OPENED, "Reading did not open once the prayer ended");
            f.profile.mana().restore(80, 60, 0, 0);
            f.player.setHealth(8.0F);
            check(PowerManager.use(f.player, id("mend")) == 0, "A power was used in the middle of a reading");
            check(f.packets.chatKey().equals("holycraft.power.busy"), "The power refusal did not name the reading");
            check(f.profile.mana().grace() == 80 && f.player.getHealth() == 8.0F, "The refused power spent Grace or healed");
            check(PrayerSessionManager.start(f.player, id("morning_offering")) == PrayerSessionManager.StartResult.ALREADY_PRAYING,
                    "A prayer began in the middle of a reading");
        }
        helper.succeed();
    }

    @GameTest(batch = BATCH, template = "empty")
    public static void heartbeatCreditBoundedByElapsedAndExpected(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            check(f.open(JOHN, 3) == ScriptureSessionManager.OpenResult.OPENED, "John 3 did not open");
            long start = f.session().lastHeartbeatGameTime();
            long expected = f.expected(JOHN, 3, 16, 21);
            check(f.heartbeat(JOHN, 3, 16, 21, start + 10) == ScriptureSessionManager.HeartbeatResult.TOO_SOON,
                    "A heartbeat inside the minimum interval was credited");
            check(f.heartbeat(JOHN, 3, 16, 21, start + 30) == ScriptureSessionManager.HeartbeatResult.CREDITED, "Heartbeat refused");
            check(f.session().earnedTicks() == 30, "Skimming must earn exactly the 30 ticks spent, got " + f.session().earnedTicks());
            check(f.heartbeat(JOHN, 3, 16, 21, start + 30 + 100000) == ScriptureSessionManager.HeartbeatResult.CREDITED, "Heartbeat refused");
            check(f.session().earnedTicks() == Math.min(100030L, expected + 40L),
                    "Credit must stop at the text's expected time plus slack, got " + f.session().earnedTicks());
            check(f.profile.scriptureJournal().lifetimeTicks() == f.session().earnedTicks(), "The journal disagrees with the session");
        }
        helper.succeed();
    }

    @GameTest(batch = BATCH, template = "empty")
    public static void repeatedPageEarnsOnlySlack(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            check(f.open(JOHN, 3) == ScriptureSessionManager.OpenResult.OPENED, "John 3 did not open");
            long start = f.session().lastHeartbeatGameTime();
            long expected = f.expected(JOHN, 3, 16, 21);
            f.heartbeat(JOHN, 3, 16, 21, start + expected);
            long first = f.session().earnedTicks();
            check(first == expected, "The first look at the page should earn its reading time, got " + first);
            f.heartbeat(JOHN, 3, 16, 21, start + expected + 40);
            long second = f.session().earnedTicks();
            check(second - first <= 40, "A second heartbeat on the same page earned more than the slack: " + (second - first));
            f.heartbeat(JOHN, 3, 16, 21, start + expected + 80);
            check(f.session().earnedTicks() == second, "A third heartbeat on the same page earned time");
        }
        helper.succeed();
    }

    @GameTest(batch = BATCH, template = "empty")
    public static void movementEndsSession(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            check(f.open(JOHN, 3) == ScriptureSessionManager.OpenResult.OPENED, "John 3 did not open");
            long start = f.session().lastHeartbeatGameTime();
            f.player.moveTo(f.player.getX() + 2.0D, f.player.getY(), f.player.getZ());
            check(f.heartbeat(JOHN, 3, 16, 21, start + 40) == ScriptureSessionManager.HeartbeatResult.ENDED,
                    "Walking two blocks did not end the reading");
            check(!f.reading() && f.packets.overlayKey().equals("holycraft.scripture.ended.moved"), "The reading did not end as moved");
        }
        helper.succeed();
    }

    @GameTest(batch = BATCH, template = "empty")
    public static void damageEndsSession(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            check(f.open(JOHN, 3) == ScriptureSessionManager.OpenResult.OPENED, "John 3 did not open");
            check(f.player.hurt(f.player.damageSources().fellOutOfWorld(), 1.0F), "The damage fixture was not applied");
            check(!f.reading() && f.packets.overlayKey().equals("holycraft.scripture.ended.hurt"), "A blow did not end the reading as hurt");
        }
        helper.succeed();
    }

    /** The reader stands in a one-block column sealed with stone; light settles before the checks run. */
    @GameTest(batch = LIGHT_BATCH, template = "empty", timeoutTicks = 200)
    public static void darknessRefusesOpen(GameTestHelper helper) {
        for (BlockPos wall : List.of(new BlockPos(0, 0, 1), new BlockPos(2, 0, 1), new BlockPos(1, 0, 0), new BlockPos(1, 0, 2),
                new BlockPos(0, 1, 1), new BlockPos(2, 1, 1), new BlockPos(1, 1, 0), new BlockPos(1, 1, 2), new BlockPos(1, 2, 1))) {
            helper.setBlock(wall, Blocks.STONE);
        }
        BlockPos eyes = helper.absolutePos(new BlockPos(1, 1, 1));
        helper.succeedWhen(() -> {
            helper.assertTrue(helper.getLevel().getMaxLocalRawBrightness(eyes) < 7, "Light has not settled in the sealed column yet");
            try (Fixture f = new Fixture(helper, new BlockPos(1, 0, 1))) {
                HolyCraftServerConfig.SCRIPTURE_REQUIRES_LIGHT.set(true);
                check(f.open(JOHN, 3) == ScriptureSessionManager.OpenResult.TOO_DARK, "Reading opened in the dark");
                check(f.packets.overlayKey().equals("holycraft.scripture.too_dark"), "The darkness was not explained");
                HolyCraftServerConfig.SCRIPTURE_REQUIRES_LIGHT.set(false);
                check(f.open(JOHN, 3) == ScriptureSessionManager.OpenResult.OPENED, "With light not required, the dark refused reading");
            }
        });
    }

    @GameTest(batch = BATCH, template = "empty")
    public static void chapterCompletionRecordsOnceAndRewardsGrace(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            check(f.open(OBADIAH, 1) == ScriptureSessionManager.OpenResult.OPENED, "Obadiah did not open");
            long start = f.session().lastHeartbeatGameTime();
            int verses = f.definition(OBADIAH).verseCount(1);
            f.heartbeat(OBADIAH, 1, 1, verses, start + 20);
            ScriptureJournal journal = f.profile.scriptureJournal();
            check(journal.isChapterDone(OBADIAH, 1) && journal.chaptersDone(OBADIAH) == 1, "The chapter read through was not recorded");
            check(journal.isBookComplete(OBADIAH, 1), "Obadiah's only chapter did not complete the book");
            check(f.profile.mana().grace() == 4, "Chapter Grace was not awarded once, got " + f.profile.mana().grace());
            check(f.player.hasEffect(ModEffects.ZEAL.get()), "Obadiah's chapter bonus did not apply Zeal");
            // The reward gate is reopened so that only the once-a-day rule can refuse a repeat.
            f.profile.mana().restore(4, 0, 0, 0);
            ScriptureSessionManager.close(f.player, InteractionHand.MAIN_HAND, OBADIAH, 1, 1);
            check(f.open(OBADIAH, 1) == ScriptureSessionManager.OpenResult.OPENED, "Obadiah did not reopen");
            f.heartbeat(OBADIAH, 1, 1, verses, f.session().lastHeartbeatGameTime() + 20);
            check(journal.chaptersDone(OBADIAH) == 1, "A repeat the same day marked the chapter again");
            check(f.profile.mana().grace() == 4, "A repeat the same day awarded Grace again");
        }
        helper.succeed();
    }

    @GameTest(batch = BATCH, template = "empty")
    public static void capsAndConcurrencyHold(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            HolyCraftServerConfig.MAX_SCRIPTURE_EFFECT_TICKS.set(2000);
            check(f.open(JUDE, 1) == ScriptureSessionManager.OpenResult.OPENED, "Jude did not open");
            f.heartbeat(JUDE, 1, 1, f.definition(JUDE).verseCount(1), f.session().lastHeartbeatGameTime() + 100000);
            MobEffectInstance vigilance = f.player.getEffect(ModEffects.VIGILANCE.get());
            check(vigilance != null && vigilance.getDuration() == 2000 && vigilance.getAmplifier() == 0,
                    "Vigilance must stop at the lower of the book's and the server's cap, at amplifier 0");
            ScriptureSessionManager.close(f.player, InteractionHand.MAIN_HAND, JUDE, 1, 1);
            HolyCraftServerConfig.MAX_SCRIPTURE_EFFECT_TICKS.set(24000);
            f.player.removeAllEffects();
            f.player.addEffect(new MobEffectInstance(ModEffects.STEADFASTNESS.get(), 1000, 0));
            f.player.addEffect(new MobEffectInstance(ModEffects.ZEAL.get(), 5000, 0));
            check(f.open(RUTH, 1) == ScriptureSessionManager.OpenResult.OPENED, "Ruth did not open");
            f.heartbeat(RUTH, 1, 1, 5, f.session().lastHeartbeatGameTime() + 400);
            check(f.player.hasEffect(ModEffects.CONSOLATION.get()), "Ruth did not grant Consolation");
            check(!f.player.hasEffect(ModEffects.STEADFASTNESS.get()), "The reading effect with least time left was not replaced");
            check(f.player.hasEffect(ModEffects.ZEAL.get()), "A reading effect with more time left was removed");
        }
        helper.succeed();
    }

    @GameTest(batch = BATCH, template = "empty")
    public static void dailyTierResetsByDayStamp(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            check(f.open(PSALMS, 119) == ScriptureSessionManager.OpenResult.OPENED, "Psalm 119 did not open");
            long now = f.session().lastHeartbeatGameTime() + 100000;
            f.heartbeat(PSALMS, 119, 1, 176, now);
            ScriptureJournal journal = f.profile.scriptureJournal();
            ScriptureCredit.Settings settings = ScriptureSessionManager.settings();
            long today = journal.todayTicks(PSALMS, now);
            check(today >= 6000 && ScriptureCredit.tier(today, settings) == ScriptureCredit.HALF,
                    "Psalm 119 read at length should drop the book to half rate, today " + today);
            long nextDay = (now / 24000L + 1) * 24000L + 10L;
            check(journal.todayTicks(PSALMS, nextDay) == 0 && ScriptureCredit.tier(0, settings) == ScriptureCredit.FULL,
                    "A new game day did not reset today's reading");
            check(journal.lifetimeTicks() == today, "Lifetime reading changed with the day");
        }
        helper.succeed();
    }

    @GameTest(batch = BATCH, template = "empty")
    public static void deathClearsEffectKeepsJournal(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            check(f.open(JOHN, 3) == ScriptureSessionManager.OpenResult.OPENED, "John 3 did not open");
            f.heartbeat(JOHN, 3, 16, 21, f.session().lastHeartbeatGameTime() + 600);
            check(f.player.hasEffect(ModEffects.ABUNDANT_LIFE.get()), "John did not grant Abundant Life");
            long lifetime = f.profile.scriptureJournal().lifetimeTicks();
            check(lifetime > 0, "Nothing was recorded before death");
            f.player.kill();
            check(!f.player.isAlive() && !f.reading(), "Death did not end the reading");
            ServerPlayer respawned = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(),
                    new GameProfile(f.player.getUUID(), "ScriptureReader"));
            try {
                FaithProfile copied = respawned.getCapability(FaithCapabilities.FAITH_PROFILE).resolve().orElseThrow();
                copied.copyFrom(f.profile);
                check(respawned.getActiveEffects().isEmpty(), "A reading effect survived death");
                check(copied.scriptureJournal().lifetimeTicks() == lifetime, "The journal did not survive death");
            } finally {
                respawned.discard();
            }
        }
        helper.succeed();
    }

    @GameTest(batch = BATCH, template = "empty")
    public static void ribbonWrittenOnClose(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            check(f.open(JOHN, 3) == ScriptureSessionManager.OpenResult.OPENED, "John 3 did not open");
            f.heartbeat(JOHN, 3, 16, 21, f.session().lastHeartbeatGameTime() + 40);
            ScriptureSessionManager.close(f.player, InteractionHand.MAIN_HAND, JOHN, 3, 16);
            check(!f.reading(), "Close did not end the reading");
            check(HolyBibleItem.ribbon(f.player.getMainHandItem()).equals(java.util.Optional.of(new HolyBibleItem.Ribbon(JOHN, 3, 16))),
                    "The ribbon was not laid at John 3:16");
            CompoundTag ribbon = f.player.getMainHandItem().getOrCreateTag().getCompound(HolyBibleItem.RIBBON_TAG);
            check(ribbon.getString("Book").equals("holycraft:jhn") && ribbon.getInt("Chapter") == 3 && ribbon.getInt("Verse") == 16,
                    "The ribbon NBT does not hold book, chapter and verse");
            ScriptureSessionManager.close(f.player, InteractionHand.MAIN_HAND, JOHN, 99, 200);
            check(HolyBibleItem.ribbon(f.player.getMainHandItem()).equals(java.util.Optional.of(new HolyBibleItem.Ribbon(JOHN, 21, 25))),
                    "A ribbon past the end was not clamped to John 21:25");
        }
        helper.succeed();
    }

    @GameTest(batch = BATCH, template = "empty")
    public static void profileSchema9RoundTrip(GameTestHelper helper) {
        FaithProfile profile = new FaithProfile();
        profile.scriptureJournal().addReadTicks(JOHN, 1234, 100);
        profile.scriptureJournal().markChapterComplete(JOHN, 3, 100);
        CompoundTag saved = profile.serializeNBT();
        check(saved.getInt("SchemaVersion") == 9 && saved.contains("ScriptureJournal"), "The profile was not written at schema 9");
        FaithProfile reloaded = new FaithProfile();
        reloaded.deserializeNBT(saved);
        check(reloaded.scriptureJournal().isChapterDone(JOHN, 3) && reloaded.scriptureJournal().lifetimeTicks() == 1234,
                "The journal did not survive a round trip");
        CompoundTag legacy = saved.copy();
        legacy.remove("ScriptureJournal");
        legacy.putInt("SchemaVersion", 8);
        FaithProfile upgraded = new FaithProfile();
        upgraded.deserializeNBT(legacy);
        check(upgraded.scriptureJournal().isEmpty(), "A schema 8 profile did not load with an empty journal");
        check(upgraded.schemaVersion() == 9 && upgraded.serializeNBT().getInt("SchemaVersion") == 9,
                "A schema 8 profile was not written back as schema 9");
        helper.succeed();
    }

    @GameTest(batch = BATCH, template = "empty")
    public static void scriptureEffectsDisabledStillTracksReading(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            HolyCraftServerConfig.ENABLE_SCRIPTURE_EFFECTS.set(false);
            check(f.open(OBADIAH, 1) == ScriptureSessionManager.OpenResult.OPENED, "Obadiah did not open");
            f.heartbeat(OBADIAH, 1, 1, f.definition(OBADIAH).verseCount(1), f.session().lastHeartbeatGameTime() + 600);
            check(f.profile.scriptureJournal().lifetimeTicks() == 600, "Reading was not recorded with effects off");
            check(f.profile.scriptureJournal().isChapterDone(OBADIAH, 1), "Completion was not recorded with effects off");
            check(!f.player.hasEffect(ModEffects.ZEAL.get()) && f.player.getActiveEffects().isEmpty(),
                    "An effect was applied with reading effects switched off");
        }
        helper.succeed();
    }

    @GameTest(batch = BATCH, template = "empty")
    public static void fakePlayerRejected(GameTestHelper helper) {
        FakePlayer fake = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "ScriptureFake"));
        fake.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.HOLY_BIBLE.get()));
        check(ScriptureSessionManager.open(fake, InteractionHand.MAIN_HAND, JOHN, 3) == ScriptureSessionManager.OpenResult.UNAVAILABLE,
                "A FakePlayer opened a reading");
        check(!ScriptureSessionManager.hasSession(fake.getUUID()), "A FakePlayer holds a session");
        helper.succeed();
    }

    @GameTest(batch = BATCH, template = "empty")
    public static void idleSweepEndsStaleSession(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            check(f.open(JOHN, 3) == ScriptureSessionManager.OpenResult.OPENED, "John 3 did not open");
            long start = f.session().lastHeartbeatGameTime();
            ScriptureSessionManager.sweepIdle(start + 200, List.of(f.player));
            check(f.reading(), "A reading inside its timeout was swept");
            ScriptureSessionManager.sweepIdle(start + 201, List.of(f.player));
            check(!f.reading() && f.packets.overlayKey().equals("holycraft.scripture.ended.timeout"),
                    "A stale reading was not ended as a timeout");
        }
        helper.succeed();
    }

    @GameTest(batch = BATCH, template = "empty")
    public static void logoutAndReloadEndSession(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            check(f.open(JOHN, 3) == ScriptureSessionManager.OpenResult.OPENED, "John 3 did not open");
            f.heartbeat(JOHN, 3, 16, 21, f.session().lastHeartbeatGameTime() + 40);
            CommonEvents.onPlayerLoggedOut(new PlayerEvent.PlayerLoggedOutEvent(f.player));
            check(!f.reading(), "Logout did not end the reading");
            check(HolyBibleItem.ribbon(f.player.getMainHandItem()).equals(java.util.Optional.of(new HolyBibleItem.Ribbon(JOHN, 3, 16))),
                    "Logout did not keep the place in the ribbon");
            check(f.open(JOHN, 3) == ScriptureSessionManager.OpenResult.OPENED, "John 3 did not reopen");
            // A login sync for one player is not a reload and interrupts nothing.
            CommonEvents.onDatapackSync(new OnDatapackSyncEvent(helper.getLevel().getServer().getPlayerList(), f.player));
            check(f.reading(), "A single player's login sync ended the reading");
            // The global reload hook runs this for every player on the server's list.
            CommonEvents.endParticipationForReload(List.of(f.player));
            check(!f.reading() && f.packets.overlayKey().equals("holycraft.scripture.ended.reload"), "A reload did not end the reading");
        }
        helper.succeed();
    }

    @GameTest(batch = BATCH, template = "empty")
    public static void fellowshipDiscountsMendAndWard(GameTestHelper helper) {
        try (Fixture f = new Fixture(helper)) {
            f.player.addEffect(new MobEffectInstance(ModEffects.FELLOWSHIP.get(), 1200, 0));
            f.profile.mana().restore(80, 60, 0, 0);
            f.player.setHealth(8.0F);
            check(PowerManager.use(f.player, id("mend")) == 1, "Mend failed with Fellowship");
            check(f.profile.mana().grace() == 70, "Fellowship should take Mend from 12 to 10 Grace, left " + f.profile.mana().grace());
            ItemStack bible = f.player.getMainHandItem();
            BlessingRecord.write(bible, new BlessingRecord(1, id("blessing_of_objects"), "test", f.player.getUUID(),
                    f.player.getGameProfile().getName(), f.player.server.overworld().getGameTime(),
                    f.player.level().dimension().location().toString()));
            f.profile.mana().restore(80, 60, 0, 0);
            check(PowerManager.use(f.player, id("ward")) == 1, "Ward failed with a blessed Bible as its focus");
            check(f.profile.mana().grace() == 64, "Fellowship should take Ward from 18 to 16 Grace, left " + f.profile.mana().grace());
            f.player.removeEffect(ModEffects.FELLOWSHIP.get());
            f.player.removeEffect(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE);
            f.profile.mana().restore(80, 60, 0, 0);
            check(PowerManager.use(f.player, id("ward")) == 1 && f.profile.mana().grace() == 62,
                    "Without Fellowship Ward must cost its full 18 Grace");
        }
        helper.succeed();
    }
}
