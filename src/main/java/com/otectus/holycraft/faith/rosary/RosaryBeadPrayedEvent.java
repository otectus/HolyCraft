package com.otectus.holycraft.faith.rosary;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;

/**
 * Fired on the server event bus each time a player finishes one bead of a rosary and the
 * session has moved on. The bead carried here is the one just prayed, not the one now in
 * front of the player; {@code beadIndex} is that bead's own place in the sequence.
 */
public class RosaryBeadPrayedEvent extends PlayerEvent {
    private final ResourceLocation mysterySetId;
    private final Bead bead;
    private final int beadIndex;

    public RosaryBeadPrayedEvent(ServerPlayer player, ResourceLocation mysterySetId, Bead bead, int beadIndex) {
        super(player);
        this.mysterySetId = mysterySetId;
        this.bead = bead;
        this.beadIndex = beadIndex;
    }

    public ResourceLocation getMysterySetId() {
        return this.mysterySetId;
    }

    /** The bead that was just prayed. */
    public Bead getBead() {
        return this.bead;
    }

    /** Where that bead sat in the flattened sequence. */
    public int getBeadIndex() {
        return this.beadIndex;
    }
}
