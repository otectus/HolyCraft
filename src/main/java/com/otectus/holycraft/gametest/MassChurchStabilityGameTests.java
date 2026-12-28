package com.otectus.holycraft.gametest;

import com.google.gson.JsonObject;
import com.mojang.authlib.GameProfile;
import com.mojang.serialization.JsonOps;
import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.church.*;
import com.otectus.holycraft.config.HolyCraftServerConfig;
import com.otectus.holycraft.faith.authority.RiteAuthority;
import com.otectus.holycraft.faith.player.FaithCapabilities;
import com.otectus.holycraft.faith.player.FaithProfile;
import com.otectus.holycraft.faith.sacrament.SacramentRecord;
import com.otectus.holycraft.liturgy.AltarBlockEntity;
import com.otectus.holycraft.liturgy.mass.*;
import com.otectus.holycraft.liturgy.vessel.CruetContents;
import com.otectus.holycraft.liturgy.vessel.CruetItem;
import com.otectus.holycraft.network.c2s.C2SMassAction;
import com.otectus.holycraft.registry.ModBlocks;
import com.otectus.holycraft.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Regressions for transactions and world changes between multiplayer actions. */
@GameTestHolder(HolyCraft.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MassChurchStabilityGameTests {
    private static final ResourceLocation BAPTISM = new ResourceLocation(HolyCraft.MOD_ID, "baptism");

    private record Fixture(GameTestHelper helper, BlockPos altarPos, BlockPos amboPos,
                           ChurchSite site, FakePlayer celebrant, RiteAuthority previous) implements AutoCloseable {
        AltarBlockEntity altar() {
            return (AltarBlockEntity) helper.getLevel().getBlockEntity(altarPos);
        }
        MassSession begin() {
            var result = MassSessionManager.begin(celebrant, altarPos);
            if (!result.success()) throw new IllegalStateException(result.messageKey());
            return result.session();
        }
        @Override public void close() {
            MassSessionManager.leave(celebrant);
            MassSessionManager.setMinStepIntervalOverride(-1);
            ChurchRegistry.unregister(helper.getLevel().getServer(), site.id());
            RiteAuthority.setCurrent(previous);
        }
    }

    private static FakePlayer player(GameTestHelper helper, BlockPos pos) {
        FakePlayer player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "MassTest"));
        player.setPos(pos.getX() + 0.5D, pos.getY(), pos.getZ() + 1.5D);
        return player;
    }

    private static Fixture fixture(GameTestHelper helper) {
        for (int x = 1; x <= 9; x++) for (int y = 1; y <= 6; y++) for (int z = 1; z <= 9; z++) {
            boolean wall = x == 1 || x == 9 || y == 1 || y == 6 || z == 1 || z == 9;
            helper.setBlock(new BlockPos(x, y, z), wall ? Blocks.STONE : Blocks.AIR);
        }
        BlockPos altar = helper.absolutePos(new BlockPos(5, 2, 5));
        BlockPos ambo = helper.absolutePos(new BlockPos(4, 2, 5));
        helper.setBlock(new BlockPos(5, 2, 5), ModBlocks.ALTAR.get());
        helper.setBlock(new BlockPos(4, 2, 5), ModBlocks.AMBO.get());
        FakePlayer celebrant = player(helper, altar);
        var registered = ChurchRegistry.register(celebrant, altar);
        if (!registered.success()) throw new IllegalStateException(registered.messageKey());
        ChurchSite site = HolyCraftWorldData.get(helper.getLevel().getServer()).site(registered.siteId()).orElseThrow();
        site.setDedication(new DedicationRecord(1, celebrant.getUUID(), "MassTest", "test", 0L));
        ChurchRegistry.refreshAltars(helper.getLevel(), site);
        RiteAuthority previous = RiteAuthority.current();
        RiteAuthority.setCurrent((who, scope) -> Optional.of("test"));
        MassSessionManager.setMinStepIntervalOverride(0);
        return new Fixture(helper, altar, ambo, site, celebrant, previous);
    }

    private static ItemStack cruet(CruetContents contents) {
        ItemStack stack = new ItemStack(ModItems.CRUET.get());
        CruetItem.setContents(stack, contents);
        return stack;
    }

    private static void walk(Fixture f, MassSession session, String target) {
        for (int i = 0; i < 256 && !session.currentStep().id().equals(target); i++) {
            MassStep step = session.currentStep();
            var result = switch (step.action()) {
                case CONFIRM, RECEIVE_COMMUNION -> MassSessionManager.act(f.celebrant(), MassClientAction.CONFIRM);
                case USE_FIXTURE -> MassSessionManager.useFixture(f.celebrant(), f.amboPos(), f.helper().getLevel().getGameTime());
                case PLACE_GIFT -> {
                    f.celebrant().setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(
                            step.gift().orElseThrow() == MassGift.BREAD ? ModItems.PATEN.get() : ModItems.CHALICE.get()));
                    f.celebrant().getInventory().setItem(1, new ItemStack(ModItems.ALTAR_BREAD.get(),
                            HolyCraftServerConfig.HOSTS_PER_MASS.get()));
                    f.celebrant().getInventory().setItem(9, cruet(CruetContents.WINE));
                    f.celebrant().getInventory().setItem(10, cruet(CruetContents.WATER));
                    yield MassSessionManager.useFixture(f.celebrant(), f.altarPos(), f.helper().getLevel().getGameTime());
                }
                default -> throw new IllegalStateException("Unexpected step " + step.id());
            };
            if (!result.accepted()) throw new IllegalStateException("Blocked at " + step.id() + ": " + result.messageKey());
        }
        if (!session.currentStep().id().equals(target)) throw new IllegalStateException("Missing step " + target);
    }

    private static FaithProfile profile(FakePlayer player) {
        return player.getCapability(FaithCapabilities.FAITH_PROFILE).resolve().orElseThrow();
    }

    private static void baptise(FakePlayer player) {
        profile(player).putSacramentRecord(BAPTISM, new SacramentRecord(1, BAPTISM, BAPTISM, 1,
                null, null, "test", List.of(), List.of(), null, null, 0L, "minecraft:overworld"));
    }

    @GameTest(template = "church_box")
    public static void mass_screen_actions_match_authoritative_transitions(GameTestHelper helper) {
        try (Fixture f = fixture(helper)) {
            MassSession session = f.begin();
            FakePlayer congregant = player(helper, f.altarPos());
            MassSessionManager.join(congregant, session);
            walk(f, session, "penitential_response");
            helper.assertTrue(com.otectus.holycraft.network.s2c.S2CMassSessionSync.of(session, f.celebrant()).myStep(),
                    "Celebrant cannot advance the assembly response from the screen");
            MassSessionManager.act(congregant, MassClientAction.CONFIRM);
            helper.assertTrue(!com.otectus.holycraft.network.s2c.S2CMassSessionSync.of(session, congregant).myStep(),
                    "A recorded congregant response still offers Confirm");
            walk(f, session, "present_bread");
            helper.assertTrue(!com.otectus.holycraft.network.s2c.S2CMassSessionSync.of(session, f.celebrant()).myStep(),
                    "Screen offers Confirm instead of requiring a real gift interaction");
            walk(f, session, "communion");
            helper.assertTrue(com.otectus.holycraft.network.s2c.S2CMassSessionSync.of(session, f.celebrant()).myStep()
                            && !com.otectus.holycraft.network.s2c.S2CMassSessionSync.of(session, congregant).myStep(),
                    "Screen cannot close communion or wrongly offers altar-free reception");
        }
        helper.succeed();
    }

    @GameTest(template = "church_box")
    public static void mass_held_paten_can_reach_the_altar_gift_step(GameTestHelper helper) {
        try (Fixture f = fixture(helper)) {
            MassSession session = f.begin();
            walk(f, session, "present_bread");
            f.celebrant().getInventory().setItem(1, new ItemStack(ModItems.ALTAR_BREAD.get(),
                    HolyCraftServerConfig.HOSTS_PER_MASS.get()));
            f.celebrant().setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.PATEN.get()));
            var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(f.altarPos()),
                    net.minecraft.core.Direction.UP, f.altarPos(), false);
            var result = helper.getLevel().getBlockState(f.altarPos()).use(helper.getLevel(), f.celebrant(),
                    InteractionHand.MAIN_HAND, hit);
            helper.assertTrue(result.consumesAction() && session.currentStep().id().equals("present_wine"),
                    "The altar block swallowed the required held paten without placing the gift");
        }
        helper.succeed();
    }

    @GameTest(template = "church_box")
    public static void mass_remote_begin_rejected_without_claiming_altar(GameTestHelper helper) {
        try (Fixture f = fixture(helper)) {
            f.celebrant().setPos(f.altarPos().getX() + 40, f.altarPos().getY(), f.altarPos().getZ());
            helper.assertTrue(!MassSessionManager.begin(f.celebrant(), f.altarPos()).success(), "Remote begin accepted");
            helper.assertTrue(f.altar().activeMassId().isEmpty(), "Refusal claimed the altar");
        }
        helper.succeed();
    }

    @GameTest(template = "church_box")
    public static void mass_revoked_authority_preserves_unoffered_inventory(GameTestHelper helper) {
        try (Fixture f = fixture(helper)) {
            MassSession session = f.begin();
            walk(f, session, "present_bread");
            ItemStack bread = new ItemStack(ModItems.ALTAR_BREAD.get(), HolyCraftServerConfig.HOSTS_PER_MASS.get());
            f.celebrant().getInventory().setItem(1, bread);
            f.celebrant().setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.PATEN.get()));
            RiteAuthority.setCurrent((who, scope) -> Optional.empty());
            helper.assertTrue(!MassSessionManager.useFixture(f.celebrant(), f.altarPos(), f.helper().getLevel().getGameTime()).accepted(),
                    "Gift accepted after authority was withdrawn");
            helper.assertTrue(bread.getCount() == HolyCraftServerConfig.HOSTS_PER_MASS.get(), "Rejected gift consumed bread");
            helper.assertTrue(f.altar().hosts() == 0, "Rejected gift left altar contents");
        }
        helper.succeed();
    }

    @GameTest(template = "church_box")
    public static void mass_missing_water_preserves_wine_and_step(GameTestHelper helper) {
        try (Fixture f = fixture(helper)) {
            MassSession session = f.begin();
            walk(f, session, "present_wine");
            f.celebrant().setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.CHALICE.get()));
            ItemStack wine = cruet(CruetContents.WINE);
            f.celebrant().getInventory().setItem(9, wine);
            f.celebrant().getInventory().setItem(10, ItemStack.EMPTY);
            helper.assertTrue(!MassSessionManager.useFixture(f.celebrant(), f.altarPos(), f.helper().getLevel().getGameTime()).accepted(), "Missing water accepted");
            helper.assertTrue(CruetItem.isWine(wine) && session.currentStep().id().equals("present_wine"),
                    "Rejected wine gift emptied a cruet or advanced");
        }
        helper.succeed();
    }

    @GameTest(template = "church_box")
    public static void mass_stale_confirmation_cannot_skip_next_step(GameTestHelper helper) {
        try (Fixture f = fixture(helper)) {
            MassSession session = f.begin();
            C2SMassAction.handle(f.celebrant(), session.id(), MassClientAction.CONFIRM, 0);
            int next = session.stepIndex();
            C2SMassAction.handle(f.celebrant(), session.id(), MassClientAction.CONFIRM, 0);
            helper.assertTrue(next == 1 && session.stepIndex() == next, "Replayed confirmation skipped a step");
        }
        helper.succeed();
    }

    @GameTest(template = "church_box")
    public static void mass_absent_communicant_cannot_receive_before_sweep(GameTestHelper helper) {
        try (Fixture f = fixture(helper)) {
            MassSession session = f.begin();
            FakePlayer communicant = player(helper, f.altarPos());
            baptise(communicant);
            helper.assertTrue(MassSessionManager.join(communicant, session).accepted(), "Could not join");
            walk(f, session, "communion");
            int hosts = f.altar().hosts();
            communicant.setPos(f.altarPos().getX() + 50, f.altarPos().getY(), f.altarPos().getZ());
            helper.assertTrue(!MassSessionManager.useFixture(communicant, f.altarPos(), f.helper().getLevel().getGameTime()).accepted(), "Absent communicant received");
            helper.assertTrue(f.altar().hosts() == hosts && profile(communicant).massParticipation().communionsReceived() == 0,
                    "Rejected communion changed hosts or profile");
            helper.assertTrue(!MassSessionManager.hasSession(communicant.getUUID()), "Departed player remained joined");
        }
        helper.succeed();
    }

    @GameTest(template = "church_box")
    public static void mass_conclusion_excludes_absent_and_is_idempotent(GameTestHelper helper) {
        try (Fixture f = fixture(helper)) {
            MassSession session = f.begin();
            FakePlayer congregant = player(helper, f.altarPos());
            MassSessionManager.join(congregant, session);
            walk(f, session, "blessing_and_dismissal");
            congregant.setPos(f.altarPos().getX() + 50, f.altarPos().getY(), f.altarPos().getZ());
            MassSessionManager.act(f.celebrant(), MassClientAction.CONFIRM);
            EucharistCompletion.conclude(session);
            helper.assertTrue(profile(f.celebrant()).massParticipation().massesAttended() == 1, "Completion counted twice");
            helper.assertTrue(profile(congregant).massParticipation().massesAttended() == 0, "Absent player got attendance");
            helper.assertTrue(f.altar().activeMassId().isEmpty(), "Concluded altar remained occupied");
        }
        helper.succeed();
    }

    @GameTest(template = "church_box")
    public static void mass_unflagged_structural_damage_prevents_transaction(GameTestHelper helper) {
        try (Fixture f = fixture(helper)) {
            MassSession session = f.begin();
            walk(f, session, "present_bread");
            f.celebrant().setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.PATEN.get()));
            ItemStack bread = new ItemStack(ModItems.ALTAR_BREAD.get(), HolyCraftServerConfig.HOSTS_PER_MASS.get());
            f.celebrant().getInventory().setItem(1, bread);
            // setBlock models command/mod changes that do not emit player BreakEvent.
            helper.setBlock(new BlockPos(5, 6, 5), Blocks.AIR);
            helper.assertTrue(!MassSessionManager.useFixture(f.celebrant(), f.altarPos(), f.helper().getLevel().getGameTime()).accepted(), "Broken roof was not measured");
            helper.assertTrue(bread.getCount() == HolyCraftServerConfig.HOSTS_PER_MASS.get(), "Broken site consumed a gift");
            helper.assertTrue(f.site().dedication() != null, "Structural failure revoked dedication history");
        }
        helper.succeed();
    }

    @GameTest(template = "church_box", batch = "mass_lifecycle")
    public static void mass_cancel_all_clears_species_and_participant_maps(GameTestHelper helper) {
        try (Fixture f = fixture(helper)) {
            MassSession session = f.begin();
            walk(f, session, "present_wine");
            MassSessionManager.clearAll();
            helper.assertTrue(f.altar().hosts() == 0 && f.altar().activeMassId().isEmpty(), "Bulk cancellation left species");
            helper.assertTrue(!MassSessionManager.hasSession(f.celebrant().getUUID()), "Bulk cancellation retained a participant");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void mass_datapack_rejects_unsupported_and_unreachable_steps(GameTestHelper helper) {
        MassDefinition definition = MassSessionManager.definition(helper.getLevel());
        JsonObject json = MassDefinition.DIRECT_CODEC.encodeStart(JsonOps.INSTANCE, definition).result().orElseThrow().getAsJsonObject();
        JsonObject serverConfirm = json.deepCopy();
        serverConfirm.getAsJsonArray("phases").get(0).getAsJsonObject().getAsJsonArray("steps")
                .get(0).getAsJsonObject().addProperty("actor", "server");
        helper.assertTrue(MassDefinition.DIRECT_CODEC.parse(JsonOps.INSTANCE, serverConfirm).error().isPresent(),
                "Accepted a server confirmation that the engine cannot perform");
        JsonObject future = json.deepCopy();
        future.addProperty("schema_version", 999);
        helper.assertTrue(MassDefinition.DIRECT_CODEC.parse(JsonOps.INSTANCE, future).error().isPresent(), "Accepted future schema");
        JsonObject far = json.deepCopy();
        far.addProperty("maximum_distance", Integer.MAX_VALUE);
        helper.assertTrue(MassDefinition.DIRECT_CODEC.parse(JsonOps.INSTANCE, far).error().isPresent(), "Accepted unbounded distance");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void church_validation_does_not_load_remote_chunks(GameTestHelper helper) {
        BlockPos far = new BlockPos(20_000_000, 80, 20_000_000);
        helper.assertTrue(!helper.getLevel().isLoaded(far), "Remote test chunk unexpectedly loaded");
        var result = ChurchValidator.validate(helper.getLevel(), far, 4096, 32);
        helper.assertTrue(!result.success() && result.reasonKey().equals("holycraft.church.chunk_not_loaded"), "Wrong unloaded result");
        helper.assertTrue(!helper.getLevel().isLoaded(far), "Validation loaded a remote chunk");
        helper.succeed();
    }

    @GameTest(template = "church_box")
    public static void church_duplicate_persistence_has_one_dimension_index(GameTestHelper helper) {
        try (Fixture f = fixture(helper)) {
            CompoundTag first = f.site().save();
            CompoundTag replacement = first.copy();
            replacement.putString("Dimension", Level.NETHER.location().toString());
            ListTag sites = new ListTag();
            sites.add(first);
            sites.add(replacement);
            CompoundTag saved = new CompoundTag();
            saved.putInt("SchemaVersion", Integer.MIN_VALUE);
            saved.put("Sites", sites);
            HolyCraftWorldData restored = HolyCraftWorldData.load(saved);
            helper.assertTrue(restored.sites().size() == 1 && restored.sitesIn(Level.OVERWORLD).isEmpty()
                    && restored.sitesIn(Level.NETHER).size() == 1, "Duplicate site retained stale dimension index");
            helper.assertTrue(saved.getInt("SchemaVersion") == Integer.MIN_VALUE, "Migration mutated its input");
            helper.assertTrue(restored.site(f.site().id()).orElseThrow().structureStatus() == ChurchStructureStatus.NEEDS_REVALIDATION,
                    "Reload trusted a saved structure without measuring");
        }
        helper.succeed();
    }
}
