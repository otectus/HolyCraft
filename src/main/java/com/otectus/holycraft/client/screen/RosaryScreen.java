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
            HolyCraftNetwork.sendToServer(new C2SRosaryAdvance());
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
        // Enter and Space advance wherever focus happens to be, so the rosary can be
        // prayed without ever leaving the keyboard.
        if (keyCode == 257 || keyCode == 335 || keyCode == 32) {
            if (ClientRosaryState.active() && this.canAdvanceNow()) {
                this.sendAdvance();
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public Component getNarrationMessage() {
        Component title = this.definition != null
                ? Component.translatable(this.definition.titleKey())
                : this.title;
        return Component.translatable("holycraft.screen.rosary.narration", title, this.positionLine(),
                ClientRosaryState.beadIndex() + 1, ClientRosaryState.totalBeads());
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

        int paneX = 30;
        int paneWidth = this.width - 60;
        int y = 40;

        guiGraphics.drawString(this.font, this.positionLine().copy().withStyle(ChatFormatting.GRAY), paneX, y, 0xAAAAAA);
        y += 11;
        guiGraphics.drawString(this.font, Component.translatable("holycraft.screen.rosary.progress",
                ClientRosaryState.beadIndex() + 1, ClientRosaryState.totalBeads()), paneX, y, 0x888888);
        y += 16;

        if (ClientConfigAccess.rosaryTextMode()) {
            guiGraphics.drawString(this.font, Component.translatable("holycraft.screen.rosary.text_mode_graph",
                    ClientRosaryState.indexInSegment() + 1, ClientRosaryState.segmentLength()), paneX, y, 0xAAAAAA);
            y += 16;
        } else {
            y = this.renderBeadGraph(guiGraphics, paneX, y);
        }

        // What is being prayed, and where in a repeated run it falls.
        guiGraphics.drawString(this.font, this.beadLine(), paneX, y, 0xFFE9A8);
        y += 12;

        // Inside a decade the mystery and its fruit stay on screen through all ten beads.
        if (ClientRosaryState.segment() == Bead.Segment.MYSTERY) {
            RosaryDefinition.Mystery mystery = this.currentMystery();
            if (mystery != null) {
                guiGraphics.drawString(this.font, Component.translatable(mystery.titleKey())
                        .withStyle(ChatFormatting.ITALIC), paneX, y, 0xC9B37A);
                y += 11;
                guiGraphics.drawString(this.font, Component.translatable(mystery.fruitKey())
                        .withStyle(ChatFormatting.ITALIC), paneX, y, 0x9A8A5E);
                y += 13;
            }
        }

        y = this.renderPrayerBody(guiGraphics, paneX, paneWidth, y);

        String meditationKey = ClientRosaryState.meditationKey();
        if (!meditationKey.isEmpty()) {
            Component meditation = Component.translatable(meditationKey).withStyle(ChatFormatting.ITALIC);
            guiGraphics.drawWordWrap(this.font, meditation, paneX, y, paneWidth, 0x9FB8A0);
            y += this.font.wordWrapHeight(meditation.getString(), paneWidth) + 8;
        }

        if (!this.canAdvanceNow() && this.minecraft != null && this.minecraft.level != null) {
            long remaining = ClientRosaryState.nextActionGameTime() - this.minecraft.level.getGameTime();
            int seconds = (int) Math.max(1, (remaining + 19) / 20);
            guiGraphics.drawString(this.font, Component.translatable("holycraft.screen.prayer.pause_wait", seconds),
                    paneX, y, 0x888888);
            y += 12;
        }

        guiGraphics.drawWordWrap(this.font, Component.translatable("holycraft.screen.rosary.place_kept")
                .withStyle(ChatFormatting.DARK_GRAY), paneX, y + 4, paneWidth, 0x666666);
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

    /**
     * The prayer body itself, wrapped to the pane and clipped to a fixed number of lines so
     * the buttons never move: the Creed is the only text long enough to overflow, and it
     * scrolls rather than pushing the rest of the screen down.
     */
    private int renderPrayerBody(GuiGraphics guiGraphics, int paneX, int paneWidth, int y) {
        Bead bead = this.currentBead();
        // The server sends the key it resolved; the locally flattened bead is the fallback
        // for the moment before the first sync arrives.
        String key = ClientRosaryState.textKey();
        if (key.isEmpty() && bead != null) {
            key = bead.step().textKey().orElse("");
        }
        Component text = key.isEmpty()
                ? Component.translatable("holycraft.screen.rosary.unavailable")
                : Component.translatable(key);

        boolean large = HolyCraftClientConfig.LARGE_TEXT_MODE.get();
        float scale = large ? 1.5F : 1.0F;
        int wrapWidth = (int) (paneWidth / scale) - SCROLLBAR_WIDTH - 4;
        List<FormattedCharSequence> lines = this.font.split(text, wrapWidth);

        this.bodyLineCount = lines.size();
        this.bodyVisibleLines = large ? Math.max(1, BODY_LINES * 2 / 3) : BODY_LINES;
        int maxOffset = Math.max(0, this.bodyLineCount - this.bodyVisibleLines);
        this.scrollOffset = Mth.clamp(this.scrollOffset, 0, maxOffset);

        int lineHeight = this.font.lineHeight + 1;
        int shown = Math.min(this.bodyVisibleLines, this.bodyLineCount);

        guiGraphics.pose().pushPose();
        guiGraphics.pose().translate(paneX, y, 0);
        guiGraphics.pose().scale(scale, scale, 1.0F);
        for (int index = 0; index < shown; index++) {
            guiGraphics.drawString(this.font, lines.get(this.scrollOffset + index),
                    0, index * lineHeight, 0xFFFFFF);
        }
        guiGraphics.pose().popPose();

        int areaHeight = (int) (this.bodyVisibleLines * lineHeight * scale);
        if (this.bodyLineCount > this.bodyVisibleLines) {
            this.renderScrollIndicator(guiGraphics, paneX + paneWidth - SCROLLBAR_WIDTH, y, areaHeight, maxOffset);
        }
        return y + (int) (shown * lineHeight * scale) + 8;
    }

    /**
     * A plain track and thumb down the right edge of the text area. It is only drawn when
     * the text actually overflows, so its presence is itself the "there is more" signal.
     */
    private void renderScrollIndicator(GuiGraphics guiGraphics, int x, int y, int height, int maxOffset) {
        guiGraphics.fill(x, y, x + SCROLLBAR_WIDTH, y + height, SCROLLBAR_TRACK);
        int thumbHeight = Math.max(8, height * this.bodyVisibleLines / this.bodyLineCount);
        int travel = height - thumbHeight;
        int thumbY = y + (maxOffset == 0 ? 0 : travel * this.scrollOffset / maxOffset);
        guiGraphics.fill(x, thumbY, x + SCROLLBAR_WIDTH, thumbY + thumbHeight, SCROLLBAR_THUMB);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (this.bodyLineCount > this.bodyVisibleLines) {
            int maxOffset = this.bodyLineCount - this.bodyVisibleLines;
            this.scrollOffset = Mth.clamp(this.scrollOffset - (int) Math.signum(delta), 0, maxOffset);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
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
        int length = Math.max(1, ClientRosaryState.segmentLength());
        int current = ClientRosaryState.indexInSegment();
        for (int index = 0; index < length; index++) {
            int x = paneX + index * (BEAD_SIZE + BEAD_GAP);
            int colour = index < current ? BEAD_PASSED : (index == current ? BEAD_CURRENT : BEAD_REMAINING);
            int size = BEAD_SIZE;
            // The current bead is drawn a pixel larger; it does not pulse when the player
            // has asked for reduced screen motion.
            if (index == current && !ClientConfigAccess.reducedScreenMotion()
                    && this.minecraft != null && this.minecraft.level != null
                    && (this.minecraft.level.getGameTime() % 20L) < 10L) {
                size += 2;
            }
            guiGraphics.fill(x, y, x + size, y + size, colour);
        }
        return y + BEAD_SIZE + 12;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
