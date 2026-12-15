package de.nova.client.gui;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

/**
 * Zur Laufzeit gebaute Texturen fuer das Nova-Menue:
 * Farbrad fuer die Farbwahl, weicher Farbverlauf (Verlaufsbalken, Hover-Glow)
 * und ein runder Verlauf fuer das Logo.
 */
public final class GradientTexture {
    public static final Identifier HUE_ID = Identifier.fromNamespaceAndPath("client1515", "hue_wheel");
    public static final Identifier FADE_ID = Identifier.fromNamespaceAndPath("client1515", "menu_fade");
    public static final Identifier GLOW_ID = Identifier.fromNamespaceAndPath("client1515", "logo_glow");

    /** Abgerundete Kachel (1px = 1px) fuer Fenster, Karten und Logo. */
    public static final Identifier ROUND_ID = Identifier.fromNamespaceAndPath("client1515", "round_tile");

    private static final int SIZE = 128;
    private static final int GLOW = 64;
    /** Aufloesung der Kachel-Maske; 48 reicht fuer scharfe Ecken bis ~24px. */
    private static final int TILE = 48;
    private static boolean built;

    private GradientTexture() {}

    public static void ensure() {
        if (built) return;
        var tm = Minecraft.getInstance().getTextureManager();
        // Beim Wechsel der Ressourcen-Packs werden dynamische Texturen entladen ->
        // dann neu aufbauen, sonst fehlen Farbrad/Verlauf (Warnung "Missing resource").
        if (tm.getTexture(HUE_ID) != null) { built = true; return; }

        // HSV-Rad: x = Farbton, y = Saettigung
        NativeImage hue = new NativeImage(NativeImage.Format.RGBA, SIZE, SIZE, false);
        for (int x = 0; x < SIZE; x++) {
            for (int y = 0; y < SIZE; y++) {
                float h = x / (float) SIZE;
                float s = y / (float) (SIZE - 1);
                int rgb = java.awt.Color.HSBtoRGB(h, s, 1f);
                hue.setPixelABGR(x, y, 0xFF000000 | (rgb & 0xFFFFFF));
            }
        }
        tm.register(HUE_ID, new DynamicTexture(() -> "1515client_hue", hue));

        // Senkrechter Verlauf weiss -> transparent (wird eingefaerbt gezeichnet)
        NativeImage fade = new NativeImage(NativeImage.Format.RGBA, 1, SIZE, false);
        for (int y = 0; y < SIZE; y++) {
            int a = (int) (255 * (1.0 - y / (double) (SIZE - 1)));
            fade.setPixelABGR(0, y, (a << 24) | 0x00FFFFFF);
        }
        tm.register(FADE_ID, new DynamicTexture(() -> "1515client_fade", fade));

        // Runder Verlauf: Mitte voll, Rand transparent
        NativeImage glow = new NativeImage(NativeImage.Format.RGBA, GLOW, GLOW, false);
        float mid = (GLOW - 1) / 2f;
        for (int x = 0; x < GLOW; x++) {
            for (int y = 0; y < GLOW; y++) {
                double d = Math.hypot(x - mid, y - mid) / mid;
                double a = Math.max(0, 1.0 - d);
                a = a * a * a; // weicher Abfall
                int alpha = (int) (255 * a);
                glow.setPixelABGR(x, y, (alpha << 24) | 0x00FFFFFF);
            }
        }
        tm.register(GLOW_ID, new DynamicTexture(() -> "1515client_glow", glow));

        // Abgerundetes Quadrat mit weicher Kante (wird eingefaerbt gezeichnet).
        // So sehen Fenster, Karten und das Logo aus wie auf der Webseite.
        NativeImage tile = new NativeImage(NativeImage.Format.RGBA, TILE, TILE, false);
        float rad = TILE * 0.30f;                 // Radius wie im Web (9px bei 28px)
        for (int x = 0; x < TILE; x++) {
            for (int y = 0; y < TILE; y++) {
                // Rand selbst bleibt voll deckend (sonst wird die Kante transparent)
                int edge = Math.min(Math.min(x, TILE - 1 - x), Math.min(y, TILE - 1 - y));
                double a;
                if (edge <= 0 || edge >= rad) {
                    a = 1.0;                                   // volle Flaeche
                } else {
                    // in der Ecke: Abstand zum Kreismittelpunkt der abgerundeten Ecke
                    float cx = Math.min(x, TILE - 1 - x);
                    float cy = Math.min(y, TILE - 1 - y);
                    double d = Math.hypot(rad - cx, rad - cy);
                    a = Math.max(0.0, Math.min(1.0, rad - d + 0.5));
                }
                int alpha = (int) (255 * a);
                tile.setPixelABGR(x, y, (alpha << 24) | 0x00FFFFFF);  // RGB=weiss, Alpha=Form
            }
        }
        tm.register(ROUND_ID, new DynamicTexture(() -> "1515client_round", tile));

        built = true;
    }

    public static void reset() {
        built = false;
    }
}
