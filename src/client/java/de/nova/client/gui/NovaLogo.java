package de.nova.client.gui;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

/**
 * Das 1515-Client-Logo - identisch zur Webseite:
 * abgerundete Kachel mit Verlauf (Akzent -> Blau), feine weisse Kante,
 * weicher Schatten und die Ziffernfolge "1515" dunkel auf der Kachel.
 *
 * Alles wird aus Flaechen gezeichnet (keine Bilddatei), damit das Logo in jeder
 * Akzentfarbe und in jeder Groesse scharf bleibt.
 */
public final class NovaLogo {
    private NovaLogo() {}

    /** Verlaufsfarbe der Kachel (wie auf der Webseite: Akzent -> #5a7fb5). */
    private static int endColor() { return 0xFF5A7FB5; }

    /** Grosse Kachel mit "1515" (Menue-Kopf, Login-Fenster). */
    public static void drawBig(GuiGraphics g, Font font, int x, int y, int size, int accent) {
        drawTile(g, x, y, size, accent);
        draw1515(g, x, y, size, size >= 30 ? 2 : 1);
    }

    /** Kleine Kachel (HUD-Watermark). */
    public static void drawSmall(GuiGraphics g, int x, int y, int accent) {
        drawTile(g, x, y, 10, accent);
        draw1515(g, x, y, 10, 0);
    }

    /** Abgerundete Kachel mit Verlauf, Rand und Schatten. */
    private static void drawTile(GuiGraphics g, int x, int y, int size, int accent) {
        int r = Math.max(3, size / 3);                 // Eckenradius wie im Web (9px bei 28px)

        // Schatten (weich, nach unten versetzt)
        g.fill(x + r / 2, y + size, x + size - r / 2, y + size + 1, 0x55000000);

        // Grundflaeche abgerundet
        roundRect(g, x, y, size, r, 0xFF0A1018);

        // Verlauf: oben Akzentfarbe, unten Blau (in Stufen, wirkt wie ein Gradient)
        int steps = Math.max(6, size);
        for (int i = 0; i < steps; i++) {
            float t = i / (float) (steps - 1);
            int col = mix(accent, endColor(), t);
            int yy = y + i * size / steps;
            int yy2 = y + (i + 1) * size / steps;
            int inset = insetFor(yy - y, size, r);
            if (yy2 > yy) g.fill(x + inset, yy, x + size - inset, yy2, col);
        }

        // feine weisse Kante (1px)
        roundRectOutline(g, x, y, size, r, 0x22FFFFFF);
    }

    /** Zeichnet "1515" pixelgenau in die Kachel; scale 0 = automatisch. */
    private static void draw1515(GuiGraphics g, int x, int y, int size, int scale) {
        int s = scale > 0 ? scale : Math.max(1, size / 10);
        int glyphW = 3 * s;                // Ziffer 2*s breit + 1*s Abstand
        int totalW = glyphW * 4 - s;       // vier Ziffern
        int h = 7 * s;
        int ox = x + (size - totalW) / 2;
        int oy = y + (size - h) / 2;
        int col = 0xFF0A1018;              // dunkel auf der Kachel (wie im Web)

        for (int i = 0; i < 4; i++) {
            int dx = ox + i * glyphW;
            if (i % 2 == 0) drawOne(g, dx, oy, s, col);
            else drawFive(g, dx, oy, s, col);
        }
    }

    /** Ziffer "1": senkrechter Balken + kleine Fahne. */
    private static void drawOne(GuiGraphics g, int x, int y, int s, int c) {
        g.fill(x + s, y, x + 2 * s, y + 7 * s, c);
        g.fill(x, y + s, x + s, y + 2 * s, c);
    }

    /** Ziffer "5": oben, links, Mitte, rechts, unten. */
    private static void drawFive(GuiGraphics g, int x, int y, int s, int c) {
        g.fill(x, y, x + 2 * s, y + s, c);                    // oben
        g.fill(x, y, x + s, y + 3 * s, c);                    // links
        g.fill(x, y + 3 * s, x + 2 * s, y + 4 * s, c);        // Mitte
        g.fill(x + s, y + 4 * s, x + 2 * s, y + 7 * s, c);    // rechts
        g.fill(x, y + 6 * s, x + 2 * s, y + 7 * s, c);        // unten
    }

    // ---------- Hilfsfunktionen ----------

    /** Einzug einer Zeile fuer die abgerundete Ecke. */
    private static int insetFor(int dy, int size, int r) {
        if (dy < r) return r - (int) Math.sqrt(Math.max(0, r * r - (r - dy) * (r - dy)));
        if (dy >= size - r) {
            int dy2 = size - 1 - dy;
            return r - (int) Math.sqrt(Math.max(0, r * r - (r - dy2) * (r - dy2)));
        }
        return 0;
    }

    private static void roundRect(GuiGraphics g, int x, int y, int size, int r, int col) {
        for (int i = 0; i < size; i++) {
            int inset = insetFor(i, size, r);
            g.fill(x + inset, y + i, x + size - inset, y + i + 1, col);
        }
    }

    private static void roundRectOutline(GuiGraphics g, int x, int y, int size, int r, int col) {
        for (int i = 0; i < size; i++) {
            int inset = insetFor(i, size, r);
            g.fill(x + inset, y + i, x + size - inset, y + i + 1, col);
        }
    }

    /** Lineare Farbmischung zweier ARGB-Farben. */
    private static int mix(int a, int b, float t) {
        int aa = (a >>> 24) & 0xFF, ar = (a >>> 16) & 0xFF, ag = (a >>> 8) & 0xFF, ab = a & 0xFF;
        int ba = (b >>> 24) & 0xFF, br = (b >>> 16) & 0xFF, bg = (b >>> 8) & 0xFF, bb = b & 0xFF;
        int ra = (int) (aa + (ba - aa) * t);
        int rr = (int) (ar + (br - ar) * t);
        int rg = (int) (ag + (bg - ag) * t);
        int rb = (int) (ab + (bb - ab) * t);
        return (ra << 24) | (rr << 16) | (rg << 8) | rb;
    }
}
