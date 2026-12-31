// SPDX-License-Identifier: MIT
// Copyright (c) 2026 Saymayhem LLC. See NOTICE.md for original source notices.

package advRocketry.client.ui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** Flat native button retaining keyboard focus, narration, tooltips and menu actions. */
public class UiButton extends Button {
    private boolean selected;
    private ResourceLocation icon;

    public UiButton icon(ResourceLocation texture) {
        icon = texture;
        return this;
    }

    private boolean automaticTooltip;

    public enum Tone {
        NORMAL,
        PRIMARY,
        DANGER
    }

    private Tone tone = Tone.NORMAL;

    public UiButton tone(Tone value) {
        tone = value;
        return this;
    }

    protected UiButton(Builder builder) {
        super(builder);
    }

    public static Builder builder(Component message, OnPress onPress) {
        return new UiBuilder(message, onPress);
    }

    public void selected(boolean value) {
        selected = value;
    }

    @Override
    public void setMessage(Component message) {
        super.setMessage(message);
        if (automaticTooltip) {
            setTooltip(null);
            automaticTooltip = false;
        }
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        var font = Minecraft.getInstance().font;
        boolean highlighted = isHoveredOrFocused();
        int accent = tone == Tone.DANGER ? UiTheme.NEGATIVE : UiTheme.ACCENT;
        int background = !active && !selected
                ? UiTheme.WINDOW
                : selected
                        ? UiTheme.HEADER
                        : switch (tone) {
                            case PRIMARY -> UiTheme.ACCENT_DIM;
                            case DANGER -> 0xff43262a;
                            case NORMAL -> 0xff2b333a;
                        };
        if (active && highlighted) background = UiTheme.mix(background, accent, .18);
        int border = !active && !selected
                ? UiTheme.PANEL
                : isFocused() || selected || highlighted
                        ? accent
                        : tone == Tone.NORMAL ? UiTheme.BORDER : UiTheme.mix(UiTheme.BORDER, accent, .45);
        UiTheme.round(
                graphics,
                getX(),
                getY(),
                width,
                height,
                2,
                UiTheme.mix(background, 0xffffffff, .05),
                UiTheme.mix(background, 0xff000000, .2));
        UiTheme.roundOutline(graphics, getX(), getY(), width, height, 2, border);
        if (active) graphics.fill(getX() + 2, getY() + 1, getX() + width - 2, getY() + 2, 0x16ffffff);
        int inset = icon == null ? 0 : 18;
        if (icon != null) graphics.blit(icon, getX() + 3, getY() + (height - 16) / 2, 0, 0, 16, 16, 16, 16);
        String label = UiTheme.fit(font, getMessage(), width - 8 - inset);
        if (font.width(getMessage()) > width - 8 - inset && getTooltip() == null) {
            setTooltip(Tooltip.create(getMessage()));
            automaticTooltip = true;
        }
        var styled = getMessage().getStyle().getColor();
        graphics.drawString(
                font,
                label,
                getX() + inset + (width - inset - font.width(label)) / 2,
                getY() + (height - 8) / 2,
                selected
                        ? UiTheme.ACCENT
                        : !active ? UiTheme.DISABLED : styled == null ? UiTheme.TEXT : 0xff000000 | styled.getValue(),
                false);
    }

    private static final class UiBuilder extends Builder {
        UiBuilder(Component message, OnPress onPress) {
            super(message, onPress);
        }

        @Override
        public Button build() {
            return new UiButton(this);
        }
    }
}
