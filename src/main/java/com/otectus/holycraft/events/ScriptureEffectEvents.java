package com.otectus.holycraft.events;

import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.registry.ModEffects;
import net.minecraftforge.event.entity.player.PlayerXpEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Fellowship's experience bonus: an orb picked up while it lasts gives 15 percent more, at least
 * one point. Only the reader's own pickups are touched; nobody nearby is affected.
 */
@Mod.EventBusSubscriber(modid = HolyCraft.MOD_ID)
public final class ScriptureEffectEvents {
    private static final double FELLOWSHIP_BONUS = 0.15D;

    @SubscribeEvent
    public static void onPickupXp(PlayerXpEvent.PickupXp event) {
        if (event.getEntity().level().isClientSide || !event.getEntity().hasEffect(ModEffects.FELLOWSHIP.get())) return;
        int value = event.getOrb().getValue();
        if (value > 0) event.getEntity().giveExperiencePoints(Math.max(1, (int) Math.round(value * FELLOWSHIP_BONUS)));
    }

    private ScriptureEffectEvents() {
    }
}
