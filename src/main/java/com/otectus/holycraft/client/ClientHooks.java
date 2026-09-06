package com.otectus.holycraft.client;

import com.otectus.holycraft.client.screen.MassScreen;
import com.otectus.holycraft.client.screen.PrayerScreen;
import com.otectus.holycraft.client.screen.RosaryScreen;
import net.minecraft.client.Minecraft;

import javax.annotation.Nullable;

/** Entry points into client-only code, referenced from common code via DistExecutor. */
public final class ClientHooks {

    public static void openPrayerScreen() {
        openPrayerScreen(null);
    }

    /**
     * What the prayer book key opens. A player taking part in a celebration is given the
     * celebration back; anybody else is given the book.
     */
    public static void openLiturgyScreen() {
        Minecraft minecraft = Minecraft.getInstance();
        if (ClientMassState.isActive() && minecraft.level != null && minecraft.screen == null) {
            minecraft.setScreen(new MassScreen());
            return;
        }
        openPrayerScreen(null);
    }

    /** Opens the prayer book with {@code category} preselected; null selects the first. */
    public static void openPrayerScreen(@Nullable String category) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null && minecraft.screen == null) {
            minecraft.setScreen(new PrayerScreen(category));
        }
    }

    /** Opens the rosary itself; used when a rosary session becomes active. */
    public static void openRosaryScreen() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null) {
            minecraft.setScreen(new RosaryScreen());
        }
    }

    private ClientHooks() {
    }
}
