package de.nova.client.gui;

import de.nova.client.config.ClientConfig;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;

import java.awt.Color;

/** Moderne Farbwahl: Farbrad + Helligkeitsleiste + Hex-Eingabe. */
public class ColorPickerScreen extends Screen {
    private static final int C_PANEL = 0xF00D1117;
    private static final int C_LINE = 0xFF2A3444;
    private static final int C_TEXT = 0xFFE6EDF3;
    private static final int C_MUTED = 0xFF7C8899;

    private static final int[] PRESETS = {
            0x4DD0E1, 0xFF55FF, 0x7EE787, 0xFFD700, 0xFF5555, 0x9B5DE5, 0xFF8844, 0xFFFFFF
    };

    private final Screen parent;
    private int hue, sat, val;
    private boolean dragWheel, dragVal;

    private int px, py, pw, ph, wheelX, wheelY, wheelSize, barX, barY, barW, barH;

    public ColorPickerScreen(Screen parent) {
        super(Component.literal("Farbe waehlen"));
        this.parent = parent;
        int rgb = ClientConfig.getAccent();
        float[] hsv = Color.RGBtoHSB((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF, null);
        hue = (int) (hsv[0] * 360);
        sat = (int) (hsv[1] * 100);
        val = (int) (hsv[2] * 100);
    }

    private int color() {
        return Color.HSBtoRGB(hue / 360f, sat / 100f, val / 100f) & 0xFFFFFF;
    }

    @Override
    protected void init() {
        GradientTexture.ensure();
        pw = 250;
        ph = 234;
        px = (this.width - pw) / 2;
        py = (this.height - ph) / 2;
        wheelSize = 118;
        wheelX = px + 18;
        wheelY = py + 34;
        barX = wheelX + wheelSize + 16;
        barY = wheelY;
        barW = 22;
        barH = wheelSize;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, this.width, this.height, 0x99000000);

        // Panel mit Verlaufskopf
        g.fill(px, py, px + pw, py + ph, C_PANEL);
        g.fill(px, py, px + pw, py + 1, color());
        g.fill(px, py + ph - 1, px + pw, py + ph, C_LINE);
        g.fill(px + pw - 1, py, px + pw, py + ph, C_LINE);
        g.drawString(this.font, "Farbe", px + 12, py + 10, C_TEXT);
        g.drawString(this.font, "Klick aufs Rad, dann speichern", px + 12, py + 21, C_MUTED);

        // Farbrad (HSV: x = Farbton, y = Saettigung) - aus Flächen gezeichnet,
        // damit es ohne Textur funktioniert (dynamische Texturen gingen nicht auf allen Systemen)
        GradientTexture.ensure();
        int cell = 2;
        for (int y = 0; y < wheelSize; y += cell) {
            float sat = y / (float) (wheelSize - 1);
            for (int x = 0; x < wheelSize; x += cell) {
                float hue = x / (float) (wheelSize - 1);
                int rgb = java.awt.Color.HSBtoRGB(hue, sat, 1f) & 0xFFFFFF;
                g.fill(wheelX + x, wheelY + y, wheelX + x + cell, wheelY + y + cell, 0xFF000000 | rgb);
            }
        }
        // Helligkeit als dunkler Schleier
        int dark = (int) ((1.0f - val / 100f) * 220);
        g.fill(wheelX, wheelY, wheelX + wheelSize, wheelY + wheelSize, (dark << 24));
        // Auswahl
        int cx = wheelX + (int) (hue / 360f * wheelSize);
        int cy = wheelY + (int) (sat / 100f * (wheelSize - 1));
        g.fill(cx - 4, cy - 1, cx + 5, cy + 1, 0xFFFFFFFF);
        g.fill(cx - 1, cy - 4, cx + 1, cy + 5, 0xFFFFFFFF);

        // Helligkeitsleiste
        for (int i = 0; i < barH; i++) {
            int c = Color.HSBtoRGB(hue / 360f, sat / 100f, 1f - i / (float) barH);
            g.fill(barX, barY + i, barX + barW, barY + i + 1, 0xFF000000 | (c & 0xFFFFFF));
        }
        int vy = barY + (int) ((1.0f - val / 100f) * (barH - 1));
        g.fill(barX - 3, vy - 1, barX + barW + 3, vy + 1, 0xFFFFFFFF);

        // Vorschau + Werte
        int infoX = barX + barW + 16;
        g.fill(infoX, wheelY, infoX + 52, wheelY + 40, 0xFF000000 | color());
        g.fill(infoX, wheelY, infoX + 52, wheelY + 1, C_LINE);
        g.fill(infoX, wheelY + 39, infoX + 52, wheelY + 40, C_LINE);
        g.fill(infoX, wheelY, infoX + 1, wheelY + 40, C_LINE);
        g.fill(infoX + 51, wheelY, infoX + 52, wheelY + 40, C_LINE);

        String hex = String.format("#%06X", color());
        g.drawString(this.font, hex, infoX, wheelY + 48, C_TEXT);
        g.drawString(this.font, "H " + hue + "  S " + sat + "  V " + val, infoX, wheelY + 60, C_MUTED);

        // Buttons
        drawButton(g, px + 12, py + ph - 30, 70, 18, mouseX, mouseY, "Speichern", color());
        // Farb-Presets (wie in Bild 4 der Vorlage)
        g.drawString(this.font, "Presets", px + 12, py + ph - 56, C_MUTED);
        int sw = 18, gap = 6;
        for (int i = 0; i < PRESETS.length; i++) {
            int sx = px + 12 + i * (sw + gap), sy = py + ph - 44;
            int col = PRESETS[i];
            g.fill(sx, sy, sx + sw, sy + sw, col);
            if (col == (color() | 0)) g.fill(sx, sy, sx + sw, sy + 1, 0xFFFFFFFF);
            g.fill(sx, sy + sw - 1, sx + sw, sy + sw, 0x66000000);
        }

        drawButton(g, px + 88, py + ph - 30, 70, 18, mouseX, mouseY, "Zufall", C_MUTED);
        drawButton(g, px + 164, py + ph - 30, 74, 18, mouseX, mouseY, "Abbrechen", C_MUTED);

        super.render(g, mouseX, mouseY, partialTick);
    }

    private void drawButton(GuiGraphics g, int x, int y, int w, int h, int mx, int my, String text, int accent) {
        boolean hover = mx >= x && mx < x + w && my >= y && my < y + h;
        g.fill(x, y, x + w, y + h, hover ? 0xFF1D2634 : 0xFF141A23);
        g.fill(x, y + h - 1, x + w, y + h, accent);
        g.drawString(this.font, text, x + (w - this.font.width(text)) / 2, y + 5, hover ? C_TEXT : C_MUTED);
    }

    @Override
    public boolean mouseClicked(net.minecraft.client.input.MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x(), my = event.y();
        if (mx >= wheelX && mx < wheelX + wheelSize && my >= wheelY && my < wheelY + wheelSize) {
            dragWheel = true;
            updateWheel(mx, my);
            return true;
        }
        if (mx >= barX - 3 && mx < barX + barW + 3 && my >= barY && my < barY + barH) {
            dragVal = true;
            val = (int) Math.round((1.0 - (my - barY) / (double) barH) * 100);
            val = Math.max(0, Math.min(100, val));
            return true;
        }
        // Presets
        int sw = 18, gap = 6;
        for (int i = 0; i < PRESETS.length; i++) {
            int sx = px + 12 + i * (sw + gap), sy = py + ph - 44;
            if (mx >= sx && mx < sx + sw && my >= sy && my < sy + sw) {
                int rgb = PRESETS[i];
                float[] hsv = Color.RGBtoHSB((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF, null);
                hue = (int) (hsv[0] * 360);
                sat = (int) (hsv[1] * 100);
                val = (int) (hsv[2] * 100);
                return true;
            }
        }
        if (my >= py + ph - 30 && my < py + ph - 12) {
            if (mx >= px + 12 && mx < px + 82) {
                ClientConfig.setAccent(color());
                this.onClose();
                return true;
            }
            if (mx >= px + 88 && mx < px + 158) {
                java.util.Random r = new java.util.Random();
                hue = r.nextInt(360);
                sat = 55 + r.nextInt(45);
                val = 70 + r.nextInt(30);
                return true;
            }
            if (mx >= px + 164 && mx < px + 238) {
                this.onClose();
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    private void updateWheel(double mx, double my) {
        hue = (int) Math.max(0, Math.min(359, (mx - wheelX) / (double) wheelSize * 360));
        sat = (int) Math.max(0, Math.min(100, (my - wheelY) / (double) (wheelSize - 1) * 100));
    }

    @Override
    public boolean mouseDragged(net.minecraft.client.input.MouseButtonEvent event, double dx, double dy) {
        if (dragWheel) {
            updateWheel(event.x(), event.y());
            return true;
        }
        if (dragVal) {
            val = (int) Math.max(0, Math.min(100, (1.0 - (event.y() - barY) / (double) barH) * 100));
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(net.minecraft.client.input.MouseButtonEvent event) {
        dragWheel = false;
        dragVal = false;
        return super.mouseReleased(event);
    }

    @Override
    public void onClose() {
        if (this.minecraft != null) this.minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
