package com.otectus.holycraft.client;

import com.otectus.holycraft.client.screen.MassScreen;
import com.otectus.holycraft.client.screen.PrayerScreen;
import com.otectus.holycraft.client.screen.RosaryScreen;
import com.otectus.holycraft.client.screen.RiteScreen;
import com.otectus.holycraft.client.screen.ScriptureContentsScreen;
import com.otectus.holycraft.client.screen.ScriptureScreen;
import com.otectus.holycraft.faith.sacramental.HolyBibleItem;
import com.otectus.holycraft.faith.scripture.ScriptureCanon;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;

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
        if (minecraft.level == null || minecraft.screen != null) return;
        if (ClientRiteState.lastSession() != null && ClientRiteState.lastSession().active()) {
            minecraft.setScreen(new RiteScreen());
            return;
        }
        if (ClientRosaryState.active()) {
            minecraft.setScreen(new RosaryScreen());
            return;
        }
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

    /**
     * Opens the Bible held in {@code hand}: at its ribbon when it has one in a chapter the
     * registry still knows, otherwise at the table of contents.
     */
    public static void openScriptureScreen(InteractionHand hand) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null || minecraft.screen != null) return;
        ScriptureCanon canon = ScriptureCanon.of(minecraft.level.registryAccess());
        HolyBibleItem.ribbon(minecraft.player.getItemInHand(hand))
                .filter(ribbon -> canon.hasChapter(ribbon.book(), ribbon.chapter()))
                .ifPresentOrElse(
                        ribbon -> minecraft.setScreen(new ScriptureScreen(hand, ribbon.book(), ribbon.chapter(), ribbon.verse())),
                        () -> minecraft.setScreen(new ScriptureContentsScreen(hand)));
    }

    private ClientHooks() {
    }
}
