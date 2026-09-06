package com.otectus.holycraft.faith.sacramental.blessing;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.entity.player.PlayerEvent;

/**
 * Posted on the FORGE bus after a rite has been completed and the provenance stamped.
 * Purely informational: the blessing has already happened, and cancelling is not offered.
 */
public class ObjectBlessedEvent extends PlayerEvent {
    private final ResourceLocation riteId;
    private final ItemStack stack;

    public ObjectBlessedEvent(Player player, ResourceLocation riteId, ItemStack stack) {
        super(player);
        this.riteId = riteId;
        this.stack = stack;
    }

    public ResourceLocation riteId() {
        return this.riteId;
    }

    /** The blessed stack itself, as it sits in the player's hand. */
    public ItemStack stack() {
        return this.stack;
    }
}
