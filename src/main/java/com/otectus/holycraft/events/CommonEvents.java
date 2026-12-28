package com.otectus.holycraft.events;

import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.church.ChurchRegistry;
import com.otectus.holycraft.church.ChurchTags;
import com.otectus.holycraft.command.HolyCraftCommands;
import com.otectus.holycraft.faith.charity.CharityActions;
import com.otectus.holycraft.faith.effect.EffectProfiles;
import com.otectus.holycraft.faith.player.FaithCapabilities;
import com.otectus.holycraft.faith.player.FaithProfileProvider;
import com.otectus.holycraft.faith.prayer.PrayerSessionManager;
import com.otectus.holycraft.faith.rite.RiteCancelReason;
import com.otectus.holycraft.faith.rite.RiteSessionManager;
import com.otectus.holycraft.faith.rosary.RosarySessionManager;
import com.otectus.holycraft.faith.scripture.ScriptureCanon;
import com.otectus.holycraft.faith.scripture.ScriptureEndReason;
import com.otectus.holycraft.faith.scripture.ScriptureSessionManager;
import com.otectus.holycraft.liturgy.mass.MassCancelReason;
import com.otectus.holycraft.liturgy.mass.MassSessionManager;
import com.otectus.holycraft.network.HolyCraftNetwork;
import com.otectus.holycraft.network.s2c.S2CFaithProfileSync;
import com.otectus.holycraft.registry.ModDataRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

@Mod.EventBusSubscriber(modid = HolyCraft.MOD_ID)
public final class CommonEvents {

    @SubscribeEvent
    public static void onAttachCapabilities(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player) {
            FaithProfileProvider provider = new FaithProfileProvider();
            event.addCapability(FaithProfileProvider.ID, provider);
            event.addListener(provider::invalidate);
        }
    }

    /**
     * Death does not lose the player's place in a rosary: the session is written into the
     * bookmark here, before the profile is copied onto the respawned player.
     */
    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PrayerSessionManager.cancel(player);
            RosarySessionManager.suspend(player);
            RiteSessionManager.cancelFor(player.getUUID(), RiteCancelReason.PARTICIPANT_DIED);
            MassSessionManager.leaveOrCancelFor(player.getUUID(), MassCancelReason.CELEBRANT_DIED);
            ScriptureSessionManager.end(player, ScriptureEndReason.DIED);
        }
    }

    /** A blow interrupts reading; the ribbon keeps the place. */
    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getAmount() > 0.0F
                && ScriptureSessionManager.hasSession(player.getUUID())) {
            ScriptureSessionManager.end(player, ScriptureEndReason.HURT);
        }
    }

    /** Faith profiles survive death: copy capability data to the respawned player. */
    @SubscribeEvent
    public static void onPlayerClone(PlayerEvent.Clone event) {
        event.getOriginal().reviveCaps();
        event.getOriginal().getCapability(FaithCapabilities.FAITH_PROFILE).ifPresent(oldProfile ->
                event.getEntity().getCapability(FaithCapabilities.FAITH_PROFILE).ifPresent(newProfile ->
                        newProfile.copyFrom(oldProfile)));
        event.getOriginal().invalidateCaps();
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        syncProfile(event.getEntity());
    }

    @SubscribeEvent
    public static void onPlayerRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PrayerSessionManager.discard(player.getUUID());
            RiteSessionManager.cancelFor(player.getUUID(), RiteCancelReason.PARTICIPANT_DIED);
            MassSessionManager.leaveOrCancelFor(player.getUUID(), MassCancelReason.CELEBRANT_DIED);
        }
        syncProfile(event.getEntity());
    }

    @SubscribeEvent
    public static void onPlayerChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            PrayerSessionManager.cancel(player);
            RosarySessionManager.suspend(player);
            ScriptureSessionManager.end(player, ScriptureEndReason.DIMENSION);
        }
        RiteSessionManager.cancelFor(event.getEntity().getUUID(), RiteCancelReason.DIMENSION_CHANGED);
        MassSessionManager.leaveOrCancelFor(event.getEntity().getUUID(), MassCancelReason.CELEBRANT_LEFT);
        syncProfile(event.getEntity());
    }

    /**
     * In-progress prayer sessions are transient and discarded on logout. A rosary is the
     * exception: it is suspended into the bookmark so it can be resumed on the next login.
     */
    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        PrayerSessionManager.discard(event.getEntity().getUUID());
        RiteSessionManager.cancelFor(event.getEntity().getUUID(), RiteCancelReason.PARTICIPANT_LEFT);
        MassSessionManager.leaveOrCancelFor(event.getEntity().getUUID(), MassCancelReason.CELEBRANT_LEFT);
        if (event.getEntity() instanceof ServerPlayer player) {
            RosarySessionManager.suspend(player);
            ScriptureSessionManager.end(player, ScriptureEndReason.LEFT);
        }
        EffectProfiles.clearPlayer(event.getEntity().getUUID());
        CharityActions.clearPlayer(event.getEntity().getUUID());
    }

    /**
     * The bed and the crucifix as fixtures of a rite. Both are places a right-click already
     * means something else entirely, so a minister in a rite is taken to be anointing or
     * hearing a confession rather than going to sleep; outside a rite, the block is offered
     * as the place of whatever rite the player is holding the matter for, and an empty hand
     * finds the bed exactly as it was. Altars keep their own hook
     * ({@code AltarInteractionHook}) and are passed over here.
     */
    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        BlockState state = event.getLevel().getBlockState(event.getPos());
        if ((!state.is(ChurchTags.ANOINTING_PLACES) && !state.is(ChurchTags.CONFESSION_PLACES))
                || state.is(ChurchTags.ALTARS)) {
            return;
        }
        if (!RiteSessionManager.hasSession(player.getUUID())) {
            // Nobody is put into a rite by a machine, and an offer that finds no rite leaves
            // the click alone so that the bed still sleeps.
            if (player instanceof FakePlayer || !RiteSessionManager.offerAt(player, event.getPos())) {
                return;
            }
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.CONSUME);
            return;
        }

        RiteSessionManager.ActResult result = RiteSessionManager.useFixture(player, event.getPos());
        if (!result.accepted() && !result.messageKey().isEmpty()) {
            player.displayClientMessage(Component.translatable(result.messageKey()), true);
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.CONSUME);
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.getServer().getTickCount() % 200 == 0) {
            long now = event.getServer().overworld().getGameTime();
            PrayerSessionManager.sweepIdleSessions(now);
            RiteSessionManager.sweepIdleSessions(now);
            MassSessionManager.sweep(now);
            RosarySessionManager.suspendIdleSessions(now, event.getServer().getPlayerList().getPlayers());
            ScriptureSessionManager.sweepIdle(now, event.getServer().getPlayerList().getPlayers());
            // Church geometry is never scanned per tick: at most one flagged site is measured here.
            ChurchRegistry.sweepOne(event.getServer());
        }
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        HolyCraftCommands.register(event.getDispatcher());
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        event.getServer().registryAccess().registry(ModDataRegistries.PRAYERS).ifPresentOrElse(registry -> {
            HolyCraft.LOGGER.info("Loaded {} prayer definition(s): {}", registry.size(),
                    registry.keySet().stream().map(Object::toString).sorted().toList());
            if (registry.size() == 0) {
                HolyCraft.LOGGER.warn("No prayer definitions loaded. The built-in datapack should provide at least three.");
            }
        }, () -> HolyCraft.LOGGER.error("Prayer datapack registry is missing entirely; data loading failed."));

        event.getServer().registryAccess().registry(ModDataRegistries.ROSARIES).ifPresentOrElse(registry ->
                HolyCraft.LOGGER.info("Loaded {} mystery set(s): {}", registry.size(),
                        registry.keySet().stream().map(Object::toString).sorted().toList()),
                () -> HolyCraft.LOGGER.error("Rosary datapack registry is missing entirely; data loading failed."));

        // A book whose effect is not registered still records reading progress; it just earns no effect.
        ScriptureCanon canon = ScriptureCanon.of(event.getServer().registryAccess());
        HolyCraft.LOGGER.info("Loaded {} book(s) of Scripture.", canon.books().size());
        canon.problems().forEach(problem -> HolyCraft.LOGGER.warn("Scripture registry: {}", problem));
        canon.readingEffectIds().stream().filter(id -> !ForgeRegistries.MOB_EFFECTS.containsKey(id)).sorted()
                .forEach(id -> HolyCraft.LOGGER.warn("Scripture reading effect {} is not a registered mob effect; "
                        + "books naming it record progress but grant no effect.", id));
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        RosarySessionManager.suspendAll(event.getServer().getPlayerList().getPlayers());
        RosarySessionManager.clearAll();
        ScriptureSessionManager.clearAll();
        PrayerSessionManager.clearAll();
        RiteSessionManager.clearAll();
        MassSessionManager.clearAll();
        EffectProfiles.clearAll();
        CharityActions.clearAll();
    }

    /** Save rosary bookmarks before the server saves player data, not after shutdown. */
    @SubscribeEvent
    public static void onServerStopping(net.minecraftforge.event.server.ServerStoppingEvent event) {
        RosarySessionManager.suspendAll(event.getServer().getPlayerList().getPlayers());
        ScriptureSessionManager.endAll(event.getServer().getPlayerList().getPlayers(), ScriptureEndReason.UNAVAILABLE);
    }

    /** Tags can change eligibility during /reload; pending participation must be renewed. */
    @SubscribeEvent
    public static void onDatapackSync(net.minecraftforge.event.OnDatapackSyncEvent event) {
        if (event.getPlayer() != null) return;
        endParticipationForReload(event.getPlayerList().getPlayers());
    }

    /** What a global reload interrupts, for each of these players. */
    public static void endParticipationForReload(Iterable<ServerPlayer> players) {
        for (ServerPlayer player : players) {
            PrayerSessionManager.cancel(player);
            RosarySessionManager.suspend(player);
            ScriptureSessionManager.end(player, ScriptureEndReason.RELOAD);
            RiteSessionManager.cancelFor(player.getUUID(), RiteCancelReason.CANCELLED_BY_PARTICIPANT);
            MassSessionManager.leaveOrCancelFor(player.getUUID(), MassCancelReason.CELEBRANT_LEFT);
        }
    }

    private static void syncProfile(Player player) {
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.getCapability(FaithCapabilities.FAITH_PROFILE).ifPresent(profile ->
                    HolyCraftNetwork.sendToPlayer(S2CFaithProfileSync.of(profile), serverPlayer));
        }
    }

    private CommonEvents() {
    }
}
