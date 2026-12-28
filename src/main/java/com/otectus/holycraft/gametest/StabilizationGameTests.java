package com.otectus.holycraft.gametest;

import com.google.gson.JsonObject;
import com.mojang.authlib.GameProfile;
import com.mojang.serialization.JsonOps;
import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.faith.player.*;
import com.otectus.holycraft.faith.prayer.*;
import com.otectus.holycraft.faith.rosary.*;
import com.otectus.holycraft.faith.power.PowerDefinition;
import com.otectus.holycraft.faith.sacramental.WaterVesselItem;
import com.otectus.holycraft.faith.sacramental.blessing.BlessingRecord;
import com.otectus.holycraft.registry.ModDataRegistries;
import com.otectus.holycraft.registry.ModItems;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import java.util.*;

@GameTestHolder(HolyCraft.MOD_ID)
@PrefixGameTestTemplate(false)
public final class StabilizationGameTests {
    private static ResourceLocation id(String path) { return new ResourceLocation("holycraft", path); }
    private static FakePlayer player(GameTestHelper helper) {
        return new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "StabilizationTester"));
    }
    private static void check(boolean condition, String message) {
        if (!condition) throw new IllegalStateException(message);
    }
    private static BeadSequence sequence(GameTestHelper helper, RosaryDefinition definition) {
        var prayers = helper.getLevel().registryAccess().registryOrThrow(ModDataRegistries.PRAYERS);
        return BeadSequence.flatten(definition, prayers.get(definition.openingPrayer()), prayers.get(definition.closingPrayer()));
    }

    @GameTest(template = "empty")
    public static void old_profiles_migrate_and_mana_persists_without_private_fields(GameTestHelper helper) {
        CompoundTag legacy = new CompoundTag();
        legacy.putInt("SchemaVersion", 7);
        legacy.putInt("TotalPrayersCompleted", -1);
        legacy.putString("Confession", "must not survive");
        legacy.putString("Reflection", "must not survive");
        FaithProfile profile = new FaithProfile();
        profile.deserializeNBT(legacy);
        check(profile.schemaVersion() == FaithProfile.CURRENT_SCHEMA_VERSION && profile.totalPrayersCompleted() == 0,
                "Migration must clamp old counters");
        profile.mana().restore(30, 20, 400, 600);
        FaithProfile copy = new FaithProfile();
        copy.copyFrom(profile);
        FaithProfile reloaded = new FaithProfile();
        reloaded.deserializeNBT(copy.serializeNBT());
        var saved = reloaded.serializeNBT();
        check(reloaded.mana().grace() == 30 && reloaded.mana().sin() == 20 && reloaded.mana().nextUse() == 600,
                "Mana and cooldowns must survive clone and NBT");
        check(!saved.contains("Confession") && !saved.contains("Reflection"), "Private free text must not be stored");
        check(saved.getCompound("GameplayMana").getAllKeys().equals(Set.of("Grace", "Sin", "NextReward", "NextUse")),
                "Gameplay mana must contain no activity or location history");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void legacy_private_rite_records_are_reduced_to_aggregate_history(GameTestHelper helper) {
        CompoundTag profileTag = new CompoundTag();
        ListTag list = new ListTag();
        for (String rite : List.of("penance", "anointing")) {
            CompoundTag entry = new CompoundTag();
            entry.putString("Id", "holycraft:" + rite);
            CompoundTag record = new CompoundTag();
            record.putString("MinisterName", "Private minister");
            record.putString("Dimension", "minecraft:the_nether");
            record.putLong("GameTime", 100);
            record.putLong("FixturePos", 123456789);
            entry.put("Record", record);
            list.add(entry);
        }
        profileTag.put("SacramentRecords", list);
        FaithProfile profile = new FaithProfile();
        profile.deserializeNBT(profileTag);
        check(profile.sacramentHistoryRecord(id("penance")).completions() == 1, "Legacy completion must survive as an aggregate");
        check(profile.serializeNBT().getList("SacramentRecords", 10).isEmpty(), "Private rite records must be removed");
        check(!profile.serializeNBT().toString().contains("Private minister"), "Private minister must not survive migration");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void food_transfer_requires_recipient_consent_and_rolls_back_full_inventory(GameTestHelper helper) {
        var actor = player(helper);
        var recipient = player(helper);
        var meeting = helper.absolutePos(new net.minecraft.core.BlockPos(1, 1, 1));
        actor.moveTo(meeting.getX(), meeting.getY(), meeting.getZ());
        recipient.moveTo(meeting.getX() + 1, meeting.getY(), meeting.getZ());
        actor.setShiftKeyDown(true);
        actor.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BREAD, 3));
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract(
                actor, InteractionHand.MAIN_HAND, recipient));
        check(actor.getMainHandItem().getCount() == 3, "Nonconsenting recipient must receive nothing");
        recipient.setShiftKeyDown(true);
        for (int slot = 0; slot < recipient.getInventory().items.size(); slot++)
            recipient.getInventory().items.set(slot, new ItemStack(Items.STONE, 64));
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract(
                actor, InteractionHand.MAIN_HAND, recipient));
        check(actor.getMainHandItem().getCount() == 3, "Full-inventory gift must roll back");
        check(actor.getCapability(FaithCapabilities.FAITH_PROFILE).orElseThrow(IllegalStateException::new).charityJournal().isEmpty(),
                "Failed transfer must not claim a deed");
        recipient.getInventory().items.set(0, ItemStack.EMPTY);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract(
                actor, InteractionHand.MAIN_HAND, recipient));
        check(actor.getMainHandItem().getCount() == 2 && recipient.getInventory().countItem(Items.BREAD) == 1,
                "Making room must allow the same consenting participants to recover and transfer exactly one item");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void unreadable_permanent_record_blocks_repeat_and_can_be_corrected(GameTestHelper helper) {
        CompoundTag data = new CompoundTag();
        ListTag records = new ListTag();
        CompoundTag entry = new CompoundTag();
        entry.putString("Id", "holycraft:baptism");
        CompoundTag unknown = new CompoundTag();
        unknown.putInt("SchemaVersion", 99);
        entry.put("Record", unknown);
        records.add(entry);
        data.put("SacramentRecords", records);
        FaithProfile profile = new FaithProfile();
        profile.deserializeNBT(data);
        check(profile.hasSacramentRecord(id("baptism")), "Opaque records must prevent another nonrepeatable rite");
        check(profile.serializeNBT().getList("SacramentRecords", 10).size() == 1, "Opaque record must be preserved");
        check(profile.removeSacramentRecord(id("baptism")), "Admin correction must remove opaque record");
        check(!profile.hasSacramentRecord(id("baptism")), "Correction must actually clear record");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void bookmark_detects_same_length_reordering_and_legacy_uncertainty(GameTestHelper helper) {
        var original = helper.getLevel().registryAccess().registryOrThrow(ModDataRegistries.ROSARIES).get(id("joyful"));
        var first = sequence(helper, original);
        var mysteries = new ArrayList<>(original.mysteries());
        Collections.swap(mysteries, 0, 1);
        var changed = new RosaryDefinition(original.schemaVersion(), original.titleKey(), original.descriptionKey(),
                mysteries, original.openingPrayer(), original.closingPrayer(), original.decade(), original.completion(), original.structure());
        var second = sequence(helper, changed);
        check(first.size() == second.size(), "Fixture must preserve bead count");
        RosaryBookmark bookmark = new RosaryBookmark(id("joyful"), 5, first.size(), 10, Optional.empty(), first.fingerprint());
        check(bookmark.compatibleWith(first), "Unchanged bookmark must resume");
        check(!bookmark.compatibleWith(second), "Equal-length mystery reordering must invalidate bookmark");
        check(!new RosaryBookmark(id("joyful"), 5, first.size(), 10).compatibleWith(first),
                "An old count-only bookmark cannot prove compatibility");
        check(RosaryBookmark.load(bookmark.save()).compatibleWith(first), "Fingerprint must persist");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void malformed_rosary_cannot_crash_opening_flattener(GameTestHelper helper) {
        var definition = helper.getLevel().registryAccess().registryOrThrow(ModDataRegistries.ROSARIES).get(id("joyful"));
        JsonObject json = RosaryDefinition.DIRECT_CODEC.encodeStart(JsonOps.INSTANCE, definition).result().orElseThrow().getAsJsonObject();
        var bead = json.getAsJsonObject("structure").getAsJsonArray("opening_beads").get(0).getAsJsonObject();
        bead.addProperty("type", "mystery_announcement");
        bead.remove("text_key");
        check(RosaryDefinition.DIRECT_CODEC.parse(JsonOps.INSTANCE, json).error().isPresent(),
                "Opening mystery announcement must fail codec validation");
        json.addProperty("schema_version", 99);
        check(RosaryDefinition.DIRECT_CODEC.parse(JsonOps.INSTANCE, json).error().isPresent(), "Future schemas must fail clearly");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void blessed_nonwater_item_cannot_supply_holy_water(GameTestHelper helper) {
        var player = player(helper);
        ItemStack medal = new ItemStack(ModItems.MEDAL.get());
        BlessingRecord.write(medal, new BlessingRecord(1, id("blessing_of_objects"), "operator", player.getUUID(),
                "StabilizationTester", 1, "minecraft:overworld"));
        player.setItemInHand(InteractionHand.OFF_HAND, medal);
        check(WaterVesselItem.remainingUses(medal) == 0, "Blessed medal is not holy water");
        check(!WaterVesselItem.consumeUse(player, InteractionHand.OFF_HAND), "Nonwater must not be consumed");
        check(player.getOffhandItem().is(ModItems.MEDAL.get()), "Rejected use must preserve item");
        ItemStack water = new ItemStack(ModItems.WATER_VESSEL.get());
        BlessingRecord.write(water, BlessingRecord.read(medal).orElseThrow());
        WaterVesselItem.setUses(water, Integer.MAX_VALUE);
        check(WaterVesselItem.remainingUses(water) <= 64, "Forged count must be bounded by configured capacity");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void prayer_completion_cannot_be_replayed_or_applied_to_another_player(GameTestHelper helper) {
        var owner = player(helper);
        var other = player(helper);
        PrayerSessionManager.start(owner, id("morning_offering"));
        PrayerSession session = PrayerSessionManager.session(owner.getUUID()).orElseThrow();
        long now = helper.getLevel().getGameTime();
        PrayerSessionManager.complete(owner, session, now, false);
        check(owner.getCapability(FaithCapabilities.FAITH_PROFILE).orElseThrow(IllegalStateException::new).totalPrayersCompleted() == 0,
                "An unfinished prayer must not complete");
        while (!session.isLastStep()) session.advance(now - 1000);
        PrayerSessionManager.complete(other, session, now, false);
        PrayerSessionManager.complete(owner, session, now, false);
        PrayerSessionManager.complete(owner, session, now + 1, false);
        check(owner.getCapability(FaithCapabilities.FAITH_PROFILE).orElseThrow(IllegalStateException::new).totalPrayersCompleted() == 1,
                "One session may write only one completion");
        check(other.getCapability(FaithCapabilities.FAITH_PROFILE).orElseThrow(IllegalStateException::new).totalPrayersCompleted() == 0,
                "A session belongs to its player");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void replacement_player_instance_cannot_cancel_captured_devotions(GameTestHelper helper) {
        var owner = player(helper);
        var replacement = new FakePlayer(helper.getLevel(), owner.getGameProfile());
        PrayerSessionManager.start(owner, id("morning_offering"));
        PrayerSessionManager.cancel(replacement);
        PrayerSessionManager.advance(replacement);
        check(PrayerSessionManager.hasSession(owner.getUUID()), "Replacement instance cancelled another captured player's prayer");
        PrayerSessionManager.cancel(owner);
        RosarySessionManager.start(owner, id("joyful"), false);
        RosarySessionManager.suspend(replacement);
        RosarySessionManager.advance(replacement);
        check(RosarySessionManager.hasSession(owner.getUUID()), "Replacement instance cancelled another captured player's rosary");
        RosarySessionManager.abandon(owner);
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void cancelled_and_detached_devotions_cannot_complete(GameTestHelper helper) {
        var owner = player(helper);
        long now = helper.getLevel().getGameTime();
        PrayerSessionManager.start(owner, id("morning_offering"));
        PrayerSession prayer = PrayerSessionManager.session(owner.getUUID()).orElseThrow();
        while (!prayer.isLastStep()) prayer.advance(now - 1000);
        PrayerSessionManager.cancel(owner);
        PrayerSessionManager.complete(owner, prayer, now, false);
        RosarySessionManager.start(owner, id("joyful"), false);
        RosarySession rosary = RosarySessionManager.session(owner.getUUID()).orElseThrow();
        while (!rosary.isLastBead()) rosary.advance(now - 1000);
        RosarySessionManager.suspend(owner);
        RosarySessionManager.complete(owner, rosary, now, false);
        var profile = owner.getCapability(FaithCapabilities.FAITH_PROFILE).orElseThrow(IllegalStateException::new);
        check(profile.totalPrayersCompleted() == 0 && profile.rosaryRecord(id("joyful")).completions() == 0,
                "Cancelled sessions must not write completion records");
        check(profile.rosaryBookmark() != null, "Rejected stale completion must preserve the saved bookmark");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void final_rosary_bead_event_cannot_reenter_completion(GameTestHelper helper) {
        var owner = player(helper);
        RosarySessionManager.start(owner, id("joyful"), false);
        RosarySession session = RosarySessionManager.session(owner.getUUID()).orElseThrow();
        long now = helper.getLevel().getGameTime();
        while (!session.isLastBead()) session.advance(now - 1000);
        var calls = new java.util.concurrent.atomic.AtomicInteger();
        java.util.function.Consumer<RosaryBeadPrayedEvent> listener = event -> {
            if (event.getEntity() != owner) return;
            int count = calls.incrementAndGet();
            if (count == 1) RosarySessionManager.advance(owner);
        };
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(listener);
        try {
            check(RosarySessionManager.advance(owner) == RosarySessionManager.AdvanceResult.COMPLETED, "Rosary did not conclude");
            check(calls.get() == 1, "Final bead event reentered the same bead");
            check(owner.getCapability(FaithCapabilities.FAITH_PROFILE).orElseThrow(IllegalStateException::new)
                    .rosaryRecord(id("joyful")).completions() == 1, "Reentrancy duplicated completion");
        } finally {
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.unregister(listener);
            RosarySessionManager.abandon(owner);
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void direct_devotion_managers_reject_dead_and_spectator_players(GameTestHelper helper) {
        var dead = player(helper);
        dead.setHealth(0.0F);
        check(PrayerSessionManager.start(dead, id("morning_offering")) == PrayerSessionManager.StartResult.UNAVAILABLE,
                "Dead player began prayer through direct manager");
        check(RosarySessionManager.start(dead, id("joyful"), false) == RosarySessionManager.StartResult.UNAVAILABLE,
                "Dead player began rosary through direct manager");
        var spectator = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "SpectatorTest")) {
            @Override public boolean isSpectator() { return true; }
        };
        check(PrayerSessionManager.start(spectator, id("morning_offering")) == PrayerSessionManager.StartResult.UNAVAILABLE,
                "Spectator began prayer through direct manager");
        check(RosarySessionManager.start(spectator, id("joyful"), false) == RosarySessionManager.StartResult.UNAVAILABLE,
                "Spectator began rosary through direct manager");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void all_powers_load_and_reject_unknown_actions_and_negative_costs(GameTestHelper helper) {
        var registry = helper.getLevel().registryAccess().registryOrThrow(ModDataRegistries.POWERS);
        for (String name : List.of("mend", "ward", "surge", "shelter")) {
            var definition = registry.get(id(name));
            check(definition != null, "Missing complete power " + name);
            JsonObject json = PowerDefinition.CODEC.encodeStart(JsonOps.INSTANCE, definition).result().orElseThrow().getAsJsonObject();
            json.addProperty("cost", -1);
            check(PowerDefinition.CODEC.parse(JsonOps.INSTANCE, json).error().isPresent(), "Negative costs must fail");
            json.addProperty("cost", 1);
            json.addProperty("action", "execute_command");
            check(PowerDefinition.CODEC.parse(JsonOps.INSTANCE, json).error().isPresent(), "Unknown action must fail");
        }
        helper.succeed();
    }
}
