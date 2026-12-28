package com.otectus.holycraft.client.screen;

import com.otectus.holycraft.config.HolyCraftClientConfig;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import java.util.List;

/** A clipped, keyboard-scrollable reading area shared by the journal and ceremonies. */
final class ReadingPane {
    private int offset;
    private int maximum;
    private int visible = 1;
    private String lastText = "";

    void draw(GuiGraphics graphics, Font font, Component text, int x, int y, int width, int height) {
        if (!text.getString().equals(lastText)) { offset = 0; lastText = text.getString(); }
        float scale = HolyCraftClientConfig.LARGE_TEXT_MODE.get() ? 1.5F : 1.0F;
        int lineHeight = font.lineHeight + 3;
        List<FormattedCharSequence> lines = font.split(text, Math.max(1, (int) ((width - 8) / scale)));
        visible = Math.max(1, (int) (height / (lineHeight * scale)));
        maximum = Math.max(0, lines.size() - visible);
        offset = Math.min(offset, maximum);
        graphics.enableScissor(x, y, x + Math.max(1, width), y + Math.max(1, height));
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().scale(scale, scale, 1);
        for (int i = 0; i < visible && i + offset < lines.size(); i++)
            graphics.drawString(font, lines.get(i + offset), 0, i * lineHeight, 0xEEEEEE);
        graphics.pose().popPose();
        graphics.disableScissor();
        if (maximum > 0) {
            int thumb = Math.max(6, height * visible / lines.size());
            int top = y + (height - thumb) * offset / maximum;
            graphics.fill(x + width - 3, y, x + width, y + height, 0xFF343434);
            graphics.fill(x + width - 3, top, x + width, top + thumb, 0xFFE2C27D);
        }
    }

    boolean scroll(double delta) {
        if (maximum == 0) return false;
        offset = Math.max(0, Math.min(maximum, offset - (int) Math.signum(delta) * 3));
        return true;
    }

    boolean key(int key) {
        if (maximum == 0) return false;
        switch (key) {
            case 266 -> offset = Math.max(0, offset - visible); // Page Up
            case 267 -> offset = Math.min(maximum, offset + visible); // Page Down
            case 268 -> offset = 0;
            case 269 -> offset = maximum;
            default -> { return false; }
        }
        return true;
    }
}
