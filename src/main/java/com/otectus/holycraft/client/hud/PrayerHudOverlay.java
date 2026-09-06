package com.otectus.holycraft.client.hud;

import com.otectus.holycraft.client.ClientMassState;
import com.otectus.holycraft.client.ClientPrayerState;
import com.otectus.holycraft.client.ClientRosaryState;
import com.otectus.holycraft.config.HolyCraftClientConfig;
import com.otectus.holycraft.network.s2c.S2CMassSessionSync;
import com.otectus.holycraft.registry.ModDataRegistries;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

/** Small optional HUD line shown while a prayer or a rosary is in progress. */
public class PrayerHudOverlay implements IGuiOverlay {

    /** How wide a HUD line may be drawn before it is cut. */
    private static final int HUD_LINE_MAX_WIDTH = 220;
    /** The colour the Mass screen marks the step this player is the one to take. */
    private static final int MASS_YOUR_STEP = 0xFFD700;

    @Override
    public void render(ForgeGui gui, GuiGraphics guiGraphics, float partialTick, int screenWidth, int screenHeight) {
        if (!HolyCraftClientConfig.SHOW_PRAYER_HUD.get()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.options.hideGui) {
            return;
        }

        if (minecraft.screen == null && ClientMassState.isActive()) {
            renderMassLine(guiGraphics, minecraft);
            return;
        }
        if (ClientRosaryState.active()) {
            renderRosaryLine(guiGraphics, minecraft);
            return;
        }
        if (!ClientPrayerState.sessionActive()) {
            return;
        }

        Component title = minecraft.level.registryAccess().registry(ModDataRegistries.PRAYERS)
                .map(registry -> registry.get(ClientPrayerState.sessionPrayerId()))
                .map(definition -> (Component) Component.translatable(definition.titleKey()))
                .orElse(Component.literal("?"));

        Component line = Component.translatable("holycraft.hud.prayer",
                title, ClientPrayerState.stepIndex() + 1, ClientPrayerState.totalSteps());
        guiGraphics.drawString(minecraft.font, line, 4, 4, 0xFFFFFF, true);
    }

    /**
     * Where the celebration stands, in one line: the part it has reached and what is being
     * asked. A step this player is the one to take is drawn in the colour the screen uses
     * for it, and is still named in words either way.
     */
    private static void renderMassLine(GuiGraphics guiGraphics, Minecraft minecraft) {
        S2CMassSessionSync state = ClientMassState.current();
        if (state == null) {
            return;
        }

        Component prompt = state.promptKey().isEmpty()
                ? Component.translatable("holycraft.screen.mass.waiting")
                : Component.translatable(state.promptKey());
        Component line = Component.translatable("holycraft.hud.mass",
                Component.translatable(state.phase().titleKey()), prompt);

        // The line is one line: anything longer than the pane is cut rather than wrapped.
        FormattedCharSequence clipped = Language.getInstance()
                .getVisualOrder(minecraft.font.substrByWidth(line, HUD_LINE_MAX_WIDTH));
        guiGraphics.drawString(minecraft.font, clipped, 4, 4,
                state.myStep() ? MASS_YOUR_STEP : 0xFFFFFF, true);
    }

    /**
     * Where the rosary stands, in one line: what is being prayed, its place in a repeated
     * run, and which decade. Deliberately no prayer body — the HUD has nowhere to put the
     * Creed, and the screen is where the words are read.
     */
    private static void renderRosaryLine(GuiGraphics guiGraphics, Minecraft minecraft) {
        Component title = minecraft.level.registryAccess().registry(ModDataRegistries.ROSARIES)
                .map(registry -> registry.get(ClientRosaryState.mysterySetId()))
                .map(definition -> (Component) Component.translatable(definition.titleKey()))
                .orElse(Component.literal("?"));

        Component prayer = Component.translatable(ClientRosaryState.prayerType().displayKey());
        Component named = ClientRosaryState.ordinalOf() > 0
                ? Component.translatable("rosary.holycraft.bead.ordinal", prayer,
                        ClientRosaryState.ordinal(), ClientRosaryState.ordinalOf())
                : prayer;

        int position = ClientRosaryState.indexInSegment() + 1;
        int length = ClientRosaryState.segmentLength();
        Component place = switch (ClientRosaryState.segment()) {
            case OPENING -> Component.translatable("holycraft.screen.rosary.position.opening", position, length);
            case MYSTERY -> Component.translatable("holycraft.screen.rosary.position.decade",
                    ClientRosaryState.decadeIndex() + 1, position, length);
            case CLOSING -> Component.translatable("holycraft.screen.rosary.position.closing", position, length);
        };

        Component line = Component.translatable("holycraft.hud.rosary", title, named, place,
                ClientRosaryState.beadIndex() + 1, ClientRosaryState.totalBeads());

        // One line: anything wider than the pane is cut rather than wrapped.
        FormattedCharSequence clipped = Language.getInstance()
                .getVisualOrder(minecraft.font.substrByWidth(line, HUD_LINE_MAX_WIDTH));
        guiGraphics.drawString(minecraft.font, clipped, 4, 4, 0xFFFFFF, true);
    }
}
