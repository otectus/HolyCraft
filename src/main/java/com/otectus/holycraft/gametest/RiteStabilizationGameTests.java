package com.otectus.holycraft.gametest;

import com.google.gson.JsonObject;
import com.mojang.authlib.GameProfile;
import com.mojang.serialization.JsonOps;
import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.faith.authority.RiteAuthority;
import com.otectus.holycraft.faith.player.FaithCapabilities;
import com.otectus.holycraft.faith.player.FaithProfile;
import com.otectus.holycraft.faith.rite.*;
import com.otectus.holycraft.faith.sacrament.BaptismCompletion;
import com.otectus.holycraft.faith.sacrament.BaptismalFontBlock;
import com.otectus.holycraft.network.c2s.C2SRiteAction;
import com.otectus.holycraft.network.c2s.C2SRiteStart;
import com.otectus.holycraft.registry.ModBlocks;
import com.otectus.holycraft.registry.ModDataRegistries;
import io.netty.buffer.Unpooled;
import io.netty.handler.codec.DecoderException;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import java.util.*;

@GameTestHolder(HolyCraft.MOD_ID)
@PrefixGameTestTemplate(false)
public final class RiteStabilizationGameTests {
    private static final ResourceLocation BAPTISM = new ResourceLocation("holycraft", "baptism");
    private static void check(boolean condition, String message) {
        if (!condition) throw new IllegalStateException(message);
    }
    private static FakePlayer player(GameTestHelper helper, BlockPos pos, double dx) {
        FakePlayer player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "RiteTester"));
        Vec3 center = Vec3.atCenterOf(pos);
        player.moveTo(center.x + dx, center.y, center.z);
        return player;
    }
    private static FaithProfile profile(FakePlayer player) {
        return player.getCapability(FaithCapabilities.FAITH_PROFILE).resolve().orElseThrow();
    }
    private record Fixture(BlockPos font, FakePlayer minister, FakePlayer candidate, RiteAuthority authority) implements AutoCloseable {
        @Override public void close() { RiteSessionManager.clearAll(); RiteAuthority.setCurrent(authority); }
    }
    private static Fixture fixture(GameTestHelper helper) {
        BlockPos relative = new BlockPos(1, 1, 1);
        helper.setBlock(relative, ModBlocks.BAPTISMAL_FONT.get().defaultBlockState().setValue(BaptismalFontBlock.WATER, 3));
        BlockPos absolute = helper.absolutePos(relative);
        RiteAuthority previous = RiteAuthority.current();
        RiteAuthority.setCurrent((p, s) -> Optional.of("test"));
        RiteSessionManager.clearAll();
        RiteSessionManager.setMinStepIntervalOverride(0);
        return new Fixture(absolute, player(helper, absolute, 1), player(helper, absolute, -1), previous);
    }
    private static RiteSession start(Fixture fixture) {
        RiteSessionManager.StartResult result = RiteSessionManager.start(fixture.minister(), BAPTISM,
                fixture.candidate(), List.of(), fixture.font());
        check(result.success(), "Start failed: " + result.messageKey());
        return Objects.requireNonNull(result.session());
    }
    private static JsonObject baptism(GameTestHelper helper) {
        RiteDefinition definition = helper.getLevel().registryAccess().registryOrThrow(ModDataRegistries.RITE).get(BAPTISM);
        return RiteDefinition.DIRECT_CODEC.encodeStart(JsonOps.INSTANCE, definition).result().orElseThrow().getAsJsonObject();
    }
    private static void rejected(JsonObject json, String message) {
        check(RiteDefinition.DIRECT_CODEC.parse(JsonOps.INSTANCE, json).error().isPresent(), message);
    }

    @GameTest(template = "empty")
    public static void rite_codec_rejects_unsafe_schema_scope_and_distance(GameTestHelper helper) {
        JsonObject future = baptism(helper); future.addProperty("schema_version", 99);
        rejected(future, "Future rite schema silently accepted");
        JsonObject infinite = baptism(helper); infinite.getAsJsonObject("location").addProperty("maximum_distance", Double.POSITIVE_INFINITY);
        rejected(infinite, "Infinite interaction radius accepted");
        JsonObject distant = baptism(helper); distant.getAsJsonObject("location").addProperty("maximum_distance", 33);
        rejected(distant, "Unbounded interaction radius accepted");
        JsonObject mismatched = baptism(helper); mismatched.getAsJsonObject("completion").addProperty("record_type", "holycraft:penance");
        rejected(mismatched, "Completion handler could be confused with another sacrament");
        JsonObject repeatable = baptism(helper); repeatable.getAsJsonObject("completion").addProperty("repeatability", "repeatable");
        rejected(repeatable, "Permanent sacrament became repeatable");
        JsonObject wrongRecord = baptism(helper); wrongRecord.getAsJsonObject("candidate").addProperty("forbid_existing_record", "holycraft:confirmation");
        rejected(wrongRecord, "Nonrepeatable rite guarded the wrong record");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void rite_codec_requires_actual_consent_and_reachable_steps(GameTestHelper helper) {
        JsonObject noConsent = baptism(helper);
        JsonObject first = noConsent.getAsJsonArray("steps").get(0).getAsJsonObject();
        first.addProperty("actor", "minister");
        rejected(noConsent, "A sacrament with no candidate consent was accepted");
        JsonObject fakeConsent = baptism(helper);
        JsonObject consent = fakeConsent.getAsJsonArray("steps").get(0).getAsJsonObject();
        consent.addProperty("action", "use_fixture");
        consent.addProperty("required_fixture_tag", "holycraft:baptismal_fonts");
        rejected(fakeConsent, "Fixture use substituted for affirmative candidate consent");
        JsonObject stalled = baptism(helper); stalled.getAsJsonArray("steps").get(0).getAsJsonObject().addProperty("actor", "sponsor");
        rejected(stalled, "A missing optional sponsor could stall the first step");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void rite_packets_reject_oversized_lists_before_allocation(GameTestHelper helper) {
        for (int count : new int[] {-1, 9, Integer.MAX_VALUE}) {
            FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
            try {
                buffer.writeResourceLocation(BAPTISM); buffer.writeBlockPos(BlockPos.ZERO);
                buffer.writeUUID(UUID.randomUUID()); buffer.writeVarInt(count);
                boolean rejected = false;
                try { C2SRiteStart.decode(buffer); } catch (DecoderException malformed) { rejected = true; }
                check(rejected, "Oversized sponsors were accepted or read before checking the count");
            } finally { buffer.release(); }
        }
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            buffer.writeUUID(UUID.randomUUID()); buffer.writeEnum(RiteClientAction.CONFIRM); buffer.writeVarInt(-1);
            boolean rejected = false;
            try { C2SRiteAction.decode(buffer); } catch (DecoderException malformed) { rejected = true; }
            check(rejected, "Negative expected step accepted");
        } finally { buffer.release(); }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void rite_stale_confirmation_cannot_answer_a_later_prompt(GameTestHelper helper) {
        try (Fixture fixture = fixture(helper)) {
            RiteSession session = start(fixture);
            check(RiteSessionManager.act(fixture.candidate(), session.id(), RiteClientAction.CONFIRM, 0).accepted(), "Consent refused");
            int next = session.stepIndex();
            check(!RiteSessionManager.act(fixture.minister(), session.id(), RiteClientAction.CONFIRM, 0).accepted(), "Stale prompt confirmed a new step");
            check(session.stepIndex() == next, "Stale packet advanced the rite");
            check(RiteSessionManager.act(fixture.minister(), session.id(), RiteClientAction.CONFIRM, next).accepted(), "Current prompt refused");
            check(RiteSessionManager.useFixture(fixture.minister(), fixture.font()).accepted(), "Water step refused");
            check(session.state() == RiteSession.State.COMPLETED, "Rite did not finish");
            check(profile(fixture.candidate()).hasSacramentRecord(BAPTISM), "Completion did not create record");
            check(BaptismCompletion.INSTANCE.complete(session).isPresent(), "Completed session replayed");
            check(helper.getLevel().getBlockState(fixture.font()).getValue(BaptismalFontBlock.WATER) == 2, "Replay consumed water twice");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void rite_completion_cannot_bypass_candidate_consent(GameTestHelper helper) {
        try (Fixture fixture = fixture(helper)) {
            RiteSession session = start(fixture);
            check(BaptismCompletion.INSTANCE.complete(session).isPresent(), "Direct completion bypassed consent");
            check(!profile(fixture.candidate()).hasSacramentRecord(BAPTISM), "Bypass wrote a record");
            check(helper.getLevel().getBlockState(fixture.font()).getValue(BaptismalFontBlock.WATER) == 3, "Bypass consumed water");
            RiteSessionManager.act(fixture.candidate(), session.id(), RiteClientAction.DECLINE, 0);
            check(!RiteSessionManager.hasSession(fixture.minister().getUUID()), "Decline did not release minister");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void rite_sweep_cancels_revoked_authority_without_another_click(GameTestHelper helper) {
        try (Fixture fixture = fixture(helper)) {
            RiteSession session = start(fixture);
            RiteAuthority.setCurrent((p, s) -> Optional.empty());
            RiteSessionManager.sweepIdleSessions(helper.getLevel().getGameTime());
            check(session.state() == RiteSession.State.CANCELLED, "Authority revocation left an idle rite active");
            check(RiteSessionManager.trackedPlayerCount() == 0, "Cancelled rite retained participant locks");
            check(!profile(fixture.candidate()).hasSacramentRecord(BAPTISM), "Revoked authority created record");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void rite_sweep_cancels_departure_and_releases_everyone(GameTestHelper helper) {
        try (Fixture fixture = fixture(helper)) {
            RiteSession session = start(fixture);
            fixture.candidate().moveTo(fixture.font().getX() + 40, fixture.font().getY(), fixture.font().getZ());
            RiteSessionManager.sweepIdleSessions(helper.getLevel().getGameTime());
            check(session.state() == RiteSession.State.CANCELLED, "Departed candidate kept a rite alive");
            check(RiteSessionManager.activeSessionCount() == 0 && RiteSessionManager.trackedPlayerCount() == 0, "Departure retained locks");
            check(helper.getLevel().getBlockState(fixture.font()).getValue(BaptismalFontBlock.WATER) == 3, "Interrupted rite consumed inventory");
        }
        helper.succeed();
    }
}
