package com.otectus.holycraft.faith.charity;

import com.otectus.holycraft.HolyCraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * The charitable actions the game can honestly observe. The corporal works of mercy are
 * mostly not detectable in vanilla Minecraft — feeding the hungry and tending the sick
 * are, and nothing else here is pretended to be. See THEOLOGICAL_DESIGN.md.
 */
public final class CharityActionIds {
    /** Handing food to another player. */
    public static final ResourceLocation SHARE_FOOD = new ResourceLocation(HolyCraft.MOD_ID, "share_food");
    /** Beginning the cure of a weakened zombie villager. */
    public static final ResourceLocation TEND_THE_AFFLICTED = new ResourceLocation(HolyCraft.MOD_ID, "tend_the_afflicted");

    /**
     * Display name for an action. Built-in actions have a translation key; an action id
     * from somewhere else is shown as itself rather than as a missing key.
     */
    public static Component displayName(ResourceLocation actionId) {
        return HolyCraft.MOD_ID.equals(actionId.getNamespace())
                ? Component.translatable("holycraft.charity." + actionId.getPath())
                : Component.literal(actionId.toString());
    }

    private CharityActionIds() {
    }
}
