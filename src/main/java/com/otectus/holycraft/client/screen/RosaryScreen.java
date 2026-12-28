package com.otectus.holycraft.client.screen;

import com.otectus.holycraft.client.ClientRosaryState;
import com.otectus.holycraft.config.ClientConfigAccess;
import com.otectus.holycraft.config.HolyCraftClientConfig;
import com.otectus.holycraft.faith.prayer.PrayerDefinition;
import com.otectus.holycraft.faith.rosary.Bead;
import com.otectus.holycraft.faith.rosary.BeadSequence;
import com.otectus.holycraft.faith.rosary.RosaryDefinition;
import com.otectus.holycraft.network.HolyCraftNetwork;
import com.otectus.holycraft.network.c2s.C2SRosaryAdvance;
import com.otectus.holycraft.network.c2s.C2SRosaryPause;
import com.otectus.holycraft.registry.ModDataRegistries;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

import javax.annotation.Nullable;
import java.util.List;

/**
 * The rosary itself: one bead at a time, with the place kept server-side. The bead graph
 * is decorative — every state it shows is also stated in words above it, and the graph is
 * replaced entirely by that text under {@code rosary_text_mode}.
 *
 * <p>Keyboard: Enter or Space moves to the next bead, Escape closes the screen without
 * ending the rosary (the session, and with it the place, stays on the server).</p>
 */
public class RosaryScreen extends Screen {
    private static final int BEAD_SIZE = 6;
    private static final int BEAD_GAP = 4;
    private static final int BEAD_PASSED = 0xFF7A5C2E;
    private static final int BEAD_CURRENT = 0xFFFFD700;
    private static final int BEAD_REMAINING = 0xFF3A3A3A;
    /** Colour of the box drawn around the focused widget; focus is never colour-only. */
    private static final int FOCUS_OUTLINE = 0xFFFFD700;
    /** How many wrapped lines of the prayer body are shown at once before it scrolls. */
    private static final int BODY_LINES = 9;
    private static final int SCROLLBAR_WIDTH = 3;
    private static final int SCROLLBAR_TRACK = 0xFF2A2A2A;
    private static final int SCROLLBAR_THUMB = 0xFF8A8A8A;

    @Nullable
    private RosaryDefinition definition;
    @Nullable
    private BeadSequence sequence;

    private final ReadingPane readingPane = new ReadingPane();
    private Button advanceButton;
    private Button pauseButton;

    /** Scroll state for the prayer body. Only the Creed is long enough to need it. */
    private int scrollOffset;
    private int bodyLineCount;
    private int bodyVisibleLines = BODY_LINES;
    /** The bead the scroll offset belongs to, so a new bead starts at the top. */
    private int scrolledBeadIndex = -1;

    public RosaryScreen() {
        super(Component.translatable("holycraft.screen.rosary.title"));
    }

    @Override
    protected void init() {
        this.loadSequence();

        int buttonY = this.height - 28;
        Button backButton = Button.builder(Component.translatable("holycraft.screen.rosary.back"),
                        b -> this.minecraft.setScreen(new PrayerScreen("rosary")))
                .bounds(this.width / 2 - 154, buttonY, 100, 20)
                .build();
        this.advanceButton = Button.builder(Component.translatable("holycraft.screen.rosary.advance"),
                        b -> this.sendAdvance())
                .bounds(this.width / 2 - 50, buttonY, 100, 20)
                .build();
        this.pauseButton = Button.builder(Component.translatable("holycraft.screen.rosary.pause"),
                        b -> this.sendPause())
                .bounds(this.width / 2 + 54, buttonY, 100, 20)
                .build();

        // Tab order is Advance, Pause, Back: the control the rosary is actually prayed
        // with comes first, whatever its position on the row.
        this.addRenderableWidget(this.advanceButton);
        this.addRenderableWidget(this.pauseButton);
        this.addRenderableWidget(backButton);

        this.setInitialFocus(this.advanceButton);
        this.refreshWidgetState();
    }

    /**
     * The client rebuilds the bead sequence from the synced registries rather than being
     * sent the beads: the server already sends where the player is, and the definitions
     * are identical on both sides.
     */
    private void loadSequence() {
        this.definition = null;
        this.sequence = null;
        ResourceLocation setId = ClientRosaryState.mysterySetId();
        if (this.minecraft == null || this.minecraft.level == null || setId == null) {
            return;
        }

        var access = this.minecraft.level.registryAccess();
        RosaryDefinition loaded = access.registry(ModDataRegistries.ROSARIES)
                .map(registry -> registry.get(setId)).orElse(null);
        if (loaded == null) {
            return;
        }
        PrayerDefinition opening = access.registry(ModDataRegistries.PRAYERS)
                .map(registry -> registry.get(loaded.openingPrayer())).orElse(null);
        PrayerDefinition closing = access.registry(ModDataRegistries.PRAYERS)
                .map(registry -> registry.get(loaded.closingPrayer())).orElse(null);
        if (opening == null || closing == null) {
            return;
        }
        this.definition = loaded;
        this.sequence = BeadSequence.flatten(loaded, opening, closing);
    }

    private void sendAdvance() {
        if (ClientRosaryState.active() && this.canAdvanceNow()) {
            HolyCraftNetwork.sendToServer(new C2SRosaryAdvance(ClientRosaryState.mysterySetId(), ClientRosaryState.beadIndex()));
        }
    }

    private void sendPause() {
        if (ClientRosaryState.active()) {
            HolyCraftNetwork.sendToServer(new C2SRosaryPause());
        }
        this.onClose();
    }

    /** Called from the packet handler whenever the server-side session state changes. */
    public void onSessionStateChanged() {
        if (!ClientRosaryState.active()) {
            ClientRosaryState.clearJustCompleted();
            if (this.minecraft != null) {
                this.minecraft.setScreen(new PrayerScreen("rosary"));
            }
            return;
        }
        if (this.sequence == null) {
            this.loadSequence();
        }
        if (ClientRosaryState.beadIndex() != this.scrolledBeadIndex) {
            this.scrollOffset = 0;
            this.scrolledBeadIndex = ClientRosaryState.beadIndex();
        }
        this.refreshWidgetState();
    }

    private void refreshWidgetState() {
        if (this.advanceButton == null) {
            return;
        }
        boolean lastBead = ClientRosaryState.beadIndex() >= ClientRosaryState.totalBeads() - 1;
        this.advanceButton.setMessage(Component.translatable(
                lastBead ? "holycraft.screen.rosary.amen" : "holycraft.screen.rosary.advance"));
        this.advanceButton.active = ClientRosaryState.active() && this.canAdvanceNow();
        if (!this.canAdvanceNow() && this.minecraft != null && this.minecraft.level != null) {
            long ticks = ClientRosaryState.nextActionGameTime() - this.minecraft.level.getGameTime();
            this.advanceButton.setMessage(Component.translatable("holycraft.screen.prayer.pause_wait", Math.max(1, (ticks + 19) / 20)));
        }
        this.pauseButton.active = ClientRosaryState.active();
    }

    private boolean canAdvanceNow() {
        if (this.minecraft == null || this.minecraft.level == null) {
            return false;
        }
        return this.minecraft.level.getGameTime() >= ClientRosaryState.nextActionGameTime();
    }

    @Nullable
    private Bead currentBead() {
        int index = ClientRosaryState.beadIndex();
        return this.sequence != null && index >= 0 && index < this.sequence.size()
                ? this.sequence.bead(index)
                : null;
    }

    /** "Second decade, fourth of ten" — the same sentence the HUD and the narrator use. */
    private Component positionLine() {
        int position = ClientRosaryState.indexInSegment() + 1;
        int length = ClientRosaryState.segmentLength();
        return switch (ClientRosaryState.segment()) {
            case OPENING -> Component.translatable("holycraft.screen.rosary.position.opening", position, length);
            case MYSTERY -> Component.translatable("holycraft.screen.rosary.position.decade",
                    ClientRosaryState.decadeIndex() + 1, position, length);
            case CLOSING -> Component.translatable("holycraft.screen.rosary.position.closing", position, length);
        };
    }

    @Override
    public void tick() {
        // The pause on a bead unlocks over time; keep the button state honest.
        this.refreshWidgetState();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        return this.readingPane.key(keyCode) || super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public Component getNarrationMessage() {
        Component title = this.definition != null
                ? Component.translatable(this.definition.titleKey())
                : this.title;
        return Component.translatable("holycraft.screen.rosary.narration", title, this.positionLine(),
                ClientRosaryState.beadIndex() + 1, ClientRosaryState.totalBeads()).append(". ").append(this.readingText());
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        this.renderFocusOutline(guiGraphics);

        Component title = this.definition != null
                ? Component.translatable(this.definition.titleKey())
                : this.title;
        guiGraphics.drawCenteredString(this.font, title, this.width / 2, 16, 0xFFFFFF);

        int y = 40;
        if (!ClientConfigAccess.rosaryTextMode()) y = this.renderBeadGraph(guiGraphics, 20, y);
        this.readingPane.draw(guiGraphics, this.font, this.readingText(), 20, y, this.width - 40, this.height - y - 40);

    }

    private Component readingText() {
        var text = this.positionLine().copy().append("\n")
                .append(Component.translatable("holycraft.screen.rosary.progress", ClientRosaryState.beadIndex() + 1, ClientRosaryState.totalBeads()))
                .append("\n\n").append(this.beadLine());
        RosaryDefinition.Mystery mystery = this.currentMystery();
        if (mystery != null && ClientRosaryState.segment() == Bead.Segment.MYSTERY)
            text.append("\n").append(Component.translatable(mystery.titleKey())).append("\n").append(Component.translatable(mystery.fruitKey()));
        text.append("\n\n").append(Component.translatable(ClientRosaryState.textKey().isEmpty()
                ? "holycraft.screen.rosary.unavailable" : ClientRosaryState.textKey()));
        if (!ClientRosaryState.meditationKey().isEmpty()) text.append("\n\n").append(Component.translatable(ClientRosaryState.meditationKey()));
        return text.append("\n\n").append(Component.translatable("holycraft.screen.rosary.place_kept"));
    }

    /** "Hail Mary — 7 of 10", or just the prayer's name on a bead prayed once. */
    private Component beadLine() {
        Component name = Component.translatable(ClientRosaryState.prayerType().displayKey());
        if (ClientRosaryState.ordinalOf() <= 0) {
            return name;
        }
        return Component.translatable("rosary.holycraft.bead.ordinal", name,
                ClientRosaryState.ordinal(), ClientRosaryState.ordinalOf());
    }

    /** The mystery this bead belongs to, or null outside the decades. */
    @Nullable
    private RosaryDefinition.Mystery currentMystery() {
        int index = ClientRosaryState.decadeIndex();
        return this.definition != null && index >= 0 && index < this.definition.mysteries().size()
                ? this.definition.mystery(index)
                : null;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        return this.readingPane.scroll(delta) || super.mouseScrolled(mouseX, mouseY, delta);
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

    /**
     * One square per bead of the current segment. Squares, not circles: a filled rect is
     * exactly as legible at this size and needs no texture.
     */
    private int renderBeadGraph(GuiGraphics guiGraphics, int paneX, int y) {
        int length = Math.min(256, Math.max(1, ClientRosaryState.segmentLength()));
        int perRow = Math.max(1, (this.width - paneX - 20) / (BEAD_SIZE + BEAD_GAP));
        int current = ClientRosaryState.indexInSegment();
        for (int index = 0; index < length; index++) {
            int x = paneX + (index % perRow) * (BEAD_SIZE + BEAD_GAP);
            int beadY = y + (index / perRow) * (BEAD_SIZE + BEAD_GAP);
            int colour = index < current ? BEAD_PASSED : (index == current ? BEAD_CURRENT : BEAD_REMAINING);
            int size = BEAD_SIZE;
            // The current bead is drawn a pixel larger; it does not pulse when the player
            // has asked for reduced screen motion.
            if (index == current && !ClientConfigAccess.reducedScreenMotion()
                    && this.minecraft != null && this.minecraft.level != null
                    && (this.minecraft.level.getGameTime() % 20L) < 10L) {
                size += 2;
            }
            guiGraphics.fill(x, beadY, x + size, beadY + size, colour);
        }
        return y + ((length + perRow - 1) / perRow) * (BEAD_SIZE + BEAD_GAP) + 8;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
