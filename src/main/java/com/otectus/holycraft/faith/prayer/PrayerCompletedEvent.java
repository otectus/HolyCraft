package com.otectus.holycraft.faith.prayer;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;

/**
 * Fired on the server event bus after a player completes all steps of a prayer and the
 * completion has been recorded in their FaithProfile. Other systems (advancements,
 * congregation objectives, future effect profiles) listen to this instead of polling.
 */
public class PrayerCompletedEvent extends PlayerEvent {
    private final ResourceLocation prayerId;

    public PrayerCompletedEvent(ServerPlayer player, ResourceLocation prayerId) {
        super(player);
        this.prayerId = prayerId;
    }

    public ResourceLocation getPrayerId() {
        return this.prayerId;
    }
}
