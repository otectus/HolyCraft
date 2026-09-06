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

    /** Sneak-using an edible item on another player hands one of it over. */
    @SubscribeEvent
    public static void onShareFood(PlayerInteractEvent.EntityInteract event) {
        if (event.getHand() != InteractionHand.MAIN_HAND || event.getLevel().isClientSide) {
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
        ItemStack held = event.getItemStack();
        if (held.isEmpty() || !held.isEdible()) {
            return;
        }

        ItemStack given = held.split(1);
        if (!recipient.getInventory().add(given)) {
            // A full inventory does not cancel the gift; it lands at the recipient's feet.
            recipient.drop(given, false);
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
        if (event.getHand() != InteractionHand.MAIN_HAND || event.getLevel().isClientSide) {
            return;
        }
        if (!(event.getEntity() instanceof ServerPlayer actor)
                || !(event.getTarget() instanceof ZombieVillager afflicted)) {
            return;
        }
        if (!afflicted.hasEffect(MobEffects.WEAKNESS) || afflicted.isConverting()) {
            return;
        }
        if (!event.getItemStack().is(Items.GOLDEN_APPLE)) {
            return;
        }

        CharityActions.record(actor, CharityActionIds.TEND_THE_AFFLICTED, afflicted);
    }

    private CharityDetectors() {
    }
}
