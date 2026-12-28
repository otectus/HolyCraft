package com.otectus.holycraft.faith.charity;

import com.otectus.holycraft.HolyCraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/**
 * The charitable actions the game can honestly observe. The corporal works of mercy are
 * mostly not detectable in vanilla Minecraft — feeding the hungry and tending the sick
 * are, and nothing else here is pretended to be. See docs/THEOLOGY.md.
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
        if (HolyCraft.MOD_ID.equals(actionId.getNamespace()) && actionId.getPath().startsWith("reported/"))
            return Component.translatable("holycraft.charity.reported", displayName(new ResourceLocation(
                    HolyCraft.MOD_ID, actionId.getPath().substring("reported/".length()))));
        return actionId.equals(SHARE_FOOD) || actionId.equals(TEND_THE_AFFLICTED)
                ? Component.translatable("holycraft.charity." + actionId.getPath())
                : Component.literal(actionId.toString());
    }

    private CharityActionIds() {
    }
}
