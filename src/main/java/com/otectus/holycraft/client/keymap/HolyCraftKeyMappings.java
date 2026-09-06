package com.otectus.holycraft.client.keymap;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public final class HolyCraftKeyMappings {
    public static final String CATEGORY = "key.categories.holycraft";

    public static final KeyMapping OPEN_PRAYER_BOOK = new KeyMapping(
            "key.holycraft.open_prayer_book",
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_P,
            CATEGORY);

    private HolyCraftKeyMappings() {
    }
}
