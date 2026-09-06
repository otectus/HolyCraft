package com.otectus.holycraft.faith.sacramental.blessing;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/**
 * What a prayer session needs to remember when it is being prayed as a rite: which rite,
 * which hand held the object, and a snapshot of that object taken at the start. The snapshot
 * is only used to check that the same thing is still being held at the end.
 */
public record BlessingContext(ResourceLocation riteId, InteractionHand hand, ItemStack snapshot) {
}
