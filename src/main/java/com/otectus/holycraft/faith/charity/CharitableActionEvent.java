package com.otectus.holycraft.faith.charity;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.Cancelable;

import javax.annotation.Nullable;

/**
 * Posted on the FORGE bus before a charitable action is written to the journal, so a
 * datapack-adjacent mod or an addon may veto the record. Cancelling stops the record
 * only; whatever happened in the world has already happened.
 */
@Cancelable
public class CharitableActionEvent extends PlayerEvent {
    private final ResourceLocation actionId;
    @Nullable
    private final Entity target;

    public CharitableActionEvent(Player player, ResourceLocation actionId, @Nullable Entity target) {
        super(player);
        this.actionId = actionId;
        this.target = target;
    }

    public ResourceLocation actionId() {
        return this.actionId;
    }

    /** Who or what received the action, when there was one; null for datapack-posted actions. */
    @Nullable
    public Entity target() {
        return this.target;
    }
}
