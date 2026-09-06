package com.otectus.holycraft.faith.rosary;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;

/**
 * Fired on the server event bus after a player finishes every bead of a mystery set and
 * the completion has been recorded in their FaithProfile.
 */
public class RosaryCompletedEvent extends PlayerEvent {
    private final ResourceLocation mysterySetId;

    public RosaryCompletedEvent(ServerPlayer player, ResourceLocation mysterySetId) {
        super(player);
        this.mysterySetId = mysterySetId;
    }

    public ResourceLocation getMysterySetId() {
        return this.mysterySetId;
    }
}
