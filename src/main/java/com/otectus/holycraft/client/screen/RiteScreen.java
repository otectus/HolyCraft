package com.otectus.holycraft.client.screen;

import com.otectus.holycraft.client.ClientRiteState;
import com.otectus.holycraft.config.HolyCraftClientConfig;
import com.otectus.holycraft.faith.rite.RiteActor;
import com.otectus.holycraft.faith.rite.RiteClientAction;
import com.otectus.holycraft.network.HolyCraftNetwork;
import com.otectus.holycraft.network.c2s.C2SRiteAction;
import com.otectus.holycraft.network.s2c.S2CRiteSessionSync;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;
import java.util.Locale;

/**
 * What a participant is shown while a rite is under way. It displays the server's own
 * snapshot and nothing else: the buttons send intent, and every one of them is answered by
 * a fresh snapshot rather than by anything this screen decides for itself.
 *
 * <p>Whose turn it is is always stated in words, never only by which button happens to be
 * enabled. Escape closes the screen and sends nothing at all — leaving the screen is not
 * leaving the rite, and withdrawing is its own deliberate button.</p>
 */
public class RiteScreen extends Screen {

    /** Colour of the box drawn around the focused widget; focus is never colour-only. */
    private static final int FOCUS_OUTLINE = 0xFFFFD700;

    private final ReadingPane readingPane = new ReadingPane();
    private Button confirmButton;
    private Button declineButton;
    private Button cancelButton;

    public RiteScreen() {
        super(Component.translatable("holycraft.screen.rite.title"));
    }

    @Override
    protected void init() {
        int buttonY = this.height - 28;
        this.confirmButton = Button.builder(Component.translatable("holycraft.screen.rite.confirm"),
                        b -> this.send(RiteClientAction.CONFIRM))
                .bounds(this.width / 2 - 154, buttonY, 74, 20)
                .build();
        this.declineButton = Button.builder(Component.translatable("holycraft.screen.rite.decline"),
                        b -> this.send(RiteClientAction.DECLINE))
                .bounds(this.width / 2 - 76, buttonY, 74, 20)
                .build();
        this.cancelButton = Button.builder(Component.translatable("holycraft.screen.rite.cancel"),
                        b -> this.send(RiteClientAction.CANCEL))
                .bounds(this.width / 2 + 2, buttonY, 74, 20)
                .build();
        Button closeButton = Button.builder(Component.translatable("holycraft.screen.rite.close"),
                        b -> this.onClose())
                .bounds(this.width / 2 + 80, buttonY, 74, 20)
                .build();

        // Tab order runs left to right: the answer the rite is waiting for comes first, and
        // the two ways out of it come last.
        this.addRenderableWidget(this.confirmButton);
        this.addRenderableWidget(this.declineButton);
        this.addRenderableWidget(this.cancelButton);
        this.addRenderableWidget(closeButton);

        this.refreshWidgetState();
        this.setInitialFocus(this.confirmButton.visible ? this.confirmButton : closeButton);
    }

    /** Called from the packet handler whenever the server-side session state changes. */
    public void onSessionStateChanged() {
        this.rebuildWidgets();
    }

    private void refreshWidgetState() {
        S2CRiteSessionSync state = ClientRiteState.lastSession();
        boolean ourTurn = state != null && state.active()
                && state.recipientRole() != null && state.recipientRole() == state.currentActor();
        RiteActor role = state == null ? null : state.recipientRole();

        // Confirm is offered only for the step this player is actually being asked to answer.
        this.confirmButton.visible = ourTurn && state.awaitingConfirm() && state.promptKey() != null;
        this.confirmButton.active = this.confirmButton.visible && this.minecraft != null && this.minecraft.level != null
                && this.minecraft.level.getGameTime() >= state.nextActionGameTime();
        this.confirmButton.setMessage(Component.translatable("holycraft.screen.rite.confirm"));
        if (this.confirmButton.visible && !this.confirmButton.active && this.minecraft != null && this.minecraft.level != null)
            this.confirmButton.setMessage(Component.translatable("holycraft.screen.prayer.pause_wait",
                    Math.max(1, (state.nextActionGameTime() - this.minecraft.level.getGameTime() + 19) / 20)));
        this.declineButton.visible = role == RiteActor.CANDIDATE || role == RiteActor.CO_CANDIDATE
                || role == RiteActor.SPONSOR;
        this.cancelButton.visible = true;
    }

    @Override public void tick() { this.refreshWidgetState(); }

    private void send(RiteClientAction action) {
        S2CRiteSessionSync state = ClientRiteState.lastSession();
        if (state == null || !state.active() || state.sessionId() == null) {
            return;
        }
        HolyCraftNetwork.sendToServer(new C2SRiteAction(state.sessionId(), action, state.stepIndex()));
        this.confirmButton.active = false;
    }

    /** The title of the rite itself, derived from its id the way its lang keys are written. */
    private Component riteTitle() {
        S2CRiteSessionSync state = ClientRiteState.lastSession();
        if (state == null || state.riteId() == null) {
            return this.title;
        }
        return Component.translatable(
                "rite." + state.riteId().getNamespace() + "." + state.riteId().getPath() + ".title");
    }

    private Component stepLine() {
        S2CRiteSessionSync state = ClientRiteState.lastSession();
        int index = state == null ? 0 : state.stepIndex();
        int total = state == null ? 0 : state.totalSteps();
        return Component.translatable("holycraft.screen.rite.step", index + 1, total);
    }

    /**
     * Either what this player is being asked, or who the rite is waiting on. Both are full
     * sentences: a player who cannot see which button is enabled is told the same thing.
     */
    private Component promptLine() {
        S2CRiteSessionSync state = ClientRiteState.lastSession();
        if (state == null || !state.active() || state.currentActor() == null) {
            return Component.translatable("holycraft.screen.rite.waiting_for.server");
        }
        if (state.recipientRole() != null && state.recipientRole() == state.currentActor()
                && state.promptKey() != null) {
            return Component.translatable("holycraft.screen.rite.your_turn")
                    .append(" ")
                    .append(Component.translatable(state.promptKey()));
        }
        return Component.translatable("holycraft.screen.rite.waiting_for."
                + state.currentActor().name().toLowerCase(Locale.ROOT));
    }

    @Override
    public Component getNarrationMessage() {
        return Component.empty()
                .append(this.riteTitle())
                .append(". ")
                .append(this.stepLine())
                .append(". ")
                .append(this.promptLine());
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        // Nothing here moves, so there is nothing for REDUCED_SCREEN_MOTION to reduce: the
        // rite is a sequence of stated turns, and it is drawn as one.
        this.renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        this.renderFocusOutline(guiGraphics);

        guiGraphics.drawCenteredString(this.font, this.riteTitle(), this.width / 2, 16, 0xFFFFFF);

        var body = this.stepLine().copy().append("\n\n").append(this.promptLine());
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

    @Override
    public boolean mouseScrolled(double x, double y, double delta) {
        return this.readingPane.scroll(delta) || super.mouseScrolled(x, y, delta);
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        return this.readingPane.key(key) || super.keyPressed(key, scan, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
