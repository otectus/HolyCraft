package com.otectus.holycraft.gametest;

import com.mojang.authlib.GameProfile;
import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.config.HolyCraftServerConfig;
import com.otectus.holycraft.faith.player.FaithCapabilities;
import com.otectus.holycraft.faith.player.FaithProfile;
import com.otectus.holycraft.faith.power.PowerManager;
import com.otectus.holycraft.faith.sacramental.blessing.BlessingRecord;
import com.otectus.holycraft.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import javax.annotation.Nullable;
import java.util.UUID;

/** Exercises the real server-player ability path; only outbound transport is replaced. */
@GameTestHolder(HolyCraft.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PowerGameTests {
    private static ResourceLocation id(String path) { return new ResourceLocation("holycraft", path); }
    private static void check(boolean condition, String message) {
        if (!condition) throw new IllegalStateException(message);
    }

    /** No socket, Netty queue or client is created by these dedicated-server tests. */
    private static final class PacketSink extends Connection {
        private int sent;
        private PacketSink() { super(PacketFlow.SERVERBOUND); }
        @Override public boolean isConnected() { return true; }
        @Override public void send(Packet<?> packet, @Nullable PacketSendListener callback) {
            this.sent++;
            if (callback != null) callback.onSuccess();
        }
    }

    private static final class Fixture implements AutoCloseable {
        private final boolean enabled = HolyCraftServerConfig.ENABLE_MANA.get();
        private final int capacity = HolyCraftServerConfig.MANA_CAPACITY.get();
        private final int kindleAmount = HolyCraftServerConfig.SIN_KINDLE_AMOUNT.get();
        private final int kindleCooldown = HolyCraftServerConfig.POWER_COOLDOWN_TICKS.get();
        private final ServerPlayer player;
        private final FaithProfile profile;
        private final PacketSink packets = new PacketSink();

        private Fixture(GameTestHelper helper) {
            // Construct a real ServerPlayer before changing any shared config. FakePlayer
            // remains denied by production and is never used as an ability fixture.
            player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(),
                    new GameProfile(UUID.randomUUID(), "PowerTester"));
            new ServerGamePacketListenerImpl(player.server, packets, player);
            BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
            player.moveTo(pos.getX(), pos.getY(), pos.getZ());
            profile = player.getCapability(FaithCapabilities.FAITH_PROFILE).resolve().orElseThrow();
            HolyCraftServerConfig.ENABLE_MANA.set(true);
            HolyCraftServerConfig.MANA_CAPACITY.set(100);
            HolyCraftServerConfig.SIN_KINDLE_AMOUNT.set(20);
            HolyCraftServerConfig.POWER_COOLDOWN_TICKS.set(200);
            profile.mana().restore(80, 60, 0, 0);
            player.getFoodData().setFoodLevel(20);
            player.getFoodData().setSaturation(15);
            check(PowerManager.available(player), "Real living server player must be eligible for powers");
        }

        @Override public void close() {
            HolyCraftServerConfig.ENABLE_MANA.set(enabled);
            HolyCraftServerConfig.MANA_CAPACITY.set(capacity);
            HolyCraftServerConfig.SIN_KINDLE_AMOUNT.set(kindleAmount);
            HolyCraftServerConfig.POWER_COOLDOWN_TICKS.set(kindleCooldown);
            player.getAdvancements().stopListening();
            player.getTextFilter().leave();
            player.discard();
        }
    }

    @GameTest(batch = "holycraft_power", template = "empty")
    public static void mend_heals_four_and_full_health_spends_nothing(GameTestHelper helper) {
        try (Fixture fixture = new Fixture(helper)) {
            check(PowerManager.use(fixture.player, id("mend")) == 0, "Full-health Mend should be refused");
            check(fixture.profile.mana().grace() == 80 && fixture.profile.mana().nextUse() == 0,
                    "Full-health refusal spent Grace or started cooldown");
            fixture.player.setHealth(8);
            long now = fixture.player.server.overworld().getGameTime();
            check(PowerManager.use(fixture.player, id("mend")) == 1, "Injured player's Mend failed");
            check(fixture.player.getHealth() == 12, "Mend must heal exactly four health points");
            check(fixture.profile.mana().grace() == 68 && fixture.profile.mana().sin() == 60,
                    "Mend must cost exactly twelve Grace and leave Sin unchanged");
            check(fixture.profile.mana().nextUse() == now + 100, "Mend cooldown did not match built-in definition");
            check(fixture.packets.sent > 0, "Real-player response and profile-sync transport were not exercised");
        }
        helper.succeed();
    }

    @GameTest(batch = "holycraft_power", template = "empty")
    public static void ward_requires_blessed_matching_focus_and_accepts_offhand(GameTestHelper helper) {
        try (Fixture fixture = new Fixture(helper)) {
            check(PowerManager.use(fixture.player, id("ward")) == 0, "Ward accepted no held focus");
            fixture.player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.MEDAL.get()));
            check(PowerManager.use(fixture.player, id("ward")) == 0, "Unblessed devotional focus was accepted");
            ItemStack stone = new ItemStack(Items.STONE);
            bless(fixture.player, stone);
            fixture.player.setItemInHand(InteractionHand.MAIN_HAND, stone);
            check(PowerManager.use(fixture.player, id("ward")) == 0, "Blessing alone bypassed the required focus tag");
            check(fixture.profile.mana().grace() == 80 && fixture.profile.mana().nextUse() == 0,
                    "Refused focus attempts spent resources or started cooldown");
            ItemStack medal = new ItemStack(ModItems.MEDAL.get());
            bless(fixture.player, medal);
            fixture.player.setItemInHand(InteractionHand.OFF_HAND, medal);
            check(PowerManager.use(fixture.player, id("ward")) == 1, "Blessed offhand focus was ignored");
            var resistance = fixture.player.getEffect(MobEffects.DAMAGE_RESISTANCE);
            check(resistance != null && resistance.getDuration() == 400 && resistance.getAmplifier() == 0,
                    "Ward must grant Resistance I for four hundred ticks");
            check(fixture.profile.mana().grace() == 62, "Ward must cost eighteen Grace exactly once");
            fixture.profile.mana().restore(62, 60, 0, 0);
            check(PowerManager.use(fixture.player, id("ward")) == 0 && fixture.profile.mana().grace() == 62,
                    "An already-active Ward was overwritten or charged again");
        }
        helper.succeed();
    }

    @GameTest(batch = "holycraft_power", template = "empty")
    public static void kindle_exchanges_food_once_and_full_pool_is_free_to_refuse(GameTestHelper helper) {
        try (Fixture fixture = new Fixture(helper)) {
            fixture.profile.mana().restore(80, 0, 0, 0);
            long now = fixture.player.server.overworld().getGameTime();
            check(PowerManager.kindle(fixture.player) == 1, "Kindle failed with sufficient food and room");
            check(fixture.profile.mana().sin() == 20 && fixture.profile.mana().grace() == 80,
                    "Kindle did not add exactly configured Sin without changing Grace");
            check(fixture.player.getFoodData().getFoodLevel() == 14
                            && fixture.player.getFoodData().getSaturationLevel() == 14,
                    "Kindle must spend six food points and cap saturation at remaining food");
            check(fixture.profile.mana().nextUse() == now + 200, "Kindle did not start its configured cooldown");
            check(PowerManager.kindle(fixture.player) == 0 && fixture.player.getFoodData().getFoodLevel() == 14,
                    "Repeated Kindle spent food during cooldown");
            fixture.profile.mana().restore(80, 100, 0, 0);
            check(PowerManager.kindle(fixture.player) == 0, "Full Sin pool accepted Kindle");
            check(fixture.player.getFoodData().getFoodLevel() == 14 && fixture.profile.mana().sin() == 100
                            && fixture.profile.mana().nextUse() == 0,
                    "Full-pool refusal consumed food, changed the pool or started cooldown");
            fixture.profile.mana().restore(80, 0, 0, 0);
            fixture.player.getFoodData().setFoodLevel(7);
            check(PowerManager.kindle(fixture.player) == 0 && fixture.profile.mana().sin() == 0
                            && fixture.player.getFoodData().getFoodLevel() == 7,
                    "Insufficient-food Kindle granted mana or consumed food");
        }
        helper.succeed();
    }

    @GameTest(batch = "holycraft_power", template = "empty")
    public static void power_cooldown_is_shared_across_sources_and_kindle(GameTestHelper helper) {
        try (Fixture fixture = new Fixture(helper)) {
            fixture.player.setHealth(8);
            check(PowerManager.use(fixture.player, id("mend")) == 1, "Initial Mend failed");
            check(PowerManager.use(fixture.player, id("mend")) == 0 && fixture.player.getHealth() == 12,
                    "Repeated Mend healed again during cooldown");
            check(PowerManager.use(fixture.player, id("surge")) == 0, "Sin ability bypassed Grace ability cooldown");
            check(!fixture.player.hasEffect(MobEffects.MOVEMENT_SPEED) && !fixture.player.hasEffect(MobEffects.DIG_SPEED),
                    "Rejected Surge still granted effects");
            check(PowerManager.kindle(fixture.player) == 0 && fixture.player.getFoodData().getFoodLevel() == 20,
                    "Kindle bypassed shared ability cooldown");
            check(fixture.profile.mana().grace() == 68 && fixture.profile.mana().sin() == 60,
                    "Cooldown refusals spent additional mana");
            fixture.profile.mana().restore(68, 60, fixture.profile.mana().nextReward(), 0);
            check(PowerManager.use(fixture.player, id("surge")) == 1, "Surge failed after clearing only the use cooldown");
            var speed = fixture.player.getEffect(MobEffects.MOVEMENT_SPEED);
            var haste = fixture.player.getEffect(MobEffects.DIG_SPEED);
            check(speed != null && haste != null && speed.getDuration() == 600 && haste.getDuration() == 600
                            && speed.getAmplifier() == 0 && haste.getAmplifier() == 0,
                    "Surge must grant Speed I and Haste I for six hundred ticks");
            check(fixture.profile.mana().sin() == 40 && fixture.profile.mana().grace() == 68,
                    "Surge must spend exactly twenty Sin and leave Grace unchanged");
            fixture.player.removeAllEffects();
            fixture.profile.mana().restore(80, 60, 0, 0);
            ItemStack memorial = new ItemStack(ModItems.RELIC_MEMORIAL.get());
            bless(fixture.player, memorial);
            fixture.player.setItemInHand(InteractionHand.OFF_HAND, memorial);
            check(PowerManager.use(fixture.player, id("shelter")) == 1, "Shelter ignored its blessed offhand relic focus");
            var fireResistance = fixture.player.getEffect(MobEffects.FIRE_RESISTANCE);
            check(fireResistance != null && fireResistance.getDuration() == 600 && fireResistance.getAmplifier() == 0
                            && fixture.profile.mana().grace() == 60 && fixture.profile.mana().sin() == 60,
                    "Shelter must grant six hundred ticks of Fire Resistance for exactly twenty Grace");
        }
        helper.succeed();
    }

    @GameTest(batch = "holycraft_power", template = "empty")
    public static void disabled_mana_has_no_ability_effect_or_cost(GameTestHelper helper) {
        try (Fixture fixture = new Fixture(helper)) {
            HolyCraftServerConfig.ENABLE_MANA.set(false);
            fixture.player.setHealth(8);
            check(PowerManager.use(fixture.player, id("mend")) == 0
                            && PowerManager.use(fixture.player, id("surge")) == 0
                            && PowerManager.kindle(fixture.player) == 0,
                    "Disabled mana accepted an ability or conversion");
            check(fixture.player.getHealth() == 8 && fixture.player.getActiveEffects().isEmpty()
                            && fixture.player.getFoodData().getFoodLevel() == 20,
                    "Disabled mana changed health, effects or food");
            check(fixture.profile.mana().grace() == 80 && fixture.profile.mana().sin() == 60
                            && fixture.profile.mana().nextUse() == 0,
                    "Disabled mana changed resources or cooldown");
            HolyCraftServerConfig.ENABLE_MANA.set(true);
            FakePlayer fake = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "PowerFake"));
            check(!PowerManager.available(fake), "Production FakePlayer guard must remain active");
        }
        helper.succeed();
    }

    private static void bless(ServerPlayer player, ItemStack stack) {
        BlessingRecord.write(stack, new BlessingRecord(1, id("blessing_of_objects"), "test", player.getUUID(),
                player.getGameProfile().getName(), player.server.overworld().getGameTime(), player.level().dimension().location().toString()));
    }
}
