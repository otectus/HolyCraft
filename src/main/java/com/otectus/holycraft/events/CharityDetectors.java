package com.otectus.holycraft.events;

import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.faith.charity.CharityActionIds;
import com.otectus.holycraft.faith.charity.CharityActions;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.monster.ZombieVillager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * The two charitable actions vanilla actually lets us observe. Both are server side and
 * main hand only, so nothing is counted twice and nothing is guessed at: an action that
 * cannot be seen is not invented here.
 */
@Mod.EventBusSubscriber(modid = HolyCraft.MOD_ID)
public final class CharityDetectors {
    private static final java.util.Map<java.util.UUID, CureObservation> PENDING_CURES = new java.util.HashMap<>();
    private record CureObservation(ZombieVillager target, java.util.Map<java.util.UUID, ServerPlayer> actors) {}

    /** Sneak-using an edible item on another player hands one of it over. */
    @SubscribeEvent
    public static void onShareFood(PlayerInteractEvent.EntityInteract event) {
        if (event.isCanceled() || event.getHand() != InteractionHand.MAIN_HAND || event.getLevel().isClientSide) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer actor)
                || !(event.getTarget() instanceof ServerPlayer recipient)
                || actor == recipient) {
            return;
        }
        if (!actor.isShiftKeyDown()) {
            return;
        }
        if (!actor.isAlive() || actor.isSpectator() || !recipient.isAlive() || recipient.isSpectator()
                || actor.level() != recipient.level() || actor.distanceToSqr(recipient) > 36) return;
        ItemStack held = event.getItemStack();
        if (held.isEmpty() || !held.isEdible()) {
            return;
        }
        if (!recipient.isShiftKeyDown()) {
            actor.displayClientMessage(net.minecraft.network.chat.Component.translatable("holycraft.charity.consent"), true);
            return;
        }

        ItemStack given = held.split(1);
        if (!recipient.getInventory().add(given)) {
            // One item either fits or remains in given. Return the remainder before recording anything.
            held.grow(given.getCount());
            actor.displayClientMessage(net.minecraft.network.chat.Component.translatable("holycraft.charity.full"), true);
            event.setCancellationResult(InteractionResult.FAIL);
            event.setCanceled(true);
            return;
        }
        recipient.level().playSound(null, recipient.getX(), recipient.getY(), recipient.getZ(),
                SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.6F, 1.0F);

        CharityActions.record(actor, CharityActionIds.SHARE_FOOD, recipient);
        event.setCancellationResult(InteractionResult.SUCCESS);
        event.setCanceled(true);
    }

    /**
     * A golden apple offered to a weakened zombie villager. Nothing is cancelled or
     * consumed here: vanilla's own interaction performs the cure, and this only notices.
     */
    @SubscribeEvent
    public static void onTendTheAfflicted(PlayerInteractEvent.EntityInteract event) {
        if (event.isCanceled() || event.getHand() != InteractionHand.MAIN_HAND || event.getLevel().isClientSide) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer actor)
                || !(event.getTarget() instanceof ZombieVillager afflicted)) {
            return;
        }
        if (!actor.isAlive() || actor.isSpectator() || actor.hasDisconnected()
                || actor.level() != afflicted.level() || actor.distanceToSqr(afflicted) > 36) {
            return;
        }
        if (!afflicted.hasEffect(MobEffects.WEAKNESS) || afflicted.isConverting()) {
            return;
        }
        if (!event.getItemStack().is(Items.GOLDEN_APPLE)) {
            return;
        }

        // More than one intent can arrive before vanilla starts converting. Keep each
        // potential actor until vanilla's own conversion attribution settles the result.
        PENDING_CURES.computeIfAbsent(afflicted.getUUID(),
                id -> new CureObservation(afflicted, new java.util.HashMap<>()))
                .actors().put(actor.getUUID(), actor);
    }

    /** Observe vanilla's completed interaction, not the pre-interaction intent event. */
    @SubscribeEvent
    public static void verifyCures(net.minecraftforge.event.TickEvent.ServerTickEvent event) {
        if (event.phase != net.minecraftforge.event.TickEvent.Phase.END) return;
        var observations = java.util.List.copyOf(PENDING_CURES.values());
        PENDING_CURES.clear();
        for (var observation : observations) {
            if (!observation.target().isAlive() || !observation.target().isConverting()) continue;
            // Minecraft 1.20.1 keeps conversionStarter private and exposes it in the
            // entity's additional save data as ConversionPlayer. This temporary tag is
            // discarded immediately; it is never persisted or logged by HolyCraft.
            net.minecraft.nbt.CompoundTag conversion = new net.minecraft.nbt.CompoundTag();
            observation.target().addAdditionalSaveData(conversion);
            if (!conversion.hasUUID("ConversionPlayer")) continue;
            ServerPlayer actor = observation.actors().get(conversion.getUUID("ConversionPlayer"));
            if (actor != null && actor.isAlive() && !actor.isSpectator() && !actor.hasDisconnected()
                    && actor.level() == observation.target().level()) {
                CharityActions.record(actor, CharityActionIds.TEND_THE_AFFLICTED, observation.target());
            }
        }
    }

    @SubscribeEvent
    public static void clearPending(net.minecraftforge.event.server.ServerStoppedEvent event) { PENDING_CURES.clear(); }

    private CharityDetectors() {
    }
}
