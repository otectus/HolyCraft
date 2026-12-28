package com.otectus.holycraft.gametest;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import com.mojang.serialization.JsonOps;
import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.church.ChurchDerivedStatus;
import com.otectus.holycraft.church.ChurchRegistry;
import com.otectus.holycraft.church.ChurchSite;
import com.otectus.holycraft.church.ChurchStructureStatus;
import com.otectus.holycraft.church.ChurchTags;
import com.otectus.holycraft.church.DedicationRecord;
import com.otectus.holycraft.church.HolyCraftWorldData;
import com.otectus.holycraft.command.HolyCraftCommands;
import com.otectus.holycraft.config.HolyCraftServerConfig;
import com.otectus.holycraft.faith.charity.CharitableActionEvent;
import com.otectus.holycraft.faith.charity.CharityActionIds;
import com.otectus.holycraft.faith.charity.CharityActions;
import com.otectus.holycraft.faith.effect.EffectProfiles;
import com.otectus.holycraft.faith.player.CharityJournal;
import com.otectus.holycraft.faith.player.FaithCapabilities;
import com.otectus.holycraft.faith.player.FaithProfile;
import com.otectus.holycraft.faith.player.PrayerRecord;
import com.otectus.holycraft.faith.player.RosaryBookmark;
import com.otectus.holycraft.faith.authority.RiteAuthority;
import com.otectus.holycraft.faith.authority.AuthorityScope;
import com.otectus.holycraft.faith.authority.ClergyRiteAuthority;
import com.otectus.holycraft.faith.authority.ConfigRiteAuthority;
import com.otectus.holycraft.faith.clergy.ClergyRoleDefinition;
import com.otectus.holycraft.faith.clergy.ClergyRoles;
import com.otectus.holycraft.faith.clergy.npc.ClergyNpcEntity;
import com.otectus.holycraft.faith.clergy.VocationEvent;
import com.otectus.holycraft.faith.rite.RiteClientAction;
import com.otectus.holycraft.faith.rite.RiteDefinition;
import com.otectus.holycraft.faith.rite.RiteSession;
import com.otectus.holycraft.faith.rite.RiteSessionManager;
import com.otectus.holycraft.faith.rite.RiteStep;
import com.otectus.holycraft.faith.sacrament.BaptismalFontBlock;
import com.otectus.holycraft.faith.sacrament.SacramentRecord;
import com.otectus.holycraft.faith.prayer.PrayerDefinition;
import com.otectus.holycraft.faith.prayer.PrayerSession;
import com.otectus.holycraft.faith.prayer.PrayerSessionManager;
import com.otectus.holycraft.faith.rosary.BeadSequence;
import com.otectus.holycraft.faith.rosary.RosaryDefinition;
import com.otectus.holycraft.faith.rosary.RosarySession;
import com.otectus.holycraft.faith.rosary.RosarySessionManager;
import com.otectus.holycraft.liturgy.AltarBlockEntity;
import com.otectus.holycraft.liturgy.mass.Congregant;
import com.otectus.holycraft.liturgy.mass.MassCancelReason;
import com.otectus.holycraft.liturgy.mass.MassClientAction;
import com.otectus.holycraft.liturgy.mass.MassDefinition;
import com.otectus.holycraft.liturgy.mass.MassGift;
import com.otectus.holycraft.liturgy.mass.MassPhase;
import com.otectus.holycraft.liturgy.mass.MassSession;
import com.otectus.holycraft.liturgy.mass.MassSessionManager;
import com.otectus.holycraft.liturgy.mass.MassStep;
import com.otectus.holycraft.liturgy.vessel.CruetContents;
import com.otectus.holycraft.liturgy.vessel.CruetItem;
import com.otectus.holycraft.liturgy.vessel.Oil;
import com.otectus.holycraft.liturgy.vessel.OilStockItem;
import com.otectus.holycraft.faith.sacramental.PrayerCandleBlock;
import com.otectus.holycraft.faith.sacramental.ThuribleItem;
import com.otectus.holycraft.faith.sacramental.WaterVesselItem;
import com.otectus.holycraft.faith.sacramental.blessing.BlessingAuthority;
import com.otectus.holycraft.faith.sacramental.blessing.BlessingManager;
import com.otectus.holycraft.faith.sacramental.blessing.BlessingRecord;
import com.otectus.holycraft.faith.sacramental.blessing.ConfigBlessingAuthority;
import com.otectus.holycraft.faith.sacramental.VotiveCandleBlock;
import com.otectus.holycraft.network.c2s.C2SMassAction;
import com.otectus.holycraft.network.s2c.S2CFaithProfileSync;
import com.otectus.holycraft.faith.vestment.VestmentItem;
import com.otectus.holycraft.registry.ModBlocks;
import com.otectus.holycraft.registry.ModEntities;
import com.otectus.holycraft.registry.ModItems;
import com.otectus.holycraft.registry.ModDataRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BellBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * 0.1.0 acceptance tests: registry/data loading, codec validation, server-side prayer
 * session validation, capability persistence, and block interaction.
 */
@GameTestHolder(HolyCraft.MOD_ID)
@PrefixGameTestTemplate(false)
public class HolyCraftGameTests {

    private static final ResourceLocation MORNING_OFFERING = new ResourceLocation(HolyCraft.MOD_ID, "morning_offering");
    private static final ResourceLocation JOYFUL = new ResourceLocation(HolyCraft.MOD_ID, "joyful");
    private static final ResourceLocation BLESSING_OF_WATER = new ResourceLocation(HolyCraft.MOD_ID, "blessing_of_water");
    private static final ResourceLocation BLESSING_OF_OBJECTS = new ResourceLocation(HolyCraft.MOD_ID, "blessing_of_objects");
    /** Original sample intention used in persistence tests. */
    private static final ResourceLocation FOR_PEACE = new ResourceLocation(HolyCraft.MOD_ID, "for_peace");

    private static int beadInterval(GameTestHelper helper, int bead) {
        return Math.max(joyfulSequence(helper).bead(bead).step().minimumTicks(),
                HolyCraftServerConfig.MIN_STEP_INTERVAL_TICKS.get()) + 1;
    }

    private static final ResourceLocation BAPTISM = new ResourceLocation(HolyCraft.MOD_ID, "baptism");

    private static final ResourceLocation CONFIRMATION = new ResourceLocation(HolyCraft.MOD_ID, "confirmation");

    private static final ResourceLocation PENANCE = new ResourceLocation(HolyCraft.MOD_ID, "penance");

    private static final ResourceLocation ANOINTING = new ResourceLocation(HolyCraft.MOD_ID, "anointing");

    private static final ResourceLocation DEDICATION = new ResourceLocation(HolyCraft.MOD_ID, "dedication");

    private static final ResourceLocation EUCHARIST = new ResourceLocation(HolyCraft.MOD_ID, "eucharist");

    private static final ResourceLocation MATRIMONY = new ResourceLocation(HolyCraft.MOD_ID, "matrimony");

    private static final ResourceLocation HOLY_ORDERS_DIACONATE =
            new ResourceLocation(HolyCraft.MOD_ID, "holy_orders_diaconate");

    private static final ResourceLocation HOLY_ORDERS_PRESBYTERATE =
            new ResourceLocation(HolyCraft.MOD_ID, "holy_orders_presbyterate");

    private static final ResourceLocation HOLY_ORDERS_EPISCOPATE =
            new ResourceLocation(HolyCraft.MOD_ID, "holy_orders_episcopate");

    /** The sacrament a diaconate ordination records, which is not the id of the rite. */
    private static final ResourceLocation DIACONATE_RECORD =
            new ResourceLocation(HolyCraft.MOD_ID, "holy_orders/diaconate");

    private static final ResourceLocation PRESBYTERATE_RECORD =
            new ResourceLocation(HolyCraft.MOD_ID, "holy_orders/presbyterate");

    private static final ResourceLocation EPISCOPATE_RECORD =
            new ResourceLocation(HolyCraft.MOD_ID, "holy_orders/episcopate");

    private static final ResourceLocation BISHOP = new ResourceLocation(HolyCraft.MOD_ID, "bishop");

    private static final ResourceLocation PRIEST = new ResourceLocation(HolyCraft.MOD_ID, "priest");

    private static final ResourceLocation DEACON = new ResourceLocation(HolyCraft.MOD_ID, "deacon");

    private static MessageCapturingFakePlayer fakePlayer(GameTestHelper helper) {
        return new MessageCapturingFakePlayer(helper.getLevel(),
                new GameProfile(UUID.randomUUID(), "HolyCraftTester" + UUID.randomUUID().toString().substring(0, 8)));
    }

    /**
     * A fake player who keeps what he is told. Forge's {@link FakePlayer} throws away both
     * system messages and action bar messages, so a test that means to prove a refusal reached
     * one man and nobody else has to hold on to them itself.
     */
    private static final class MessageCapturingFakePlayer extends FakePlayer {
        private final List<Component> captured = new ArrayList<>();

        private MessageCapturingFakePlayer(ServerLevel level, GameProfile profile) {
            super(level, profile);
        }

        @Override
        public void sendSystemMessage(Component message) {
            this.captured.add(message);
        }

        @Override
        public void displayClientMessage(Component message, boolean actionBar) {
            this.captured.add(message);
        }

        /** Everything said to this player, in the order it was said. */
        List<Component> captured() {
            return this.captured;
        }
    }

    /** Everything this test player has been told; the list is his own and may be cleared. */
    private static List<Component> captured(FakePlayer player) {
        return ((MessageCapturingFakePlayer) player).captured();
    }

    /** Whether this component, or anything hung off it, is the message with this key. */
    private static boolean hasKey(Component component, String key) {
        if (component.getContents() instanceof TranslatableContents translatable
                && translatable.getKey().equals(key)) {
            return true;
        }
        for (Component sibling : component.getSiblings()) {
            if (hasKey(sibling, key)) {
                return true;
            }
        }
        return false;
    }

    /** At least three prayer definitions load from the built-in datapack. */
    @GameTest(template = "empty")
    public static void prayer_registry_loads(GameTestHelper helper) {
        var registry = helper.getLevel().registryAccess().registry(ModDataRegistries.PRAYERS)
                .orElseThrow(() -> new IllegalStateException("prayer registry missing"));
        if (registry.size() < 3) {
            helper.fail("Expected at least 3 prayer definitions, found " + registry.size());
            return;
        }
        if (registry.get(MORNING_OFFERING) == null) {
            helper.fail("Built-in prayer holycraft:morning_offering is missing");
            return;
        }
        helper.succeed();
    }

    /** Malformed prayer JSON is rejected by the codec with a useful error. */
    @GameTest(template = "empty")
    public static void prayer_codec_rejects_malformed(GameTestHelper helper) {
        JsonObject missingSteps = JsonParser.parseString(
                "{\"schema_version\":1,\"category\":\"devotional\",\"title_key\":\"t\",\"description_key\":\"d\"}")
                .getAsJsonObject();
        if (PrayerDefinition.DIRECT_CODEC.parse(JsonOps.INSTANCE, missingSteps).error().isEmpty()) {
            helper.fail("Codec accepted a prayer with no steps");
            return;
        }

        JsonObject badPause = JsonParser.parseString(
                "{\"schema_version\":1,\"category\":\"devotional\",\"title_key\":\"t\",\"description_key\":\"d\","
                        + "\"steps\":[{\"type\":\"pause\",\"minimum_ticks\":0}]}")
                .getAsJsonObject();
        if (PrayerDefinition.DIRECT_CODEC.parse(JsonOps.INSTANCE, badPause).error().isEmpty()) {
            helper.fail("Codec accepted a pause step with minimum_ticks=0");
            return;
        }

        JsonObject badTimeRule = JsonParser.parseString(
                "{\"schema_version\":1,\"category\":\"devotional\",\"title_key\":\"t\",\"description_key\":\"d\","
                        + "\"availability\":{\"time_rule\":\"never\"},"
                        + "\"steps\":[{\"type\":\"text\",\"text_key\":\"k\"}]}")
                .getAsJsonObject();
        if (PrayerDefinition.DIRECT_CODEC.parse(JsonOps.INSTANCE, badTimeRule).error().isEmpty()) {
            helper.fail("Codec accepted an unknown time_rule");
            return;
        }

        // Optional fields must fail loudly when malformed, not silently revert to defaults.
        JsonObject negativeTicks = JsonParser.parseString(
                "{\"schema_version\":1,\"category\":\"devotional\",\"title_key\":\"t\",\"description_key\":\"d\","
                        + "\"steps\":[{\"type\":\"text\",\"text_key\":\"k\",\"minimum_ticks\":-5}]}")
                .getAsJsonObject();
        if (PrayerDefinition.DIRECT_CODEC.parse(JsonOps.INSTANCE, negativeTicks).error().isEmpty()) {
            helper.fail("Codec accepted a negative minimum_ticks");
            return;
        }
        helper.succeed();
    }

    /** Starting an unknown prayer is refused and creates no session. */
    @GameTest(template = "empty")
    public static void prayer_session_rejects_unknown_prayer(GameTestHelper helper) {
        FakePlayer player = fakePlayer(helper);
        PrayerSessionManager.StartResult result = PrayerSessionManager.start(player,
                new ResourceLocation(HolyCraft.MOD_ID, "not_a_real_prayer"));
        if (result != PrayerSessionManager.StartResult.UNKNOWN_PRAYER) {
            helper.fail("Expected UNKNOWN_PRAYER, got " + result);
            return;
        }
        if (PrayerSessionManager.session(player.getUUID()).isPresent()) {
            helper.fail("A session was created for an unknown prayer");
            return;
        }
        helper.succeed();
    }

    /** Confirming a step without a session is refused (spoofed/replayed packet safety). */
    @GameTest(template = "empty")
    public static void prayer_advance_requires_session(GameTestHelper helper) {
        FakePlayer player = fakePlayer(helper);
        PrayerSessionManager.AdvanceResult result = PrayerSessionManager.advance(player);
        if (result != PrayerSessionManager.AdvanceResult.NO_SESSION) {
            helper.fail("Expected NO_SESSION, got " + result);
            return;
        }
        helper.succeed();
    }

    /**
     * Full session flow for holycraft:morning_offering (text, pause 60, text):
     * pause steps cannot be skipped early, completion records exactly one completion,
     * and the session is disposed afterwards.
     */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void prayer_session_completes_and_records(GameTestHelper helper) {
        FakePlayer player = fakePlayer(helper);

        helper.startSequence()
                .thenExecute(() -> {
                    PrayerSessionManager.StartResult result = PrayerSessionManager.start(player, MORNING_OFFERING);
                    helper.assertTrue(result == PrayerSessionManager.StartResult.STARTED,
                            "Expected STARTED, got " + result);
                    helper.assertTrue(PrayerSessionManager.session(player.getUUID()).isPresent(),
                            "Session missing after start");
                })
                // Anti-spam: immediate confirm of the first step is refused.
                .thenExecute(() -> {
                    PrayerSessionManager.AdvanceResult result = PrayerSessionManager.advance(player);
                    helper.assertTrue(result == PrayerSessionManager.AdvanceResult.TOO_SOON,
                            "Expected TOO_SOON immediately after start, got " + result);
                })
                // After the interval, the text step advances into the pause step.
                .thenExecuteAfter(15, () -> {
                    PrayerSessionManager.AdvanceResult result = PrayerSessionManager.advance(player);
                    helper.assertTrue(result == PrayerSessionManager.AdvanceResult.ADVANCED,
                            "Expected ADVANCED into pause step, got " + result);
                })
                // The 60-tick pause refuses early confirmation...
                .thenExecuteAfter(20, () -> {
                    PrayerSessionManager.AdvanceResult result = PrayerSessionManager.advance(player);
                    helper.assertTrue(result == PrayerSessionManager.AdvanceResult.TOO_SOON,
                            "Expected TOO_SOON during pause, got " + result);
                })
                // ...but allows it once the minimum time has passed.
                .thenExecuteAfter(50, () -> {
                    PrayerSessionManager.AdvanceResult result = PrayerSessionManager.advance(player);
                    helper.assertTrue(result == PrayerSessionManager.AdvanceResult.ADVANCED,
                            "Expected ADVANCED past pause, got " + result);
                })
                .thenExecuteAfter(15, () -> {
                    PrayerSessionManager.AdvanceResult result = PrayerSessionManager.advance(player);
                    helper.assertTrue(result == PrayerSessionManager.AdvanceResult.COMPLETED,
                            "Expected COMPLETED, got " + result);
                    helper.assertTrue(PrayerSessionManager.session(player.getUUID()).isEmpty(),
                            "Session still present after completion");
                    FaithProfile profile = player.getCapability(FaithCapabilities.FAITH_PROFILE)
                            .orElseThrow(() -> new IllegalStateException("faith profile missing"));
                    helper.assertTrue(profile.prayerRecord(MORNING_OFFERING).completions() == 1,
                            "Expected 1 recorded completion, got "
                                    + profile.prayerRecord(MORNING_OFFERING).completions());
                    helper.assertTrue(profile.totalPrayersCompleted() == 1,
                            "Expected total 1, got " + profile.totalPrayersCompleted());
                })
                .thenSucceed();
    }

    /** FaithProfile round-trips through NBT and copies across player clones (death). */
    @GameTest(template = "empty")
    public static void faith_profile_persistence_roundtrip(GameTestHelper helper) {
        ResourceLocation prayerId = new ResourceLocation(HolyCraft.MOD_ID, "evening_examen");

        FaithProfile original = new FaithProfile();
        original.recordPrayerCompletion(prayerId, 1234L);
        original.recordPrayerCompletion(prayerId, 2345L);
        original.recordPrayerCompletion(MORNING_OFFERING, 3456L);

        FaithProfile reloaded = new FaithProfile();
        reloaded.deserializeNBT(original.serializeNBT());
        helper.assertTrue(reloaded.totalPrayersCompleted() == 3, "Total lost in NBT round-trip");
        helper.assertTrue(reloaded.prayerRecord(prayerId).completions() == 2, "Count lost in NBT round-trip");
        helper.assertTrue(reloaded.prayerRecord(prayerId).lastCompletedGameTime() == 2345L, "Timestamp lost in NBT round-trip");

        FaithProfile cloned = new FaithProfile();
        cloned.copyFrom(reloaded);
        helper.assertTrue(cloned.totalPrayersCompleted() == 3, "Total lost in clone copy");
        helper.assertTrue(cloned.prayerRecord(MORNING_OFFERING).completions() == 1, "Count lost in clone copy");
        helper.succeed();
    }

    /** A schema 1 profile still loads, gains empty v2 fields, and reports version 2. */
    @GameTest(template = "empty")
    public static void faith_profile_schema_v1_loads_as_v2(GameTestHelper helper) {
        // Hand-built schema 1 tag: exactly what 0.1.0 wrote, with none of the v2 keys.
        CompoundTag v1 = new CompoundTag();
        v1.putInt("SchemaVersion", 1);
        v1.putInt("TotalPrayersCompleted", 2);
        ListTag prayers = new ListTag();
        CompoundTag entry = new CompoundTag();
        entry.putString("Id", MORNING_OFFERING.toString());
        entry.putInt("Completions", 2);
        entry.putLong("LastCompletedGameTime", 77L);
        prayers.add(entry);
        v1.put("PrayerHistory", prayers);

        FaithProfile profile = new FaithProfile();
        profile.deserializeNBT(v1);

        helper.assertTrue(profile.schemaVersion() == FaithProfile.CURRENT_SCHEMA_VERSION,
                "Expected schema " + FaithProfile.CURRENT_SCHEMA_VERSION + ", got " + profile.schemaVersion());
        helper.assertTrue(profile.totalPrayersCompleted() == 2, "Schema 1 total was lost");
        helper.assertTrue(profile.prayerRecord(MORNING_OFFERING).completions() == 2, "Schema 1 history was lost");
        helper.assertTrue(profile.rosaryBookmark() == null, "A schema 1 profile must have no rosary bookmark");
        helper.assertTrue(profile.rosaryHistory().isEmpty(), "A schema 1 profile must have an empty rosary history");
        helper.assertTrue(profile.charityJournal().isEmpty(), "A schema 1 profile must have an empty charity journal");
        helper.assertTrue(profile.serializeNBT().getInt("SchemaVersion") == FaithProfile.CURRENT_SCHEMA_VERSION,
                "Profile was not rewritten at the current schema version");
        helper.succeed();
    }

    /** A schema 4 profile still loads, gains an empty sacrament history, and reports version 5. */
    @GameTest(template = "empty")
    public static void faith_profile_v4_loads_as_v5(GameTestHelper helper) {
        // Hand-built schema 4 tag: what 0.4.0 wrote, with none of the v5 keys.
        CompoundTag v4 = new CompoundTag();
        v4.putInt("SchemaVersion", 4);
        v4.putInt("TotalPrayersCompleted", 1);
        ListTag prayers = new ListTag();
        CompoundTag entry = new CompoundTag();
        entry.putString("Id", MORNING_OFFERING.toString());
        entry.putInt("Completions", 1);
        entry.putLong("LastCompletedGameTime", 99L);
        prayers.add(entry);
        v4.put("PrayerHistory", prayers);

        FaithProfile profile = new FaithProfile();
        profile.deserializeNBT(v4);

        helper.assertTrue(profile.schemaVersion() == FaithProfile.CURRENT_SCHEMA_VERSION,
                "Expected schema " + FaithProfile.CURRENT_SCHEMA_VERSION + ", got " + profile.schemaVersion());
        helper.assertTrue(profile.totalPrayersCompleted() == 1, "Schema 4 total was lost");
        helper.assertTrue(profile.prayerRecord(MORNING_OFFERING).completions() == 1, "Schema 4 history was lost");
        helper.assertTrue(profile.sacramentHistory().isEmpty(),
                "A schema 4 profile must have an empty sacrament history");
        helper.assertTrue(profile.serializeNBT().getInt("SchemaVersion") == FaithProfile.CURRENT_SCHEMA_VERSION,
                "Profile was not rewritten at the current schema version");
        helper.succeed();
    }

    /** Every schema 2 field survives a serialize/deserialize round trip. */
    @GameTest(template = "empty")
    public static void faith_profile_v2_roundtrip(GameTestHelper helper) {
        ResourceLocation joyful = new ResourceLocation(HolyCraft.MOD_ID, "joyful");
        ResourceLocation shareFood = new ResourceLocation(HolyCraft.MOD_ID, "share_food");

        FaithProfile original = new FaithProfile();
        original.recordPrayerCompletion(MORNING_OFFERING, 100L);
        original.recordRosaryCompletion(joyful, 200L);
        original.recordRosaryCompletion(joyful, 300L);
        original.charityJournal().record(shareFood, 400L);
        original.setRosaryBookmark(new RosaryBookmark(joyful, 17, 59, 500L));

        FaithProfile reloaded = new FaithProfile();
        reloaded.deserializeNBT(original.serializeNBT());

        helper.assertTrue(reloaded.rosaryRecord(joyful).completions() == 2,
                "Rosary completions lost, got " + reloaded.rosaryRecord(joyful).completions());
        helper.assertTrue(reloaded.rosaryRecord(joyful).lastCompletedGameTime() == 300L, "Rosary timestamp lost");

        CharityJournal.Entry charity = reloaded.charityJournal().entry(shareFood);
        helper.assertTrue(charity.count() == 1, "Charity count lost, got " + charity.count());
        helper.assertTrue(charity.lastGameTime() == 400L, "Charity timestamp lost");

        RosaryBookmark bookmark = reloaded.rosaryBookmark();
        helper.assertTrue(bookmark != null, "Rosary bookmark lost in round trip");
        helper.assertTrue(bookmark.mysterySet().equals(joyful), "Bookmark mystery set lost");
        helper.assertTrue(bookmark.beadIndex() == 17, "Bookmark bead index lost, got " + bookmark.beadIndex());
        helper.assertTrue(bookmark.totalBeads() == 59, "Bookmark total beads lost, got " + bookmark.totalBeads());
        helper.assertTrue(bookmark.savedGameTime() == 500L, "Bookmark timestamp lost");

        // A profile with no bookmark must not write the key at all.
        original.setRosaryBookmark(null);
        helper.assertTrue(!original.serializeNBT().contains("RosaryBookmark"),
                "RosaryBookmark was written even though no bookmark is set");
        helper.succeed();
    }

    /**
     * Death path: the real PlayerEvent.Clone listener must carry the profile across,
     * including the schema 2 fields. Capabilities on the dying player are invalidated
     * first, as they are during an actual death, so the listener's revive is exercised.
     */
    @GameTest(template = "empty")
    public static void faith_profile_survives_death_clone(GameTestHelper helper) {
        ResourceLocation joyful = new ResourceLocation(HolyCraft.MOD_ID, "joyful");
        ResourceLocation shareFood = new ResourceLocation(HolyCraft.MOD_ID, "share_food");

        FakePlayer oldPlayer = fakePlayer(helper);
        FakePlayer newPlayer = fakePlayer(helper);

        FaithProfile before = oldPlayer.getCapability(FaithCapabilities.FAITH_PROFILE)
                .orElseThrow(() -> new IllegalStateException("faith profile missing on the dying player"));
        before.recordPrayerCompletion(MORNING_OFFERING, 10L);
        before.recordRosaryCompletion(joyful, 20L);
        before.charityJournal().record(shareFood, 30L);
        before.setRosaryBookmark(new RosaryBookmark(joyful, 5, 59, 40L));
        ResourceLocation baptism = new ResourceLocation(HolyCraft.MOD_ID, "baptism");
        SacramentRecord record = sampleSacramentRecord(baptism);
        before.putSacramentRecord(baptism, record);

        oldPlayer.invalidateCaps();
        MinecraftForge.EVENT_BUS.post(new PlayerEvent.Clone(newPlayer, oldPlayer, true));

        FaithProfile after = newPlayer.getCapability(FaithCapabilities.FAITH_PROFILE)
                .orElseThrow(() -> new IllegalStateException("faith profile missing on the respawned player"));
        helper.assertTrue(after.totalPrayersCompleted() == 1,
                "Prayer total did not survive death, got " + after.totalPrayersCompleted());
        helper.assertTrue(after.rosaryRecord(joyful).completions() == 1,
                "Rosary count did not survive death, got " + after.rosaryRecord(joyful).completions());
        helper.assertTrue(after.charityJournal().entry(shareFood).count() == 1,
                "Charity count did not survive death");
        helper.assertTrue(after.rosaryBookmark() != null && after.rosaryBookmark().beadIndex() == 5,
                "Rosary bookmark did not survive death");
        // A sacrament is permanent: death is exactly the case that must not undo one.
        helper.assertTrue(after.hasSacramentRecord(baptism), "Sacrament record did not survive death");
        helper.assertTrue(after.getSacramentRecord(baptism).orElse(null) != null
                        && after.getSacramentRecord(baptism).get().equals(record),
                "Sacrament record changed while surviving death");
        helper.succeed();
    }

    /**
     * A typed record survives a profile round trip, and an entry this version cannot read
     * is written back out exactly as it was found rather than being dropped.
     */
    @GameTest(template = "empty")
    public static void sacrament_record_nbt_round_trip(GameTestHelper helper) {
        ResourceLocation baptism = new ResourceLocation(HolyCraft.MOD_ID, "baptism");
        SacramentRecord record = sampleSacramentRecord(baptism);

        FaithProfile original = new FaithProfile();
        original.putSacramentRecord(baptism, record);
        FaithProfile reloaded = new FaithProfile();
        reloaded.deserializeNBT(original.serializeNBT());
        helper.assertTrue(reloaded.getSacramentRecord(baptism).orElse(null) != null,
                "Sacrament record lost in round trip");
        helper.assertTrue(reloaded.getSacramentRecord(baptism).get().equals(record),
                "Sacrament record changed in round trip");

        // One readable entry alongside one that is not: the readable one is typed, and the
        // other is kept verbatim, because a record of a sacrament is never quietly discarded.
        ResourceLocation unknown = new ResourceLocation(HolyCraft.MOD_ID, "unreadable");
        CompoundTag garbage = new CompoundTag();
        garbage.putString("Sacrament", "not a resource location");
        garbage.putInt("SomethingElse", 7);

        CompoundTag profileTag = original.serializeNBT();
        ListTag sacraments = profileTag.getList("SacramentRecords", 10);
        CompoundTag badEntry = new CompoundTag();
        badEntry.putString("Id", unknown.toString());
        badEntry.put("Record", garbage);
        sacraments.add(badEntry);

        FaithProfile mixed = new FaithProfile();
        mixed.deserializeNBT(profileTag);
        helper.assertTrue(mixed.getSacramentRecord(baptism).orElse(null) != null
                        && mixed.getSacramentRecord(baptism).get().equals(record),
                "The readable record was lost when an unreadable one was present");
        helper.assertTrue(mixed.getSacramentRecord(unknown).isEmpty() && mixed.hasSacramentRecord(unknown),
                "An unreadable record was presented as a typed record");

        CompoundTag rewritten = mixed.serializeNBT();
        CompoundTag preserved = null;
        for (Tag element : rewritten.getList("SacramentRecords", 10)) {
            CompoundTag entry = (CompoundTag) element;
            if (entry.getString("Id").equals(unknown.toString())) {
                preserved = entry.getCompound("Record");
            }
        }
        helper.assertTrue(preserved != null, "The unreadable record was dropped on save");
        helper.assertTrue(preserved.equals(garbage), "The unreadable record was not written back verbatim");
        helper.succeed();
    }

    /** A fully populated record, so a round trip exercises every optional field. */
    private static SacramentRecord sampleSacramentRecord(ResourceLocation sacrament) {
        return new SacramentRecord(
                SacramentRecord.CURRENT_SCHEMA_VERSION,
                sacrament,
                new ResourceLocation(HolyCraft.MOD_ID, "baptism"),
                1,
                UUID.fromString("00000000-0000-0000-0000-000000000001"),
                "Minister",
                "lay_player",
                List.of(UUID.fromString("00000000-0000-0000-0000-000000000002")),
                List.of("Sponsor"),
                UUID.fromString("00000000-0000-0000-0000-000000000003"),
                new BlockPos(1, 2, 3),
                1234L,
                "minecraft:overworld");
    }

    private static CompoundTag unreadableBaptismRecord(int variant) {
        CompoundTag record = sampleSacramentRecord(variant == 1 ? CONFIRMATION : BAPTISM).save();
        if (variant == 0) record.putInt("SchemaVersion", 99);
        if (variant == 2) record.remove("Authority");
        return record;
    }

    private static CompoundTag profileWithBaptismClaim(CompoundTag record) {
        CompoundTag entry = new CompoundTag();
        entry.putString("Id", BAPTISM.toString());
        entry.put("Record", record.copy());
        ListTag records = new ListTag();
        records.add(entry);
        CompoundTag profile = new CompoundTag();
        profile.put("SacramentRecords", records);
        return profile;
    }

    /** An unreadable claim blocks repetition without becoming evidence for another rite. */
    @GameTest(batch = "holycraft_record_prerequisites", template = "empty")
    public static void unreadable_sacrament_claims_are_preserved_but_never_typed_proof(GameTestHelper helper) {
        for (int variant = 0; variant < 3; variant++) {
            CompoundTag raw = unreadableBaptismRecord(variant);
            FaithProfile profile = new FaithProfile();
            profile.deserializeNBT(profileWithBaptismClaim(raw));
            helper.assertTrue(profile.hasSacramentRecord(BAPTISM) && profile.getSacramentRecord(BAPTISM).isEmpty(),
                    "Unreadable or mismatched claim became typed Baptism proof (variant " + variant + ")");
            ListTag saved = profile.serializeNBT().getList("SacramentRecords", Tag.TAG_COMPOUND);
            helper.assertTrue(saved.size() == 1 && saved.getCompound(0).getCompound("Record").equals(raw),
                    "Opaque claim was lost or rewritten (variant " + variant + ")");
        }
        FaithProfile direct = new FaithProfile();
        direct.putSacramentRecord(BAPTISM, sampleSacramentRecord(CONFIRMATION));
        helper.assertTrue(direct.hasSacramentRecord(BAPTISM) && direct.getSacramentRecord(BAPTISM).isEmpty()
                        && direct.sacramentRecords().isEmpty(),
                "Typed insertion accepted a mismatched outer and inner sacrament identity");
        direct.putSacramentRecord(BAPTISM, new SacramentRecord(99, BAPTISM, BAPTISM, 1,
                null, null, "test", List.of(), List.of(), null, null, 0, "minecraft:overworld"));
        helper.assertTrue(direct.hasSacramentRecord(BAPTISM) && direct.getSacramentRecord(BAPTISM).isEmpty(),
                "Typed insertion accepted an unsupported record schema as proof");
        direct.putSacramentRecord(BAPTISM, sampleSacramentRecord(BAPTISM));
        helper.assertTrue(direct.getSacramentRecord(BAPTISM).isPresent()
                        && direct.serializeNBT().getList("SacramentRecords", Tag.TAG_COMPOUND).size() == 1,
                "A valid operator correction did not replace the opaque claim cleanly");
        helper.succeed();
    }

    @GameTest(batch = "holycraft_record_prerequisites", template = "empty")
    public static void confirmation_requires_readable_baptism_while_opaque_claim_blocks_repetition(GameTestHelper helper) {
        AltarRiteFixture fixture = setUpAltarRite(helper, false);
        try {
            for (int variant = 0; variant < 3; variant++) {
                profileOf(fixture.candidate()).deserializeNBT(profileWithBaptismClaim(unreadableBaptismRecord(variant)));
                RiteSessionManager.StartResult refused = RiteSessionManager.start(
                        fixture.minister(), CONFIRMATION, fixture.candidate(), List.of(), fixture.altarPos());
                helper.assertTrue(!refused.success() && refused.messageKey().equals("holycraft.rite.candidate_record_required"),
                        "Unreadable Baptism satisfied Confirmation prerequisite: " + refused.messageKey());
                helper.setBlock(new BlockPos(1, 1, 1), ModBlocks.BAPTISMAL_FONT.get().defaultBlockState()
                        .setValue(BaptismalFontBlock.WATER, 3));
                RiteSessionManager.StartResult repeated = RiteSessionManager.start(
                        fixture.minister(), BAPTISM, fixture.candidate(), List.of(), fixture.altarPos());
                helper.assertTrue(!repeated.success() && repeated.messageKey().equals("holycraft.rite.candidate_record_exists"),
                        "Opaque Baptism stopped blocking its own repetition: " + repeated.messageKey());
                helper.setBlock(new BlockPos(1, 1, 1), ModBlocks.ALTAR.get());
            }
            profileOf(fixture.candidate()).putSacramentRecord(BAPTISM, sampleSacramentRecord(BAPTISM));
            RiteSessionManager.StartResult accepted = RiteSessionManager.start(
                    fixture.minister(), CONFIRMATION, fixture.candidate(), List.of(), fixture.altarPos());
            helper.assertTrue(accepted.success() && accepted.session() != null, "Readable Baptism failed as a positive control");
            profileOf(fixture.candidate()).deserializeNBT(profileWithBaptismClaim(unreadableBaptismRecord(0)));
            RiteSessionManager.ActResult interrupted = RiteSessionManager.act(
                    fixture.candidate(), accepted.session().id(), RiteClientAction.CONFIRM);
            helper.assertTrue(!interrupted.accepted() && accepted.session().state() == RiteSession.State.CANCELLED
                            && !profileOf(fixture.candidate()).hasSacramentRecord(CONFIRMATION),
                    "A prerequisite becoming unreadable during the rite did not cancel safely");
            helper.succeed();
        } finally {
            tearDownAltarRite(fixture);
        }
    }

    @GameTest(batch = "holycraft_record_prerequisites", template = "church_box")
    public static void communion_requires_readable_baptism_without_consuming_hosts_on_refusal(GameTestHelper helper) {
        MassFixture fixture = setUpMass(helper);
        boolean required = HolyCraftServerConfig.COMMUNION_REQUIRES_BAPTISM_RECORD.get();
        HolyCraftServerConfig.COMMUNION_REQUIRES_BAPTISM_RECORD.set(true);
        try {
            MassSession session = beginMass(fixture);
            FakePlayer communicant = nearFont(helper, fixture.altarPos(), -1.5D, 0.0D);
            helper.assertTrue(MassSessionManager.join(communicant, fixture.altarPos()).accepted(), "Communicant did not join");
            walkMassTo(helper, fixture, session, "communion");
            int hosts = massAltar(helper, fixture).hosts();
            for (int variant = 0; variant < 3; variant++) {
                profileOf(communicant).deserializeNBT(profileWithBaptismClaim(unreadableBaptismRecord(variant)));
                MassSessionManager.ActResult refused = MassSessionManager.useFixture(
                        communicant, fixture.altarPos(), helper.getLevel().getGameTime());
                helper.assertTrue(!refused.accepted() && refused.messageKey().equals("holycraft.mass.communion.not_baptised"),
                        "Unreadable Baptism satisfied Communion prerequisite: " + refused.messageKey());
                helper.assertTrue(massAltar(helper, fixture).hosts() == hosts
                                && profileOf(communicant).massParticipation().communionsReceived() == 0
                                && !profileOf(communicant).hasSacramentRecord(EUCHARIST),
                        "Refused Communion consumed a host or recorded participation");
            }
            profileOf(communicant).putSacramentRecord(BAPTISM, sampleSacramentRecord(BAPTISM));
            helper.assertTrue(MassSessionManager.useFixture(communicant, fixture.altarPos(), helper.getLevel().getGameTime()).accepted()
                            && massAltar(helper, fixture).hosts() == hosts - 1,
                    "Readable Baptism did not permit Communion as a positive control");
            helper.succeed();
        } finally {
            HolyCraftServerConfig.COMMUNION_REQUIRES_BAPTISM_RECORD.set(required);
            tearDownMass(helper, fixture);
        }
    }

    /** holycraft:none does nothing, whatever the server config says. */
    @GameTest(template = "empty")
    public static void effect_profile_none_is_noop(GameTestHelper helper) {
        FakePlayer player = fakePlayer(helper);
        EffectProfiles.clearPlayer(player.getUUID());
        EffectProfiles.setEnabledOverrideForTest(Boolean.TRUE);
        try {
            EffectProfiles.DispatchResult result = EffectProfiles.dispatch(player,
                    EffectProfiles.NONE_ID, MORNING_OFFERING, helper.getLevel().getGameTime());
            helper.assertTrue(result == EffectProfiles.DispatchResult.NONE,
                    "Expected NONE for holycraft:none, got " + result);

            // ...and having done nothing, it must not have consumed the anti-stacking slot.
            EffectProfiles.DispatchResult cue = EffectProfiles.dispatch(player,
                    EffectProfiles.AMBIENT_CUE_ID, MORNING_OFFERING, helper.getLevel().getGameTime());
            helper.assertTrue(cue == EffectProfiles.DispatchResult.APPLIED,
                    "holycraft:none blocked a later effect, got " + cue);
        } finally {
            EffectProfiles.setEnabledOverrideForTest(null);
            EffectProfiles.clearPlayer(player.getUUID());
        }
        helper.succeed();
    }

    /** A second effect inside effect_min_interval_ticks is suppressed, never stacked. */
    @GameTest(template = "empty")
    public static void effect_profile_respects_min_interval(GameTestHelper helper) {
        FakePlayer player = fakePlayer(helper);
        EffectProfiles.clearPlayer(player.getUUID());
        // A loaded ForgeConfigSpec value cannot be written from a test, so EffectProfiles
        // exposes setEnabledOverrideForTest as the seam for exercising the enabled path.
        EffectProfiles.setEnabledOverrideForTest(Boolean.TRUE);
        try {
            long now = helper.getLevel().getGameTime();
            EffectProfiles.DispatchResult first = EffectProfiles.dispatch(player,
                    EffectProfiles.AMBIENT_CUE_ID, MORNING_OFFERING, now);
            helper.assertTrue(first == EffectProfiles.DispatchResult.APPLIED,
                    "Expected APPLIED for the first cue, got " + first);

            EffectProfiles.DispatchResult second = EffectProfiles.dispatch(player,
                    EffectProfiles.AMBIENT_CUE_ID, MORNING_OFFERING, now + 5L);
            helper.assertTrue(second == EffectProfiles.DispatchResult.SUPPRESSED,
                    "Expected SUPPRESSED inside the interval, got " + second);

            long past = now + HolyCraftServerConfig.EFFECT_MIN_INTERVAL_TICKS.get();
            EffectProfiles.DispatchResult third = EffectProfiles.dispatch(player,
                    EffectProfiles.AMBIENT_CUE_ID, MORNING_OFFERING, past);
            helper.assertTrue(third == EffectProfiles.DispatchResult.APPLIED,
                    "Expected APPLIED once the interval elapsed, got " + third);

            // With the switch off, even a known profile does nothing at all.
            EffectProfiles.setEnabledOverrideForTest(Boolean.FALSE);
            EffectProfiles.clearPlayer(player.getUUID());
            EffectProfiles.DispatchResult disabled = EffectProfiles.dispatch(player,
                    EffectProfiles.AMBIENT_CUE_ID, MORNING_OFFERING, past + 10000L);
            helper.assertTrue(disabled == EffectProfiles.DispatchResult.DISABLED,
                    "Expected DISABLED when effects are switched off, got " + disabled);
        } finally {
            EffectProfiles.setEnabledOverrideForTest(null);
            EffectProfiles.clearPlayer(player.getUUID());
        }
        helper.succeed();
    }

    /** The prayer candle lights with flint and steel and is extinguished by hand. */
    @GameTest(template = "empty")
    public static void prayer_candle_lights_and_extinguishes(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, ModBlocks.PRAYER_CANDLE.get());

        Player player = helper.makeMockPlayer();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FLINT_AND_STEEL));
        BlockPos absolute = helper.absolutePos(pos);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absolute), net.minecraft.core.Direction.UP, absolute, false);

        BlockState state = helper.getBlockState(pos);
        state.use(helper.getLevel(), player, InteractionHand.MAIN_HAND, hit);
        helper.assertTrue(helper.getBlockState(pos).getValue(PrayerCandleBlock.LIT), "Candle did not light");

        player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
        helper.getBlockState(pos).use(helper.getLevel(), player, InteractionHand.MAIN_HAND, hit);
        helper.assertTrue(!helper.getBlockState(pos).getValue(PrayerCandleBlock.LIT), "Candle did not extinguish");
        helper.succeed();
    }

    /** A lit votive burns down one stage at a time and goes out for good when the wax is spent. */
    @GameTest(template = "empty")
    public static void votive_candle_burns_down_through_stages(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        VotiveCandleBlock candle = (VotiveCandleBlock) ModBlocks.VOTIVE_CANDLE.get();
        helper.setBlock(pos, candle.defaultBlockState().setValue(VotiveCandleBlock.LIT, true));

        // Driven directly rather than through randomTick, so the test does not depend on the
        // configured burn chance.
        for (int expected = 1; expected <= VotiveCandleBlock.SPENT; expected++) {
            candle.advanceBurn(helper.getLevel(), helper.absolutePos(pos), helper.getBlockState(pos));
            helper.assertTrue(helper.getBlockState(pos).getValue(VotiveCandleBlock.BURN) == expected,
                    "Expected burn stage " + expected + ", got " + helper.getBlockState(pos).getValue(VotiveCandleBlock.BURN));
        }
        helper.assertTrue(!helper.getBlockState(pos).getValue(VotiveCandleBlock.LIT),
                "A spent votive candle is still lit");
        helper.succeed();
    }

    /** Spent wax takes no flame: flint and steel leaves it dark. */
    @GameTest(template = "empty")
    public static void votive_candle_spent_cannot_relight(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, ModBlocks.VOTIVE_CANDLE.get().defaultBlockState()
                .setValue(VotiveCandleBlock.BURN, VotiveCandleBlock.SPENT));

        FakePlayer player = fakePlayer(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.FLINT_AND_STEEL));
        BlockPos absolute = helper.absolutePos(pos);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absolute), net.minecraft.core.Direction.UP, absolute, false);

        helper.getBlockState(pos).use(helper.getLevel(), player, InteractionHand.MAIN_HAND, hit);
        helper.assertTrue(!helper.getBlockState(pos).getValue(VotiveCandleBlock.LIT),
                "A spent votive candle was relit");
        helper.succeed();
    }

    /** Take the wall away and the wall crucifix comes down with it. */
    @GameTest(template = "empty")
    public static void wall_crucifix_breaks_when_support_removed(GameTestHelper helper) {
        BlockPos wall = new BlockPos(1, 1, 1);
        BlockPos crucifix = new BlockPos(1, 1, 2);
        helper.setBlock(wall, Blocks.STONE);
        // FACING is where the crucifix looks; the wall it hangs on is behind it.
        helper.setBlock(crucifix, ModBlocks.WALL_CRUCIFIX.get().defaultBlockState()
                .setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH));

        helper.startSequence()
                .thenExecute(() -> helper.setBlock(wall, Blocks.AIR))
                .thenExecuteAfter(2, () -> helper.assertBlockPresent(Blocks.AIR, crucifix))
                .thenSucceed();
    }

    /** Burning through a censing spends exactly one charge. */
    @GameTest(template = "empty")
    public static void thurible_use_consumes_one_charge(GameTestHelper helper) {
        FakePlayer player = fakePlayer(helper);
        ItemStack thurible = new ItemStack(ModItems.THURIBLE.get());
        ThuribleItem.setCharges(thurible, 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, thurible);

        InteractionResultHolder<ItemStack> result = thurible.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(result.getResult() == InteractionResult.CONSUME,
                "Expected a charged censer to start being used, got " + result.getResult());

        ItemStack finished = thurible.finishUsingItem(helper.getLevel(), player);
        helper.assertTrue(ThuribleItem.charges(finished) == 1,
                "Expected 1 charge left, got " + ThuribleItem.charges(finished));
        helper.succeed();
    }

    /** An empty censer does nothing at all when used, and stays empty. */
    @GameTest(template = "empty")
    public static void thurible_without_incense_does_nothing(GameTestHelper helper) {
        FakePlayer player = fakePlayer(helper);
        ItemStack thurible = new ItemStack(ModItems.THURIBLE.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, thurible);
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);

        InteractionResultHolder<ItemStack> result = thurible.use(helper.getLevel(), player, InteractionHand.MAIN_HAND);
        helper.assertTrue(result.getResult() == InteractionResult.PASS,
                "Expected PASS from an empty censer, got " + result.getResult());
        helper.assertTrue(ThuribleItem.charges(thurible) == 0,
                "An empty censer gained a charge, now " + ThuribleItem.charges(thurible));
        helper.succeed();
    }

    private static RosaryDefinition joyfulDefinition(GameTestHelper helper) {
        RosaryDefinition definition = helper.getLevel().registryAccess().registry(ModDataRegistries.ROSARIES)
                .map(registry -> registry.get(JOYFUL)).orElse(null);
        if (definition == null) {
            throw new IllegalStateException("mystery set holycraft:joyful is missing");
        }
        return definition;
    }

    private static BeadSequence joyfulSequence(GameTestHelper helper) {
        RosaryDefinition definition = joyfulDefinition(helper);
        var prayers = helper.getLevel().registryAccess().registry(ModDataRegistries.PRAYERS)
                .orElseThrow(() -> new IllegalStateException("prayer registry missing"));
        return BeadSequence.flatten(definition,
                prayers.get(definition.openingPrayer()), prayers.get(definition.closingPrayer()));
    }

    /** The four built-in mystery sets load, each with exactly five mysteries. */
    @GameTest(template = "empty")
    public static void rosary_registry_loads_four_sets(GameTestHelper helper) {
        var registry = helper.getLevel().registryAccess().registry(ModDataRegistries.ROSARIES)
                .orElseThrow(() -> new IllegalStateException("rosary registry missing"));
        if (registry.size() < 4) {
            helper.fail("Expected at least 4 mystery sets, found " + registry.size());
            return;
        }
        for (String name : new String[]{"joyful", "sorrowful", "glorious", "luminous"}) {
            RosaryDefinition definition = registry.get(new ResourceLocation(HolyCraft.MOD_ID, name));
            if (definition == null) {
                helper.fail("Built-in mystery set holycraft:" + name + " is missing");
                return;
            }
            helper.assertTrue(definition.mysteries().size() == RosaryDefinition.MYSTERY_COUNT,
                    "Set " + name + " has " + definition.mysteries().size() + " mysteries");
        }
        helper.succeed();
    }

    /** Flattening produces opening steps + 5 x (announcement + open + beads + close) + closing steps. */
    @GameTest(template = "empty")
    public static void rosary_sequence_flattens_expected_bead_count(GameTestHelper helper) {
        RosaryDefinition definition = joyfulDefinition(helper);
        var prayers = helper.getLevel().registryAccess().registry(ModDataRegistries.PRAYERS)
                .orElseThrow(() -> new IllegalStateException("prayer registry missing"));
        int expected = 7 + 5 * 14 + 3;

        BeadSequence sequence = joyfulSequence(helper);
        helper.assertTrue(sequence.size() == expected,
                "Expected " + expected + " beads, got " + sequence.size());
        helper.assertTrue(sequence.bead(0).segment() == com.otectus.holycraft.faith.rosary.Bead.Segment.OPENING,
                "First bead is not part of the opening prayer");
        helper.assertTrue(sequence.bead(sequence.size() - 1).segment()
                        == com.otectus.holycraft.faith.rosary.Bead.Segment.CLOSING,
                "Last bead is not part of the closing prayer");
        helper.succeed();
    }

    /** One bead at a time: an immediate second confirmation is refused as TOO_SOON. */
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void rosary_advance_one_bead_at_a_time(GameTestHelper helper) {
        FakePlayer player = fakePlayer(helper);

        helper.startSequence()
                .thenExecute(() -> {
                    RosarySessionManager.StartResult result = RosarySessionManager.start(player, JOYFUL, false);
                    helper.assertTrue(result == RosarySessionManager.StartResult.STARTED,
                            "Expected STARTED, got " + result);
                })
                .thenExecute(() -> {
                    RosarySessionManager.AdvanceResult result = RosarySessionManager.advance(player);
                    helper.assertTrue(result == RosarySessionManager.AdvanceResult.TOO_SOON,
                            "Expected TOO_SOON immediately after start, got " + result);
                })
                .thenExecuteAfter(beadInterval(helper, 0), () -> {
                    RosarySessionManager.AdvanceResult result = RosarySessionManager.advance(player);
                    helper.assertTrue(result == RosarySessionManager.AdvanceResult.ADVANCED,
                            "Expected ADVANCED, got " + result);
                })
                .thenExecuteAfter(beadInterval(helper, 1), () -> {
                    RosarySessionManager.AdvanceResult result = RosarySessionManager.advance(player);
                    helper.assertTrue(result == RosarySessionManager.AdvanceResult.ADVANCED,
                            "Expected ADVANCED, got " + result);
                    int bead = RosarySessionManager.session(player.getUUID())
                            .orElseThrow(() -> new IllegalStateException("session lost")).beadIndex();
                    helper.assertTrue(bead == 2, "Expected to be on bead index 2, got " + bead);
                    RosarySessionManager.abandon(player);
                })
                .thenSucceed();
    }

    /** Pause writes the bookmark; resuming returns to exactly that bead. */
    @GameTest(template = "empty", timeoutTicks = 600)
    public static void rosary_pause_writes_bookmark_and_resume_restores_bead(GameTestHelper helper) {
        FakePlayer player = fakePlayer(helper);

        helper.startSequence()
                .thenExecute(() -> RosarySessionManager.start(player, JOYFUL, false))
                .thenExecuteAfter(beadInterval(helper, 0), () -> RosarySessionManager.advance(player))
                .thenExecuteAfter(beadInterval(helper, 1), () -> RosarySessionManager.advance(player))
                .thenExecute(() -> {
                    helper.assertTrue(RosarySessionManager.pause(player), "Pause was refused");
                    helper.assertTrue(RosarySessionManager.session(player.getUUID()).isEmpty(),
                            "Session survived a pause");
                    FaithProfile profile = player.getCapability(FaithCapabilities.FAITH_PROFILE)
                            .orElseThrow(() -> new IllegalStateException("faith profile missing"));
                    RosaryBookmark bookmark = profile.rosaryBookmark();
                    helper.assertTrue(bookmark != null, "Pause did not write a bookmark");
                    helper.assertTrue(bookmark.beadIndex() == 2,
                            "Bookmark kept bead " + bookmark.beadIndex() + ", expected 2");
                    helper.assertTrue(bookmark.totalBeads() == joyfulSequence(helper).size(),
                            "Bookmark recorded the wrong bead total");
                })
                .thenExecute(() -> {
                    RosarySessionManager.StartResult result = RosarySessionManager.start(player, JOYFUL, true);
                    helper.assertTrue(result == RosarySessionManager.StartResult.RESUMED,
                            "Expected RESUMED, got " + result);
                    int bead = RosarySessionManager.session(player.getUUID())
                            .orElseThrow(() -> new IllegalStateException("session lost")).beadIndex();
                    helper.assertTrue(bead == 2, "Resumed at bead " + bead + ", expected 2");
                    RosarySessionManager.abandon(player);
                })
                .thenSucceed();
    }

    /** A bookmark written against a different bead total is refused and discarded. */
    @GameTest(template = "empty")
    public static void rosary_bookmark_invalidated_when_total_beads_differ(GameTestHelper helper) {
        FakePlayer player = fakePlayer(helper);
        FaithProfile profile = player.getCapability(FaithCapabilities.FAITH_PROFILE)
                .orElseThrow(() -> new IllegalStateException("faith profile missing"));
        // As if the mystery set had been edited in the datapack since the place was kept.
        profile.setRosaryBookmark(new RosaryBookmark(JOYFUL, 4, joyfulSequence(helper).size() + 7, 1L));

        RosarySessionManager.StartResult result = RosarySessionManager.start(player, JOYFUL, true);
        if (result != RosarySessionManager.StartResult.BOOKMARK_STALE) {
            helper.fail("Expected BOOKMARK_STALE, got " + result);
            return;
        }
        helper.assertTrue(profile.rosaryBookmark() == null, "A stale bookmark was kept");
        helper.assertTrue(RosarySessionManager.session(player.getUUID()).isEmpty(),
                "A session was started from a stale bookmark");
        helper.succeed();
    }

    /** A prayer and a rosary are mutually exclusive, in both directions. */
    @GameTest(template = "empty")
    public static void rosary_rejected_while_prayer_session_active(GameTestHelper helper) {
        FakePlayer player = fakePlayer(helper);
        try {
            PrayerSessionManager.StartResult prayer = PrayerSessionManager.start(player, MORNING_OFFERING);
            helper.assertTrue(prayer == PrayerSessionManager.StartResult.STARTED,
                    "Expected the prayer to start, got " + prayer);

            RosarySessionManager.StartResult rosary = RosarySessionManager.start(player, JOYFUL, false);
            helper.assertTrue(rosary == RosarySessionManager.StartResult.ALREADY_PRAYING,
                    "Expected ALREADY_PRAYING, got " + rosary);
            helper.assertTrue(RosarySessionManager.session(player.getUUID()).isEmpty(),
                    "A rosary session was created during a prayer");

            PrayerSessionManager.discard(player.getUUID());
            RosarySessionManager.StartResult started = RosarySessionManager.start(player, JOYFUL, false);
            helper.assertTrue(started == RosarySessionManager.StartResult.STARTED,
                    "Expected STARTED once the prayer ended, got " + started);

            PrayerSessionManager.StartResult blocked = PrayerSessionManager.start(player, MORNING_OFFERING);
            helper.assertTrue(blocked == PrayerSessionManager.StartResult.ALREADY_PRAYING,
                    "Expected ALREADY_PRAYING for a prayer during a rosary, got " + blocked);
        } finally {
            PrayerSessionManager.discard(player.getUUID());
            RosarySessionManager.abandon(player);
        }
        helper.succeed();
    }

    /** Driving every bead to the end records one completion and clears the bookmark. */
    @GameTest(template = "empty", timeoutTicks = 8000)
    public static void rosary_completion_records_and_clears_bookmark(GameTestHelper helper) {
        FakePlayer player = fakePlayer(helper);
        int total = joyfulSequence(helper).size();

        var sequence = helper.startSequence()
                .thenExecute(() -> {
                    RosarySessionManager.StartResult result = RosarySessionManager.start(player, JOYFUL, false);
                    helper.assertTrue(result == RosarySessionManager.StartResult.STARTED,
                            "Expected STARTED, got " + result);
                });
        // One confirmation per bead, each after the decade pause the datapack asks for.
        for (int bead = 0; bead < total - 1; bead++) {
            sequence = sequence.thenExecuteAfter(beadInterval(helper, bead), () -> {
                RosarySessionManager.AdvanceResult result = RosarySessionManager.advance(player);
                helper.assertTrue(result == RosarySessionManager.AdvanceResult.ADVANCED,
                        "Expected ADVANCED mid-rosary, got " + result);
            });
        }
        sequence.thenExecuteAfter(beadInterval(helper, total - 1), () -> {
            RosarySessionManager.AdvanceResult result = RosarySessionManager.advance(player);
            helper.assertTrue(result == RosarySessionManager.AdvanceResult.COMPLETED,
                    "Expected COMPLETED on the last bead, got " + result);
            helper.assertTrue(RosarySessionManager.session(player.getUUID()).isEmpty(),
                    "Session still present after completion");
            FaithProfile profile = player.getCapability(FaithCapabilities.FAITH_PROFILE)
                    .orElseThrow(() -> new IllegalStateException("faith profile missing"));
            helper.assertTrue(profile.rosaryRecord(JOYFUL).completions() == 1,
                    "Expected 1 recorded rosary, got " + profile.rosaryRecord(JOYFUL).completions());
            helper.assertTrue(profile.rosaryBookmark() == null, "Completion left a bookmark behind");
        }).thenSucceed();
    }

    /** A vessel already carrying provenance, as a completed rite would leave it. */
    private static ItemStack blessedVessel(int uses) {
        ItemStack stack = new ItemStack(ModItems.WATER_VESSEL.get());
        BlessingRecord.write(stack, new BlessingRecord(BlessingRecord.CURRENT_SCHEMA_VERSION,
                BLESSING_OF_WATER, BlessingAuthority.LAY_PLAYER, UUID.randomUUID(), "HolyCraftTester",
                0L, "minecraft:overworld"));
        WaterVesselItem.setUses(stack, uses);
        return stack;
    }

    /** Both built-in blessing rites load from the datapack registry. */
    @GameTest(template = "empty")
    public static void blessing_rite_registry_loads(GameTestHelper helper) {
        var registry = helper.getLevel().registryAccess().registry(ModDataRegistries.BLESSING_RITES)
                .orElseThrow(() -> new IllegalStateException("blessing rite registry missing"));
        helper.assertTrue(registry.get(BLESSING_OF_WATER) != null,
                "Built-in rite holycraft:blessing_of_water is missing");
        helper.assertTrue(registry.get(BLESSING_OF_OBJECTS) != null,
                "Built-in rite holycraft:blessing_of_objects is missing");
        helper.succeed();
    }

    /** A rite refuses an item outside its applicable tag, and starts no session. */
    @GameTest(template = "empty")
    public static void blessing_rite_rejects_untagged_item(GameTestHelper helper) {
        FakePlayer player = fakePlayer(helper);
        try {
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE));
            BlessingManager.StartResult result = BlessingManager.startRite(player, BLESSING_OF_WATER, InteractionHand.MAIN_HAND);
            helper.assertTrue(result == BlessingManager.StartResult.NOT_APPLICABLE,
                    "Expected NOT_APPLICABLE for stone, got " + result);
            helper.assertTrue(PrayerSessionManager.session(player.getUUID()).isEmpty(),
                    "A session was created for an inapplicable rite");
        } finally {
            PrayerSessionManager.discard(player.getUUID());
        }
        helper.succeed();
    }

    /** With no authority to bless, the rite is refused outright. */
    @GameTest(template = "empty")
    public static void blessing_rite_rejects_when_authority_none(GameTestHelper helper) {
        FakePlayer player = fakePlayer(helper);
        BlessingAuthority previous = BlessingAuthority.current();
        try {
            BlessingAuthority.setCurrent(subject -> Optional.empty());
            player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.WATER_VESSEL.get()));
            BlessingManager.StartResult result = BlessingManager.startRite(player, BLESSING_OF_WATER, InteractionHand.MAIN_HAND);
            helper.assertTrue(result == BlessingManager.StartResult.NOT_PERMITTED,
                    "Expected NOT_PERMITTED, got " + result);
            helper.assertTrue(PrayerSessionManager.session(player.getUUID()).isEmpty(),
                    "A session was created without authority");
        } finally {
            BlessingAuthority.setCurrent(previous);
            PrayerSessionManager.discard(player.getUUID());
        }
        helper.succeed();
    }

    /** A completed rite stamps who blessed what, under whose authority, and when. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void blessing_completion_stamps_provenance(GameTestHelper helper) {
        FakePlayer player = fakePlayer(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.WATER_VESSEL.get()));

        helper.startSequence()
                .thenExecute(() -> {
                    BlessingManager.StartResult result = BlessingManager.startRite(player, BLESSING_OF_WATER, InteractionHand.MAIN_HAND);
                    helper.assertTrue(result == BlessingManager.StartResult.STARTED,
                            "Expected STARTED, got " + result);
                })
                .thenExecuteAfter(15, () -> PrayerSessionManager.advance(player))
                .thenExecuteAfter(45, () -> PrayerSessionManager.advance(player))
                .thenExecuteAfter(15, () -> PrayerSessionManager.advance(player))
                .thenExecuteAfter(15, () -> {
                    PrayerSessionManager.AdvanceResult result = PrayerSessionManager.advance(player);
                    helper.assertTrue(result == PrayerSessionManager.AdvanceResult.COMPLETED,
                            "Expected COMPLETED, got " + result);

                    ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
                    helper.assertTrue(BlessingRecord.isBlessed(held), "The vessel was not blessed");
                    BlessingRecord record = BlessingRecord.read(held)
                            .orElseThrow(() -> new IllegalStateException("blessing record unreadable"));
                    helper.assertTrue(BLESSING_OF_WATER.equals(record.rite()),
                            "Wrong rite recorded: " + record.rite());
                    helper.assertTrue(BlessingAuthority.LAY_PLAYER.equals(record.authority()),
                            "Wrong authority recorded: " + record.authority());
                    helper.assertTrue(player.getUUID().equals(record.ministerUuid()),
                            "Minister uuid missing or wrong");
                    helper.assertTrue(record.gameTime() > 0L, "No game time recorded");
                })
                .thenSucceed();
    }

    /** Swapping the held item mid-rite leaves the replacement unblessed. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void blessing_completion_rejects_swapped_item(GameTestHelper helper) {
        FakePlayer player = fakePlayer(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.WATER_VESSEL.get()));

        helper.startSequence()
                .thenExecute(() -> {
                    BlessingManager.StartResult result = BlessingManager.startRite(player, BLESSING_OF_WATER, InteractionHand.MAIN_HAND);
                    helper.assertTrue(result == BlessingManager.StartResult.STARTED,
                            "Expected STARTED, got " + result);
                    // The object leaves the hand while the prayer is still being prayed.
                    player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE));
                })
                .thenExecuteAfter(15, () -> PrayerSessionManager.advance(player))
                .thenExecuteAfter(45, () -> PrayerSessionManager.advance(player))
                .thenExecuteAfter(15, () -> PrayerSessionManager.advance(player))
                .thenExecuteAfter(15, () -> {
                    PrayerSessionManager.AdvanceResult result = PrayerSessionManager.advance(player);
                    helper.assertTrue(result == PrayerSessionManager.AdvanceResult.COMPLETED,
                            "Expected COMPLETED, got " + result);
                    ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
                    helper.assertTrue(!BlessingRecord.isBlessed(held),
                            "A swapped-in item was blessed anyway");
                })
                .thenSucceed();
    }

    /** The last sprinkling spends the water and leaves the empty vessel behind. */
    @GameTest(template = "empty")
    public static void holy_water_sprinkle_consumes_use_and_returns_empty_vessel(GameTestHelper helper) {
        FakePlayer player = fakePlayer(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, blessedVessel(1));

        boolean sprinkled = WaterVesselItem.sprinkle(player, InteractionHand.MAIN_HAND,
                player.getX(), player.getY(), player.getZ());
        helper.assertTrue(sprinkled, "The sprinkling did not happen");
        helper.assertTrue(player.getItemInHand(InteractionHand.MAIN_HAND).is(ModItems.EMPTY_VESSEL.get()),
                "The spent vessel did not become an empty vessel");
        helper.succeed();
    }

    /** Blessed water reads as holy water; unblessed water does not. */
    @GameTest(template = "empty")
    public static void blessed_water_vessel_is_named_holy_water(GameTestHelper helper) {
        ItemStack blessed = blessedVessel(4);
        Component name = ModItems.WATER_VESSEL.get().getName(blessed);
        helper.assertTrue(name.getContents() instanceof TranslatableContents contents
                        && "item.holycraft.holy_water".equals(contents.getKey()),
                "Blessed water is not named holy water: " + name.getString());

        ItemStack plain = new ItemStack(ModItems.WATER_VESSEL.get());
        Component plainName = ModItems.WATER_VESSEL.get().getName(plain);
        helper.assertTrue(plainName.getContents() instanceof TranslatableContents plainContents
                        && "item.holycraft.water_vessel".equals(plainContents.getKey()),
                "Unblessed water changed its name: " + plainName.getString());
        helper.succeed();
    }

    /** A recorded action lands in the journal and can be recorded again later. */
    @GameTest(template = "empty")
    public static void charity_record_increments_journal_and_syncs(GameTestHelper helper) {
        FakePlayer player = fakePlayer(helper);

        CharityActions.RecordResult first = CharityActions.record(player, CharityActionIds.SHARE_FOOD, null);
        CharityActions.RecordResult second = CharityActions.record(player, CharityActionIds.SHARE_FOOD, null);
        helper.assertTrue(first == CharityActions.RecordResult.RECORDED, "First record was " + first);
        helper.assertTrue(second == CharityActions.RecordResult.RECORDED, "Second record was " + second);

        FaithProfile profile = player.getCapability(FaithCapabilities.FAITH_PROFILE)
                .orElseThrow(() -> new IllegalStateException("no faith profile"));
        int count = profile.charityJournal().entry(CharityActionIds.SHARE_FOOD).count();
        helper.assertTrue(count == 2, "Expected 2 recorded actions, got " + count);
        helper.succeed();
    }

    /** The same deed towards the same person twice in a row is one deed, not two. */
    @GameTest(template = "empty")
    public static void charity_repeat_same_target_is_ignored_within_interval(GameTestHelper helper) {
        FakePlayer player = fakePlayer(helper);
        FakePlayer recipient = fakePlayer(helper);

        CharityActions.RecordResult first = CharityActions.record(player, CharityActionIds.SHARE_FOOD, recipient);
        CharityActions.RecordResult second = CharityActions.record(player, CharityActionIds.SHARE_FOOD, recipient);
        helper.assertTrue(first == CharityActions.RecordResult.RECORDED, "First record was " + first);
        helper.assertTrue(second == CharityActions.RecordResult.REPEAT_IGNORED, "Second record was " + second);

        FaithProfile profile = player.getCapability(FaithCapabilities.FAITH_PROFILE)
                .orElseThrow(() -> new IllegalStateException("no faith profile"));
        int count = profile.charityJournal().entry(CharityActionIds.SHARE_FOOD).count();
        helper.assertTrue(count == 1, "Expected 1 recorded action, got " + count);
        helper.succeed();
    }

    /** A listener that vetoes the event leaves the journal untouched. */
    @GameTest(template = "empty")
    public static void charity_cancelled_event_is_not_recorded(GameTestHelper helper) {
        FakePlayer player = fakePlayer(helper);
        Consumer<CharitableActionEvent> veto = event -> event.setCanceled(true);
        MinecraftForge.EVENT_BUS.addListener(veto);
        try {
            CharityActions.RecordResult result = CharityActions.record(player, CharityActionIds.SHARE_FOOD, null);
            helper.assertTrue(result == CharityActions.RecordResult.CANCELLED, "Record was " + result);

            FaithProfile profile = player.getCapability(FaithCapabilities.FAITH_PROFILE)
                    .orElseThrow(() -> new IllegalStateException("no faith profile"));
            int count = profile.charityJournal().entry(CharityActionIds.SHARE_FOOD).count();
            helper.assertTrue(count == 0, "A cancelled action was recorded anyway: " + count);
        } finally {
            MinecraftForge.EVENT_BUS.unregister(veto);
        }
        helper.succeed();
    }

    /** Sneak-using bread on another player hands the bread over and records the deed. */
    @GameTest(template = "empty")
    public static void share_food_transfers_item_and_records(GameTestHelper helper) {
        FakePlayer actor = fakePlayer(helper);
        FakePlayer recipient = fakePlayer(helper);
        BlockPos meeting = helper.absolutePos(new BlockPos(1, 1, 1));
        actor.moveTo(meeting.getX(), meeting.getY(), meeting.getZ());
        recipient.moveTo(meeting.getX() + 1, meeting.getY(), meeting.getZ());
        actor.setShiftKeyDown(true);
        recipient.setShiftKeyDown(true);
        actor.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BREAD, 3));

        MinecraftForge.EVENT_BUS.post(
                new PlayerInteractEvent.EntityInteract(actor, InteractionHand.MAIN_HAND, recipient));

        ItemStack held = actor.getItemInHand(InteractionHand.MAIN_HAND);
        helper.assertTrue(held.is(Items.BREAD) && held.getCount() == 2,
                "The giver kept the wrong amount of bread: " + held.getCount());
        helper.assertTrue(recipient.getInventory().countItem(Items.BREAD) == 1,
                "The recipient did not receive exactly one bread");

        FaithProfile profile = actor.getCapability(FaithCapabilities.FAITH_PROFILE)
                .orElseThrow(() -> new IllegalStateException("no faith profile"));
        int count = profile.charityJournal().entry(CharityActionIds.SHARE_FOOD).count();
        helper.assertTrue(count == 1, "Expected 1 recorded action, got " + count);
        helper.succeed();
    }

    /** A prayer offered for an intention records that intention once on completion. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void intention_recorded_on_prayer_completion(GameTestHelper helper) {
        FakePlayer player = fakePlayer(helper);

        helper.startSequence()
                .thenExecute(() -> {
                    PrayerSessionManager.StartResult result =
                            PrayerSessionManager.start(player, MORNING_OFFERING, Optional.of(FOR_PEACE));
                    helper.assertTrue(result == PrayerSessionManager.StartResult.STARTED,
                            "Expected STARTED, got " + result);
                })
                .thenExecuteAfter(15, () -> PrayerSessionManager.advance(player))
                .thenExecuteAfter(70, () -> PrayerSessionManager.advance(player))
                .thenExecuteAfter(15, () -> {
                    PrayerSessionManager.AdvanceResult result = PrayerSessionManager.advance(player);
                    helper.assertTrue(result == PrayerSessionManager.AdvanceResult.COMPLETED,
                            "Expected COMPLETED, got " + result);
                    FaithProfile profile = player.getCapability(FaithCapabilities.FAITH_PROFILE)
                            .orElseThrow(() -> new IllegalStateException("faith profile missing"));
                    PrayerRecord record = profile.intentionHistory().get(FOR_PEACE);
                    helper.assertTrue(record != null, "The intention was not recorded at all");
                    helper.assertTrue(record.completions() == 1,
                            "Expected 1 recorded intention, got " + record.completions());
                })
                .thenSucceed();
    }

    /** The set of intentions is closed: an id no datapack defines refuses the start. */
    @GameTest(template = "empty")
    public static void intention_unknown_id_rejected(GameTestHelper helper) {
        FakePlayer player = fakePlayer(helper);
        ResourceLocation unknown = new ResourceLocation(HolyCraft.MOD_ID, "nope");

        PrayerSessionManager.StartResult result =
                PrayerSessionManager.start(player, MORNING_OFFERING, Optional.of(unknown));
        helper.assertTrue(result == PrayerSessionManager.StartResult.UNKNOWN_INTENTION,
                "Expected UNKNOWN_INTENTION, got " + result);
        helper.assertTrue(PrayerSessionManager.session(player.getUUID()).isEmpty(),
                "A session was created for an unknown intention");
        helper.succeed();
    }

    /** With storage switched off, a completed prayer records nothing about the intention. */
    @GameTest(template = "empty")
    public static void intention_not_stored_when_disabled(GameTestHelper helper) {
        FakePlayer player = fakePlayer(helper);

        PrayerSessionManager.start(player, MORNING_OFFERING, Optional.of(FOR_PEACE));
        PrayerSession session = PrayerSessionManager.session(player.getUUID())
                .orElseThrow(() -> new IllegalStateException("session missing after start"));
        // Exercise a completed, registered session rather than bypassing the final step.
        while (!session.isLastStep()) session.advance(helper.getLevel().getGameTime() - 1000L);
        PrayerSessionManager.complete(player, session, helper.getLevel().getGameTime(), false);
        PrayerSessionManager.discard(player.getUUID());

        FaithProfile profile = player.getCapability(FaithCapabilities.FAITH_PROFILE)
                .orElseThrow(() -> new IllegalStateException("faith profile missing"));
        helper.assertTrue(profile.intentionHistory().isEmpty(),
                "An intention was stored although storage is disabled");
        helper.assertTrue(profile.totalPrayersCompleted() == 1, "The prayer itself did not complete");
        helper.succeed();
    }

    /** A rosary put down and picked up again keeps what it was being offered for. */
    @GameTest(template = "empty", timeoutTicks = 8000)
    public static void intention_survives_rosary_resume(GameTestHelper helper) {
        FakePlayer player = fakePlayer(helper);
        int total = joyfulSequence(helper).size();

        var sequence = helper.startSequence()
                .thenExecute(() -> {
                    RosarySessionManager.StartResult result =
                            RosarySessionManager.start(player, JOYFUL, false, Optional.of(FOR_PEACE));
                    helper.assertTrue(result == RosarySessionManager.StartResult.STARTED,
                            "Expected STARTED, got " + result);
                })
                .thenExecuteAfter(beadInterval(helper, 0), () -> RosarySessionManager.advance(player))
                // The logout/death path: the place and the intention are put down together.
                .thenExecute(() -> RosarySessionManager.suspend(player))
                .thenExecute(() -> {
                    RosarySessionManager.StartResult result =
                            RosarySessionManager.start(player, JOYFUL, true, Optional.empty());
                    helper.assertTrue(result == RosarySessionManager.StartResult.RESUMED,
                            "Expected RESUMED, got " + result);
                    RosarySession resumed = RosarySessionManager.session(player.getUUID())
                            .orElseThrow(() -> new IllegalStateException("session missing after resume"));
                    helper.assertTrue(resumed.intentionId().equals(Optional.of(FOR_PEACE)),
                            "The bookmark did not carry the intention back into the session");
                });
        // One confirmation per remaining bead; the resume picked up at bead 1.
        for (int bead = 1; bead < total - 1; bead++) {
            sequence = sequence.thenExecuteAfter(beadInterval(helper, bead), () -> RosarySessionManager.advance(player));
        }
        sequence.thenExecuteAfter(beadInterval(helper, total - 1), () -> {
            RosarySessionManager.AdvanceResult result = RosarySessionManager.advance(player);
            helper.assertTrue(result == RosarySessionManager.AdvanceResult.COMPLETED,
                    "Expected COMPLETED on the last bead, got " + result);
            FaithProfile profile = player.getCapability(FaithCapabilities.FAITH_PROFILE)
                    .orElseThrow(() -> new IllegalStateException("faith profile missing"));
            PrayerRecord record = profile.intentionHistory().get(FOR_PEACE);
            helper.assertTrue(record != null && record.completions() == 1,
                    "The resumed rosary lost its intention");
        }).thenSucceed();
    }

    /** A schema 2 profile loads with an empty intention history and is rewritten as schema 3. */
    @GameTest(template = "empty")
    public static void faith_profile_schema2_loads_empty_intentions(GameTestHelper helper) {
        // Hand-built schema 2 tag: what the previous version wrote, with no IntentionHistory key.
        CompoundTag v2 = new CompoundTag();
        v2.putInt("SchemaVersion", 2);
        v2.putInt("TotalPrayersCompleted", 1);
        ListTag prayers = new ListTag();
        CompoundTag entry = new CompoundTag();
        entry.putString("Id", MORNING_OFFERING.toString());
        entry.putInt("Completions", 1);
        entry.putLong("LastCompletedGameTime", 12L);
        prayers.add(entry);
        v2.put("PrayerHistory", prayers);

        FaithProfile profile = new FaithProfile();
        profile.deserializeNBT(v2);

        helper.assertTrue(profile.intentionHistory().isEmpty(),
                "A schema 2 profile must have an empty intention history");
        helper.assertTrue(profile.prayerRecord(MORNING_OFFERING).completions() == 1,
                "Schema 2 prayer history was lost");
        helper.assertTrue(profile.serializeNBT().getInt("SchemaVersion") == FaithProfile.CURRENT_SCHEMA_VERSION,
                "Profile was not rewritten at the current schema version");
        helper.succeed();
    }

    /** The Curios item tags load and place the wearables even with Curios absent. */
    @GameTest(template = "empty")
    public static void curios_tags_load_without_curios(GameTestHelper helper) {
        TagKey<net.minecraft.world.item.Item> necklace =
                TagKey.create(Registries.ITEM, new ResourceLocation("curios", "necklace"));
        TagKey<net.minecraft.world.item.Item> charm =
                TagKey.create(Registries.ITEM, new ResourceLocation("curios", "charm"));

        helper.assertTrue(ModItems.HAND_CRUCIFIX.get().getDefaultInstance().is(necklace),
                "The hand crucifix is not in curios:necklace");
        helper.assertTrue(ModItems.MEDAL.get().getDefaultInstance().is(necklace),
                "The medal is not in curios:necklace");
        helper.assertTrue(ModItems.ROSARY.get().getDefaultInstance().is(charm),
                "The rosary is not in curios:charm");
        helper.succeed();
    }

    /** A medal is blessable: the rite for objects runs over it and stamps it. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void medal_accepts_blessing_of_objects(GameTestHelper helper) {
        FakePlayer player = fakePlayer(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.MEDAL.get()));
        // The rite for objects asks for holy water in the other hand.
        player.setItemInHand(InteractionHand.OFF_HAND, blessedVessel(4));

        helper.startSequence()
                .thenExecute(() -> {
                    BlessingManager.StartResult result =
                            BlessingManager.startRite(player, BLESSING_OF_OBJECTS, InteractionHand.MAIN_HAND);
                    helper.assertTrue(result == BlessingManager.StartResult.STARTED,
                            "Expected STARTED, got " + result);
                })
                .thenExecuteAfter(15, () -> PrayerSessionManager.advance(player))
                .thenExecuteAfter(45, () -> PrayerSessionManager.advance(player))
                .thenExecuteAfter(15, () -> PrayerSessionManager.advance(player))
                .thenExecuteAfter(15, () -> {
                    PrayerSessionManager.AdvanceResult result = PrayerSessionManager.advance(player);
                    helper.assertTrue(result == PrayerSessionManager.AdvanceResult.COMPLETED,
                            "Expected COMPLETED, got " + result);
                    ItemStack held = player.getItemInHand(InteractionHand.MAIN_HAND);
                    helper.assertTrue(BlessingRecord.isBlessed(held), "The medal was not blessed");
                })
                .thenSucceed();
    }

    /** A water bucket fills the font to the brim and leaves an empty bucket; a rite draws it down. */
    @GameTest(template = "empty")
    public static void font_fills_from_water_bucket(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, ModBlocks.BAPTISMAL_FONT.get().defaultBlockState()
                .setValue(BaptismalFontBlock.WATER, 0));

        FakePlayer player = fakePlayer(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
        BlockPos absolute = helper.absolutePos(pos);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false);

        helper.getBlockState(pos).use(helper.getLevel(), player, InteractionHand.MAIN_HAND, hit);

        if (helper.getBlockState(pos).getValue(BaptismalFontBlock.WATER) != 3) {
            helper.fail("The font did not fill from a water bucket");
            return;
        }
        if (!player.getItemInHand(InteractionHand.MAIN_HAND).is(Items.BUCKET)) {
            helper.fail("The water bucket was not exchanged for an empty bucket");
            return;
        }

        BaptismalFontBlock.consumeOneLevel(helper.getLevel(), absolute);
        BaptismalFontBlock.consumeOneLevel(helper.getLevel(), absolute);
        if (helper.getBlockState(pos).getValue(BaptismalFontBlock.WATER) != 1) {
            helper.fail("Two rites did not draw two levels of water");
            return;
        }
        helper.assertTrue(BaptismalFontBlock.hasWater(helper.getBlockState(pos)),
                "A font with one level reported no water");

        helper.assertTrue(BaptismalFontBlock.consumeOneLevel(helper.getLevel(), absolute),
                "The last level of water could not be drawn");
        helper.assertTrue(!BaptismalFontBlock.consumeOneLevel(helper.getLevel(), absolute),
                "An empty font still gave up water");
        if (helper.getBlockState(pos).getValue(BaptismalFontBlock.WATER) != 0) {
            helper.fail("The font did not end up empty");
            return;
        }
        helper.succeed();
    }

    /** The altar block entity keeps its mirrored site state through a save/load and syncs it. */
    @GameTest(template = "empty")
    public static void altar_block_entity_round_trip(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, ModBlocks.ALTAR.get());

        if (!(helper.getBlockEntity(pos) instanceof AltarBlockEntity altar)) {
            helper.fail("The altar has no block entity");
            return;
        }

        UUID siteId = UUID.randomUUID();
        altar.setSiteState(siteId, true);

        CompoundTag tag = altar.saveWithoutMetadata();
        AltarBlockEntity restored = new AltarBlockEntity(helper.absolutePos(pos), helper.getBlockState(pos));
        restored.load(tag);

        if (!restored.siteId().map(siteId::equals).orElse(false)) {
            helper.fail("The site id did not survive the round trip: " + restored.siteId());
            return;
        }
        helper.assertTrue(restored.isDedicated(), "The dedicated flag did not survive the round trip");
        helper.assertTrue(altar.getUpdateTag().hasUUID("SiteId"),
                "The update tag sent to clients carries no site id");
        helper.succeed();
    }

    /**
     * A closed stone room with an altar in the middle of it: the smallest thing the church
     * validator is meant to recognize. Floor, four walls and a roof, nothing else.
     */
    private static BlockPos buildStoneRoom(GameTestHelper helper) {
        for (int x = 1; x <= 9; x++) {
            for (int z = 1; z <= 9; z++) {
                helper.setBlock(new BlockPos(x, 1, z), Blocks.STONE);
                helper.setBlock(new BlockPos(x, 6, z), Blocks.STONE);
            }
        }
        for (int y = 2; y <= 5; y++) {
            for (int x = 1; x <= 9; x++) {
                for (int z = 1; z <= 9; z++) {
                    boolean wall = x == 1 || x == 9 || z == 1 || z == 9;
                    helper.setBlock(new BlockPos(x, y, z), wall ? Blocks.STONE : Blocks.AIR);
                }
            }
        }
        BlockPos altar = new BlockPos(5, 2, 5);
        helper.setBlock(altar, ModBlocks.ALTAR.get());
        return altar;
    }

    /** Runs the sweep until the given site has been looked at, or every site has had a turn. */
    private static void sweepUntilRevalidated(GameTestHelper helper, ChurchSite site) {
        MinecraftServer server = helper.getLevel().getServer();
        int attempts = HolyCraftWorldData.get(server).sites().size() + 1;
        for (int attempt = 0; attempt < attempts; attempt++) {
            if (site.structureStatus() != ChurchStructureStatus.NEEDS_REVALIDATION) {
                return;
            }
            ChurchRegistry.sweepOne(server);
        }
    }

    /** An enclosed room around an altar is recognized, and the altar carries the site id. */
    @GameTest(template = "church_box")
    public static void church_registration_works(GameTestHelper helper) {
        BlockPos altar = buildStoneRoom(helper);
        BlockPos absoluteAltar = helper.absolutePos(altar);
        FakePlayer player = fakePlayer(helper);
        MinecraftServer server = helper.getLevel().getServer();

        ChurchRegistry.ChurchRegistrationResult result = ChurchRegistry.register(player, absoluteAltar);
        try {
            helper.assertTrue(result.success(), "Expected the room to be recognized, got " + result.messageKey());
            ChurchSite site = HolyCraftWorldData.get(server).site(result.siteId())
                    .orElseThrow(() -> new IllegalStateException("the recognized site is not on file"));
            helper.assertTrue(site.structureStatus() == ChurchStructureStatus.VALID,
                    "Expected VALID, got " + site.structureStatus());
            helper.assertTrue(site.altars().contains(absoluteAltar),
                    "The altar the site was registered from is not among its altars");
            helper.assertTrue(site.cellCount() >= 190 && site.cellCount() <= 196,
                    "Expected the enclosed volume to be the room interior, got " + site.cellCount());
            if (!(helper.getBlockEntity(altar) instanceof AltarBlockEntity altarEntity)) {
                helper.fail("The altar has no block entity");
                return;
            }
            helper.assertTrue(altarEntity.siteId().map(site.id()::equals).orElse(false),
                    "The altar does not mirror the site id, got " + altarEntity.siteId());
        } finally {
            if (result.siteId() != null) {
                ChurchRegistry.unregister(server, result.siteId());
            }
        }
        helper.succeed();
    }

    /** A room with no roof is not a room: recognition is refused and nothing is recorded. */
    @GameTest(template = "church_box")
    public static void church_registration_fails_when_open_to_sky(GameTestHelper helper) {
        BlockPos altar = buildStoneRoom(helper);
        for (int x = 1; x <= 9; x++) {
            for (int z = 1; z <= 9; z++) {
                helper.setBlock(new BlockPos(x, 6, z), Blocks.AIR);
            }
        }
        FakePlayer player = fakePlayer(helper);
        MinecraftServer server = helper.getLevel().getServer();
        int before = HolyCraftWorldData.get(server).sites().size();

        ChurchRegistry.ChurchRegistrationResult result =
                ChurchRegistry.register(player, helper.absolutePos(altar));
        helper.assertTrue(!result.success(), "An open room was recognized as a church");
        helper.assertTrue("holycraft.church.not_enclosed".equals(result.messageKey()),
                "Expected not_enclosed, got " + result.messageKey());
        helper.assertTrue(HolyCraftWorldData.get(server).sites().size() == before,
                "A site was recorded for a room open to the sky");
        helper.succeed();
    }

    /**
     * Damage flags the site, the sweep finds it invalid, and a repair brings it back. The
     * altar keeps the site id throughout: a broken wall does not unmake the church.
     */
    @GameTest(template = "church_box")
    public static void church_site_flagged_on_break_and_revalidates(GameTestHelper helper) {
        BlockPos altar = buildStoneRoom(helper);
        FakePlayer player = fakePlayer(helper);
        ServerLevel level = helper.getLevel();
        MinecraftServer server = level.getServer();

        ChurchRegistry.ChurchRegistrationResult result =
                ChurchRegistry.register(player, helper.absolutePos(altar));
        helper.assertTrue(result.success(), "Expected the room to be recognized, got " + result.messageKey());
        ChurchSite site = HolyCraftWorldData.get(server).site(result.siteId())
                .orElseThrow(() -> new IllegalStateException("the recognized site is not on file"));

        try {
            BlockPos wall = new BlockPos(1, 3, 5);
            BlockPos absoluteWall = helper.absolutePos(wall);
            MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(
                    level, absoluteWall, helper.getBlockState(wall), player));
            helper.setBlock(wall, Blocks.AIR);
            helper.assertTrue(site.structureStatus() == ChurchStructureStatus.NEEDS_REVALIDATION,
                    "A broken wall did not flag the site, status is " + site.structureStatus());

            sweepUntilRevalidated(helper, site);
            helper.assertTrue(site.structureStatus() == ChurchStructureStatus.INVALID,
                    "Expected INVALID after the wall was broken, got " + site.structureStatus());

            helper.setBlock(wall, Blocks.STONE);
            ChurchRegistry.flagForRevalidation(level, absoluteWall);
            helper.assertTrue(site.structureStatus() == ChurchStructureStatus.NEEDS_REVALIDATION,
                    "The repair did not flag the site, status is " + site.structureStatus());
            sweepUntilRevalidated(helper, site);
            helper.assertTrue(site.structureStatus() == ChurchStructureStatus.VALID,
                    "Expected VALID once the wall was repaired, got " + site.structureStatus());

            if (!(helper.getBlockEntity(altar) instanceof AltarBlockEntity altarEntity)) {
                helper.fail("The altar has no block entity");
                return;
            }
            helper.assertTrue(altarEntity.siteId().map(site.id()::equals).orElse(false),
                    "The altar lost its site id while the building was damaged");
        } finally {
            ChurchRegistry.unregister(server, site.id());
        }
        helper.succeed();
    }

    /** A file written before the current schema is upgraded on load, and stamped as upgraded. */
    @GameTest(template = "church_box")
    public static void saveddata_schema_migration(GameTestHelper helper) {
        ChurchSite site = sampleChurchSite(helper);
        CompoundTag tag = new CompoundTag();
        tag.putInt("SchemaVersion", 0);
        ListTag sites = new ListTag();
        sites.add(site.save());
        tag.put("Sites", sites);

        HolyCraftWorldData data = HolyCraftWorldData.load(tag);
        helper.assertTrue(data.lastMigratedFrom() == 0,
                "Expected the migration to be stamped from schema 0, got " + data.lastMigratedFrom());
        helper.assertTrue(data.isDirty(), "The upgraded data was not marked for writing back");
        helper.assertTrue(data.site(site.id()).isPresent(), "The site did not survive the migration");
        helper.assertTrue(data.save(new CompoundTag()).getInt("SchemaVersion")
                        == HolyCraftWorldData.CURRENT_SCHEMA_VERSION,
                "The upgraded data was written back at the old schema version");
        helper.succeed();
    }

    /** Everything a site persists survives a round trip, dedication and fixture lists included. */
    @GameTest(template = "church_box")
    public static void church_site_nbt_round_trip(GameTestHelper helper) {
        ChurchSite before = sampleChurchSite(helper);
        ChurchSite after = ChurchSite.load(before.save())
                .orElseThrow(() -> new IllegalStateException("a saved church site did not load back"));
        helper.assertTrue(before.equalsPersisted(after), "A church site changed on a round trip");
        helper.assertTrue(after.derivedStatus() == ChurchDerivedStatus.DEDICATED,
                "Expected a dedicated site, got " + after.derivedStatus());
        helper.succeed();
    }

    /** A fully populated site, so a round trip exercises every persisted field. */
    private static ChurchSite sampleChurchSite(GameTestHelper helper) {
        return new ChurchSite(
                UUID.randomUUID(),
                helper.getLevel().dimension(),
                new BlockPos(5, 2, 5),
                new BoundingBox(1, 1, 1, 9, 6, 9),
                195,
                List.of(new BlockPos(5, 2, 5)),
                List.of(new BlockPos(3, 2, 3)),
                123456789L,
                ChurchStructureStatus.VALID,
                new DedicationRecord(DedicationRecord.CURRENT_SCHEMA_VERSION,
                        UUID.fromString("00000000-0000-0000-0000-000000000004"),
                        "Minister", "operator", 4321L),
                UUID.fromString("00000000-0000-0000-0000-000000000005"),
                "Registrant",
                1000L,
                2000L);
    }

    // ---- Baptism rite -------------------------------------------------------------------

    /** A filled font, a minister, a candidate, and an authority that says yes. */
    private record BaptismFixture(BlockPos fontPos, FakePlayer minister, FakePlayer candidate,
                                  RiteAuthority previousAuthority) {
    }

    /**
     * Sets a rite up the way a server would find it: a font with water, two people standing
     * by it, and a permissive authority in place of the configured one. Every exit path must
     * put the previous authority back through {@link #tearDownBaptism}.
     */
    private static BaptismFixture setUpBaptism(GameTestHelper helper) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, ModBlocks.BAPTISMAL_FONT.get().defaultBlockState()
                .setValue(BaptismalFontBlock.WATER, 3));
        BlockPos fontPos = helper.absolutePos(pos);

        RiteAuthority previous = RiteAuthority.current();
        RiteAuthority.setCurrent((player, scope) -> Optional.of("test_minister"));
        RiteSessionManager.clearAll();
        // The tests drive the steps directly; the anti-spam interval has nothing to protect here.
        RiteSessionManager.setMinStepIntervalOverride(0);

        return new BaptismFixture(fontPos,
                nearFont(helper, fontPos, 1.5D, 0.0D),
                nearFont(helper, fontPos, -1.5D, 0.0D),
                previous);
    }

    /** A fresh player standing the given offset from the font. */
    private static FakePlayer nearFont(GameTestHelper helper, BlockPos fontPos, double dx, double dz) {
        FakePlayer player = fakePlayer(helper);
        Vec3 center = Vec3.atCenterOf(fontPos);
        player.moveTo(center.x + dx, fontPos.getY(), center.z + dz);
        return player;
    }

    private static void tearDownBaptism(BaptismFixture fixture) {
        RiteSessionManager.clearAll();
        RiteAuthority.setCurrent(fixture.previousAuthority());
    }

    private static FaithProfile profileOf(FakePlayer player) {
        return player.getCapability(FaithCapabilities.FAITH_PROFILE)
                .orElseThrow(() -> new IllegalStateException("faith profile missing on a test player"));
    }

    /** Walks a started rite through consent, readiness and the font. */
    private static void celebrate(BaptismFixture fixture, RiteSession session, FakePlayer candidate) {
        RiteSessionManager.act(candidate, session.id(), RiteClientAction.CONFIRM);
        RiteSessionManager.act(fixture.minister(), session.id(), RiteClientAction.CONFIRM);
        RiteSessionManager.useFixture(fixture.minister(), fixture.fontPos());
    }

    /** A sacrament rite with no candidate, or with the minister as candidate, is not a rite. */
    @GameTest(template = "empty")
    public static void baptism_requires_candidate(GameTestHelper helper) {
        BaptismFixture fixture = setUpBaptism(helper);
        try {
            RiteSessionManager.StartResult noCandidate = RiteSessionManager.start(
                    fixture.minister(), BAPTISM, null, List.of(), fixture.fontPos());
            helper.assertTrue(!noCandidate.success()
                            && noCandidate.messageKey().equals("holycraft.rite.candidate_required"),
                    "A Baptism without a candidate was not refused: " + noCandidate.messageKey());

            RiteSessionManager.StartResult self = RiteSessionManager.start(
                    fixture.minister(), BAPTISM, fixture.minister(), List.of(), fixture.fontPos());
            helper.assertTrue(!self.success()
                            && self.messageKey().equals("holycraft.rite.cannot_baptize_self"),
                    "A minister baptizing themselves was not refused: " + self.messageKey());

            helper.assertTrue(RiteSessionManager.activeSessionCount() == 0,
                    "A refused rite left a session behind");
            helper.succeed();
        } finally {
            tearDownBaptism(fixture);
        }
    }

    /** The whole rite: consent, readiness, the font — one record written, one level drawn. */
    @GameTest(template = "empty")
    public static void baptism_completes_with_font_and_consumes_water(GameTestHelper helper) {
        BaptismFixture fixture = setUpBaptism(helper);
        try {
            RiteSessionManager.StartResult started = RiteSessionManager.start(
                    fixture.minister(), BAPTISM, fixture.candidate(), List.of(), fixture.fontPos());
            helper.assertTrue(started.success() && started.session() != null,
                    "The rite did not start: " + started.messageKey());
            RiteSession session = started.session();

            helper.assertTrue(RiteSessionManager.act(fixture.candidate(), session.id(),
                            RiteClientAction.CONFIRM).accepted(),
                    "The consent of the candidate was not accepted");
            helper.assertTrue(RiteSessionManager.act(fixture.minister(), session.id(),
                            RiteClientAction.CONFIRM).accepted(),
                    "The confirmation of the minister was not accepted");
            helper.assertTrue(RiteSessionManager.useFixture(fixture.minister(), fixture.fontPos()).accepted(),
                    "The use of the font was not accepted");

            SacramentRecord record = profileOf(fixture.candidate()).getSacramentRecord(BAPTISM)
                    .orElseThrow(() -> new IllegalStateException("no Baptism record was written"));
            helper.assertTrue(fixture.minister().getUUID().equals(record.ministerUuid()),
                    "The record names the wrong minister");
            helper.assertTrue("test_minister".equals(record.authority()),
                    "The record carries the wrong authority: " + record.authority());

            helper.assertTrue(helper.getBlockState(new BlockPos(1, 1, 1))
                            .getValue(BaptismalFontBlock.WATER) == 2,
                    "The rite did not draw exactly one level of water");
            helper.assertTrue(!RiteSessionManager.hasSession(fixture.minister().getUUID())
                            && !RiteSessionManager.hasSession(fixture.candidate().getUUID()),
                    "A completed rite left its participants in a session");
            helper.succeed();
        } finally {
            tearDownBaptism(fixture);
        }
    }

    /** A sacrament already recorded is refused at the start, and again in mid-rite. */
    @GameTest(template = "empty")
    public static void baptism_refuses_duplicate_record(GameTestHelper helper) {
        BaptismFixture fixture = setUpBaptism(helper);
        try {
            RiteSessionManager.StartResult first = RiteSessionManager.start(
                    fixture.minister(), BAPTISM, fixture.candidate(), List.of(), fixture.fontPos());
            helper.assertTrue(first.success(), "The first rite did not start: " + first.messageKey());
            celebrate(fixture, first.session(), fixture.candidate());
            helper.assertTrue(profileOf(fixture.candidate()).hasSacramentRecord(BAPTISM),
                    "The first rite wrote no record");

            // A fresh minister each time, because an invitation has its own cooldown.
            FakePlayer secondMinister = nearFont(helper, fixture.fontPos(), 1.5D, 1.0D);
            RiteSessionManager.StartResult again = RiteSessionManager.start(
                    secondMinister, BAPTISM, fixture.candidate(), List.of(), fixture.fontPos());
            helper.assertTrue(!again.success()
                            && again.messageKey().equals("holycraft.rite.candidate_record_exists"),
                    "A second Baptism was not refused at the start: " + again.messageKey());

            FakePlayer thirdMinister = nearFont(helper, fixture.fontPos(), 1.5D, -1.0D);
            FakePlayer otherCandidate = nearFont(helper, fixture.fontPos(), -1.5D, 1.0D);
            RiteSessionManager.StartResult midway = RiteSessionManager.start(
                    thirdMinister, BAPTISM, otherCandidate, List.of(), fixture.fontPos());
            helper.assertTrue(midway.success(), "The second rite did not start: " + midway.messageKey());

            RiteSessionManager.act(otherCandidate, midway.session().id(), RiteClientAction.CONFIRM);
            // The record appears while the rite is under way; the rite must notice.
            profileOf(otherCandidate).putSacramentRecord(BAPTISM, sampleSacramentRecord(BAPTISM));
            RiteSessionManager.ActResult refused = RiteSessionManager.act(
                    thirdMinister, midway.session().id(), RiteClientAction.CONFIRM);
            helper.assertTrue(!refused.accepted()
                            && refused.messageKey().equals("holycraft.rite.cancelled.record_exists"),
                    "The rite continued past an existing record: " + refused.messageKey());
            helper.assertTrue(RiteSessionManager.activeSessionCount() == 0,
                    "The cancelled rite left a session behind");
            helper.assertTrue(helper.getBlockState(new BlockPos(1, 1, 1))
                            .getValue(BaptismalFontBlock.WATER) == 2,
                    "A rite that wrote nothing still drew water from the font");
            helper.succeed();
        } finally {
            tearDownBaptism(fixture);
        }
    }

    /** A written record is part of the profile: it survives a save/load and a death clone. */
    @GameTest(template = "empty")
    public static void baptism_record_survives_reload(GameTestHelper helper) {
        BaptismFixture fixture = setUpBaptism(helper);
        try {
            RiteSessionManager.StartResult started = RiteSessionManager.start(
                    fixture.minister(), BAPTISM, fixture.candidate(), List.of(), fixture.fontPos());
            helper.assertTrue(started.success(), "The rite did not start: " + started.messageKey());
            celebrate(fixture, started.session(), fixture.candidate());

            FaithProfile before = profileOf(fixture.candidate());
            FaithProfile reloaded = new FaithProfile();
            reloaded.deserializeNBT(before.serializeNBT());
            helper.assertTrue(reloaded.hasSacramentRecord(BAPTISM),
                    "The Baptism record did not survive a save and load");

            FaithProfile copied = new FaithProfile();
            copied.copyFrom(before);
            helper.assertTrue(copied.hasSacramentRecord(BAPTISM),
                    "The Baptism record did not survive being copied onto a respawned player");
            helper.succeed();
        } finally {
            tearDownBaptism(fixture);
        }
    }

    /** An emptied font stops the rite it was carrying, and nothing is written. */
    @GameTest(template = "empty")
    public static void baptism_cancels_when_font_emptied(GameTestHelper helper) {
        BaptismFixture fixture = setUpBaptism(helper);
        try {
            RiteSessionManager.StartResult started = RiteSessionManager.start(
                    fixture.minister(), BAPTISM, fixture.candidate(), List.of(), fixture.fontPos());
            helper.assertTrue(started.success(), "The rite did not start: " + started.messageKey());
            RiteSessionManager.act(fixture.candidate(), started.session().id(), RiteClientAction.CONFIRM);

            helper.setBlock(new BlockPos(1, 1, 1), ModBlocks.BAPTISMAL_FONT.get().defaultBlockState()
                    .setValue(BaptismalFontBlock.WATER, 0));

            RiteSessionManager.ActResult result = RiteSessionManager.act(
                    fixture.minister(), started.session().id(), RiteClientAction.CONFIRM);
            helper.assertTrue(!result.accepted()
                            && result.messageKey().equals("holycraft.rite.cancelled.fixture_needs_water"),
                    "An emptied font did not stop the rite: " + result.messageKey());
            helper.assertTrue(RiteSessionManager.activeSessionCount() == 0,
                    "The cancelled rite left a session behind");
            helper.assertTrue(!profileOf(fixture.candidate()).hasSacramentRecord(BAPTISM),
                    "A cancelled rite still wrote a record");
            helper.succeed();
        } finally {
            tearDownBaptism(fixture);
        }
    }

    /** An authority that permits nobody permits nobody: the rite never starts. */
    @GameTest(template = "empty")
    public static void baptism_rejects_minister_without_authority(GameTestHelper helper) {
        BaptismFixture fixture = setUpBaptism(helper);
        try {
            RiteAuthority.setCurrent((player, scope) -> Optional.empty());
            RiteSessionManager.StartResult result = RiteSessionManager.start(
                    fixture.minister(), BAPTISM, fixture.candidate(), List.of(), fixture.fontPos());
            helper.assertTrue(!result.success()
                            && result.messageKey().equals("holycraft.rite.minister_not_permitted"),
                    "A minister with no authority was allowed to begin: " + result.messageKey());
            helper.assertTrue(RiteSessionManager.activeSessionCount() == 0,
                    "A refused rite left a session behind");
            helper.succeed();
        } finally {
            tearDownBaptism(fixture);
        }
    }

    /** A rite nobody continues is dropped whole, leaving neither state nor record. */
    @GameTest(template = "empty")
    public static void baptism_times_out_cleanly(GameTestHelper helper) {
        BaptismFixture fixture = setUpBaptism(helper);
        try {
            RiteSessionManager.StartResult started = RiteSessionManager.start(
                    fixture.minister(), BAPTISM, fixture.candidate(), List.of(), fixture.fontPos());
            helper.assertTrue(started.success(), "The rite did not start: " + started.messageKey());

            long timedOut = helper.getLevel().getGameTime()
                    + HolyCraftServerConfig.RITE_SESSION_TIMEOUT_TICKS.get() + 1L;
            RiteSessionManager.sweepIdleSessions(timedOut);

            helper.assertTrue(RiteSessionManager.activeSessionCount() == 0,
                    "An idle rite was not swept away");
            helper.assertTrue(RiteSessionManager.trackedPlayerCount() == 0,
                    "A swept rite still holds its participants");
            helper.assertTrue(!profileOf(fixture.candidate()).hasSacramentRecord(BAPTISM),
                    "A rite that timed out still wrote a record");
            helper.succeed();
        } finally {
            tearDownBaptism(fixture);
        }
    }

    /** A rite somebody else is in is not theirs to confirm, and saying so changes nothing. */
    @GameTest(template = "empty")
    public static void rite_action_from_non_participant_ignored(GameTestHelper helper) {
        BaptismFixture fixture = setUpBaptism(helper);
        try {
            RiteSessionManager.StartResult started = RiteSessionManager.start(
                    fixture.minister(), BAPTISM, fixture.candidate(), List.of(), fixture.fontPos());
            helper.assertTrue(started.success(), "The rite did not start: " + started.messageKey());
            RiteSession session = started.session();
            int stepBefore = session.stepIndex();

            FakePlayer bystander = nearFont(helper, fixture.fontPos(), 0.0D, 1.5D);
            RiteSessionManager.ActResult result = RiteSessionManager.act(
                    bystander, session.id(), RiteClientAction.CONFIRM);
            helper.assertTrue(!result.accepted()
                            && result.messageKey().equals("holycraft.rite.not_participant"),
                    "A bystander was allowed to act in the rite: " + result.messageKey());
            helper.assertTrue(session.stepIndex() == stepBefore,
                    "A bystander moved the rite along");
            helper.assertTrue(RiteSessionManager.activeSessionCount() == 1,
                    "The rite did not survive a bystander");
            helper.succeed();
        } finally {
            tearDownBaptism(fixture);
        }
    }

    /** What a start packet claims is checked against the world: a bad font, a distant candidate. */
    @GameTest(template = "empty")
    public static void rite_start_packet_is_revalidated(GameTestHelper helper) {
        BaptismFixture fixture = setUpBaptism(helper);
        try {
            BlockPos noFont = helper.absolutePos(new BlockPos(2, 1, 2));
            RiteSessionManager.StartResult bogusFont = RiteSessionManager.start(
                    fixture.minister(), BAPTISM, fixture.candidate(), List.of(), noFont);
            helper.assertTrue(!bogusFont.success()
                            && bogusFont.messageKey().equals("holycraft.rite.no_font_nearby"),
                    "A rite began at a position with no font: " + bogusFont.messageKey());

            Vec3 center = Vec3.atCenterOf(fixture.fontPos());
            fixture.candidate().moveTo(center.x + 20.0D, fixture.fontPos().getY(), center.z);
            RiteSessionManager.StartResult tooFar = RiteSessionManager.start(
                    fixture.minister(), BAPTISM, fixture.candidate(), List.of(), fixture.fontPos());
            helper.assertTrue(!tooFar.success()
                            && tooFar.messageKey().equals("holycraft.rite.cancelled.too_far"),
                    "A rite began with a candidate far from the font: " + tooFar.messageKey());
            helper.assertTrue(RiteSessionManager.activeSessionCount() == 0,
                    "A refused rite left a session behind");
            helper.succeed();
        } finally {
            tearDownBaptism(fixture);
        }
    }

    /** Every sponsor speaks for themselves: the rite waits until all of them have. */
    @GameTest(template = "empty")
    public static void baptism_with_sponsors_requires_all_confirmations(GameTestHelper helper) {
        BaptismFixture fixture = setUpBaptism(helper);
        try {
            FakePlayer sponsorA = nearFont(helper, fixture.fontPos(), 0.0D, 1.5D);
            FakePlayer sponsorB = nearFont(helper, fixture.fontPos(), 0.0D, -1.5D);

            RiteSessionManager.StartResult started = RiteSessionManager.start(fixture.minister(), BAPTISM,
                    fixture.candidate(), List.of(sponsorA, sponsorB), fixture.fontPos());
            helper.assertTrue(started.success() && started.session() != null,
                    "The rite did not start: " + started.messageKey());
            RiteSession session = started.session();

            RiteSessionManager.act(fixture.candidate(), session.id(), RiteClientAction.CONFIRM);
            helper.assertTrue(session.currentStep().id().equals("sponsors_confirm"),
                    "After consent the rite was at step " + session.currentStep().id());

            int sponsorStep = session.stepIndex();
            RiteSessionManager.act(sponsorA, session.id(), RiteClientAction.CONFIRM);
            helper.assertTrue(session.stepIndex() == sponsorStep,
                    "One sponsor alone moved the rite on");

            RiteSessionManager.act(sponsorB, session.id(), RiteClientAction.CONFIRM);
            helper.assertTrue(session.currentStep().id().equals("minister_ready"),
                    "Both sponsors confirmed but the rite was at step " + session.currentStep().id());

            RiteSessionManager.act(fixture.minister(), session.id(), RiteClientAction.CONFIRM);
            RiteSessionManager.useFixture(fixture.minister(), fixture.fontPos());

            SacramentRecord record = profileOf(fixture.candidate()).getSacramentRecord(BAPTISM)
                    .orElseThrow(() -> new IllegalStateException("no Baptism record was written"));
            helper.assertTrue(record.sponsorUuids().equals(
                            List.of(sponsorA.getUUID(), sponsorB.getUUID())),
                    "The record names the wrong sponsors: " + record.sponsorUuids());
            helper.succeed();
        } finally {
            tearDownBaptism(fixture);
        }
    }

    /** A rite with no sponsors waits on nobody for their word: the step is passed over. */
    @GameTest(template = "empty")
    public static void baptism_without_sponsors_skips_sponsor_step(GameTestHelper helper) {
        BaptismFixture fixture = setUpBaptism(helper);
        try {
            RiteSessionManager.StartResult started = RiteSessionManager.start(fixture.minister(), BAPTISM,
                    fixture.candidate(), List.of(), fixture.fontPos());
            helper.assertTrue(started.success() && started.session() != null,
                    "The rite did not start: " + started.messageKey());
            RiteSession session = started.session();

            RiteSessionManager.act(fixture.candidate(), session.id(), RiteClientAction.CONFIRM);
            helper.assertTrue(session.currentStep().id().equals("minister_ready"),
                    "A sponsor-less rite stopped at step " + session.currentStep().id());
            helper.succeed();
        } finally {
            tearDownBaptism(fixture);
        }
    }

    /** A rite with no sponsor step takes no sponsors: naming any refuses the rite outright. */
    @GameTest(template = "empty")
    public static void rite_refuses_sponsors_when_no_sponsor_step(GameTestHelper helper) {
        // No rite that ships with the mod is both sacramental and sponsor-less, so the
        // definition under test is built here the way the codec tests build theirs.
        String noSponsorStep = "{\"schema_version\":1,\"rite_type\":\"sacrament_representation\","
                + "\"sacrament\":\"holycraft:penance\",\"title_key\":\"t\","
                + "\"candidate\":{\"require_existing_record\":\"holycraft:baptism\"},"
                + "\"location\":{\"required_fixture_tag\":\"holycraft:baptismal_fonts\",\"maximum_distance\":5.0},"
                + "\"steps\":[{\"id\":\"consent\",\"actor\":\"candidate\",\"action\":\"confirm\",\"prompt_key\":\"p\"},"
                + "{\"id\":\"ready\",\"actor\":\"minister\",\"action\":\"confirm\",\"prompt_key\":\"m\"},"
                + "{\"id\":\"record\",\"actor\":\"server\",\"action\":\"create_sacrament_record\"}],"
                + "\"completion\":{\"record_type\":\"holycraft:penance\",\"repeatability\":\"repeatable\"}}";
        RiteDefinition sponsorless = RiteDefinition.DIRECT_CODEC.parse(JsonOps.INSTANCE,
                JsonParser.parseString(noSponsorStep).getAsJsonObject()).result().orElse(null);
        if (sponsorless == null) {
            helper.fail("The codec refused a repeatable sacrament with no sponsor step");
            return;
        }
        helper.assertTrue(!RiteSessionManager.acceptsSponsors(sponsorless),
                "A rite with no sponsor step was said to take sponsors");

        RiteDefinition baptism = helper.getLevel().registryAccess()
                .registryOrThrow(ModDataRegistries.RITE).get(BAPTISM);
        if (baptism == null) {
            helper.fail("The built-in rite holycraft:baptism is missing");
            return;
        }
        helper.assertTrue(RiteSessionManager.acceptsSponsors(baptism),
                "The Baptism rite was said to take no sponsors");
        helper.succeed();
    }

    /** The rite codec refuses a definition the engine could not honestly carry out. */
    @GameTest(template = "empty")
    public static void rite_definition_codec_rejects_invalid(GameTestHelper helper) {
        String repeatableSacrament = "{\"schema_version\":1,\"rite_type\":\"sacrament_representation\","
                + "\"sacrament\":\"holycraft:baptism\",\"title_key\":\"t\","
                + "\"candidate\":{\"forbid_existing_record\":\"holycraft:baptism\"},"
                + "\"location\":{\"required_fixture_tag\":\"holycraft:baptismal_fonts\",\"maximum_distance\":5.0},"
                + "\"steps\":[{\"id\":\"consent\",\"actor\":\"candidate\",\"action\":\"confirm\",\"prompt_key\":\"p\"},"
                + "{\"id\":\"record\",\"actor\":\"server\",\"action\":\"create_sacrament_record\"}],"
                + "\"completion\":{\"record_type\":\"holycraft:baptism\",\"repeatability\":\"repeatable\"}}";
        if (RiteDefinition.DIRECT_CODEC.parse(JsonOps.INSTANCE,
                JsonParser.parseString(repeatableSacrament).getAsJsonObject()).error().isEmpty()) {
            helper.fail("The codec accepted a repeatable rite that forbids its own record");
            return;
        }

        String noTerminalServerStep = "{\"schema_version\":1,\"rite_type\":\"sacrament_representation\","
                + "\"sacrament\":\"holycraft:baptism\",\"title_key\":\"t\","
                + "\"candidate\":{\"forbid_existing_record\":\"holycraft:baptism\"},"
                + "\"location\":{\"required_fixture_tag\":\"holycraft:baptismal_fonts\",\"maximum_distance\":5.0},"
                + "\"steps\":[{\"id\":\"record\",\"actor\":\"server\",\"action\":\"create_sacrament_record\"},"
                + "{\"id\":\"consent\",\"actor\":\"candidate\",\"action\":\"confirm\",\"prompt_key\":\"p\"}],"
                + "\"completion\":{\"record_type\":\"holycraft:baptism\",\"repeatability\":\"never_in_normal_play\"}}";
        if (RiteDefinition.DIRECT_CODEC.parse(JsonOps.INSTANCE,
                JsonParser.parseString(noTerminalServerStep).getAsJsonObject()).error().isEmpty()) {
            helper.fail("The codec accepted a rite that does not end in its server step");
            return;
        }

        String unknownSacrament = "{\"schema_version\":1,\"rite_type\":\"sacrament_representation\","
                + "\"sacrament\":\"holycraft:ordination\",\"title_key\":\"t\","
                + "\"candidate\":{\"forbid_existing_record\":\"holycraft:ordination\"},"
                + "\"location\":{\"required_fixture_tag\":\"holycraft:baptismal_fonts\",\"maximum_distance\":5.0},"
                + "\"steps\":[{\"id\":\"consent\",\"actor\":\"candidate\",\"action\":\"confirm\",\"prompt_key\":\"p\"},"
                + "{\"id\":\"record\",\"actor\":\"server\",\"action\":\"create_sacrament_record\"}],"
                + "\"completion\":{\"record_type\":\"holycraft:ordination\",\"repeatability\":\"never_in_normal_play\"}}";
        if (RiteDefinition.DIRECT_CODEC.parse(JsonOps.INSTANCE,
                JsonParser.parseString(unknownSacrament).getAsJsonObject()).error().isEmpty()) {
            helper.fail("The codec accepted a sacrament the engine has no authority scope for");
            return;
        }

        String sameRecordBothWays = "{\"schema_version\":1,\"rite_type\":\"sacrament_representation\","
                + "\"sacrament\":\"holycraft:confirmation\",\"title_key\":\"t\","
                + "\"candidate\":{\"forbid_existing_record\":\"holycraft:confirmation\","
                + "\"require_existing_record\":\"holycraft:confirmation\"},"
                + "\"location\":{\"required_fixture_tag\":\"holycraft:baptismal_fonts\",\"maximum_distance\":5.0},"
                + "\"steps\":[{\"id\":\"consent\",\"actor\":\"candidate\",\"action\":\"confirm\",\"prompt_key\":\"p\"},"
                + "{\"id\":\"record\",\"actor\":\"server\",\"action\":\"create_sacrament_record\"}],"
                + "\"completion\":{\"record_type\":\"holycraft:confirmation\",\"repeatability\":\"never_in_normal_play\"}}";
        if (RiteDefinition.DIRECT_CODEC.parse(JsonOps.INSTANCE,
                JsonParser.parseString(sameRecordBothWays).getAsJsonObject()).error().isEmpty()) {
            helper.fail("The codec accepted a rite that both requires and forbids one record");
            return;
        }

        RiteDefinition baptism = helper.getLevel().registryAccess()
                .registryOrThrow(ModDataRegistries.RITE).get(BAPTISM);
        if (baptism == null) {
            helper.fail("The built-in rite holycraft:baptism is missing");
            return;
        }
        helper.assertTrue(baptism.totalSteps() == 5,
                "Expected the Baptism rite to have 5 steps, found " + baptism.totalSteps());
        helper.succeed();
    }

    // ---- Dedication ---------------------------------------------------------------------

    /** A recognized room, a minister standing at its altar, and an authority that says yes. */
    private record DedicationFixture(BlockPos altarPos, ChurchSite site, FakePlayer minister,
                                     RiteAuthority previousAuthority) {
    }

    /**
     * Builds a room, has it recognized, and puts a permissive authority in place of the
     * configured one. Every exit path must undo all of that through
     * {@link #tearDownDedication}.
     */
    private static DedicationFixture setUpDedication(GameTestHelper helper) {
        BlockPos altarPos = helper.absolutePos(buildStoneRoom(helper));

        RiteAuthority previous = RiteAuthority.current();
        RiteAuthority.setCurrent((player, scope) -> Optional.of("test_minister"));
        RiteSessionManager.clearAll();
        // The tests drive the steps directly; the anti-spam interval has nothing to protect here.
        RiteSessionManager.setMinStepIntervalOverride(0);

        FakePlayer minister = nearFont(helper, altarPos, 1.5D, 0.0D);
        ChurchRegistry.ChurchRegistrationResult registered = ChurchRegistry.register(minister, altarPos);
        if (!registered.success() || registered.siteId() == null) {
            RiteAuthority.setCurrent(previous);
            throw new IllegalStateException("the test room was not recognized: " + registered.messageKey());
        }
        ChurchSite site = HolyCraftWorldData.get(helper.getLevel().getServer()).site(registered.siteId())
                .orElseThrow(() -> new IllegalStateException("the recognized site is not on file"));
        return new DedicationFixture(altarPos, site, minister, previous);
    }

    private static void tearDownDedication(GameTestHelper helper, DedicationFixture fixture) {
        RiteSessionManager.clearAll();
        ChurchRegistry.unregister(helper.getLevel().getServer(), fixture.site().id());
        RiteAuthority.setCurrent(fixture.previousAuthority());
    }

    /** Walks a started dedication through the word of the minister and the altar. */
    private static void celebrateDedication(DedicationFixture fixture, RiteSession session) {
        RiteSessionManager.act(fixture.minister(), session.id(), RiteClientAction.CONFIRM);
        RiteSessionManager.useFixture(fixture.minister(), fixture.altarPos());
    }

    /** The whole rite: one word, one altar. The site is dedicated and says so, once only. */
    @GameTest(template = "church_box")
    public static void church_dedication_updates_state(GameTestHelper helper) {
        DedicationFixture fixture = setUpDedication(helper);
        try {
            RiteSessionManager.StartResult started = RiteSessionManager.start(
                    fixture.minister(), DEDICATION, null, List.of(), fixture.altarPos());
            helper.assertTrue(started.success() && started.session() != null,
                    "The dedication did not start: " + started.messageKey());
            celebrateDedication(fixture, started.session());

            ChurchSite site = fixture.site();
            DedicationRecord record = site.dedication();
            if (record == null) {
                helper.fail("No dedication was written onto the site");
                return;
            }
            helper.assertTrue(fixture.minister().getUUID().equals(record.ministerUuid()),
                    "The dedication names a different minister: " + record.ministerUuid());
            helper.assertTrue(site.derivedStatus() == ChurchDerivedStatus.DEDICATED,
                    "Expected DEDICATED, got " + site.derivedStatus());

            // The fixture holds the altar in absolute coordinates already; relativePos is not
            // the inverse of absolutePos under a rotated template, so it is not asked for one.
            if (!(helper.getLevel().getBlockEntity(fixture.altarPos()) instanceof AltarBlockEntity altarEntity)) {
                helper.fail("The altar has no block entity");
                return;
            }
            helper.assertTrue(altarEntity.isDedicated(), "The altar does not mirror the dedication");

            // A second minister, so the refusal is the dedication itself and not the cooldown.
            FakePlayer other = nearFont(helper, fixture.altarPos(), -1.5D, 0.0D);
            RiteSessionManager.StartResult again = RiteSessionManager.start(
                    other, DEDICATION, null, List.of(), fixture.altarPos());
            helper.assertTrue(!again.success()
                            && again.messageKey().equals("holycraft.church.already_dedicated"),
                    "A second dedication was not refused: " + again.messageKey());
            helper.succeed();
        } finally {
            tearDownDedication(helper, fixture);
        }
    }

    /**
     * A broken wall suspends the liturgical use of a dedicated church without undoing the
     * dedication: the record stays, the one word a player is told becomes "damaged", and the
     * rite refuses to run again until the walls are repaired.
     */
    @GameTest(template = "church_box")
    public static void church_dedication_survives_structural_damage(GameTestHelper helper) {
        DedicationFixture fixture = setUpDedication(helper);
        ServerLevel level = helper.getLevel();
        try {
            RiteSessionManager.StartResult started = RiteSessionManager.start(
                    fixture.minister(), DEDICATION, null, List.of(), fixture.altarPos());
            helper.assertTrue(started.success() && started.session() != null,
                    "The dedication did not start: " + started.messageKey());
            celebrateDedication(fixture, started.session());

            ChurchSite site = fixture.site();
            helper.assertTrue(site.dedication() != null, "No dedication was written onto the site");

            BlockPos wall = new BlockPos(1, 3, 5);
            BlockPos absoluteWall = helper.absolutePos(wall);
            MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(
                    level, absoluteWall, helper.getBlockState(wall), fixture.minister()));
            helper.setBlock(wall, Blocks.AIR);
            sweepUntilRevalidated(helper, site);
            helper.assertTrue(site.structureStatus() == ChurchStructureStatus.INVALID,
                    "Expected INVALID after the wall was broken, got " + site.structureStatus());
            helper.assertTrue(site.dedication() != null,
                    "The dedication was lost when the building was damaged");
            helper.assertTrue(site.derivedStatus() == ChurchDerivedStatus.INVALID,
                    "Expected INVALID, got " + site.derivedStatus());

            FakePlayer other = nearFont(helper, fixture.altarPos(), -1.5D, 0.0D);
            RiteSessionManager.StartResult refused = RiteSessionManager.start(
                    other, DEDICATION, null, List.of(), fixture.altarPos());
            helper.assertTrue(!refused.success()
                            && refused.messageKey().equals("holycraft.church.status.invalid"),
                    "A dedication of a damaged building was not refused: " + refused.messageKey());

            helper.setBlock(wall, Blocks.STONE);
            ChurchRegistry.flagForRevalidation(level, absoluteWall);
            sweepUntilRevalidated(helper, site);
            helper.assertTrue(site.structureStatus() == ChurchStructureStatus.VALID,
                    "Expected VALID once the wall was repaired, got " + site.structureStatus());
            helper.assertTrue(site.derivedStatus() == ChurchDerivedStatus.DEDICATED,
                    "Expected DEDICATED once the wall was repaired, got " + site.derivedStatus());
            helper.succeed();
        } finally {
            tearDownDedication(helper, fixture);
        }
    }

    // ---- Mass ---------------------------------------------------------------------------

    /** A dedicated church with an ambo in it, a celebrant at its altar, and a permissive authority. */
    private record MassFixture(BlockPos altarPos, BlockPos amboPos, ChurchSite site, FakePlayer celebrant,
                               RiteAuthority previousAuthority) {
    }

    /** Where the driver keeps the gifts, so a test can look at the vessels afterwards. */
    private static final int BREAD_SLOT = 1;
    private static final int WINE_CRUET_SLOT = 9;
    private static final int WATER_CRUET_SLOT = 10;

    /**
     * Builds a room, has it recognized and dedicated, sets an ambo in it, and leaves a
     * permissive authority in place of the configured one. Every exit path must undo all of
     * that through {@link #tearDownMass}.
     */
    private static MassFixture setUpMass(GameTestHelper helper) {
        DedicationFixture dedication = setUpDedication(helper);
        RiteSessionManager.StartResult started = RiteSessionManager.start(
                dedication.minister(), DEDICATION, null, List.of(), dedication.altarPos());
        if (!started.success() || started.session() == null) {
            tearDownDedication(helper, dedication);
            throw new IllegalStateException("the test church was not dedicated: " + started.messageKey());
        }
        celebrateDedication(dedication, started.session());
        RiteSessionManager.clearAll();

        BlockPos ambo = new BlockPos(4, 2, 5);
        helper.setBlock(ambo, ModBlocks.AMBO.get());

        MassSessionManager.clearAll();
        // The tests drive the steps directly; the anti-spam interval has nothing to protect here.
        MassSessionManager.setMinStepIntervalOverride(0);
        return new MassFixture(dedication.altarPos(), helper.absolutePos(ambo), dedication.site(),
                dedication.minister(), dedication.previousAuthority());
    }

    private static void tearDownMass(GameTestHelper helper, MassFixture fixture) {
        MassSessionManager.clearAll();
        RiteSessionManager.clearAll();
        ChurchRegistry.unregister(helper.getLevel().getServer(), fixture.site().id());
        RiteAuthority.setCurrent(fixture.previousAuthority());
    }

    /** The altar this celebration stands at, which every Mass test needs to look inside. */
    private static AltarBlockEntity massAltar(GameTestHelper helper, MassFixture fixture) {
        if (helper.getLevel().getBlockEntity(fixture.altarPos()) instanceof AltarBlockEntity altar) {
            return altar;
        }
        throw new IllegalStateException("the test altar has no block entity");
    }

    /** Puts the bread and the two cruets where the gift steps look for them. */
    private static void carryGifts(MassFixture fixture) {
        FakePlayer celebrant = fixture.celebrant();
        celebrant.getInventory().setItem(BREAD_SLOT,
                new ItemStack(ModItems.ALTAR_BREAD.get(), HolyCraftServerConfig.HOSTS_PER_MASS.get()));
        celebrant.getInventory().setItem(WINE_CRUET_SLOT, cruet(CruetContents.WINE));
        celebrant.getInventory().setItem(WATER_CRUET_SLOT, cruet(CruetContents.WATER));
    }

    private static ItemStack cruet(CruetContents contents) {
        ItemStack stack = new ItemStack(ModItems.CRUET.get());
        CruetItem.setContents(stack, contents);
        return stack;
    }

    /** Takes whatever the celebration is waiting for, the way the celebrant would take it. */
    private static void takeMassStep(GameTestHelper helper, MassFixture fixture, MassSession session) {
        FakePlayer celebrant = fixture.celebrant();
        long now = helper.getLevel().getGameTime();
        MassStep step = session.currentStep();
        switch (step.action()) {
            // Communion is received by each communicant in turn; the word that moves the
            // celebration past it is still the celebrant's.
            case CONFIRM, RECEIVE_COMMUNION -> MassSessionManager.act(celebrant, MassClientAction.CONFIRM, now);
            case USE_FIXTURE -> MassSessionManager.useFixture(celebrant, fixture.amboPos(), now);
            case PLACE_GIFT -> {
                carryGifts(fixture);
                celebrant.setItemInHand(InteractionHand.MAIN_HAND,
                        new ItemStack(step.gift().orElseThrow() == MassGift.BREAD
                                ? ModItems.PATEN.get() : ModItems.CHALICE.get()));
                MassSessionManager.useFixture(celebrant, fixture.altarPos(), now);
            }
            default -> throw new IllegalStateException("a celebration cannot be walked past " + step.id());
        }
    }

    /** Walks the celebrant on until the celebration is waiting at the named step. */
    private static void walkMassTo(GameTestHelper helper, MassFixture fixture, MassSession session, String stepId) {
        for (int taken = 0; taken <= session.steps().size(); taken++) {
            if (session.currentStep().id().equals(stepId)) {
                return;
            }
            int before = session.stepIndex();
            takeMassStep(helper, fixture, session);
            if (session.stepIndex() == before) {
                throw new IllegalStateException("the celebration would not move past "
                        + session.currentStep().id());
            }
        }
        throw new IllegalStateException("the celebration never reached " + stepId);
    }

    /** Begins the celebration the fixture was set up for, or says why it would not begin. */
    private static MassSession beginMass(MassFixture fixture) {
        MassSessionManager.BeginResult began = MassSessionManager.begin(fixture.celebrant(), fixture.altarPos());
        if (!began.success() || began.session() == null) {
            throw new IllegalStateException("the celebration did not begin: " + began.messageKey());
        }
        return began.session();
    }

    /** An altar with no dedicated church around it is not a place a Mass is celebrated. */
    @GameTest(template = "empty")
    public static void mass_refused_at_undedicated_altar(GameTestHelper helper) {
        RiteAuthority previous = RiteAuthority.current();
        RiteAuthority.setCurrent((player, scope) -> Optional.of("test_celebrant"));
        MassSessionManager.clearAll();
        try {
            BlockPos pos = new BlockPos(1, 1, 1);
            helper.setBlock(pos, ModBlocks.ALTAR.get());
            BlockPos altarPos = helper.absolutePos(pos);
            FakePlayer celebrant = nearFont(helper, altarPos, 1.5D, 0.0D);

            MassSessionManager.BeginResult refused = MassSessionManager.begin(celebrant, altarPos);
            helper.assertTrue(!refused.success()
                            && refused.messageKey().equals("holycraft.mass.begin.not_dedicated"),
                    "A Mass at an undedicated altar was not refused: " + refused.messageKey());
            helper.assertTrue(MassSessionManager.activeSessionCount() == 0,
                    "A refused celebration left a session behind");
            helper.succeed();
        } finally {
            MassSessionManager.clearAll();
            RiteAuthority.setCurrent(previous);
        }
    }

    /** Nobody celebrates without the authority to; a dedicated church is not enough on its own. */
    @GameTest(template = "church_box")
    public static void mass_refused_without_eucharist_authority(GameTestHelper helper) {
        MassFixture fixture = setUpMass(helper);
        try {
            RiteAuthority.setCurrent((player, scope) ->
                    scope == AuthorityScope.EUCHARIST ? Optional.empty() : Optional.of("test_minister"));
            MassSessionManager.BeginResult refused =
                    MassSessionManager.begin(fixture.celebrant(), fixture.altarPos());
            helper.assertTrue(!refused.success()
                            && refused.messageKey().equals("holycraft.mass.begin.not_permitted"),
                    "A celebrant without authority was not refused: " + refused.messageKey());
            helper.assertTrue(MassSessionManager.activeSessionCount() == 0,
                    "A refused celebration left a session behind");
            helper.succeed();
        } finally {
            tearDownMass(helper, fixture);
        }
    }

    /** A celebration that begins is standing at its altar, and the altar says so. */
    @GameTest(template = "church_box")
    public static void mass_begins_and_claims_the_altar(GameTestHelper helper) {
        MassFixture fixture = setUpMass(helper);
        try {
            MassSession session = beginMass(fixture);
            helper.assertTrue(MassSessionManager.activeSessionCount() == 1,
                    "Expected exactly one celebration, found " + MassSessionManager.activeSessionCount());
            helper.assertTrue(massAltar(helper, fixture).activeMassId()
                            .map(session.id()::equals).orElse(false),
                    "The altar does not name the celebration standing at it");
            helper.assertTrue(session.currentPhase() == MassPhase.GATHERING,
                    "A celebration that has taken no step is still gathering, not " + session.currentPhase());
            helper.succeed();
        } finally {
            tearDownMass(helper, fixture);
        }
    }

    /** Somebody joins and then goes; the celebration is the celebrant's and stays. */
    @GameTest(template = "church_box")
    public static void mass_join_and_leave(GameTestHelper helper) {
        MassFixture fixture = setUpMass(helper);
        try {
            MassSession session = beginMass(fixture);
            FakePlayer congregant = nearFont(helper, fixture.altarPos(), -1.5D, 0.0D);

            MassSessionManager.ActResult joined = MassSessionManager.join(congregant, fixture.altarPos());
            helper.assertTrue(joined.accepted(), "The join was refused: " + joined.messageKey());
            helper.assertTrue(session.congregationSize() == 1,
                    "Expected one congregant, found " + session.congregationSize());

            MassSessionManager.ActResult left = MassSessionManager.leave(congregant);
            helper.assertTrue(left.accepted(), "The leaving was refused: " + left.messageKey());
            helper.assertTrue(session.congregationSize() == 0,
                    "Expected an empty congregation, found " + session.congregationSize());
            helper.assertTrue(MassSessionManager.activeSessionCount() == 1,
                    "A congregant leaving ended the celebration");
            helper.assertTrue(!MassSessionManager.hasSession(congregant.getUUID()),
                    "Somebody who left is still held in a celebration");
            helper.succeed();
        } finally {
            tearDownMass(helper, fixture);
        }
    }

    /** The assembly answers where it is given a word; only the celebrant takes the step. */
    @GameTest(template = "church_box")
    public static void mass_congregant_answer_does_not_advance(GameTestHelper helper) {
        MassFixture fixture = setUpMass(helper);
        try {
            MassSession session = beginMass(fixture);
            FakePlayer congregant = nearFont(helper, fixture.altarPos(), -1.5D, 0.0D);
            MassSessionManager.join(congregant, fixture.altarPos());
            walkMassTo(helper, fixture, session, "penitential_response");

            int before = session.stepIndex();
            long now = helper.getLevel().getGameTime();
            MassSessionManager.ActResult answered =
                    MassSessionManager.act(congregant, MassClientAction.CONFIRM, now);
            helper.assertTrue(answered.accepted(), "The assembly's answer was refused: " + answered.messageKey());
            helper.assertTrue(session.stepIndex() == before,
                    "An answer from the assembly moved the celebration on");
            Congregant answering = session.congregant(congregant.getUUID());
            helper.assertTrue(answering != null && answering.respondedThisStep(),
                    "The answer was not recorded on whoever gave it");

            MassSessionManager.act(fixture.celebrant(), MassClientAction.CONFIRM, now);
            helper.assertTrue(session.stepIndex() == before + 1,
                    "The celebrant's word did not move the celebration on");
            helper.succeed();
        } finally {
            tearDownMass(helper, fixture);
        }
    }

    /** The eucharistic prayer belongs to the celebrant; the assembly has no word in it. */
    @GameTest(template = "church_box")
    public static void mass_congregant_rejected_in_eucharistic_prayer(GameTestHelper helper) {
        MassFixture fixture = setUpMass(helper);
        try {
            MassSession session = beginMass(fixture);
            FakePlayer congregant = nearFont(helper, fixture.altarPos(), -1.5D, 0.0D);
            MassSessionManager.join(congregant, fixture.altarPos());
            walkMassTo(helper, fixture, session, "preface");

            int before = session.stepIndex();
            MassSessionManager.ActResult refused = MassSessionManager.act(
                    congregant, MassClientAction.CONFIRM, helper.getLevel().getGameTime());
            helper.assertTrue(!refused.accepted()
                            && refused.messageKey().equals("holycraft.mass.act.not_your_step"),
                    "The assembly was allowed a word in the eucharistic prayer: " + refused.messageKey());
            helper.assertTrue(session.stepIndex() == before,
                    "A refused answer moved the celebration on");
            helper.succeed();
        } finally {
            tearDownMass(helper, fixture);
        }
    }

    /** Arriving after the gifts is arriving too late to arrive at all. */
    @GameTest(template = "church_box")
    public static void mass_join_closed_from_eucharistic_prayer(GameTestHelper helper) {
        MassFixture fixture = setUpMass(helper);
        try {
            MassSession session = beginMass(fixture);
            walkMassTo(helper, fixture, session, "preface");
            helper.assertTrue(session.currentPhase() == MassPhase.EUCHARISTIC_PRAYER,
                    "Expected the eucharistic prayer, found " + session.currentPhase());

            FakePlayer latecomer = nearFont(helper, fixture.altarPos(), -1.5D, 0.0D);
            MassSessionManager.ActResult refused = MassSessionManager.join(latecomer, fixture.altarPos());
            helper.assertTrue(!refused.accepted()
                            && refused.messageKey().equals("holycraft.mass.join.closed"),
                    "A latecomer was let into the eucharistic prayer: " + refused.messageKey());
            helper.assertTrue(session.congregationSize() == 0,
                    "A refused join still put somebody in the congregation");
            helper.succeed();
        } finally {
            tearDownMass(helper, fixture);
        }
    }

    /** The bread is carried up on a paten, all of it at once, or it is not carried up. */
    @GameTest(template = "church_box")
    public static void mass_place_gift_bread_requires_paten_and_bread(GameTestHelper helper) {
        MassFixture fixture = setUpMass(helper);
        try {
            MassSession session = beginMass(fixture);
            walkMassTo(helper, fixture, session, "present_bread");
            FakePlayer celebrant = fixture.celebrant();
            long now = helper.getLevel().getGameTime();
            int needed = HolyCraftServerConfig.HOSTS_PER_MASS.get();
            int before = session.stepIndex();

            celebrant.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            celebrant.getInventory().setItem(BREAD_SLOT, new ItemStack(ModItems.ALTAR_BREAD.get(), needed));
            MassSessionManager.ActResult noPaten =
                    MassSessionManager.useFixture(celebrant, fixture.altarPos(), now);
            helper.assertTrue(!noPaten.accepted()
                            && noPaten.messageKey().equals("holycraft.mass.gift.need_paten"),
                    "The bread was carried up without a paten: " + noPaten.messageKey());

            celebrant.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.PATEN.get()));
            celebrant.getInventory().setItem(BREAD_SLOT, new ItemStack(ModItems.ALTAR_BREAD.get(), needed - 1));
            MassSessionManager.ActResult tooLittle =
                    MassSessionManager.useFixture(celebrant, fixture.altarPos(), now);
            helper.assertTrue(!tooLittle.accepted()
                            && tooLittle.messageKey().equals("holycraft.mass.gift.need_bread"),
                    "Too little bread was accepted: " + tooLittle.messageKey());
            helper.assertTrue(massAltar(helper, fixture).hosts() == 0,
                    "A refused gift still laid something on the altar");

            celebrant.getInventory().setItem(BREAD_SLOT, new ItemStack(ModItems.ALTAR_BREAD.get(), needed));
            MassSessionManager.ActResult placed =
                    MassSessionManager.useFixture(celebrant, fixture.altarPos(), now);
            helper.assertTrue(placed.accepted() && placed.messageKey().equals("holycraft.mass.gift.placed"),
                    "The bread was not carried up: " + placed.messageKey());
            helper.assertTrue(massAltar(helper, fixture).hosts() == needed,
                    "Expected " + needed + " hosts, found " + massAltar(helper, fixture).hosts());
            int leftOver = celebrant.getInventory().clearOrCountMatchingItems(
                    stack -> stack.is(ModItems.ALTAR_BREAD.get()), 0, celebrant.inventoryMenu.getCraftSlots());
            helper.assertTrue(leftOver == 0, "The bread was not taken from the celebrant: " + leftOver + " left");
            helper.assertTrue(session.stepIndex() == before + 1, "The gift did not move the celebration on");
            helper.succeed();
        } finally {
            tearDownMass(helper, fixture);
        }
    }

    /** The wine and the water are poured out of their cruets; the cruets themselves stay. */
    @GameTest(template = "church_box")
    public static void mass_place_gift_wine_empties_both_cruets(GameTestHelper helper) {
        MassFixture fixture = setUpMass(helper);
        try {
            MassSession session = beginMass(fixture);
            walkMassTo(helper, fixture, session, "present_wine");
            FakePlayer celebrant = fixture.celebrant();
            long now = helper.getLevel().getGameTime();

            celebrant.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            celebrant.getInventory().setItem(WINE_CRUET_SLOT, ItemStack.EMPTY);
            celebrant.getInventory().setItem(WATER_CRUET_SLOT, ItemStack.EMPTY);
            MassSessionManager.ActResult noChalice =
                    MassSessionManager.useFixture(celebrant, fixture.altarPos(), now);
            helper.assertTrue(!noChalice.accepted()
                            && noChalice.messageKey().equals("holycraft.mass.gift.need_chalice"),
                    "The wine was carried up without a chalice: " + noChalice.messageKey());

            celebrant.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHALICE.get()));
            MassSessionManager.ActResult noWine =
                    MassSessionManager.useFixture(celebrant, fixture.altarPos(), now);
            helper.assertTrue(!noWine.accepted()
                            && noWine.messageKey().equals("holycraft.mass.gift.need_wine"),
                    "The wine was carried up with no wine: " + noWine.messageKey());

            celebrant.getInventory().setItem(WINE_CRUET_SLOT, cruet(CruetContents.WINE));
            MassSessionManager.ActResult noWater =
                    MassSessionManager.useFixture(celebrant, fixture.altarPos(), now);
            helper.assertTrue(!noWater.accepted()
                            && noWater.messageKey().equals("holycraft.mass.gift.need_water"),
                    "The wine was carried up with no water: " + noWater.messageKey());

            celebrant.getInventory().setItem(WATER_CRUET_SLOT, cruet(CruetContents.WATER));
            MassSessionManager.ActResult placed =
                    MassSessionManager.useFixture(celebrant, fixture.altarPos(), now);
            helper.assertTrue(placed.accepted() && placed.messageKey().equals("holycraft.mass.gift.placed"),
                    "The wine was not carried up: " + placed.messageKey());
            helper.assertTrue(massAltar(helper, fixture).isWineReady(), "The altar is holding no wine");

            ItemStack wine = celebrant.getInventory().getItem(WINE_CRUET_SLOT);
            ItemStack water = celebrant.getInventory().getItem(WATER_CRUET_SLOT);
            helper.assertTrue(wine.is(ModItems.CRUET.get()) && water.is(ModItems.CRUET.get()),
                    "The cruets were consumed rather than emptied");
            helper.assertTrue(CruetItem.isEmpty(wine) && CruetItem.isEmpty(water),
                    "A cruet was not emptied at the altar");
            helper.assertTrue(celebrant.getMainHandItem().is(ModItems.CHALICE.get()),
                    "The chalice did not stay in the celebrant's hand");
            helper.succeed();
        } finally {
            tearDownMass(helper, fixture);
        }
    }

    /** The consecration is the server's own step, taken in the tick the celebrant reaches it. */
    @GameTest(template = "church_box")
    public static void mass_eucharistic_prayer_consecrates(GameTestHelper helper) {
        MassFixture fixture = setUpMass(helper);
        try {
            MassSession session = beginMass(fixture);
            walkMassTo(helper, fixture, session, "doxology");
            helper.assertTrue(!massAltar(helper, fixture).isConsecrated(),
                    "The species were consecrated before the consecration");

            takeMassStep(helper, fixture, session);
            helper.assertTrue(massAltar(helper, fixture).isConsecrated(), "The species were not consecrated");
            helper.assertTrue(session.currentStep().id().equals("lords_prayer_and_peace"),
                    "Expected the communion rite to have begun, found " + session.currentStep().id());
            helper.assertTrue(session.currentPhase() == MassPhase.COMMUNION_RITE,
                    "Expected the communion rite, found " + session.currentPhase());
            helper.succeed();
        } finally {
            tearDownMass(helper, fixture);
        }
    }

    /** Communion is received once, by the baptised, and it does not move the celebration on. */
    @GameTest(template = "church_box")
    public static void mass_communion_records_once(GameTestHelper helper) {
        MassFixture fixture = setUpMass(helper);
        try {
            MassSession session = beginMass(fixture);
            FakePlayer baptised = nearFont(helper, fixture.altarPos(), -1.5D, 0.0D);
            FakePlayer unbaptised = nearFont(helper, fixture.altarPos(), 0.0D, 1.5D);
            MassSessionManager.join(baptised, fixture.altarPos());
            MassSessionManager.join(unbaptised, fixture.altarPos());
            profileOf(baptised).putSacramentRecord(BAPTISM, sampleSacramentRecord(BAPTISM));

            walkMassTo(helper, fixture, session, "communion");
            int hosts = massAltar(helper, fixture).hosts();
            int before = session.stepIndex();
            long now = helper.getLevel().getGameTime();

            MassSessionManager.ActResult received =
                    MassSessionManager.useFixture(baptised, fixture.altarPos(), now);
            helper.assertTrue(received.accepted()
                            && received.messageKey().equals("holycraft.mass.communion.received"),
                    "Communion was refused to a baptised communicant: " + received.messageKey());
            helper.assertTrue(massAltar(helper, fixture).hosts() == hosts - 1,
                    "A host was not taken from the altar");
            helper.assertTrue(profileOf(baptised).hasSacramentRecord(EUCHARIST),
                    "No Eucharist record was written");
            helper.assertTrue(profileOf(baptised).massParticipation().communionsReceived() == 1,
                    "Expected one communion counted, found "
                            + profileOf(baptised).massParticipation().communionsReceived());
            helper.assertTrue(session.stepIndex() == before, "Receiving communion moved the celebration on");

            MassSessionManager.ActResult again =
                    MassSessionManager.useFixture(baptised, fixture.altarPos(), now);
            helper.assertTrue(!again.accepted()
                            && again.messageKey().equals("holycraft.mass.communion.already"),
                    "A second communion in one celebration was not refused: " + again.messageKey());
            helper.assertTrue(profileOf(baptised).massParticipation().communionsReceived() == 1,
                    "A refused communion was still counted");

            MassSessionManager.ActResult notBaptised =
                    MassSessionManager.useFixture(unbaptised, fixture.altarPos(), now);
            helper.assertTrue(!notBaptised.accepted()
                            && notBaptised.messageKey().equals("holycraft.mass.communion.not_baptised"),
                    "An unbaptised communicant was not refused: " + notBaptised.messageKey());
            helper.assertTrue(!profileOf(unbaptised).hasSacramentRecord(EUCHARIST),
                    "A refused communion still wrote a record");
            helper.succeed();
        } finally {
            tearDownMass(helper, fixture);
        }
    }

    /** The celebrant is the celebration: their going ends it, and the altar is left clear. */
    @GameTest(template = "church_box")
    public static void mass_celebrant_leaving_cancels_and_clears(GameTestHelper helper) {
        MassFixture fixture = setUpMass(helper);
        try {
            MassSession session = beginMass(fixture);
            walkMassTo(helper, fixture, session, "lords_prayer_and_peace");
            helper.assertTrue(massAltar(helper, fixture).hosts() > 0, "The altar is holding nothing");

            MassSessionManager.leaveOrCancelFor(fixture.celebrant().getUUID(), MassCancelReason.CELEBRANT_LEFT);
            helper.assertTrue(session.state() == MassSession.State.CANCELLED,
                    "Expected a cancelled celebration, found " + session.state());
            helper.assertTrue(MassSessionManager.activeSessionCount() == 0,
                    "A cancelled celebration was left in progress");

            AltarBlockEntity altar = massAltar(helper, fixture);
            helper.assertTrue(altar.hosts() == 0, "The hosts were left on the altar: " + altar.hosts());
            helper.assertTrue(!altar.isConsecrated(), "The altar was left consecrated");
            helper.assertTrue(altar.activeMassId().isEmpty(),
                    "The altar still names a celebration: " + altar.activeMassId());
            helper.succeed();
        } finally {
            tearDownMass(helper, fixture);
        }
    }

    /** An altar that is broken takes its celebration with it. */
    @GameTest(template = "church_box")
    public static void mass_altar_removed_cancels(GameTestHelper helper) {
        MassFixture fixture = setUpMass(helper);
        try {
            MassSession session = beginMass(fixture);
            walkMassTo(helper, fixture, session, "present_wine");

            helper.setBlock(new BlockPos(5, 2, 5), Blocks.AIR);
            MassSessionManager.onAltarRemoved(helper.getLevel(), fixture.altarPos());

            helper.assertTrue(session.state() == MassSession.State.CANCELLED,
                    "Expected a cancelled celebration, found " + session.state());
            helper.assertTrue(MassSessionManager.activeSessionCount() == 0,
                    "A celebration outlived its altar");
            helper.succeed();
        } finally {
            tearDownMass(helper, fixture);
        }
    }

    /** A celebration that is concluded clears the altar and counts everyone still there. */
    @GameTest(template = "church_box")
    public static void mass_conclusion_counts_attendance(GameTestHelper helper) {
        MassFixture fixture = setUpMass(helper);
        try {
            MassSession session = beginMass(fixture);
            FakePlayer congregant = nearFont(helper, fixture.altarPos(), -1.5D, 0.0D);
            MassSessionManager.join(congregant, fixture.altarPos());

            walkMassTo(helper, fixture, session, "blessing_and_dismissal");
            takeMassStep(helper, fixture, session);

            helper.assertTrue(session.state() == MassSession.State.COMPLETED,
                    "Expected a completed celebration, found " + session.state());
            helper.assertTrue(MassSessionManager.activeSessionCount() == 0,
                    "A concluded celebration was left in progress");

            AltarBlockEntity altar = massAltar(helper, fixture);
            helper.assertTrue(altar.hosts() == 0 && !altar.isConsecrated() && altar.activeMassId().isEmpty(),
                    "The conclusion did not clear the altar");
            helper.assertTrue(profileOf(fixture.celebrant()).massParticipation().massesAttended() == 1,
                    "The celebrant's attendance was not counted");
            helper.assertTrue(profileOf(congregant).massParticipation().massesAttended() == 1,
                    "The congregant's attendance was not counted");
            helper.succeed();
        } finally {
            tearDownMass(helper, fixture);
        }
    }

    /** A celebration nobody is carrying on with is stopped by the sweep. */
    @GameTest(template = "church_box")
    public static void mass_sweep_times_out_idle_session(GameTestHelper helper) {
        MassFixture fixture = setUpMass(helper);
        try {
            MassSession session = beginMass(fixture);
            long past = session.lastActionGameTime()
                    + HolyCraftServerConfig.MASS_SESSION_TIMEOUT_TICKS.get() + 1L;
            MassSessionManager.sweep(past);

            helper.assertTrue(session.state() == MassSession.State.CANCELLED,
                    "Expected an idle celebration to be cancelled, found " + session.state());
            helper.assertTrue(MassSessionManager.activeSessionCount() == 0,
                    "A timed-out celebration was left in progress");
            helper.assertTrue(massAltar(helper, fixture).activeMassId().isEmpty(),
                    "A timed-out celebration left its name on the altar");
            helper.succeed();
        } finally {
            tearDownMass(helper, fixture);
        }
    }

    /** The eucharistic prayer belongs to the celebrant, and a datapack may not say otherwise. */
    @GameTest(template = "empty")
    public static void mass_definition_codec_rejects_congregation_in_eucharistic_prayer(GameTestHelper helper) {
        MassDefinition mass = helper.getLevel().registryAccess()
                .registryOrThrow(ModDataRegistries.LITURGY).get(MassSessionManager.MASS);
        if (mass == null) {
            helper.fail("The built-in order of celebration holycraft:mass is missing");
            return;
        }
        JsonObject json = MassDefinition.DIRECT_CODEC.encodeStart(JsonOps.INSTANCE, mass)
                .result()
                .orElseThrow(() -> new IllegalStateException("the built-in celebration would not encode"))
                .getAsJsonObject();

        boolean edited = false;
        for (JsonElement phase : json.getAsJsonArray("phases")) {
            JsonObject spec = phase.getAsJsonObject();
            if (!spec.get("phase").getAsString().equals("eucharistic_prayer")) {
                continue;
            }
            spec.getAsJsonArray("steps").get(0).getAsJsonObject().addProperty("actor", "congregation");
            edited = true;
        }
        helper.assertTrue(edited, "The built-in celebration has no eucharistic prayer to edit");

        if (MassDefinition.DIRECT_CODEC.parse(JsonOps.INSTANCE, json).error().isEmpty()) {
            helper.fail("The codec accepted an assembly step inside the eucharistic prayer");
            return;
        }
        helper.succeed();
    }

    /** A profile written before there was a Mass to attend loads with nothing attended. */
    @GameTest(template = "empty")
    public static void faith_profile_schema3_loads_empty_mass_participation(GameTestHelper helper) {
        // Hand-built schema 3 tag: what the previous version wrote, with no MassParticipation key.
        CompoundTag v3 = new CompoundTag();
        v3.putInt("SchemaVersion", 3);
        v3.putInt("TotalPrayersCompleted", 2);

        FaithProfile profile = new FaithProfile();
        profile.deserializeNBT(v3);

        helper.assertTrue(profile.massParticipation().massesAttended() == 0,
                "A schema 3 profile must have attended nothing");
        helper.assertTrue(profile.massParticipation().communionsReceived() == 0,
                "A schema 3 profile must have received nothing");
        helper.assertTrue(profile.massParticipation().lastMassGameTime() == 0L,
                "A schema 3 profile must name no last celebration");
        helper.assertTrue(profile.totalPrayersCompleted() == 2, "Schema 3 prayer counts were lost");
        helper.assertTrue(profile.serializeNBT().getInt("SchemaVersion") == FaithProfile.CURRENT_SCHEMA_VERSION,
                "Profile was not rewritten at the current schema version");
        helper.succeed();
    }

    /** A packet naming somebody else's celebration moves nothing at all. */
    @GameTest(template = "empty")
    public static void mass_spoofed_action_ignored(GameTestHelper helper) {
        MassFixture fixture = setUpMass(helper);
        try {
            MassSession session = beginMass(fixture);
            int before = session.stepIndex();

            C2SMassAction.handle(fixture.celebrant(), UUID.randomUUID(), MassClientAction.CONFIRM);
            helper.assertTrue(session.stepIndex() == before,
                    "An action naming a foreign celebration moved the one being celebrated");

            C2SMassAction.handle(fixture.celebrant(), session.id(), MassClientAction.CONFIRM);
            helper.assertTrue(session.stepIndex() == before + 1,
                    "The celebrant's own action did not move the celebration");
            helper.succeed();
        } finally {
            tearDownMass(helper, fixture);
        }
    }

    /** An altar naming a celebration nobody is celebrating is cleared when it loads. */
    @GameTest(template = "empty")
    public static void mass_reconcile_clears_orphaned_altar(GameTestHelper helper) {
        MassSessionManager.clearAll();
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, ModBlocks.ALTAR.get());
        if (!(helper.getBlockEntity(pos) instanceof AltarBlockEntity altar)) {
            helper.fail("The altar has no block entity");
            return;
        }

        altar.placeBread(4);
        altar.placeWine();
        altar.consecrate();
        altar.setActiveMass(UUID.randomUUID());

        MassSessionManager.reconcile(altar);

        helper.assertTrue(altar.hosts() == 0, "The orphaned hosts were left on the altar: " + altar.hosts());
        helper.assertTrue(!altar.isWineReady() && !altar.isConsecrated(),
                "The orphaned species were left on the altar");
        helper.assertTrue(altar.activeMassId().isEmpty(),
                "The altar still names a celebration nobody is celebrating");
        helper.succeed();
    }

    // ---- Confirmation, Reconciliation and Anointing --------------------------------------

    /** An altar, a minister, a candidate, and an authority that says yes. */
    private record AltarRiteFixture(BlockPos altarPos, FakePlayer minister, FakePlayer candidate,
                                    RiteAuthority previousAuthority) {
    }

    /**
     * The three rites after Baptism all stand at an altar rather than a font, and all three
     * presuppose Baptism. This sets that up: an altar, two people beside it, a permissive
     * authority, and a Baptism already on the candidate profile unless the test is about its
     * absence. Every exit path must go through {@link #tearDownAltarRite}.
     */
    private static AltarRiteFixture setUpAltarRite(GameTestHelper helper, boolean baptized) {
        BlockPos pos = new BlockPos(1, 1, 1);
        helper.setBlock(pos, ModBlocks.ALTAR.get());
        BlockPos altarPos = helper.absolutePos(pos);

        RiteAuthority previous = RiteAuthority.current();
        RiteAuthority.setCurrent((player, scope) -> Optional.of("test_minister"));
        RiteSessionManager.clearAll();
        // The tests drive the steps directly; the anti-spam interval has nothing to protect here.
        RiteSessionManager.setMinStepIntervalOverride(0);

        FakePlayer minister = nearFont(helper, altarPos, 1.5D, 0.0D);
        FakePlayer candidate = nearFont(helper, altarPos, -1.5D, 0.0D);
        if (baptized) {
            profileOf(candidate).putSacramentRecord(BAPTISM, sampleSacramentRecord(BAPTISM));
        }
        return new AltarRiteFixture(altarPos, minister, candidate, previous);
    }

    private static void tearDownAltarRite(AltarRiteFixture fixture) {
        RiteSessionManager.clearAll();
        RiteAuthority.setCurrent(fixture.previousAuthority());
    }

    /** Walks a started Confirmation through consent, readiness and the altar. */
    private static void celebrateConfirmation(AltarRiteFixture fixture, RiteSession session) {
        RiteSessionManager.act(fixture.candidate(), session.id(), RiteClientAction.CONFIRM);
        RiteSessionManager.act(fixture.minister(), session.id(), RiteClientAction.CONFIRM);
        fixture.minister().setItemInHand(InteractionHand.MAIN_HAND, blessedOilStock(Oil.CHRISM));
        RiteSessionManager.useFixture(fixture.minister(), fixture.altarPos());
    }

    /** Walks a started Reconciliation through four words of the penitent and two of the minister. */
    private static void celebratePenance(AltarRiteFixture fixture, RiteSession session) {
        RiteSessionManager.act(fixture.candidate(), session.id(), RiteClientAction.CONFIRM);
        RiteSessionManager.act(fixture.candidate(), session.id(), RiteClientAction.CONFIRM);
        RiteSessionManager.act(fixture.candidate(), session.id(), RiteClientAction.CONFIRM);
        RiteSessionManager.act(fixture.candidate(), session.id(), RiteClientAction.CONFIRM);
        RiteSessionManager.act(fixture.minister(), session.id(), RiteClientAction.CONFIRM);
        RiteSessionManager.act(fixture.minister(), session.id(), RiteClientAction.CONFIRM);
    }

    /** Walks a started Anointing through consent, readiness, the hands and the fixture. */
    private static void celebrateAnointing(AltarRiteFixture fixture, RiteSession session, BlockPos fixturePos) {
        RiteSessionManager.act(fixture.candidate(), session.id(), RiteClientAction.CONFIRM);
        RiteSessionManager.act(fixture.minister(), session.id(), RiteClientAction.CONFIRM);
        RiteSessionManager.act(fixture.minister(), session.id(), RiteClientAction.CONFIRM);
        fixture.minister().setItemInHand(InteractionHand.MAIN_HAND, blessedOilStock(Oil.OF_THE_SICK));
        RiteSessionManager.useFixture(fixture.minister(), fixturePos);
    }

    /** Confirmation presupposes Baptism: an unbaptized candidate is refused at the start. */
    @GameTest(template = "empty")
    public static void confirmation_requires_baptism_record(GameTestHelper helper) {
        AltarRiteFixture fixture = setUpAltarRite(helper, false);
        try {
            RiteSessionManager.StartResult result = RiteSessionManager.start(
                    fixture.minister(), CONFIRMATION, fixture.candidate(), List.of(), fixture.altarPos());
            helper.assertTrue(!result.success()
                            && result.messageKey().equals("holycraft.rite.candidate_record_required"),
                    "An unbaptized candidate was confirmed anyway: " + result.messageKey());
            helper.assertTrue(RiteSessionManager.activeSessionCount() == 0,
                    "A refused rite left a session behind");
            helper.succeed();
        } finally {
            tearDownAltarRite(fixture);
        }
    }

    /** The whole rite: consent, a sponsor, readiness, the altar — one record written. */
    @GameTest(template = "empty")
    public static void confirmation_completes_and_records(GameTestHelper helper) {
        AltarRiteFixture fixture = setUpAltarRite(helper, true);
        try {
            FakePlayer sponsor = nearFont(helper, fixture.altarPos(), 0.0D, 1.5D);
            RiteSessionManager.StartResult started = RiteSessionManager.start(fixture.minister(),
                    CONFIRMATION, fixture.candidate(), List.of(sponsor), fixture.altarPos());
            helper.assertTrue(started.success() && started.session() != null,
                    "The Confirmation did not start: " + started.messageKey());
            RiteSession session = started.session();

            RiteSessionManager.act(fixture.candidate(), session.id(), RiteClientAction.CONFIRM);
            helper.assertTrue(session.currentStep().id().equals("sponsors_confirm"),
                    "After consent the rite was at step " + session.currentStep().id());
            RiteSessionManager.act(sponsor, session.id(), RiteClientAction.CONFIRM);
            RiteSessionManager.act(fixture.minister(), session.id(), RiteClientAction.CONFIRM);
            fixture.minister().setItemInHand(InteractionHand.MAIN_HAND, blessedOilStock(Oil.CHRISM));
            helper.assertTrue(RiteSessionManager.useFixture(fixture.minister(), fixture.altarPos()).accepted(),
                    "The use of the altar was not accepted");

            SacramentRecord record = profileOf(fixture.candidate()).getSacramentRecord(CONFIRMATION)
                    .orElseThrow(() -> new IllegalStateException("no Confirmation record was written"));
            helper.assertTrue(fixture.minister().getUUID().equals(record.ministerUuid()),
                    "The record names the wrong minister");
            helper.assertTrue(record.sponsorUuids().equals(List.of(sponsor.getUUID())),
                    "The record names the wrong sponsors: " + record.sponsorUuids());
            // The altar is where the rite stands, not what it uses up.
            helper.assertTrue(helper.getBlockState(new BlockPos(1, 1, 1)).is(ChurchTags.ALTARS),
                    "The rite consumed the altar it was celebrated at");
            helper.assertTrue(!RiteSessionManager.hasSession(fixture.minister().getUUID()),
                    "A completed rite left its participants in a session");
            helper.succeed();
        } finally {
            tearDownAltarRite(fixture);
        }
    }

    /** Confirmation is not repeated: a second one is refused at the start. */
    @GameTest(template = "empty")
    public static void confirmation_refuses_duplicate_record(GameTestHelper helper) {
        AltarRiteFixture fixture = setUpAltarRite(helper, true);
        try {
            RiteSessionManager.StartResult first = RiteSessionManager.start(
                    fixture.minister(), CONFIRMATION, fixture.candidate(), List.of(), fixture.altarPos());
            helper.assertTrue(first.success(), "The first Confirmation did not start: " + first.messageKey());
            celebrateConfirmation(fixture, first.session());
            helper.assertTrue(profileOf(fixture.candidate()).hasSacramentRecord(CONFIRMATION),
                    "The first Confirmation wrote no record");

            // A fresh minister each time, because an invitation has its own cooldown.
            FakePlayer secondMinister = nearFont(helper, fixture.altarPos(), 1.5D, 1.0D);
            RiteSessionManager.StartResult again = RiteSessionManager.start(
                    secondMinister, CONFIRMATION, fixture.candidate(), List.of(), fixture.altarPos());
            helper.assertTrue(!again.success()
                            && again.messageKey().equals("holycraft.rite.candidate_record_exists"),
                    "A second Confirmation was not refused: " + again.messageKey());
            helper.assertTrue(RiteSessionManager.activeSessionCount() == 0,
                    "A refused rite left a session behind");
            helper.succeed();
        } finally {
            tearDownAltarRite(fixture);
        }
    }

    /** An authority that permits nobody permits nobody: the Confirmation never starts. */
    @GameTest(template = "empty")
    public static void confirmation_rejects_minister_without_authority(GameTestHelper helper) {
        AltarRiteFixture fixture = setUpAltarRite(helper, true);
        try {
            RiteAuthority.setCurrent((player, scope) -> Optional.empty());
            RiteSessionManager.StartResult result = RiteSessionManager.start(
                    fixture.minister(), CONFIRMATION, fixture.candidate(), List.of(), fixture.altarPos());
            helper.assertTrue(!result.success()
                            && result.messageKey().equals("holycraft.rite.minister_not_permitted"),
                    "A minister with no authority was allowed to confirm: " + result.messageKey());
            helper.assertTrue(RiteSessionManager.activeSessionCount() == 0,
                    "A refused rite left a session behind");
            helper.succeed();
        } finally {
            tearDownAltarRite(fixture);
        }
    }

    /** A written Confirmation is part of the profile: it survives a save/load and a death clone. */
    @GameTest(template = "empty")
    public static void confirmation_record_survives_reload(GameTestHelper helper) {
        AltarRiteFixture fixture = setUpAltarRite(helper, true);
        try {
            RiteSessionManager.StartResult started = RiteSessionManager.start(
                    fixture.minister(), CONFIRMATION, fixture.candidate(), List.of(), fixture.altarPos());
            helper.assertTrue(started.success(), "The Confirmation did not start: " + started.messageKey());
            celebrateConfirmation(fixture, started.session());

            FaithProfile before = profileOf(fixture.candidate());
            FaithProfile reloaded = new FaithProfile();
            reloaded.deserializeNBT(before.serializeNBT());
            helper.assertTrue(reloaded.hasSacramentRecord(CONFIRMATION),
                    "The Confirmation record did not survive a save and load");

            FaithProfile copied = new FaithProfile();
            copied.copyFrom(before);
            helper.assertTrue(copied.hasSacramentRecord(CONFIRMATION),
                    "The Confirmation record did not survive being copied onto a respawned player");
            helper.succeed();
        } finally {
            tearDownAltarRite(fixture);
        }
    }

    /** The whole rite: a count of one on the penitent profile, and nothing else anywhere. */
    @GameTest(template = "empty")
    public static void penance_completes_and_counts_history(GameTestHelper helper) {
        AltarRiteFixture fixture = setUpAltarRite(helper, true);
        try {
            RiteSessionManager.StartResult started = RiteSessionManager.start(
                    fixture.minister(), PENANCE, fixture.candidate(), List.of(), fixture.altarPos());
            helper.assertTrue(started.success() && started.session() != null,
                    "The Reconciliation did not start: " + started.messageKey());
            celebratePenance(fixture, started.session());

            FaithProfile profile = profileOf(fixture.candidate());
            helper.assertTrue(profile.sacramentHistoryRecord(PENANCE).completions() == 1,
                    "The rite was not counted: " + profile.sacramentHistoryRecord(PENANCE).completions());
            helper.assertTrue(!RiteSessionManager.hasSession(fixture.candidate().getUUID()),
                    "A completed rite left its participants in a session");
            helper.succeed();
        } finally {
            tearDownAltarRite(fixture);
        }
    }

    /** Reconciliation is asked for as often as it is needed: twice counts twice. */
    @GameTest(template = "empty")
    public static void penance_is_repeatable(GameTestHelper helper) {
        AltarRiteFixture fixture = setUpAltarRite(helper, true);
        try {
            RiteSessionManager.StartResult first = RiteSessionManager.start(
                    fixture.minister(), PENANCE, fixture.candidate(), List.of(), fixture.altarPos());
            helper.assertTrue(first.success(), "The first Reconciliation did not start: " + first.messageKey());
            celebratePenance(fixture, first.session());

            // A fresh minister each time, because an invitation has its own cooldown.
            FakePlayer secondMinister = nearFont(helper, fixture.altarPos(), 1.5D, 1.0D);
            AltarRiteFixture second = new AltarRiteFixture(fixture.altarPos(), secondMinister,
                    fixture.candidate(), fixture.previousAuthority());
            RiteSessionManager.StartResult again = RiteSessionManager.start(
                    secondMinister, PENANCE, fixture.candidate(), List.of(), fixture.altarPos());
            helper.assertTrue(again.success(), "A second Reconciliation was refused: " + again.messageKey());
            celebratePenance(second, again.session());

            helper.assertTrue(profileOf(fixture.candidate()).sacramentHistoryRecord(PENANCE).completions() == 2,
                    "Two celebrations were not counted twice: "
                            + profileOf(fixture.candidate()).sacramentHistoryRecord(PENANCE).completions());
            helper.succeed();
        } finally {
            tearDownAltarRite(fixture);
        }
    }

    /** Nothing permanent is written: no record for the penitent, and none for anybody else. */
    @GameTest(template = "empty")
    public static void penance_writes_no_sacrament_record(GameTestHelper helper) {
        AltarRiteFixture fixture = setUpAltarRite(helper, true);
        try {
            RiteSessionManager.StartResult started = RiteSessionManager.start(
                    fixture.minister(), PENANCE, fixture.candidate(), List.of(), fixture.altarPos());
            helper.assertTrue(started.success(), "The Reconciliation did not start: " + started.messageKey());
            celebratePenance(fixture, started.session());

            helper.assertTrue(!profileOf(fixture.candidate()).hasSacramentRecord(PENANCE),
                    "The rite wrote a permanent record of the confession");
            helper.assertTrue(profileOf(fixture.minister()).sacramentRecords().isEmpty(),
                    "The rite wrote something onto the minister profile");
            helper.assertTrue(profileOf(fixture.minister()).sacramentHistory().isEmpty(),
                    "The rite counted the confession on the minister profile");
            helper.succeed();
        } finally {
            tearDownAltarRite(fixture);
        }
    }

    /** A confession has no sponsors: naming any is refused before anybody is told anything. */
    @GameTest(template = "empty")
    public static void penance_refuses_sponsors(GameTestHelper helper) {
        AltarRiteFixture fixture = setUpAltarRite(helper, true);
        try {
            FakePlayer sponsor = nearFont(helper, fixture.altarPos(), 0.0D, 1.5D);
            RiteSessionManager.StartResult result = RiteSessionManager.start(fixture.minister(),
                    PENANCE, fixture.candidate(), List.of(sponsor), fixture.altarPos());
            helper.assertTrue(!result.success()
                            && result.messageKey().equals("holycraft.rite.sponsors_not_allowed"),
                    "A third person was let into a confession: " + result.messageKey());
            helper.assertTrue(RiteSessionManager.activeSessionCount() == 0,
                    "A refused rite left a session behind");
            helper.succeed();
        } finally {
            tearDownAltarRite(fixture);
        }
    }

    /** Reconciliation presupposes Baptism: an unbaptized penitent is refused at the start. */
    @GameTest(template = "empty")
    public static void penance_requires_baptism_record(GameTestHelper helper) {
        AltarRiteFixture fixture = setUpAltarRite(helper, false);
        try {
            RiteSessionManager.StartResult result = RiteSessionManager.start(
                    fixture.minister(), PENANCE, fixture.candidate(), List.of(), fixture.altarPos());
            helper.assertTrue(!result.success()
                            && result.messageKey().equals("holycraft.rite.candidate_record_required"),
                    "An unbaptized penitent was absolved anyway: " + result.messageKey());
            helper.succeed();
        } finally {
            tearDownAltarRite(fixture);
        }
    }

    /**
     * What is written to disk is a count and a time, and nothing that could say who heard the
     * confession or where. The saved tag is checked key by key rather than by eye.
     */
    @GameTest(template = "empty")
    public static void penance_history_nbt_carries_no_identity(GameTestHelper helper) {
        AltarRiteFixture fixture = setUpAltarRite(helper, true);
        try {
            RiteSessionManager.StartResult started = RiteSessionManager.start(
                    fixture.minister(), PENANCE, fixture.candidate(), List.of(), fixture.altarPos());
            helper.assertTrue(started.success(), "The Reconciliation did not start: " + started.messageKey());
            celebratePenance(fixture, started.session());

            CompoundTag saved = profileOf(fixture.candidate()).serializeNBT();
            ListTag history = saved.getList("SacramentHistory", Tag.TAG_COMPOUND);
            CompoundTag entry = null;
            for (int i = 0; i < history.size(); i++) {
                if (history.getCompound(i).getString("Id").equals(PENANCE.toString())) {
                    entry = history.getCompound(i);
                }
            }
            if (entry == null) {
                helper.fail("The confession was not counted at all");
                return;
            }
            helper.assertTrue(entry.getAllKeys().equals(Set.of("Id", "Completions", "LastCompletedGameTime")),
                    "The saved confession carries more than a count and a time: " + entry.getAllKeys());
            helper.assertTrue(!saved.getList("SacramentRecords", Tag.TAG_COMPOUND).toString()
                            .contains(PENANCE.toString()),
                    "The confession was written into the permanent records after all");
            helper.succeed();
        } finally {
            tearDownAltarRite(fixture);
        }
    }

    /** The Anointing is for the sick: somebody in no need of healing is refused at the start. */
    @GameTest(template = "empty")
    public static void anointing_refuses_healthy_candidate(GameTestHelper helper) {
        AltarRiteFixture fixture = setUpAltarRite(helper, true);
        try {
            fixture.candidate().setHealth(fixture.candidate().getMaxHealth());
            fixture.candidate().removeAllEffects();
            RiteSessionManager.StartResult result = RiteSessionManager.start(
                    fixture.minister(), ANOINTING, fixture.candidate(), List.of(), fixture.altarPos());
            helper.assertTrue(!result.success()
                            && result.messageKey().equals("holycraft.rite.candidate_not_eligible"),
                    "A candidate in no need of healing was anointed: " + result.messageKey());
            helper.assertTrue(RiteSessionManager.activeSessionCount() == 0,
                    "A refused rite left a session behind");
            helper.succeed();
        } finally {
            tearDownAltarRite(fixture);
        }
    }

    /** Low health is the plainest thing the game models about being ill, and it counts. */
    @GameTest(template = "empty")
    public static void anointing_accepts_low_health_candidate(GameTestHelper helper) {
        AltarRiteFixture fixture = setUpAltarRite(helper, true);
        try {
            fixture.candidate().setHealth(fixture.candidate().getMaxHealth() * 0.25F);
            RiteSessionManager.StartResult result = RiteSessionManager.start(
                    fixture.minister(), ANOINTING, fixture.candidate(), List.of(), fixture.altarPos());
            helper.assertTrue(result.success(),
                    "A wounded candidate was refused the Anointing: " + result.messageKey());
            helper.succeed();
        } finally {
            tearDownAltarRite(fixture);
        }
    }

    /** A harmful effect counts as illness whatever the health bar says. */
    @GameTest(template = "empty")
    public static void anointing_accepts_candidate_with_harmful_effect(GameTestHelper helper) {
        AltarRiteFixture fixture = setUpAltarRite(helper, true);
        try {
            fixture.candidate().setHealth(fixture.candidate().getMaxHealth());
            fixture.candidate().addEffect(new MobEffectInstance(MobEffects.POISON, 200));
            RiteSessionManager.StartResult result = RiteSessionManager.start(
                    fixture.minister(), ANOINTING, fixture.candidate(), List.of(), fixture.altarPos());
            helper.assertTrue(result.success(),
                    "A poisoned candidate was refused the Anointing: " + result.messageKey());
            helper.succeed();
        } finally {
            fixture.candidate().removeAllEffects();
            tearDownAltarRite(fixture);
        }
    }

    /** The rite confers nothing: the sick player is left exactly as ill as they were. */
    @GameTest(template = "empty")
    public static void anointing_completes_without_healing(GameTestHelper helper) {
        AltarRiteFixture fixture = setUpAltarRite(helper, true);
        try {
            fixture.candidate().setHealth(fixture.candidate().getMaxHealth() * 0.25F);
            fixture.candidate().addEffect(new MobEffectInstance(MobEffects.POISON, 200));
            float before = fixture.candidate().getHealth();

            RiteSessionManager.StartResult started = RiteSessionManager.start(
                    fixture.minister(), ANOINTING, fixture.candidate(), List.of(), fixture.altarPos());
            helper.assertTrue(started.success(), "The Anointing did not start: " + started.messageKey());
            celebrateAnointing(fixture, started.session(), fixture.altarPos());

            helper.assertTrue(profileOf(fixture.candidate()).sacramentHistoryRecord(ANOINTING).completions() == 1,
                    "The Anointing was not counted");
            helper.assertTrue(fixture.candidate().getHealth() == before,
                    "The Anointing healed the candidate: " + before + " to "
                            + fixture.candidate().getHealth());
            helper.assertTrue(fixture.candidate().hasEffect(MobEffects.POISON),
                    "The Anointing cleared the affliction of the candidate");
            helper.assertTrue(!profileOf(fixture.candidate()).hasSacramentRecord(ANOINTING),
                    "A repeatable rite wrote a permanent record");
            helper.succeed();
        } finally {
            fixture.candidate().removeAllEffects();
            tearDownAltarRite(fixture);
        }
    }

    /** Somebody who falls ill again may be anointed again, and both times are counted. */
    @GameTest(template = "empty")
    public static void anointing_is_repeatable(GameTestHelper helper) {
        AltarRiteFixture fixture = setUpAltarRite(helper, true);
        try {
            fixture.candidate().setHealth(fixture.candidate().getMaxHealth() * 0.25F);
            RiteSessionManager.StartResult first = RiteSessionManager.start(
                    fixture.minister(), ANOINTING, fixture.candidate(), List.of(), fixture.altarPos());
            helper.assertTrue(first.success(), "The first Anointing did not start: " + first.messageKey());
            celebrateAnointing(fixture, first.session(), fixture.altarPos());

            // A fresh minister each time, because an invitation has its own cooldown.
            FakePlayer secondMinister = nearFont(helper, fixture.altarPos(), 1.5D, 1.0D);
            AltarRiteFixture second = new AltarRiteFixture(fixture.altarPos(), secondMinister,
                    fixture.candidate(), fixture.previousAuthority());
            RiteSessionManager.StartResult again = RiteSessionManager.start(
                    secondMinister, ANOINTING, fixture.candidate(), List.of(), fixture.altarPos());
            helper.assertTrue(again.success(), "A second Anointing was refused: " + again.messageKey());
            celebrateAnointing(second, again.session(), fixture.altarPos());

            helper.assertTrue(profileOf(fixture.candidate()).sacramentHistoryRecord(ANOINTING).completions() == 2,
                    "Two anointings were not counted twice: "
                            + profileOf(fixture.candidate()).sacramentHistoryRecord(ANOINTING).completions());
            helper.succeed();
        } finally {
            tearDownAltarRite(fixture);
        }
    }

    /**
     * The sickbed is where the sick are, so a bed is a place the Anointing may be celebrated.
     * The click is posted as the interaction event a real minister would raise, because what
     * the test is really about is that going to sleep does not happen instead.
     */
    @GameTest(template = "empty")
    public static void anointing_at_bed_uses_fixture(GameTestHelper helper) {
        AltarRiteFixture fixture = setUpAltarRite(helper, true);
        try {
            BlockPos foot = new BlockPos(2, 1, 1);
            helper.setBlock(foot, Blocks.RED_BED.defaultBlockState()
                    .setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH)
                    .setValue(BedBlock.PART, BedPart.FOOT));
            helper.setBlock(foot.south(), Blocks.RED_BED.defaultBlockState()
                    .setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH)
                    .setValue(BedBlock.PART, BedPart.HEAD));
            BlockPos bedPos = helper.absolutePos(foot);

            FakePlayer minister = nearFont(helper, bedPos, 1.5D, 0.0D);
            FakePlayer candidate = nearFont(helper, bedPos, -1.5D, 0.0D);
            profileOf(candidate).putSacramentRecord(BAPTISM, sampleSacramentRecord(BAPTISM));
            candidate.setHealth(candidate.getMaxHealth() * 0.25F);

            RiteSessionManager.StartResult started = RiteSessionManager.start(
                    minister, ANOINTING, candidate, List.of(), bedPos);
            helper.assertTrue(started.success() && started.session() != null,
                    "The Anointing did not start at a bed: " + started.messageKey());
            RiteSession session = started.session();
            RiteSessionManager.act(candidate, session.id(), RiteClientAction.CONFIRM);
            RiteSessionManager.act(minister, session.id(), RiteClientAction.CONFIRM);
            RiteSessionManager.act(minister, session.id(), RiteClientAction.CONFIRM);
            helper.assertTrue(session.currentStep().id().equals("anointing"),
                    "The rite was at step " + session.currentStep().id() + " rather than the anointing");
            minister.setItemInHand(InteractionHand.MAIN_HAND, blessedOilStock(Oil.OF_THE_SICK));

            PlayerInteractEvent.RightClickBlock click = new PlayerInteractEvent.RightClickBlock(
                    minister, InteractionHand.MAIN_HAND, bedPos,
                    new BlockHitResult(Vec3.atCenterOf(bedPos), Direction.UP, bedPos, false));
            MinecraftForge.EVENT_BUS.post(click);

            helper.assertTrue(click.isCanceled(), "The click on the bed fell through to going to sleep");
            helper.assertTrue(profileOf(candidate).sacramentHistoryRecord(ANOINTING).completions() == 1,
                    "The bed did not carry the anointing step");
            helper.assertTrue(!RiteSessionManager.hasSession(minister.getUUID()),
                    "A completed rite left its participants in a session");
            helper.succeed();
        } finally {
            tearDownAltarRite(fixture);
        }
    }

    // ---- The holy oils and the rite a fixture offers -------------------------------------

    /** An oil stock filled and blessed, as a rite of blessing would leave it. */
    private static ItemStack blessedOilStock(Oil oil) {
        ItemStack stack = new ItemStack(ModItems.OIL_STOCK.get());
        OilStockItem.setContents(stack, oil);
        BlessingRecord.write(stack, new BlessingRecord(BlessingRecord.CURRENT_SCHEMA_VERSION,
                BLESSING_OF_WATER, BlessingAuthority.LAY_PLAYER, UUID.randomUUID(), "HolyCraftTester",
                0L, "minecraft:overworld"));
        return stack;
    }

    /** What the stock holds is written and read back, and emptying it leaves no trace. */
    @GameTest(template = "empty")
    public static void oil_stock_contents_round_trip(GameTestHelper helper) {
        ItemStack stack = new ItemStack(ModItems.OIL_STOCK.get());
        helper.assertTrue(OilStockItem.isEmpty(stack), "A fresh oil stock was not empty");

        OilStockItem.setContents(stack, Oil.CHRISM);
        helper.assertTrue(OilStockItem.isChrism(stack), "The stock did not read back as chrism");
        OilStockItem.setContents(stack, Oil.OF_THE_SICK);
        helper.assertTrue(OilStockItem.isOilOfTheSick(stack),
                "The stock did not read back as the oil of the sick");

        OilStockItem.clear(stack);
        helper.assertTrue(OilStockItem.isEmpty(stack), "A cleared stock still held something");
        helper.assertTrue(stack.getTag() == null || !stack.getTag().contains(OilStockItem.CONTENTS_TAG),
                "A cleared stock kept its contents tag");
        helper.succeed();
    }

    /** Only the step that uses the fixture may ask what is in the minister's hand. */
    @GameTest(template = "empty")
    public static void rite_step_codec_rejects_held_item_on_confirm(GameTestHelper helper) {
        String confirmWithHeldItem = "{\"id\":\"consent\",\"actor\":\"candidate\",\"action\":\"confirm\","
                + "\"prompt_key\":\"p\",\"required_held_item\":{\"tag\":\"holycraft:oil_stocks\"}}";
        if (RiteStep.CODEC.parse(JsonOps.INSTANCE,
                JsonParser.parseString(confirmWithHeldItem).getAsJsonObject()).error().isEmpty()) {
            helper.fail("The codec accepted a 'required_held_item' on a confirm step");
            return;
        }

        String useFixtureWithHeldItem = "{\"id\":\"anointing\",\"actor\":\"minister\",\"action\":\"use_fixture\","
                + "\"required_fixture_tag\":\"holycraft:altars\","
                + "\"required_held_item\":{\"tag\":\"holycraft:oil_stocks\",\"contents\":\"chrism\","
                + "\"blessed\":true}}";
        helper.assertTrue(RiteStep.CODEC.parse(JsonOps.INSTANCE,
                        JsonParser.parseString(useFixtureWithHeldItem).getAsJsonObject()).error().isEmpty(),
                "The codec refused a 'required_held_item' on the step that actually reads it");
        helper.succeed();
    }

    /** The wrong thing in hand is a refusal, not a cancellation: the rite waits where it was. */
    @GameTest(template = "empty")
    public static void confirmation_refuses_wrong_held_item(GameTestHelper helper) {
        AltarRiteFixture fixture = setUpAltarRite(helper, true);
        try {
            RiteSessionManager.StartResult started = RiteSessionManager.start(fixture.minister(),
                    CONFIRMATION, fixture.candidate(), List.of(), fixture.altarPos());
            helper.assertTrue(started.success() && started.session() != null,
                    "The Confirmation did not start: " + started.messageKey());
            RiteSession session = started.session();
            RiteSessionManager.act(fixture.candidate(), session.id(), RiteClientAction.CONFIRM);
            RiteSessionManager.act(fixture.minister(), session.id(), RiteClientAction.CONFIRM);

            // Chrism that was never blessed is the right oil and still not the right matter.
            ItemStack unblessed = new ItemStack(ModItems.OIL_STOCK.get());
            OilStockItem.setContents(unblessed, Oil.CHRISM);
            fixture.minister().setItemInHand(InteractionHand.MAIN_HAND, unblessed);
            RiteSessionManager.ActResult refused =
                    RiteSessionManager.useFixture(fixture.minister(), fixture.altarPos());
            helper.assertTrue(!refused.accepted()
                            && refused.messageKey().equals("holycraft.rite.wrong_held_item"),
                    "Unblessed chrism was accepted anyway: " + refused.messageKey());
            helper.assertTrue(RiteSessionManager.hasSession(fixture.minister().getUUID()),
                    "A refusal cancelled the rite instead of waiting");
            helper.assertTrue(session.currentStep().id().equals("laying_on_of_hands"),
                    "The refused rite moved on to step " + session.currentStep().id());
            helper.assertTrue(profileOf(fixture.candidate()).getSacramentRecord(CONFIRMATION).isEmpty(),
                    "A refused step wrote a record anyway");
            helper.succeed();
        } finally {
            tearDownAltarRite(fixture);
        }
    }

    /** The same step with blessed chrism in hand is taken, and the rite is recorded. */
    @GameTest(template = "empty")
    public static void confirmation_accepts_blessed_chrism(GameTestHelper helper) {
        AltarRiteFixture fixture = setUpAltarRite(helper, true);
        try {
            RiteSessionManager.StartResult started = RiteSessionManager.start(fixture.minister(),
                    CONFIRMATION, fixture.candidate(), List.of(), fixture.altarPos());
            helper.assertTrue(started.success() && started.session() != null,
                    "The Confirmation did not start: " + started.messageKey());
            RiteSession session = started.session();
            RiteSessionManager.act(fixture.candidate(), session.id(), RiteClientAction.CONFIRM);
            RiteSessionManager.act(fixture.minister(), session.id(), RiteClientAction.CONFIRM);

            fixture.minister().setItemInHand(InteractionHand.MAIN_HAND, blessedOilStock(Oil.CHRISM));
            helper.assertTrue(RiteSessionManager.useFixture(fixture.minister(), fixture.altarPos()).accepted(),
                    "Blessed chrism was refused at the altar");
            helper.assertTrue(profileOf(fixture.candidate()).getSacramentRecord(CONFIRMATION).isPresent(),
                    "The Confirmation was not recorded");
            helper.succeed();
        } finally {
            tearDownAltarRite(fixture);
        }
    }

    /**
     * What a fixture offers is decided by what is in hand: chrism at an altar is a
     * Confirmation, the oil of the sick an Anointing, a hand crucifix a Reconciliation. The
     * bed shows that the fixture still has its own say, since no Confirmation is offered there.
     */
    @GameTest(template = "empty")
    public static void offer_at_fixture_picks_rite_by_held_item(GameTestHelper helper) {
        AltarRiteFixture fixture = setUpAltarRite(helper, true);
        try {
            BlockPos foot = new BlockPos(2, 1, 1);
            helper.setBlock(foot, Blocks.RED_BED.defaultBlockState()
                    .setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH)
                    .setValue(BedBlock.PART, BedPart.FOOT));
            helper.setBlock(foot.south(), Blocks.RED_BED.defaultBlockState()
                    .setValue(HorizontalDirectionalBlock.FACING, Direction.SOUTH)
                    .setValue(BedBlock.PART, BedPart.HEAD));
            BlockPos bedPos = helper.absolutePos(foot);
            FakePlayer minister = fixture.minister();

            minister.setItemInHand(InteractionHand.MAIN_HAND, blessedOilStock(Oil.CHRISM));
            helper.assertTrue(RiteSessionManager.offerAt(minister, fixture.altarPos()),
                    "Blessed chrism at an altar offered nothing");
            helper.assertTrue(!RiteSessionManager.offerAt(minister, bedPos),
                    "Blessed chrism at a bed offered a Confirmation");

            minister.setItemInHand(InteractionHand.MAIN_HAND, blessedOilStock(Oil.OF_THE_SICK));
            helper.assertTrue(RiteSessionManager.offerAt(minister, bedPos),
                    "The oil of the sick at a bed offered nothing");

            minister.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.HAND_CRUCIFIX.get()));
            helper.assertTrue(RiteSessionManager.offerAt(minister, fixture.altarPos()),
                    "A hand crucifix at an altar offered nothing");

            ItemStack unblessed = new ItemStack(ModItems.OIL_STOCK.get());
            OilStockItem.setContents(unblessed, Oil.CHRISM);
            minister.setItemInHand(InteractionHand.MAIN_HAND, unblessed);
            helper.assertTrue(!RiteSessionManager.offerAt(minister, fixture.altarPos()),
                    "Unblessed chrism offered a Confirmation");
            helper.succeed();
        } finally {
            tearDownAltarRite(fixture);
        }
    }

    /** An empty hand offers nothing anywhere, so the block keeps whatever it already meant. */
    @GameTest(template = "empty")
    public static void offer_at_fixture_ignores_empty_hand(GameTestHelper helper) {
        AltarRiteFixture fixture = setUpAltarRite(helper, true);
        try {
            fixture.minister().setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
            helper.assertTrue(!RiteSessionManager.offerAt(fixture.minister(), fixture.altarPos()),
                    "An empty hand at an altar offered a rite anyway");
            helper.assertTrue(RiteSessionManager.activeSessionCount() == 0,
                    "An offer that was never made started a rite");
            helper.succeed();
        } finally {
            tearDownAltarRite(fixture);
        }
    }

    // ---- Clergy roles, role authority, Holy Orders and Matrimony -------------------------

    /** Puts a clergy role on a profile exactly the way the admin recovery command does. */
    private static void grantRole(ServerPlayer player, ResourceLocation role) {
        FaithProfile profile = player.getCapability(FaithCapabilities.FAITH_PROFILE)
                .orElseThrow(() -> new IllegalStateException("faith profile missing on a test player"));
        profile.grantRole(role, new VocationEvent(role, player.serverLevel().getGameTime(),
                null, "HolyCraftTester", VocationEvent.VocationMethod.ADMIN, false));
    }

    /**
     * Puts an authority policy in force for the length of one test and hands back whatever
     * was configured, so the caller can put it back in a finally block.
     */
    private static ConfigBlessingAuthority.Policy usePolicy(
            ForgeConfigSpec.EnumValue<ConfigBlessingAuthority.Policy> option,
            ConfigBlessingAuthority.Policy policy) {
        ConfigBlessingAuthority.Policy previous = option.get();
        option.set(policy);
        return previous;
    }

    /** A dedicated church, the altar it was dedicated at, a minister and two people beside it. */
    private record DedicatedAltarFixture(BlockPos altarPos, ChurchSite site, FakePlayer minister,
                                         FakePlayer candidate, FakePlayer coCandidate,
                                         RiteAuthority previousAuthority) {
    }

    /**
     * Matrimony and the three orders all ask for a dedicated site as well as an altar, so
     * this builds a church, dedicates it, and leaves three fresh people standing at its altar
     * under a permissive authority. Every exit path must go through
     * {@link #tearDownDedicatedAltar}.
     */
    private static DedicatedAltarFixture setUpDedicatedAltar(GameTestHelper helper, boolean baptized) {
        DedicationFixture dedication = setUpDedication(helper);
        RiteSessionManager.StartResult started = RiteSessionManager.start(
                dedication.minister(), DEDICATION, null, List.of(), dedication.altarPos());
        if (!started.success() || started.session() == null) {
            tearDownDedication(helper, dedication);
            throw new IllegalStateException("the test church was not dedicated: " + started.messageKey());
        }
        celebrateDedication(dedication, started.session());
        RiteSessionManager.clearAll();
        // clearAll drops the interval override with the sessions, and the rite under test
        // drives its steps directly, so it is put back before anybody says anything.
        RiteSessionManager.setMinStepIntervalOverride(0);

        BlockPos altarPos = dedication.altarPos();
        // A minister who has just dedicated the church is still on his own invite cooldown,
        // so the rite under test is begun by somebody who has done nothing yet.
        FakePlayer minister = nearFont(helper, altarPos, 1.5D, 1.0D);
        FakePlayer candidate = nearFont(helper, altarPos, -1.5D, 0.0D);
        FakePlayer coCandidate = nearFont(helper, altarPos, 0.0D, -1.5D);
        if (baptized) {
            profileOf(candidate).putSacramentRecord(BAPTISM, sampleSacramentRecord(BAPTISM));
            profileOf(coCandidate).putSacramentRecord(BAPTISM, sampleSacramentRecord(BAPTISM));
        }
        return new DedicatedAltarFixture(altarPos, dedication.site(), minister, candidate, coCandidate,
                dedication.previousAuthority());
    }

    private static void tearDownDedicatedAltar(GameTestHelper helper, DedicatedAltarFixture fixture) {
        RiteSessionManager.clearAll();
        ChurchRegistry.unregister(helper.getLevel().getServer(), fixture.site().id());
        RiteAuthority.setCurrent(fixture.previousAuthority());
    }

    /** Walks a started Matrimony through both consents, the assisting minister and the altar. */
    private static void celebrateMatrimony(DedicatedAltarFixture fixture, RiteSession session) {
        RiteSessionManager.act(fixture.candidate(), session.id(), RiteClientAction.CONFIRM);
        RiteSessionManager.act(fixture.coCandidate(), session.id(), RiteClientAction.CONFIRM);
        RiteSessionManager.act(fixture.minister(), session.id(), RiteClientAction.CONFIRM);
        RiteSessionManager.useFixture(fixture.minister(), fixture.altarPos());
    }

    /** Walks a started ordination through consent, readiness and the laying on of hands. */
    private static void celebrateOrdination(DedicatedAltarFixture fixture, RiteSession session) {
        RiteSessionManager.act(fixture.candidate(), session.id(), RiteClientAction.CONFIRM);
        RiteSessionManager.act(fixture.minister(), session.id(), RiteClientAction.CONFIRM);
        fixture.minister().setItemInHand(InteractionHand.MAIN_HAND, blessedOilStock(Oil.CHRISM));
        RiteSessionManager.useFixture(fixture.minister(), fixture.altarPos());
    }

    /**
     * The recovery path the admin command takes, walked through the command's own core: the
     * role lands on the profile, the vocation history says who put it there and how, the
     * operator is told once and the man himself is told nothing, and a server that has switched
     * recovery off grants nothing at all.
     */
    @GameTest(template = "empty")
    public static void clergy_grant_command_sets_role_and_logs_vocation(GameTestHelper helper) {
        MessageCapturingFakePlayer operator = fakePlayer(helper);
        MessageCapturingFakePlayer player = fakePlayer(helper);
        FaithProfile profile = profileOf(player);
        helper.assertTrue(profile.clergyRole() == null, "A fresh profile already holds a clergy role");
        CommandSourceStack source = operator.createCommandSourceStack().withPermission(2);
        boolean previousRecovery = HolyCraftServerConfig.ALLOW_ADMIN_ROLE_RECOVERY.get();
        try {
            HolyCraftServerConfig.ALLOW_ADMIN_ROLE_RECOVERY.set(true);
            helper.assertTrue(HolyCraftCommands.grantClergyRole(source, player, PRIEST) == 1,
                    "The grant command did not report that it had granted anything");
            helper.assertTrue(PRIEST.equals(profile.clergyRole()),
                    "The granted role is not on the profile: " + profile.clergyRole());
            helper.assertTrue(ClergyRoles.roleOf(player).filter(PRIEST::equals).isPresent(),
                    "The role registry does not recognize the granted role");
            helper.assertTrue(profile.vocationHistory().size() == 1,
                    "Expected one vocation entry, found " + profile.vocationHistory().size());
            VocationEvent granted = profile.vocationHistory().get(0);
            helper.assertTrue(granted.role().equals(PRIEST) && !granted.revoked()
                            && granted.method() == VocationEvent.VocationMethod.ADMIN,
                    "The vocation entry does not describe an admin grant: " + granted);
            // The operator who did it is told, once; nothing goes out to anybody else.
            helper.assertTrue(operator.captured().size() == 1,
                    "The operator was told " + operator.captured().size() + " things, not one");
            helper.assertTrue(hasKey(operator.captured().get(0), "holycraft.command.clergy.granted"),
                    "The operator was told something other than the grant: " + operator.captured().get(0));
            helper.assertTrue(player.captured().isEmpty(),
                    "The man granted the role was sent a message: " + player.captured());

            // Revocation is another entry, never the deletion of the one before it.
            operator.captured().clear();
            helper.assertTrue(HolyCraftCommands.revokeClergyRole(source, player) == 1,
                    "The revoke command did not report that it had revoked anything");
            helper.assertTrue(profile.clergyRole() == null,
                    "The role was not taken off the profile: " + profile.clergyRole());
            helper.assertTrue(profile.vocationHistory().size() == 2,
                    "Expected two vocation entries, found " + profile.vocationHistory().size());
            helper.assertTrue(profile.vocationHistory().get(1).revoked(),
                    "The second vocation entry is not a revocation");

            // A server that has switched recovery off writes nothing and says why.
            MessageCapturingFakePlayer other = fakePlayer(helper);
            HolyCraftServerConfig.ALLOW_ADMIN_ROLE_RECOVERY.set(false);
            operator.captured().clear();
            helper.assertTrue(HolyCraftCommands.grantClergyRole(source, other, PRIEST) == 0,
                    "A grant went through with recovery switched off");
            helper.assertTrue(profileOf(other).clergyRole() == null,
                    "A role was granted with recovery switched off: " + profileOf(other).clergyRole());
            helper.assertTrue(profileOf(other).vocationHistory().isEmpty(),
                    "A refused grant wrote a vocation entry anyway");
            helper.assertTrue(operator.captured().size() == 1
                            && hasKey(operator.captured().get(0), "holycraft.command.clergy.recovery_disabled"),
                    "The operator was not told that recovery is off: " + operator.captured());
            helper.succeed();
        } finally {
            HolyCraftServerConfig.ALLOW_ADMIN_ROLE_RECOVERY.set(previousRecovery);
        }
    }

    /** Death is not laicization: the role and its history come across the clone event. */
    @GameTest(template = "empty")
    public static void clergy_role_survives_death_clone(GameTestHelper helper) {
        FakePlayer oldPlayer = fakePlayer(helper);
        FakePlayer newPlayer = fakePlayer(helper);
        grantRole(oldPlayer, DEACON);

        oldPlayer.invalidateCaps();
        MinecraftForge.EVENT_BUS.post(new PlayerEvent.Clone(newPlayer, oldPlayer, true));

        FaithProfile after = newPlayer.getCapability(FaithCapabilities.FAITH_PROFILE)
                .orElseThrow(() -> new IllegalStateException("faith profile missing on the respawned player"));
        helper.assertTrue(DEACON.equals(after.clergyRole()),
                "The clergy role did not survive death, got " + after.clergyRole());
        helper.assertTrue(after.vocationHistory().size() == 1,
                "The vocation history did not survive death, found " + after.vocationHistory().size());
        helper.succeed();
    }

    /** The role and its history are written and read back unchanged. */
    @GameTest(template = "empty")
    public static void clergy_role_survives_nbt_roundtrip(GameTestHelper helper) {
        FaithProfile original = new FaithProfile();
        VocationEvent event = new VocationEvent(BISHOP, 1234L,
                UUID.fromString("00000000-0000-0000-0000-000000000004"), "Ordainer",
                VocationEvent.VocationMethod.RITE, false);
        original.grantRole(BISHOP, event);

        FaithProfile reloaded = new FaithProfile();
        reloaded.deserializeNBT(original.serializeNBT());

        helper.assertTrue(BISHOP.equals(reloaded.clergyRole()),
                "The clergy role was lost in the round trip, got " + reloaded.clergyRole());
        helper.assertTrue(reloaded.vocationHistory().equals(List.of(event)),
                "The vocation history was lost in the round trip: " + reloaded.vocationHistory());

        // A profile with no role must not write the key at all.
        FaithProfile layperson = new FaithProfile();
        helper.assertTrue(!layperson.serializeNBT().contains("ClergyRole"),
                "ClergyRole was written even though no role is held");
        helper.succeed();
    }

    /** The packet the client is sent on login carries the role the profile holds. */
    @GameTest(template = "empty")
    public static void clergy_role_synced_on_login(GameTestHelper helper) {
        FaithProfile profile = new FaithProfile();
        helper.assertTrue(S2CFaithProfileSync.of(profile).clergyRole().isEmpty(),
                "A profile with no role synced one anyway");

        profile.grantRole(PRIEST, new VocationEvent(PRIEST, 7L, null, "HolyCraftTester",
                VocationEvent.VocationMethod.ADMIN, false));
        S2CFaithProfileSync sync = S2CFaithProfileSync.of(profile);
        helper.assertTrue(sync.clergyRole().isPresent(), "The login sync carries no clergy role");
        helper.assertTrue(sync.clergyRole().get().equals(PRIEST),
                "The login sync names the wrong role: " + sync.clergyRole().get());
        helper.succeed();
    }

    /** A schema 5 profile still loads, holds no role, and has an empty vocation history. */
    @GameTest(template = "empty")
    public static void schema5_profile_loads_with_no_role(GameTestHelper helper) {
        // Hand-built schema 5 tag: what 0.5.0 wrote, with none of the v6 keys.
        CompoundTag v5 = new CompoundTag();
        v5.putInt("SchemaVersion", 5);
        v5.putInt("TotalPrayersCompleted", 3);
        ListTag prayers = new ListTag();
        CompoundTag entry = new CompoundTag();
        entry.putString("Id", MORNING_OFFERING.toString());
        entry.putInt("Completions", 3);
        entry.putLong("LastCompletedGameTime", 11L);
        prayers.add(entry);
        v5.put("PrayerHistory", prayers);

        FaithProfile profile = new FaithProfile();
        profile.deserializeNBT(v5);

        helper.assertTrue(profile.schemaVersion() == FaithProfile.CURRENT_SCHEMA_VERSION,
                "Expected schema " + FaithProfile.CURRENT_SCHEMA_VERSION + ", got " + profile.schemaVersion());
        helper.assertTrue(profile.totalPrayersCompleted() == 3, "Schema 5 total was lost");
        helper.assertTrue(profile.clergyRole() == null,
                "A schema 5 profile must hold no clergy role, got " + profile.clergyRole());
        helper.assertTrue(profile.vocationHistory().isEmpty(),
                "A schema 5 profile must have an empty vocation history");
        helper.assertTrue(profile.serializeNBT().getInt("SchemaVersion") == FaithProfile.CURRENT_SCHEMA_VERSION,
                "Profile was not rewritten at the current schema version");
        helper.succeed();
    }

    /** Under the role policy a priest confirms, and the record is written under his office. */
    @GameTest(template = "empty")
    public static void confirmation_under_clergy_policy_accepts_priest(GameTestHelper helper) {
        AltarRiteFixture fixture = setUpAltarRite(helper, true);
        ConfigBlessingAuthority.Policy previousPolicy =
                usePolicy(HolyCraftServerConfig.CONFIRMATION_MINISTER_AUTHORITY,
                        ConfigBlessingAuthority.Policy.CLERGY_ROLE);
        try {
            RiteAuthority.setCurrent(new ClergyRiteAuthority(new ConfigRiteAuthority()));
            grantRole(fixture.minister(), PRIEST);

            RiteSessionManager.StartResult started = RiteSessionManager.start(
                    fixture.minister(), CONFIRMATION, fixture.candidate(), List.of(), fixture.altarPos());
            helper.assertTrue(started.success() && started.session() != null,
                    "A priest was not allowed to confirm: " + started.messageKey());
            celebrateConfirmation(fixture, started.session());

            SacramentRecord record = profileOf(fixture.candidate()).getSacramentRecord(CONFIRMATION)
                    .orElseThrow(() -> new IllegalStateException("no Confirmation record was written"));
            helper.assertTrue(record.authority().equals(PRIEST.toString()),
                    "The record names the wrong authority: " + record.authority());
            helper.succeed();
        } finally {
            HolyCraftServerConfig.CONFIRMATION_MINISTER_AUTHORITY.set(previousPolicy);
            tearDownAltarRite(fixture);
        }
    }

    /**
     * Under the role policy a layperson is refused, and the refusal goes to him and nowhere
     * else: nothing is written onto the candidate's profile, no session is left standing, and
     * nobody standing about the altar hears a word of it.
     */
    @GameTest(template = "empty")
    public static void confirmation_under_clergy_policy_refuses_layperson_without_broadcast(GameTestHelper helper) {
        AltarRiteFixture fixture = setUpAltarRite(helper, true);
        FakePlayer bystander = nearFont(helper, fixture.altarPos(), 0.0D, 1.5D);
        ConfigBlessingAuthority.Policy previousPolicy =
                usePolicy(HolyCraftServerConfig.CONFIRMATION_MINISTER_AUTHORITY,
                        ConfigBlessingAuthority.Policy.CLERGY_ROLE);
        try {
            RiteAuthority.setCurrent(new ClergyRiteAuthority(new ConfigRiteAuthority()));

            RiteSessionManager.StartResult refused = RiteSessionManager.start(
                    fixture.minister(), CONFIRMATION, fixture.candidate(), List.of(), fixture.altarPos());
            helper.assertTrue(!refused.success()
                            && refused.messageKey().equals("holycraft.rite.minister_not_permitted"),
                    "A layperson was allowed to confirm: " + refused.messageKey());
            // The refusal is carried by the start result the initiator gets back and by
            // nothing else: no record is written and no session survives to be broadcast.
            // The command layer is what shows the key to the man who tried, so at this level
            // not even he has been sent anything.
            helper.assertTrue(!profileOf(fixture.candidate()).hasSacramentRecord(CONFIRMATION),
                    "A refused Confirmation wrote a record anyway");
            helper.assertTrue(RiteSessionManager.activeSessionCount() == 0,
                    "A refused rite left a session behind");
            helper.assertTrue(captured(fixture.minister()).isEmpty(),
                    "The rite engine sent the refusal to the minister: " + captured(fixture.minister()));
            helper.assertTrue(captured(fixture.candidate()).isEmpty(),
                    "The refusal reached the candidate: " + captured(fixture.candidate()));
            helper.assertTrue(captured(bystander).isEmpty(),
                    "The refusal reached a bystander: " + captured(bystander));

            // The same refusal read from the other end: a layman holding blessed chrism at an
            // altar is offered nothing, and is told nothing about what he was not offered.
            ItemStack chrism = blessedOilStock(Oil.CHRISM);
            fixture.minister().setItemInHand(InteractionHand.MAIN_HAND, chrism);
            helper.assertTrue(RiteSessionManager.ritesOfferedAt(
                            fixture.minister(), fixture.altarPos(), chrism).isEmpty(),
                    "A layman was offered a rite he may not minister");
            helper.assertTrue(captured(fixture.minister()).isEmpty()
                            && captured(fixture.candidate()).isEmpty()
                            && captured(bystander).isEmpty(),
                    "Somebody was told about a rite that was never offered");
            helper.succeed();
        } finally {
            HolyCraftServerConfig.CONFIRMATION_MINISTER_AUTHORITY.set(previousPolicy);
            tearDownAltarRite(fixture);
        }
    }

    /** Every other policy is unchanged by roles: an operators-only rite still wants an operator. */
    @GameTest(template = "empty")
    public static void confirmation_under_operators_policy_ignores_roles(GameTestHelper helper) {
        AltarRiteFixture fixture = setUpAltarRite(helper, true);
        ConfigBlessingAuthority.Policy previousPolicy =
                usePolicy(HolyCraftServerConfig.CONFIRMATION_MINISTER_AUTHORITY,
                        ConfigBlessingAuthority.Policy.OPERATORS_ONLY);
        try {
            RiteAuthority.setCurrent(new ClergyRiteAuthority(new ConfigRiteAuthority()));
            grantRole(fixture.minister(), BISHOP);

            RiteSessionManager.StartResult refused = RiteSessionManager.start(
                    fixture.minister(), CONFIRMATION, fixture.candidate(), List.of(), fixture.altarPos());
            helper.assertTrue(!refused.success()
                            && refused.messageKey().equals("holycraft.rite.minister_not_permitted"),
                    "A role stood in for the operator level the policy asks for: " + refused.messageKey());
            helper.assertTrue(!profileOf(fixture.candidate()).hasSacramentRecord(CONFIRMATION),
                    "A refused Confirmation wrote a record anyway");
            helper.succeed();
        } finally {
            HolyCraftServerConfig.CONFIRMATION_MINISTER_AUTHORITY.set(previousPolicy);
            tearDownAltarRite(fixture);
        }
    }

    /** Mass goes through the same seam: under the role policy the celebrant needs an office. */
    @GameTest(template = "church_box")
    public static void mass_under_clergy_policy_requires_celebrant_role(GameTestHelper helper) {
        MassFixture fixture = setUpMass(helper);
        ConfigBlessingAuthority.Policy previousPolicy =
                usePolicy(HolyCraftServerConfig.MASS_CELEBRANT_AUTHORITY,
                        ConfigBlessingAuthority.Policy.CLERGY_ROLE);
        try {
            RiteAuthority.setCurrent(new ClergyRiteAuthority(new ConfigRiteAuthority()));

            MassSessionManager.BeginResult refused =
                    MassSessionManager.begin(fixture.celebrant(), fixture.altarPos());
            helper.assertTrue(!refused.success()
                            && refused.messageKey().equals("holycraft.mass.begin.not_permitted"),
                    "A celebrant with no office was allowed to celebrate: " + refused.messageKey());
            helper.assertTrue(MassSessionManager.activeSessionCount() == 0,
                    "A refused celebration left a session behind");

            grantRole(fixture.celebrant(), PRIEST);
            MassSessionManager.BeginResult allowed =
                    MassSessionManager.begin(fixture.celebrant(), fixture.altarPos());
            helper.assertTrue(allowed.success(),
                    "A priest was not allowed to celebrate: " + allowed.messageKey());
            helper.succeed();
        } finally {
            HolyCraftServerConfig.MASS_CELEBRANT_AUTHORITY.set(previousPolicy);
            tearDownMass(helper, fixture);
        }
    }

    /**
     * Who may ordain is asked of the office being conferred and not of the config: a
     * permissive authority is not enough, and only a bishop lays on hands.
     */
    @GameTest(template = "church_box")
    public static void ordination_requires_authorized_bishop_role(GameTestHelper helper) {
        DedicatedAltarFixture fixture = setUpDedicatedAltar(helper, true);
        try {
            RiteSessionManager.StartResult noRole = RiteSessionManager.start(
                    fixture.minister(), HOLY_ORDERS_DIACONATE, fixture.candidate(), List.of(),
                    fixture.altarPos());
            helper.assertTrue(!noRole.success()
                            && noRole.messageKey().equals("holycraft.rite.cancelled.role_required"),
                    "A minister with no office ordained anyway: " + noRole.messageKey());

            grantRole(fixture.minister(), PRIEST);
            RiteSessionManager.StartResult priest = RiteSessionManager.start(
                    fixture.minister(), HOLY_ORDERS_DIACONATE, fixture.candidate(), List.of(),
                    fixture.altarPos());
            helper.assertTrue(!priest.success()
                            && priest.messageKey().equals("holycraft.rite.cancelled.role_required"),
                    "A priest ordained a deacon: " + priest.messageKey());
            helper.assertTrue(!profileOf(fixture.candidate()).hasSacramentRecord(DIACONATE_RECORD),
                    "A refused ordination wrote a record anyway");

            FakePlayer bishop = nearFont(helper, fixture.altarPos(), 1.5D, -1.0D);
            grantRole(bishop, BISHOP);
            RiteSessionManager.StartResult allowed = RiteSessionManager.start(
                    bishop, HOLY_ORDERS_DIACONATE, fixture.candidate(), List.of(), fixture.altarPos());
            helper.assertTrue(allowed.success() && allowed.session() != null,
                    "A bishop was not allowed to ordain: " + allowed.messageKey());
            helper.succeed();
        } finally {
            tearDownDedicatedAltar(helper, fixture);
        }
    }

    /** The whole rite: one record, the office on the profile, and a line in the history. */
    @GameTest(template = "church_box")
    public static void ordination_completes_and_sets_role(GameTestHelper helper) {
        DedicatedAltarFixture fixture = setUpDedicatedAltar(helper, true);
        try {
            grantRole(fixture.minister(), BISHOP);
            RiteSessionManager.StartResult started = RiteSessionManager.start(
                    fixture.minister(), HOLY_ORDERS_DIACONATE, fixture.candidate(), List.of(),
                    fixture.altarPos());
            helper.assertTrue(started.success() && started.session() != null,
                    "The ordination did not start: " + started.messageKey());
            celebrateOrdination(fixture, started.session());

            FaithProfile profile = profileOf(fixture.candidate());
            SacramentRecord record = profile.getSacramentRecord(DIACONATE_RECORD)
                    .orElseThrow(() -> new IllegalStateException("no diaconate record was written"));
            helper.assertTrue(fixture.minister().getUUID().equals(record.ministerUuid()),
                    "The record names a different ordaining minister");
            helper.assertTrue(DEACON.equals(profile.clergyRole()),
                    "The ordination conferred no office, got " + profile.clergyRole());
            helper.assertTrue(profile.vocationHistory().size() == 1,
                    "Expected one vocation entry, found " + profile.vocationHistory().size());
            VocationEvent event = profile.vocationHistory().get(0);
            helper.assertTrue(event.method() == VocationEvent.VocationMethod.RITE
                            && fixture.minister().getUUID().equals(event.actorUuid()),
                    "The vocation entry does not name the rite and the bishop: " + event);
            helper.assertTrue(!RiteSessionManager.hasSession(fixture.minister().getUUID()),
                    "A completed rite left its participants in a session");
            helper.succeed();
        } finally {
            tearDownDedicatedAltar(helper, fixture);
        }
    }

    /** An office is conferred once: a deacon is not ordained deacon a second time. */
    @GameTest(template = "church_box")
    public static void ordination_refused_when_candidate_already_holds_role(GameTestHelper helper) {
        DedicatedAltarFixture fixture = setUpDedicatedAltar(helper, true);
        try {
            grantRole(fixture.minister(), BISHOP);
            grantRole(fixture.candidate(), DEACON);

            RiteSessionManager.StartResult refused = RiteSessionManager.start(
                    fixture.minister(), HOLY_ORDERS_DIACONATE, fixture.candidate(), List.of(),
                    fixture.altarPos());
            helper.assertTrue(!refused.success()
                            && refused.messageKey().equals("holycraft.rite.cancelled.already_holds_role"),
                    "A deacon was ordained deacon again: " + refused.messageKey());
            helper.assertTrue(!profileOf(fixture.candidate()).hasSacramentRecord(DIACONATE_RECORD),
                    "A refused ordination wrote a record anyway");
            helper.assertTrue(RiteSessionManager.activeSessionCount() == 0,
                    "A refused rite left a session behind");
            helper.succeed();
        } finally {
            tearDownDedicatedAltar(helper, fixture);
        }
    }

    /**
     * The orders are a sequence, and it is the office and not the paperwork that says so:
     * nobody is ordained priest who is not a deacon now.
     */
    @GameTest(template = "church_box")
    public static void presbyterate_requires_deacon_role(GameTestHelper helper) {
        DedicatedAltarFixture fixture = setUpDedicatedAltar(helper, true);
        try {
            grantRole(fixture.minister(), BISHOP);
            RiteSessionManager.StartResult refused = RiteSessionManager.start(
                    fixture.minister(), HOLY_ORDERS_PRESBYTERATE, fixture.candidate(), List.of(),
                    fixture.altarPos());
            helper.assertTrue(!refused.success()
                            && refused.messageKey().equals("holycraft.rite.cancelled.role_prerequisite_missing"),
                    "A man who is no deacon was ordained priest: " + refused.messageKey());
            helper.assertTrue(!profileOf(fixture.candidate()).hasSacramentRecord(PRESBYTERATE_RECORD),
                    "A refused ordination wrote a record anyway");

            grantRole(fixture.candidate(), DEACON);
            RiteSessionManager.StartResult started = RiteSessionManager.start(
                    fixture.minister(), HOLY_ORDERS_PRESBYTERATE, fixture.candidate(), List.of(),
                    fixture.altarPos());
            helper.assertTrue(started.success() && started.session() != null,
                    "A deacon was not allowed to be ordained priest: " + started.messageKey());
            helper.succeed();
        } finally {
            tearDownDedicatedAltar(helper, fixture);
        }
    }

    /** A marriage is entered by both or by neither: one consent moves nothing on its own. */
    @GameTest(template = "church_box")
    public static void matrimony_requires_both_consents(GameTestHelper helper) {
        DedicatedAltarFixture fixture = setUpDedicatedAltar(helper, true);
        try {
            RiteSessionManager.StartResult started = RiteSessionManager.start(fixture.minister(),
                    MATRIMONY, fixture.candidate(), fixture.coCandidate(), List.of(), fixture.altarPos());
            helper.assertTrue(started.success() && started.session() != null,
                    "The Matrimony did not start: " + started.messageKey());
            RiteSession session = started.session();

            RiteSessionManager.act(fixture.candidate(), session.id(), RiteClientAction.CONFIRM);
            helper.assertTrue(session.currentStep().id().equals("consent_co_candidate"),
                    "After the first consent the rite was at step " + session.currentStep().id());
            // Nobody consents on the other party's behalf, least of all the assisting minister.
            helper.assertTrue(!RiteSessionManager.act(
                            fixture.minister(), session.id(), RiteClientAction.CONFIRM).accepted(),
                    "The minister consented in place of the second spouse");
            helper.assertTrue(!profileOf(fixture.candidate()).hasSacramentRecord(MATRIMONY)
                            && !profileOf(fixture.coCandidate()).hasSacramentRecord(MATRIMONY),
                    "A marriage was recorded on one consent");

            RiteSessionManager.act(fixture.coCandidate(), session.id(), RiteClientAction.CONFIRM);
            helper.assertTrue(session.currentStep().id().equals("minister_ready"),
                    "After both consents the rite was at step " + session.currentStep().id());
            helper.succeed();
        } finally {
            tearDownDedicatedAltar(helper, fixture);
        }
    }

    /** A ceremony broken off writes nothing at all, on either profile. */
    @GameTest(template = "church_box")
    public static void matrimony_counterpart_decline_writes_nothing(GameTestHelper helper) {
        DedicatedAltarFixture fixture = setUpDedicatedAltar(helper, true);
        try {
            RiteSessionManager.StartResult started = RiteSessionManager.start(fixture.minister(),
                    MATRIMONY, fixture.candidate(), fixture.coCandidate(), List.of(), fixture.altarPos());
            helper.assertTrue(started.success() && started.session() != null,
                    "The Matrimony did not start: " + started.messageKey());
            RiteSession session = started.session();

            RiteSessionManager.act(fixture.candidate(), session.id(), RiteClientAction.CONFIRM);
            RiteSessionManager.act(fixture.coCandidate(), session.id(), RiteClientAction.DECLINE);

            helper.assertTrue(!profileOf(fixture.candidate()).hasSacramentRecord(MATRIMONY),
                    "A declined marriage was recorded on the first spouse");
            helper.assertTrue(!profileOf(fixture.coCandidate()).hasSacramentRecord(MATRIMONY),
                    "A declined marriage was recorded on the second spouse");
            helper.assertTrue(RiteSessionManager.activeSessionCount() == 0,
                    "A declined rite left a session behind");
            helper.succeed();
        } finally {
            tearDownDedicatedAltar(helper, fixture);
        }
    }

    /** A marriage the one party may not enter is a marriage neither party enters. */
    @GameTest(template = "church_box")
    public static void matrimony_forbids_existing_record_on_either_party(GameTestHelper helper) {
        DedicatedAltarFixture fixture = setUpDedicatedAltar(helper, true);
        try {
            profileOf(fixture.candidate()).putSacramentRecord(MATRIMONY, sampleSacramentRecord(MATRIMONY));
            RiteSessionManager.StartResult firstParty = RiteSessionManager.start(fixture.minister(),
                    MATRIMONY, fixture.candidate(), fixture.coCandidate(), List.of(), fixture.altarPos());
            helper.assertTrue(!firstParty.success()
                            && firstParty.messageKey().equals("holycraft.rite.candidate_record_exists"),
                    "A married candidate was married again: " + firstParty.messageKey());

            // The same rule read from the other side of the rite.
            FakePlayer unmarried = nearFont(helper, fixture.altarPos(), -1.5D, 1.0D);
            profileOf(unmarried).putSacramentRecord(BAPTISM, sampleSacramentRecord(BAPTISM));
            profileOf(fixture.coCandidate()).putSacramentRecord(MATRIMONY, sampleSacramentRecord(MATRIMONY));
            RiteSessionManager.StartResult secondParty = RiteSessionManager.start(fixture.minister(),
                    MATRIMONY, unmarried, fixture.coCandidate(), List.of(), fixture.altarPos());
            helper.assertTrue(!secondParty.success()
                            && secondParty.messageKey().equals("holycraft.rite.candidate_record_exists"),
                    "A married co-candidate was married again: " + secondParty.messageKey());
            helper.assertTrue(RiteSessionManager.activeSessionCount() == 0,
                    "A refused rite left a session behind");
            helper.succeed();
        } finally {
            tearDownDedicatedAltar(helper, fixture);
        }
    }

    /** One event, two records: each spouse's names the other, and the witnesses are on both. */
    @GameTest(template = "church_box")
    public static void matrimony_records_on_both_profiles_naming_counterpart(GameTestHelper helper) {
        DedicatedAltarFixture fixture = setUpDedicatedAltar(helper, true);
        try {
            FakePlayer witness = nearFont(helper, fixture.altarPos(), 0.0D, 1.5D);
            RiteSessionManager.StartResult started = RiteSessionManager.start(fixture.minister(),
                    MATRIMONY, fixture.candidate(), fixture.coCandidate(), List.of(witness),
                    fixture.altarPos());
            helper.assertTrue(started.success() && started.session() != null,
                    "The Matrimony did not start: " + started.messageKey());
            RiteSession session = started.session();

            RiteSessionManager.act(fixture.candidate(), session.id(), RiteClientAction.CONFIRM);
            RiteSessionManager.act(fixture.coCandidate(), session.id(), RiteClientAction.CONFIRM);
            helper.assertTrue(session.currentStep().id().equals("witnesses_confirm"),
                    "After both consents the rite was at step " + session.currentStep().id());
            RiteSessionManager.act(witness, session.id(), RiteClientAction.CONFIRM);
            RiteSessionManager.act(fixture.minister(), session.id(), RiteClientAction.CONFIRM);
            helper.assertTrue(RiteSessionManager.useFixture(fixture.minister(), fixture.altarPos()).accepted(),
                    "The use of the altar was not accepted");

            SacramentRecord first = profileOf(fixture.candidate()).getSacramentRecord(MATRIMONY)
                    .orElseThrow(() -> new IllegalStateException("no record on the first spouse"));
            SacramentRecord second = profileOf(fixture.coCandidate()).getSacramentRecord(MATRIMONY)
                    .orElseThrow(() -> new IllegalStateException("no record on the second spouse"));
            helper.assertTrue(first.counterpartUuid().equals(Optional.of(fixture.coCandidate().getUUID())),
                    "The first record names the wrong counterpart: " + first.counterpartUuid());
            helper.assertTrue(second.counterpartUuid().equals(Optional.of(fixture.candidate().getUUID())),
                    "The second record names the wrong counterpart: " + second.counterpartUuid());
            helper.assertTrue(first.counterpartName().isPresent() && second.counterpartName().isPresent(),
                    "A record names a counterpart with no name");
            helper.assertTrue(first.sponsorUuids().equals(List.of(witness.getUUID()))
                            && second.sponsorUuids().equals(List.of(witness.getUUID())),
                    "The witness is not recorded on both records");
            helper.succeed();
        } finally {
            tearDownDedicatedAltar(helper, fixture);
        }
    }

    /** Witnesses are welcome and not required: the step with nobody in it is skipped. */
    @GameTest(template = "church_box")
    public static void matrimony_completes_without_witnesses(GameTestHelper helper) {
        DedicatedAltarFixture fixture = setUpDedicatedAltar(helper, true);
        try {
            RiteSessionManager.StartResult started = RiteSessionManager.start(fixture.minister(),
                    MATRIMONY, fixture.candidate(), fixture.coCandidate(), List.of(), fixture.altarPos());
            helper.assertTrue(started.success() && started.session() != null,
                    "The Matrimony did not start: " + started.messageKey());
            celebrateMatrimony(fixture, started.session());

            SacramentRecord first = profileOf(fixture.candidate()).getSacramentRecord(MATRIMONY)
                    .orElseThrow(() -> new IllegalStateException("no record on the first spouse"));
            helper.assertTrue(first.sponsorUuids().isEmpty(),
                    "A marriage with no witnesses recorded some: " + first.sponsorUuids());
            helper.assertTrue(profileOf(fixture.coCandidate()).hasSacramentRecord(MATRIMONY),
                    "The second spouse has no record of the marriage");
            helper.assertTrue(!RiteSessionManager.hasSession(fixture.minister().getUUID()),
                    "A completed rite left its participants in a session");
            helper.succeed();
        } finally {
            tearDownDedicatedAltar(helper, fixture);
        }
    }

    /** Who a rite is celebrated for is settled by the rite: two people, and two distinct ones. */
    @GameTest(template = "empty")
    public static void rite_start_rejects_co_candidate_equal_to_candidate(GameTestHelper helper) {
        AltarRiteFixture fixture = setUpAltarRite(helper, true);
        try {
            RiteSessionManager.StartResult sameTwice = RiteSessionManager.start(fixture.minister(),
                    MATRIMONY, fixture.candidate(), fixture.candidate(), List.of(), fixture.altarPos());
            helper.assertTrue(!sameTwice.success()
                            && sameTwice.messageKey().equals("holycraft.rite.co_candidate_not_distinct"),
                    "One person was married to himself: " + sameTwice.messageKey());

            RiteSessionManager.StartResult alone = RiteSessionManager.start(fixture.minister(),
                    MATRIMONY, fixture.candidate(), null, List.of(), fixture.altarPos());
            helper.assertTrue(!alone.success()
                            && alone.messageKey().equals("holycraft.rite.co_candidate_required"),
                    "A marriage began with one party: " + alone.messageKey());

            FakePlayer other = nearFont(helper, fixture.altarPos(), 0.0D, -1.5D);
            RiteSessionManager.StartResult extra = RiteSessionManager.start(fixture.minister(),
                    CONFIRMATION, fixture.candidate(), other, List.of(), fixture.altarPos());
            helper.assertTrue(!extra.success()
                            && extra.messageKey().equals("holycraft.rite.co_candidate_not_allowed"),
                    "A Confirmation took a second candidate: " + extra.messageKey());
            helper.assertTrue(RiteSessionManager.activeSessionCount() == 0,
                    "A refused rite left a session behind");
            helper.succeed();
        } finally {
            tearDownAltarRite(fixture);
        }
    }

    // ---- Vestments, in-world offering and the clergy NPC ---------------------------------

    /** A vestment is cloth and not armour: it defends nobody and it never wears out. */
    @GameTest(template = "empty")
    public static void vestment_has_no_attribute_modifiers_and_no_durability(GameTestHelper helper) {
        for (ItemStack stack : List.of(new ItemStack(ModItems.DALMATIC.get()),
                new ItemStack(ModItems.CHASUBLE.get()), new ItemStack(ModItems.MITRE.get()))) {
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                helper.assertTrue(stack.getAttributeModifiers(slot).isEmpty(),
                        "A vestment carries a modifier in " + slot + ": " + stack.getItem());
            }
            helper.assertTrue(!stack.isDamageableItem() && stack.getMaxDamage() == 0,
                    "A vestment can be worn out: " + stack.getItem());
            helper.assertTrue(stack.getMaxStackSize() == 1,
                    "A vestment stacks: " + stack.getItem());
        }
        helper.succeed();
    }

    /** Each garment goes where it belongs: the two over the shoulders, the mitre on the head. */
    @GameTest(template = "empty")
    public static void vestment_equips_to_its_slot(GameTestHelper helper) {
        helper.assertTrue(LivingEntity.getEquipmentSlotForItem(
                        new ItemStack(ModItems.DALMATIC.get())) == EquipmentSlot.CHEST,
                "The dalmatic does not go on the chest");
        helper.assertTrue(LivingEntity.getEquipmentSlotForItem(
                        new ItemStack(ModItems.CHASUBLE.get())) == EquipmentSlot.CHEST,
                "The chasuble does not go on the chest");
        helper.assertTrue(LivingEntity.getEquipmentSlotForItem(
                        new ItemStack(ModItems.MITRE.get())) == EquipmentSlot.HEAD,
                "The mitre does not go on the head");
        helper.succeed();
    }

    /** A vestment nobody has dyed is white, and one that has been dyed says which colour. */
    @GameTest(template = "empty")
    public static void vestment_color_tag_defaults_to_white(GameTestHelper helper) {
        ItemStack plain = new ItemStack(ModItems.CHASUBLE.get());
        helper.assertTrue(VestmentItem.colorOf(plain).equals(VestmentItem.DEFAULT_COLOR),
                "An undyed vestment is not white: " + VestmentItem.colorOf(plain));

        ItemStack blank = new ItemStack(ModItems.CHASUBLE.get());
        blank.getOrCreateTag().putString("Color", "");
        helper.assertTrue(VestmentItem.colorOf(blank).equals(VestmentItem.DEFAULT_COLOR),
                "A vestment with an empty colour is not white: " + VestmentItem.colorOf(blank));

        ItemStack red = new ItemStack(ModItems.CHASUBLE.get());
        red.getOrCreateTag().putString("Color", "red");
        helper.assertTrue(VestmentItem.colorOf(red).equals(VestmentItem.DEFAULT_COLOR),
                "An unavailable colour must fall back to the shipped white texture");
        red.getOrCreateTag().putString("Color", "../invalid:resource");
        helper.assertTrue(VestmentItem.colorOf(red).equals(VestmentItem.DEFAULT_COLOR),
                "Untrusted colour NBT must never enter a resource path");
        helper.succeed();
    }

    /** Rings at an altar offer the marriage and nothing else, and the marriage wants two people. */
    @GameTest(template = "empty")
    public static void matrimony_is_offered_with_rings_at_altar_and_needs_co_candidate(GameTestHelper helper) {
        AltarRiteFixture fixture = setUpAltarRite(helper, true);
        try {
            ItemStack rings = new ItemStack(ModItems.WEDDING_RINGS.get());
            List<ResourceLocation> offered = RiteSessionManager.ritesOfferedAt(
                    fixture.minister(), fixture.altarPos(), rings);
            helper.assertTrue(offered.equals(List.of(MATRIMONY)),
                    "Rings at an altar offered " + offered);

            RiteDefinition definition = helper.getLevel().registryAccess()
                    .registryOrThrow(ModDataRegistries.RITE).get(MATRIMONY);
            helper.assertTrue(definition != null && definition.hasCoCandidate(),
                    "The rite offered by the rings is celebrated for one person only");
            RiteSessionManager.StartResult alone = RiteSessionManager.start(fixture.minister(),
                    MATRIMONY, fixture.candidate(), null, List.of(), fixture.altarPos());
            helper.assertTrue(!alone.success()
                            && alone.messageKey().equals("holycraft.rite.co_candidate_required"),
                    "A marriage offered by the rings began with one party: " + alone.messageKey());
            helper.succeed();
        } finally {
            tearDownAltarRite(fixture);
        }
    }

    /** The garment of the order names the order: each vestment offers exactly one ordination. */
    @GameTest(template = "empty")
    public static void holy_orders_offered_with_vestment_of_order_is_unambiguous(GameTestHelper helper) {
        AltarRiteFixture fixture = setUpAltarRite(helper, true);
        try {
            List<ResourceLocation> dalmatic = RiteSessionManager.ritesOfferedAt(fixture.minister(),
                    fixture.altarPos(), new ItemStack(ModItems.DALMATIC.get()));
            helper.assertTrue(dalmatic.equals(List.of(HOLY_ORDERS_DIACONATE)),
                    "A dalmatic at an altar offered " + dalmatic);

            List<ResourceLocation> chasuble = RiteSessionManager.ritesOfferedAt(fixture.minister(),
                    fixture.altarPos(), new ItemStack(ModItems.CHASUBLE.get()));
            helper.assertTrue(chasuble.equals(List.of(HOLY_ORDERS_PRESBYTERATE)),
                    "A chasuble at an altar offered " + chasuble);

            List<ResourceLocation> mitre = RiteSessionManager.ritesOfferedAt(fixture.minister(),
                    fixture.altarPos(), new ItemStack(ModItems.MITRE.get()));
            helper.assertTrue(mitre.equals(List.of(HOLY_ORDERS_EPISCOPATE)),
                    "A mitre at an altar offered " + mitre);
            helper.succeed();
        } finally {
            tearDownAltarRite(fixture);
        }
    }

    /** The new garments took nothing away from what chrism already offered at an altar. */
    @GameTest(template = "empty")
    public static void chrism_at_altar_still_offers_only_confirmation(GameTestHelper helper) {
        AltarRiteFixture fixture = setUpAltarRite(helper, true);
        try {
            List<ResourceLocation> offered = RiteSessionManager.ritesOfferedAt(fixture.minister(),
                    fixture.altarPos(), blessedOilStock(Oil.CHRISM));
            helper.assertTrue(offered.equals(List.of(CONFIRMATION)),
                    "Blessed chrism at an altar offered " + offered);
            helper.succeed();
        } finally {
            tearDownAltarRite(fixture);
        }
    }

    /** The last order asks for the one before it: a deacon is no candidate for the episcopate. */
    @GameTest(template = "church_box")
    public static void episcopate_requires_priest_role(GameTestHelper helper) {
        DedicatedAltarFixture fixture = setUpDedicatedAltar(helper, true);
        try {
            grantRole(fixture.minister(), BISHOP);
            grantRole(fixture.candidate(), DEACON);
            RiteSessionManager.StartResult refused = RiteSessionManager.start(
                    fixture.minister(), HOLY_ORDERS_EPISCOPATE, fixture.candidate(), List.of(),
                    fixture.altarPos());
            helper.assertTrue(!refused.success()
                            && refused.messageKey().equals("holycraft.rite.cancelled.role_prerequisite_missing"),
                    "A deacon was made a bishop: " + refused.messageKey());
            helper.assertTrue(!profileOf(fixture.candidate()).hasSacramentRecord(EPISCOPATE_RECORD),
                    "A refused ordination wrote a record anyway");

            grantRole(fixture.candidate(), PRIEST);
            RiteSessionManager.StartResult started = RiteSessionManager.start(
                    fixture.minister(), HOLY_ORDERS_EPISCOPATE, fixture.candidate(), List.of(),
                    fixture.altarPos());
            helper.assertTrue(started.success() && started.session() != null,
                    "A priest was not allowed to be ordained bishop: " + started.messageKey());
            helper.succeed();
        } finally {
            tearDownDedicatedAltar(helper, fixture);
        }
    }

    /**
     * The gap the office rule closes: a man whose priesthood came from an operator is as fit
     * for the episcopate as one who came to it by rite, because the rule asks after the office
     * he holds and not after a record nobody ever wrote.
     */
    @GameTest(template = "church_box")
    public static void admin_granted_priest_can_be_ordained_bishop_by_rite(GameTestHelper helper) {
        DedicatedAltarFixture fixture = setUpDedicatedAltar(helper, true);
        MessageCapturingFakePlayer operator = fakePlayer(helper);
        boolean previousRecovery = HolyCraftServerConfig.ALLOW_ADMIN_ROLE_RECOVERY.get();
        try {
            HolyCraftServerConfig.ALLOW_ADMIN_ROLE_RECOVERY.set(true);
            grantRole(fixture.minister(), BISHOP);
            helper.assertTrue(HolyCraftCommands.grantClergyRole(
                            operator.createCommandSourceStack().withPermission(2),
                            fixture.candidate(), PRIEST) == 1,
                    "The operator could not make the candidate a priest");
            helper.assertTrue(!profileOf(fixture.candidate()).hasSacramentRecord(PRESBYTERATE_RECORD),
                    "The admin grant wrote a sacrament record, which no grant ever does");

            RiteSessionManager.StartResult started = RiteSessionManager.start(
                    fixture.minister(), HOLY_ORDERS_EPISCOPATE, fixture.candidate(), List.of(),
                    fixture.altarPos());
            helper.assertTrue(started.success() && started.session() != null,
                    "An admin-granted priest was refused the episcopate: " + started.messageKey());
            celebrateOrdination(fixture, started.session());

            FaithProfile profile = profileOf(fixture.candidate());
            helper.assertTrue(BISHOP.equals(profile.clergyRole()),
                    "The ordination conferred no office, got " + profile.clergyRole());
            helper.assertTrue(profile.hasSacramentRecord(EPISCOPATE_RECORD),
                    "No episcopate record was written");
            helper.assertTrue(!RiteSessionManager.hasSession(fixture.minister().getUUID()),
                    "A completed rite left its participants in a session");
            helper.succeed();
        } finally {
            HolyCraftServerConfig.ALLOW_ADMIN_ROLE_RECOVERY.set(previousRecovery);
            tearDownDedicatedAltar(helper, fixture);
        }
    }

    /** The ordinand is vested out of what the ordaining bishop brought, and out of nothing else. */
    @GameTest(template = "church_box")
    public static void ordination_vests_ordinand_from_minister_inventory(GameTestHelper helper) {
        DedicatedAltarFixture fixture = setUpDedicatedAltar(helper, true);
        try {
            grantRole(fixture.minister(), BISHOP);
            // Not in his hand: the hand holds the chrism at the laying on of hands.
            fixture.minister().getInventory().setItem(9, new ItemStack(ModItems.DALMATIC.get()));

            RiteSessionManager.StartResult started = RiteSessionManager.start(
                    fixture.minister(), HOLY_ORDERS_DIACONATE, fixture.candidate(), List.of(),
                    fixture.altarPos());
            helper.assertTrue(started.success() && started.session() != null,
                    "The ordination did not start: " + started.messageKey());
            celebrateOrdination(fixture, started.session());

            helper.assertTrue(fixture.candidate().getInventory()
                            .contains(new ItemStack(ModItems.DALMATIC.get())),
                    "The new deacon was not vested");
            helper.assertTrue(fixture.minister().getInventory().getItem(9).isEmpty(),
                    "The bishop still carries the garment he gave away");
            helper.assertTrue(DEACON.equals(profileOf(fixture.candidate()).clergyRole()),
                    "The ordination conferred no office");
            helper.succeed();
        } finally {
            tearDownDedicatedAltar(helper, fixture);
        }
    }

    /** Failed vesting keeps the exact garment at its source while the completed ordination remains recorded. */
    @GameTest(template = "church_box")
    public static void ordination_full_inventory_rolls_vestment_back_to_minister(GameTestHelper helper) {
        DedicatedAltarFixture fixture = setUpDedicatedAltar(helper, true);
        try {
            grantRole(fixture.minister(), BISHOP);
            ItemStack garment = new ItemStack(ModItems.DALMATIC.get());
            garment.setHoverName(Component.literal("Parish vestment"));
            fixture.minister().getInventory().setItem(9, garment);
            for (int slot = 0; slot < fixture.candidate().getInventory().items.size(); slot++) {
                fixture.candidate().getInventory().setItem(slot, new ItemStack(Items.COBBLESTONE, 64));
            }
            int dropsBefore = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                    new net.minecraft.world.phys.AABB(fixture.altarPos()).inflate(5)).size();
            RiteSessionManager.StartResult started = RiteSessionManager.start(
                    fixture.minister(), HOLY_ORDERS_DIACONATE, fixture.candidate(), List.of(), fixture.altarPos());
            helper.assertTrue(started.success() && started.session() != null,
                    "Full-inventory ordination did not start: " + started.messageKey());
            celebrateOrdination(fixture, started.session());
            helper.assertTrue(started.session().state() == RiteSession.State.COMPLETED
                            && profileOf(fixture.candidate()).hasSacramentRecord(DIACONATE_RECORD),
                    "A failed optional vesting invalidated the completed ordination");
            ItemStack returned = fixture.minister().getInventory().getItem(9);
            helper.assertTrue(returned.is(ModItems.DALMATIC.get()) && returned.getCount() == 1
                            && returned.getHoverName().getString().equals("Parish vestment"),
                    "Failed transfer lost, duplicated or replaced the original garment metadata");
            helper.assertTrue(!fixture.candidate().getInventory().contains(new ItemStack(ModItems.DALMATIC.get())),
                    "Full inventory received a duplicate garment");
            helper.assertTrue(helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                            new net.minecraft.world.phys.AABB(fixture.altarPos()).inflate(5)).size() == dropsBefore,
                    "Failed vesting dropped the garment into the world");
            helper.succeed();
        } finally {
            tearDownDedicatedAltar(helper, fixture);
        }
    }

    /** The laying on of hands is the sacrament, not the cloth: an unvested ordination still ordains. */
    @GameTest(template = "church_box")
    public static void ordination_completes_when_minister_carries_no_vestment(GameTestHelper helper) {
        DedicatedAltarFixture fixture = setUpDedicatedAltar(helper, true);
        try {
            grantRole(fixture.minister(), BISHOP);
            RiteSessionManager.StartResult started = RiteSessionManager.start(
                    fixture.minister(), HOLY_ORDERS_DIACONATE, fixture.candidate(), List.of(),
                    fixture.altarPos());
            helper.assertTrue(started.success() && started.session() != null,
                    "The ordination did not start: " + started.messageKey());
            celebrateOrdination(fixture, started.session());

            FaithProfile profile = profileOf(fixture.candidate());
            helper.assertTrue(profile.hasSacramentRecord(DIACONATE_RECORD),
                    "No diaconate record was written when nobody brought a vestment");
            helper.assertTrue(DEACON.equals(profile.clergyRole()),
                    "The ordination conferred no office, got " + profile.clergyRole());
            helper.assertTrue(!fixture.candidate().getInventory()
                            .contains(new ItemStack(ModItems.DALMATIC.get())),
                    "A garment nobody carried was conjured for the ordinand");
            helper.assertTrue(!RiteSessionManager.hasSession(fixture.minister().getUUID()),
                    "A completed rite left its participants in a session");
            helper.succeed();
        } finally {
            tearDownDedicatedAltar(helper, fixture);
        }
    }

    /** The parish rings for a wedding: the bells within the radius, and only those. */
    @GameTest(template = "church_box")
    public static void matrimony_completion_rings_bells_within_radius(GameTestHelper helper) {
        DedicatedAltarFixture fixture = setUpDedicatedAltar(helper, true);
        int previousRadius = HolyCraftServerConfig.MATRIMONY_BELL_RADIUS.get();
        try {
            HolyCraftServerConfig.MATRIMONY_BELL_RADIUS.set(2);
            helper.setBlock(new BlockPos(4, 2, 4), Blocks.BELL);
            helper.setBlock(new BlockPos(5, 2, 8), Blocks.BELL);
            BlockPos near = helper.absolutePos(new BlockPos(4, 2, 4));
            BlockPos far = helper.absolutePos(new BlockPos(5, 2, 8));

            RiteSessionManager.StartResult started = RiteSessionManager.start(fixture.minister(),
                    MATRIMONY, fixture.candidate(), fixture.coCandidate(), List.of(), fixture.altarPos());
            helper.assertTrue(started.success() && started.session() != null,
                    "The Matrimony did not start: " + started.messageKey());
            celebrateMatrimony(fixture, started.session());
            helper.assertTrue(profileOf(fixture.candidate()).hasSacramentRecord(MATRIMONY),
                    "The marriage was not recorded");

            helper.assertTrue(helper.getLevel().getBlockEntity(near) instanceof BellBlockEntity bell
                            && bell.shaking,
                    "The bell beside the altar did not ring");
            helper.assertTrue(helper.getLevel().getBlockEntity(far) instanceof BellBlockEntity distant
                            && !distant.shaking,
                    "A bell outside the radius rang anyway");
            helper.succeed();
        } finally {
            HolyCraftServerConfig.MATRIMONY_BELL_RADIUS.set(previousRadius);
            tearDownDedicatedAltar(helper, fixture);
        }
    }

    /** A server that wants no bells gets none: radius zero rings nothing and marries them still. */
    @GameTest(template = "church_box")
    public static void matrimony_bell_radius_zero_rings_nothing(GameTestHelper helper) {
        DedicatedAltarFixture fixture = setUpDedicatedAltar(helper, true);
        int previousRadius = HolyCraftServerConfig.MATRIMONY_BELL_RADIUS.get();
        try {
            HolyCraftServerConfig.MATRIMONY_BELL_RADIUS.set(0);
            helper.setBlock(new BlockPos(4, 2, 4), Blocks.BELL);
            BlockPos beside = helper.absolutePos(new BlockPos(4, 2, 4));

            RiteSessionManager.StartResult started = RiteSessionManager.start(fixture.minister(),
                    MATRIMONY, fixture.candidate(), fixture.coCandidate(), List.of(), fixture.altarPos());
            helper.assertTrue(started.success() && started.session() != null,
                    "The Matrimony did not start: " + started.messageKey());
            celebrateMatrimony(fixture, started.session());

            helper.assertTrue(profileOf(fixture.candidate()).hasSacramentRecord(MATRIMONY)
                            && profileOf(fixture.coCandidate()).hasSacramentRecord(MATRIMONY),
                    "A silent wedding was not recorded on both profiles");
            helper.assertTrue(helper.getLevel().getBlockEntity(beside) instanceof BellBlockEntity bell
                            && !bell.shaking,
                    "A bell rang where the server had asked for none");
            helper.succeed();
        } finally {
            HolyCraftServerConfig.MATRIMONY_BELL_RADIUS.set(previousRadius);
            tearDownDedicatedAltar(helper, fixture);
        }
    }

    /** Puts a cleric in the test structure. Every exit path must discard him. */
    private static ClergyNpcEntity spawnClergyNpc(GameTestHelper helper, ResourceLocation role) {
        ClergyNpcEntity npc = ModEntities.CLERGY_NPC.get().create(helper.getLevel());
        if (npc == null) {
            throw new IllegalStateException("the clergy NPC entity type made nothing");
        }
        Vec3 center = Vec3.atCenterOf(helper.absolutePos(new BlockPos(1, 2, 1)));
        npc.moveTo(center.x, center.y, center.z);
        helper.getLevel().addFreshEntity(npc);
        npc.setRole(role);
        return npc;
    }

    /** The office a cleric stands in is written with him and read back with him. */
    @GameTest(template = "empty")
    public static void clergy_npc_role_survives_nbt_round_trip(GameTestHelper helper) {
        ClergyNpcEntity npc = spawnClergyNpc(helper, PRIEST);
        ClergyNpcEntity reloaded = ModEntities.CLERGY_NPC.get().create(helper.getLevel());
        try {
            helper.assertTrue(reloaded != null, "The clergy NPC entity type made nothing");
            CompoundTag tag = new CompoundTag();
            npc.addAdditionalSaveData(tag);
            helper.assertTrue(tag.getString("Role").equals(PRIEST.toString()),
                    "The role was not written under Role: " + tag.getString("Role"));

            reloaded.readAdditionalSaveData(tag);
            helper.assertTrue(reloaded.roleId().filter(PRIEST::equals).isPresent(),
                    "The role was lost in the round trip: " + reloaded.roleId());
            helper.succeed();
        } finally {
            npc.discard();
            if (reloaded != null) {
                reloaded.discard();
            }
        }
    }

    /** A cleric is dressed by his office: the deacon in a dalmatic, the bishop in a mitre. */
    @GameTest(template = "empty")
    public static void clergy_npc_wears_vestment_of_role(GameTestHelper helper) {
        ClergyNpcEntity deacon = spawnClergyNpc(helper, DEACON);
        ClergyNpcEntity bishop = spawnClergyNpc(helper, BISHOP);
        try {
            helper.assertTrue(deacon.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.DALMATIC.get()),
                    "The deacon is not wearing a dalmatic: " + deacon.getItemBySlot(EquipmentSlot.CHEST));
            helper.assertTrue(bishop.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.MITRE.get()),
                    "The bishop is not wearing a mitre: " + bishop.getItemBySlot(EquipmentSlot.HEAD));
            helper.succeed();
        } finally {
            deacon.discard();
            bishop.discard();
        }
    }

    /** What a cleric says is the greeting his role names, said to the man who spoke to him. */
    @GameTest(template = "empty")
    public static void clergy_npc_greeting_is_the_role_dialogue_key(GameTestHelper helper) {
        ClergyNpcEntity npc = spawnClergyNpc(helper, PRIEST);
        MessageCapturingFakePlayer visitor = fakePlayer(helper);
        MessageCapturingFakePlayer bystander = fakePlayer(helper);
        try {
            String greeting = ClergyRoles.lookup(helper.getLevel().getServer(), PRIEST)
                    .flatMap(ClergyRoleDefinition::dialogueKey)
                    .orElseThrow(() -> new IllegalStateException("the priest role names no greeting"));
            InteractionResult result = npc.mobInteract(visitor, InteractionHand.MAIN_HAND);
            helper.assertTrue(result == InteractionResult.CONSUME,
                    "Speaking to a cleric returned " + result);
            helper.assertTrue(visitor.captured().size() == 1
                            && hasKey(visitor.captured().get(0), greeting),
                    "The cleric said " + visitor.captured() + " instead of " + greeting);
            helper.assertTrue(bystander.captured().isEmpty(),
                    "The greeting was said to somebody who never spoke to him");
            helper.succeed();
        } finally {
            npc.discard();
        }
    }

    /** The cap is a cap: the cleric an egg would put past it is turned away at once. */
    @GameTest(template = "empty")
    public static void clergy_npc_spawn_cap_is_enforced(GameTestHelper helper) {
        int previousCap = HolyCraftServerConfig.MAXIMUM_ACTIVE_CLERGY_PER_LEVEL.get();
        ClergyNpcEntity first = spawnClergyNpc(helper, PRIEST);
        ClergyNpcEntity second = spawnClergyNpc(helper, PRIEST);
        try {
            HolyCraftServerConfig.MAXIMUM_ACTIVE_CLERGY_PER_LEVEL.set(1);
            helper.assertTrue(ClergyNpcEntity.atCap(helper.getLevel()),
                    "A level holding clerics is not at a cap of one");
            second.finalizeSpawn(helper.getLevel(),
                    helper.getLevel().getCurrentDifficultyAt(second.blockPosition()),
                    MobSpawnType.SPAWN_EGG, null, null);
            helper.assertTrue(second.isRemoved(),
                    "A cleric was spawned from an egg past the cap");
            helper.assertTrue(!first.isRemoved(),
                    "The cleric who was already there was taken away by somebody else's egg");
            helper.succeed();
        } finally {
            HolyCraftServerConfig.MAXIMUM_ACTIVE_CLERGY_PER_LEVEL.set(previousCap);
            first.discard();
            second.discard();
        }
    }

    /** A role taken out from under a cleric leaves him standing there under his own name. */
    @GameTest(template = "empty")
    public static void clergy_npc_with_unknown_role_keeps_fallback_name(GameTestHelper helper) {
        ClergyNpcEntity npc = spawnClergyNpc(helper, new ResourceLocation(HolyCraft.MOD_ID, "archimandrite"));
        MessageCapturingFakePlayer visitor = fakePlayer(helper);
        try {
            helper.assertTrue(npc.roleId().isPresent(),
                    "The role id was dropped because the registry does not carry it");
            helper.assertTrue(npc.definition().isEmpty(),
                    "A role nobody defined resolved anyway");
            helper.assertTrue(!npc.isRemoved(),
                    "A cleric was discarded for a role that no longer exists");
            helper.assertTrue(hasKey(npc.getName(), "entity.holycraft.clergy_npc"),
                    "The cleric is not named for his kind: " + npc.getName());
            npc.mobInteract(visitor, InteractionHand.MAIN_HAND);
            helper.assertTrue(visitor.captured().isEmpty(),
                    "A cleric with no role said something: " + visitor.captured());
            helper.succeed();
        } finally {
            npc.discard();
        }
    }
}
