package com.otectus.holycraft.client.screen;

import com.otectus.holycraft.client.ClientRiteState;
import com.otectus.holycraft.config.HolyCraftClientConfig;
import com.otectus.holycraft.network.HolyCraftNetwork;
import com.otectus.holycraft.network.c2s.C2SRiteStart;
import com.otectus.holycraft.network.s2c.S2CRiteCandidates;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import javax.annotation.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * The picker the font opens: the players the server itself found standing nearby, and which
 * of them the minister asks. The list is never assembled here — the client may only offer
 * what the server offered it, and the start it sends is checked against the world again.
 *
 * <p>The selected row is marked with a written cue as well as a colour, so the choice is
 * legible without seeing the highlight.</p>
 */
public class BaptismCandidateScreen extends Screen {

    /** The written marker on the selected row; the highlight colour is only a second cue. */
    private static final String SELECTED_MARKER = "> ";

    /** The written marker on a row that has been marked as a sponsor. */
    private static final String SPONSOR_MARKER = "[S] ";

    /** The written marker on the first person chosen, in a rite that is for two of them. */
    private static final String FIRST_CHOSEN_MARKER = "[1] ";

    /** Colour of the box drawn around the focused widget; focus is never colour-only. */
    private static final int FOCUS_OUTLINE = 0xFFFFD700;

    private final List<S2CRiteCandidates.Candidate> candidates;

    /** Whether this rite is celebrated for two people, and so asks the picker for two. */
    private final boolean needsCoCandidate;

    /**
     * In a rite for two, the first person chosen. Nothing is sent until a second, different
     * person has been chosen as well: a marriage is never begun by naming one party.
     */
    @Nullable
    private UUID firstChosen;

    /**
     * The sponsors chosen alongside the candidate. Space toggles the highlighted row; the
     * candidate is never sent as their own sponsor, whichever order the two were chosen in.
     */
    private final Set<UUID> sponsorIds = new LinkedHashSet<>();

    private int selected;
    private Button beginButton;

    public BaptismCandidateScreen() {
        super(Component.translatable("holycraft.screen.candidates.title"));
        S2CRiteCandidates offered = ClientRiteState.lastCandidates();
        this.candidates = offered == null ? List.of() : offered.candidates();
        this.needsCoCandidate = offered != null && offered.needsCoCandidate();
    }

    @Override
    protected void init() {
        this.beginButton = Button.builder(Component.translatable("holycraft.screen.candidates.begin"),
                        b -> this.begin())
                .bounds(this.width / 2 - 100, this.height - 28, 200, 20)
                .build();
        this.beginButton.active = !this.candidates.isEmpty();
        this.addRenderableWidget(this.beginButton);
        this.setInitialFocus(this.beginButton);
    }

    private void begin() {
        S2CRiteCandidates offered = ClientRiteState.lastCandidates();
        if (offered == null || this.candidates.isEmpty()) {
            return;
        }
        UUID chosen = this.candidates.get(this.selected).id();
        if (this.needsCoCandidate) {
            if (this.firstChosen == null) {
                this.firstChosen = chosen;
                return;
            }
            if (this.firstChosen.equals(chosen)) {
                return;
            }
        }

        UUID candidate = this.firstChosen == null ? chosen : this.firstChosen;
        Optional<UUID> coCandidate = this.firstChosen == null ? Optional.empty() : Optional.of(chosen);
        List<UUID> sponsors = new ArrayList<>(this.sponsorIds);
        sponsors.remove(candidate);
        coCandidate.ifPresent(sponsors::remove);
        HolyCraftNetwork.sendToServer(new C2SRiteStart(offered.riteId(), offered.fixturePos(),
                candidate, List.copyOf(sponsors), coCandidate));
        this.onClose();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        // Up and Down move through the list wherever focus happens to be, so the picker can
        // be used without ever leaving the keyboard.
        if (!this.candidates.isEmpty()) {
            if (keyCode == 265) {
                this.selected = (this.selected - 1 + this.candidates.size()) % this.candidates.size();
                return true;
            }
            if (keyCode == 264) {
                this.selected = (this.selected + 1) % this.candidates.size();
                return true;
            }
            // Space marks the highlighted player as a sponsor, and marks them off again.
            if (keyCode == 32) {
                UUID marked = this.candidates.get(this.selected).id();
                if (!this.sponsorIds.remove(marked)) {
                    this.sponsorIds.add(marked);
                }
                return true;
            }
            if (keyCode == 257 || keyCode == 335) {
                this.begin();
                return true;
            }
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public Component getNarrationMessage() {
        Component chosen = this.candidates.isEmpty()
                ? Component.translatable("holycraft.screen.candidates.none")
                : Component.literal(this.candidates.get(this.selected).name());
        return Component.empty()
                .append(this.title)
                .append(". ")
                .append(Component.translatable("holycraft.screen.candidates.narration",
                        this.candidates.size(), chosen, this.sponsorIds.size()));
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        // Nothing here moves; there is nothing for REDUCED_SCREEN_MOTION to reduce.
        this.renderBackground(guiGraphics);
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        this.renderFocusOutline(guiGraphics);

        guiGraphics.drawCenteredString(this.font, this.title, this.width / 2, 16, 0xFFFFFF);

        int paneX = 20;
        int y = 36;
        guiGraphics.drawString(this.font,
                Component.translatable("holycraft.screen.candidates.instructions")
                        .copy().withStyle(ChatFormatting.GRAY),
                paneX, y, 0xAAAAAA);
        y += 18;

        if (this.candidates.isEmpty()) {
            guiGraphics.drawString(this.font, Component.translatable("holycraft.screen.candidates.none"),
                    paneX, y, 0xFFFFFF);
            return;
        }

        boolean large = HolyCraftClientConfig.LARGE_TEXT_MODE.get();
        int rowHeight = large ? this.font.lineHeight * 2 : this.font.lineHeight + 4;
        for (int index = 0; index < this.candidates.size(); index++) {
            boolean isSelected = index == this.selected;
            S2CRiteCandidates.Candidate candidate = this.candidates.get(index);
            Component row = Component.literal((isSelected ? SELECTED_MARKER : "  ")
                    + (candidate.id().equals(this.firstChosen) ? FIRST_CHOSEN_MARKER : "")
                    + (this.sponsorIds.contains(candidate.id()) ? SPONSOR_MARKER : "")
                    + candidate.name());
            if (large) {
                guiGraphics.pose().pushPose();
                guiGraphics.pose().translate(paneX, y, 0);
                guiGraphics.pose().scale(1.5F, 1.5F, 1.0F);
                guiGraphics.drawString(this.font, row, 0, 0, isSelected ? 0xFFFFFF : 0xAAAAAA);
                guiGraphics.pose().popPose();
            } else {
                guiGraphics.drawString(this.font, row, paneX, y, isSelected ? 0xFFFFFF : 0xAAAAAA);
            }
            y += rowHeight;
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
