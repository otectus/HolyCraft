package com.otectus.holycraft.client.screen;

import com.otectus.holycraft.client.ClientMassState;
import com.otectus.holycraft.config.HolyCraftClientConfig;
import com.otectus.holycraft.liturgy.mass.MassClientAction;
import com.otectus.holycraft.network.HolyCraftNetwork;
import com.otectus.holycraft.network.c2s.C2SMassAction;
import com.otectus.holycraft.network.s2c.S2CMassSessionSync;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/**
 * What a participant is shown while a celebration is under way. It displays the server's own
 * snapshot and nothing else: the only things this screen can send are a word, a withdrawal
 * and the celebrant's decision to stop, and each of them is answered by a fresh snapshot.
 *
 * <p>Whose step it is is always stated in words, never only by which button happens to be
 * enabled. Communion is not a button at all — it is received by going up to the altar — so
 * the screen says so and offers nothing to click.</p>
 */
public class MassScreen extends Screen {

    /** Colour of the box drawn around the focused widget; focus is never colour-only. */
    private static final int FOCUS_OUTLINE = 0xFFFFD700;

    private final ReadingPane readingPane = new ReadingPane();
    private Button confirmButton;
    private Button leaveButton;
    private Button cancelButton;

    public MassScreen() {
        super(Component.translatable("holycraft.screen.mass.title"));
    }

    @Override
    protected void init() {
        int buttonY = this.height - 28;
        this.confirmButton = Button.builder(Component.translatable("holycraft.screen.mass.confirm"),
                        b -> this.send(MassClientAction.CONFIRM))
                .bounds(this.width / 2 - 154, buttonY, 74, 20)
                .build();
        this.leaveButton = Button.builder(Component.translatable("holycraft.screen.mass.leave"),
                        b -> this.sendAndClose(MassClientAction.LEAVE))
                .bounds(this.width / 2 - 76, buttonY, 74, 20)
                .build();
        this.cancelButton = Button.builder(Component.translatable("holycraft.screen.mass.cancel"),
                        b -> this.sendAndClose(MassClientAction.CANCEL))
                .bounds(this.width / 2 + 2, buttonY, 74, 20)
                .build();
        Button closeButton = Button.builder(Component.translatable("holycraft.screen.mass.close"),
                        b -> this.onClose())
                .bounds(this.width / 2 + 80, buttonY, 74, 20)
                .build();

        // Tab order runs left to right: the answer the celebration is waiting for comes
        // first, and the two ways out of it come last.
        this.addRenderableWidget(this.confirmButton);
        this.addRenderableWidget(this.leaveButton);
        this.addRenderableWidget(this.cancelButton);
        this.addRenderableWidget(closeButton);

        this.refreshWidgetState();
        this.setInitialFocus(this.confirmButton.active ? this.confirmButton : closeButton);
    }

    /** Called from the packet handler whenever the server-side session state changes. */
    public void onSessionStateChanged() {
        this.rebuildWidgets();
    }

    private void refreshWidgetState() {
        S2CMassSessionSync state = ClientMassState.current();
        boolean active = state != null && !state.ended();

        // Confirm is offered only for the step this player is actually being asked to take.
        this.confirmButton.active = active && state.myStep();
        this.leaveButton.visible = active && !state.isCelebrant();
        this.cancelButton.visible = active && state.isCelebrant();
    }

    private void sendAndClose(MassClientAction action) {
        this.send(action);
        this.onClose();
    }

    private void send(MassClientAction action) {
        S2CMassSessionSync state = ClientMassState.current();
        if (state == null || state.ended()) {
            return;
        }
        HolyCraftNetwork.sendToServer(new C2SMassAction(state.sessionId(), action, state.stepIndex()));
        this.confirmButton.active = false;
    }

    private Component massTitle() {
        S2CMassSessionSync state = ClientMassState.current();
        if (state == null || state.titleKey().isEmpty()) {
            return this.title;
        }
        return Component.translatable(state.titleKey());
    }

    private Component phaseLine() {
        S2CMassSessionSync state = ClientMassState.current();
        return state == null ? Component.empty() : Component.translatable(state.phase().titleKey());
    }

    private Component stepLine() {
        S2CMassSessionSync state = ClientMassState.current();
        int index = state == null ? 0 : state.stepIndex();
        int total = state == null ? 0 : state.stepCount();
        return Component.translatable("holycraft.screen.mass.step", index + 1, total);
    }

    /**
     * Either what this player is being asked, or that the celebration is waiting on somebody
     * else. Both are full sentences: a player who cannot see which button is enabled is told
     * the same thing.
     */
    private Component promptLine() {
        S2CMassSessionSync state = ClientMassState.current();
        if (state == null || state.ended() || state.promptKey().isEmpty()) {
            return Component.translatable("holycraft.screen.mass.waiting");
        }
        return Component.translatable(state.myStep() ? "holycraft.screen.mass.your_step" : "holycraft.screen.mass.waiting")
                .append(" ")
                .append(Component.translatable(state.promptKey()));
    }

    @Override
    public Component getNarrationMessage() {
        return Component.empty()
                .append(this.massTitle())
                .append(". ")
                .append(this.phaseLine())
                .append(". ")
                .append(this.stepLine())
                .append(". ")
                .append(this.promptLine());
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        // Nothing here moves: a celebration is a sequence of stated steps, and it is drawn
        // as one, so there is nothing for REDUCED_SCREEN_MOTION to reduce.
        this.renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        this.renderFocusOutline(guiGraphics);

        guiGraphics.drawCenteredString(this.font, this.massTitle(), this.width / 2, 16, 0xFFFFFF);

        var body = this.phaseLine().copy().append("\n").append(this.stepLine()).append("\n\n").append(this.promptLine());

        S2CMassSessionSync state = ClientMassState.current();
        if (state != null && !state.ended()) {
            body.append("\n\n").append(Component.translatable("holycraft.screen.mass.congregation", state.congregantCount()));
            if (state.consecrated()) body.append("\n").append(Component.translatable("holycraft.screen.mass.hosts", state.hostsRemaining()));
            if (state.canReceiveCommunion()) body.append("\n\n").append(Component.translatable("holycraft.screen.mass.communion_hint"));
        }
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
