package com.otectus.holycraft.client.screen;

import com.otectus.holycraft.client.ClientPrayerState;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Owner-only summary; using a power remains an explicit server-validated command. */
public final class PowerScreen extends Screen {
    private final Screen parent;
    private final ReadingPane pane = new ReadingPane();

    public PowerScreen(Screen parent) {
        super(Component.translatable("holycraft.screen.power.title"));
        this.parent = parent;
    }
    @Override protected void init() {
        addRenderableWidget(Button.builder(Component.translatable("gui.back"), b -> onClose())
                .bounds(width / 2 - 60, height - 28, 120, 20).build());
    }
    private Component body() {
        return Component.translatable("holycraft.screen.power.resources", ClientPrayerState.grace(),
                        ClientPrayerState.sin(), ClientPrayerState.manaCapacity())
                .append("\n\n").append(Component.translatable("holycraft.screen.power.fiction"))
                .append("\n\n").append(Component.translatable(ClientPrayerState.manaEnabled()
                        ? "holycraft.screen.power.guide" : "holycraft.screen.power.disabled"));
    }
    @Override public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        graphics.drawCenteredString(font, title, width / 2, 14, 0xFFFFFF);
        pane.draw(graphics, font, body(), 20, 36, width - 40, height - 74);
        super.render(graphics, mouseX, mouseY, partialTick);
    }
    @Override public Component getNarrationMessage() { return title.copy().append(". ").append(body()); }
    @Override public boolean mouseScrolled(double x, double y, double delta) { return pane.scroll(delta) || super.mouseScrolled(x, y, delta); }
    @Override public boolean keyPressed(int key, int scan, int modifiers) { return pane.key(key) || super.keyPressed(key, scan, modifiers); }
    @Override public void onClose() { minecraft.setScreen(parent); }
    @Override public boolean isPauseScreen() { return false; }
}
