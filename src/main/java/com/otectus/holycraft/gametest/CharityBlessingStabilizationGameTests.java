package com.otectus.holycraft.gametest;

import com.mojang.authlib.GameProfile;
import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.events.CharityDetectors;
import com.otectus.holycraft.faith.charity.CharityActionIds;
import com.otectus.holycraft.faith.charity.CharityActions;
import com.otectus.holycraft.faith.player.FaithCapabilities;
import com.otectus.holycraft.faith.player.FaithProfile;
import com.otectus.holycraft.faith.prayer.PrayerSessionManager;
import com.otectus.holycraft.faith.sacramental.blessing.*;
import com.otectus.holycraft.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import java.util.Optional;
import java.util.UUID;

@GameTestHolder(HolyCraft.MOD_ID)
@PrefixGameTestTemplate(false)
public final class CharityBlessingStabilizationGameTests {
    private static final ResourceLocation WATER_RITE = new ResourceLocation("holycraft", "blessing_of_water");
    private static void check(boolean condition, String message) {
        if (!condition) throw new IllegalStateException(message);
    }
    private static final class StatePlayer extends FakePlayer {
        private boolean spectator;
        private StatePlayer(ServerLevel level) { super(level, new GameProfile(UUID.randomUUID(), "CharityTester")); }
        @Override public boolean isSpectator() { return this.spectator; }
    }
    private static StatePlayer player(GameTestHelper helper) {
        StatePlayer player = new StatePlayer(helper.getLevel());
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        player.moveTo(pos.getX(), pos.getY(), pos.getZ());
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.GOLDEN_APPLE));
        return player;
    }
    private static FaithProfile profile(FakePlayer player) {
        return player.getCapability(FaithCapabilities.FAITH_PROFILE).resolve().orElseThrow();
    }
    private static ZombieVillager afflicted(GameTestHelper helper) {
        ZombieVillager target = EntityType.ZOMBIE_VILLAGER.create(helper.getLevel());
        if (target == null) throw new IllegalStateException("Zombie villager type failed to create");
        BlockPos pos = helper.absolutePos(new BlockPos(1, 1, 1));
        target.moveTo(pos.getX() + 1, pos.getY(), pos.getZ());
        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 1000));
        return target;
    }
    private static void verify(GameTestHelper helper) {
        CharityDetectors.verifyCures(new TickEvent.ServerTickEvent(TickEvent.Phase.END, () -> true, helper.getLevel().getServer()));
    }
    private static int deeds(FakePlayer player) {
        return profile(player).charityJournal().entry(CharityActionIds.TEND_THE_AFFLICTED).count();
    }

    @GameTest(template = "empty")
    public static void cure_credit_follows_vanilla_actor_after_competing_cancelled_intent(GameTestHelper helper) {
        StatePlayer cancelledActor = player(helper);
        StatePlayer actualActor = player(helper);
        ZombieVillager target = afflicted(helper);
        try {
            PlayerInteractEvent.EntityInteract cancelled = new PlayerInteractEvent.EntityInteract(
                    cancelledActor, InteractionHand.MAIN_HAND, target);
            CharityDetectors.onTendTheAfflicted(cancelled);
            // A later-priority mod cancels A, then B performs the real interaction in this tick.
            cancelled.setCanceled(true);
            CharityDetectors.onTendTheAfflicted(new PlayerInteractEvent.EntityInteract(
                    actualActor, InteractionHand.MAIN_HAND, target));
            target.mobInteract(actualActor, InteractionHand.MAIN_HAND);
            verify(helper);
            check(target.isConverting(), "Vanilla cure never began");
            check(deeds(cancelledActor) == 0, "A cancelled earlier interaction stole cure attribution");
            check(deeds(actualActor) == 1, "The actor named by vanilla did not receive credit");
            check(cancelledActor.getMainHandItem().getCount() == 1 && actualActor.getMainHandItem().isEmpty(),
                    "The test must exercise the actor whose apple vanilla consumed");
            verify(helper);
            check(deeds(actualActor) == 1, "Deferred observation was credited more than once");
            helper.succeed();
        } finally {
            verify(helper);
            CharityActions.clearPlayer(cancelledActor.getUUID());
            CharityActions.clearPlayer(actualActor.getUUID());
            target.discard();
        }
    }

    @GameTest(template = "empty")
    public static void cancelled_cure_intent_without_conversion_records_nothing(GameTestHelper helper) {
        StatePlayer actor = player(helper);
        ZombieVillager target = afflicted(helper);
        try {
            PlayerInteractEvent.EntityInteract event = new PlayerInteractEvent.EntityInteract(actor, InteractionHand.MAIN_HAND, target);
            CharityDetectors.onTendTheAfflicted(event);
            event.setCanceled(true);
            verify(helper);
            check(!target.isConverting() && deeds(actor) == 0, "A cancelled intent fabricated a charitable deed");
            check(actor.getMainHandItem().getCount() == 1, "Observation consumed the apple before vanilla");
            helper.succeed();
        } finally {
            verify(helper);
            CharityActions.clearPlayer(actor.getUUID());
            target.discard();
        }
    }

    @GameTest(template = "empty")
    public static void blessings_reject_dead_and_spectator_start_and_completion(GameTestHelper helper) {
        BlessingAuthority previous = BlessingAuthority.current();
        java.util.List<StatePlayer> participants = new java.util.ArrayList<>();
        BlessingAuthority.setCurrent(p -> Optional.of("test"));
        try {
            for (boolean spectator : new boolean[] {false, true}) {
                StatePlayer actor = player(helper);
                participants.add(actor);
                ItemStack vessel = new ItemStack(ModItems.WATER_VESSEL.get());
                actor.setItemInHand(InteractionHand.MAIN_HAND, vessel);
                BlessingContext context = new BlessingContext(WATER_RITE, InteractionHand.MAIN_HAND, vessel.copy());
                if (spectator) actor.spectator = true;
                else actor.setHealth(0);
                check(BlessingManager.startRite(actor, WATER_RITE, InteractionHand.MAIN_HAND) == BlessingManager.StartResult.UNAVAILABLE,
                        "Unavailable player began a blessing");
                BlessingManager.applyOnCompletion(actor, context, helper.getLevel().getGameTime());
                check(!BlessingRecord.isBlessed(vessel), "Unavailable player blessed an item through direct completion");
                check(profile(actor).blessingRecord(WATER_RITE).completions() == 0, "Unavailable player received a blessing record");
                check(!PrayerSessionManager.hasSession(actor.getUUID()), "Rejected blessing retained a prayer session");
            }
            StatePlayer living = player(helper);
            participants.add(living);
            living.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.WATER_VESSEL.get()));
            check(BlessingManager.startRite(living, WATER_RITE, InteractionHand.MAIN_HAND) == BlessingManager.StartResult.STARTED,
                    "Live eligible fake players must remain usable in dedicated-server tests");
            helper.succeed();
        } finally {
            participants.forEach(player -> PrayerSessionManager.discard(player.getUUID()));
            BlessingAuthority.setCurrent(previous);
        }
    }
}
