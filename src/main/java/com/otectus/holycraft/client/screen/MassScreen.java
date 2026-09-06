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
        HolyCraftNetwork.sendToServer(new C2SMassAction(state.sessionId(), action));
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
        if (state == null || state.ended() || state.promptKey().isEmpty() || !state.myStep()) {
            return Component.translatable("holycraft.screen.mass.waiting");
        }
        return Component.translatable("holycraft.screen.mass.your_step")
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

        int paneX = 20;
        int paneWidth = this.width - 40;
        int y = 40;

        guiGraphics.drawString(this.font, this.phaseLine().copy().withStyle(ChatFormatting.GRAY),
                paneX, y, 0xAAAAAA);
        y += 12;
        guiGraphics.drawString(this.font, this.stepLine().copy().withStyle(ChatFormatting.GRAY),
                paneX, y, 0xAAAAAA);
        y += 16;

        Component prompt = this.promptLine();
        if (HolyCraftClientConfig.LARGE_TEXT_MODE.get()) {
            int wrapWidth = (int) (paneWidth / 1.5F);
            List<FormattedCharSequence> lines = this.font.split(prompt, wrapWidth);
            guiGraphics.pose().pushPose();
            guiGraphics.pose().translate(paneX, y, 0);
            guiGraphics.pose().scale(1.5F, 1.5F, 1.0F);
            int lineY = 0;
            for (FormattedCharSequence line : lines) {
                guiGraphics.drawString(this.font, line, 0, lineY, 0xFFFFFF);
                lineY += this.font.lineHeight + 2;
            }
            guiGraphics.pose().popPose();
            y += (int) ((this.font.lineHeight + 2) * 1.5F * lines.size());
        } else {
            for (FormattedCharSequence line : this.font.split(prompt, paneWidth)) {
                guiGraphics.drawString(this.font, line, paneX, y, 0xFFFFFF);
                y += this.font.lineHeight + 2;
            }
        }

        S2CMassSessionSync state = ClientMassState.current();
        if (state == null || state.ended()) {
            return;
        }

        y += 8;
        guiGraphics.drawString(this.font,
                Component.translatable("holycraft.screen.mass.congregation", state.congregantCount()),
                paneX, y, 0xAAAAAA);
        y += 12;
        if (state.consecrated()) {
            guiGraphics.drawString(this.font,
                    Component.translatable("holycraft.screen.mass.hosts", state.hostsRemaining()),
                    paneX, y, 0xAAAAAA);
            y += 12;
        }
        if (state.canReceiveCommunion()) {
            guiGraphics.drawString(this.font,
                    Component.translatable("holycraft.screen.mass.communion_hint"), paneX, y, 0xFFD700);
        }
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
    public boolean isPauseScreen() {
        return false;
    }
}
