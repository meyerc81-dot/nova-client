package dev.nova.gui;

import net.minecraft.client.gui.GuiGraphics;

public abstract class Theme {
    public final String name, tagline;
    public final int accent, accent2, top, bottom, card, cardHover, text, dim;

    protected Theme(String name, String tagline, int accent, int accent2, int top, int bottom, int card, int cardHover, int text, int dim) {
        this.name = name; this.tagline = tagline; this.accent = accent; this.accent2 = accent2; this.top = top; this.bottom = bottom;
        this.card = card; this.cardHover = cardHover; this.text = text; this.dim = dim;
    }

    /** Paint the animated background inside the rectangle. t = seconds. Caller sets the scissor. */
    public abstract void paint(GuiGraphics g, int x, int y, int w, int h, float t);
}
