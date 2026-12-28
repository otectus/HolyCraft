package com.otectus.holycraft.client.screen;

import com.otectus.holycraft.HolyCraft;
import com.otectus.holycraft.client.ClientPrayerState;
import com.otectus.holycraft.config.HolyCraftClientConfig;
import com.otectus.holycraft.faith.sacrament.SacramentRecord;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * What a player was given: the record of their Baptism as the server has already synced it.
 * The screen reads that record and nothing else — it asks the server for nothing, and it
 * says plainly, in its own footer, that what it shows is a represented rite in a game.
 *
 * <p>A profile with no such record says so in a sentence rather than showing an empty page.</p>
 */
public class BaptismCertificateScreen extends Screen {

    /** Colour of the box drawn around the focused widget; focus is never colour-only. */
    private static final int FOCUS_OUTLINE = 0xFFFFD700;

    /** How much of a church site's id is shown; the whole of it tells a reader nothing more. */
    private static final int SITE_ID_PREFIX_LENGTH = 8;

    /** Ticks in a Minecraft day, which is what "game day" on the certificate counts. */
    private static final long TICKS_PER_DAY = 24000L;

    private static final ResourceLocation BAPTISM = new ResourceLocation(HolyCraft.MOD_ID, "baptism");

    @Nullable
    private SacramentRecord record;
    private final ReadingPane readingPane = new ReadingPane();

    public BaptismCertificateScreen() {
        super(Component.translatable("holycraft.screen.certificate.title"));
        this.record = ClientPrayerState.sacramentRecords().get(BAPTISM);
    }

    @Override
    protected void init() {
        Button closeButton = Button.builder(Component.translatable("holycraft.screen.certificate.close"),
                        b -> this.onClose())
                .bounds(this.width / 2 - 74, this.height - 28, 148, 20)
                .build();
        this.addRenderableWidget(closeButton);
        this.setInitialFocus(closeButton);
    }

    /**
     * The certificate as sentences. Everything the screen shows is in this list, so what is
     * read aloud and what is drawn can never drift apart.
     */
    private List<Component> lines() {
        this.record = ClientPrayerState.sacramentRecords().get(BAPTISM);
        List<Component> lines = new ArrayList<>();
        if (this.record == null) {
            lines.add(Component.translatable("holycraft.screen.certificate.no_record"));
            return lines;
        }

        Component unknown = Component.translatable("holycraft.screen.certificate.unknown");
        Component candidate = this.minecraft != null && this.minecraft.player != null
                ? this.minecraft.player.getName()
                : unknown;
        lines.add(Component.translatable("holycraft.screen.certificate.candidate", candidate));
        lines.add(Component.translatable("holycraft.screen.certificate.minister",
                this.record.ministerName() == null
                        ? unknown
                        : Component.literal(this.record.ministerName())));
        lines.add(Component.translatable("holycraft.screen.certificate.authority",
                Component.literal(this.record.authority())));

        Component sponsors = this.record.sponsorNames().isEmpty()
                ? Component.translatable("holycraft.screen.certificate.none")
                : Component.literal(String.join(", ", this.record.sponsorNames()));
        lines.add(Component.translatable("holycraft.screen.certificate.sponsors", sponsors));

        Component site = this.record.churchSiteId() == null
                ? Component.translatable("holycraft.screen.certificate.none")
                : Component.literal(this.record.churchSiteId().toString().substring(0, SITE_ID_PREFIX_LENGTH));
        lines.add(Component.translatable("holycraft.screen.certificate.church", site));

        lines.add(Component.translatable("holycraft.screen.certificate.day",
                this.record.gameTime() / TICKS_PER_DAY));
        lines.add(Component.translatable("holycraft.screen.certificate.dimension",
                Component.literal(this.record.dimension())));
        lines.add(Component.translatable("holycraft.screen.certificate.disclaimer"));
        return lines;
    }

    @Override
    public Component getNarrationMessage() {
        var narration = Component.empty().append(this.title);
        for (Component line : this.lines()) {
            narration.append(". ").append(line);
        }
        return narration;
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        // A certificate is a page: nothing on it moves, so there is nothing for
        // REDUCED_SCREEN_MOTION to reduce.
        this.renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        this.renderFocusOutline(guiGraphics);

        guiGraphics.drawCenteredString(this.font, this.title, this.width / 2, 16, 0xFFFFFF);

        var body = Component.empty();
        for (Component line : this.lines()) body.append(line).append("\n\n");
        this.readingPane.draw(guiGraphics, this.font, body, 20, 40, this.width - 40, this.height - 80);

    }

    /**
     * Vanilla marks the focused widget by shifting its text colour, which is no help to a
     * reader who cannot see that shift. The focused control also gets a box drawn round it.
     */
    private void renderFocusOutline(GuiGraphics guiGraphics) {
        if (this.getFocused() instanceof AbstractWidget widget && widget.isFocused() && widget.visible) {
            guiGraphics.renderOutline(widget.getX() - 1, widget.getY() - 1,
                    widget.getWidth() + 2, widget.getHeight() + 2, FOCUS_OUTLINE);
        }
    }

    @Override public boolean mouseScrolled(double x, double y, double delta) {
        return this.readingPane.scroll(delta) || super.mouseScrolled(x, y, delta);
    }
    @Override public boolean keyPressed(int key, int scan, int modifiers) {
        return this.readingPane.key(key) || super.keyPressed(key, scan, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
