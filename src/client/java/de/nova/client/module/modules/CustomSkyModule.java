package de.nova.client.module.modules;

import de.nova.client.module.Category;
import de.nova.client.module.Module;
import de.nova.client.module.settings.ModeSetting;
import de.nova.client.module.settings.NumberSetting;
import net.minecraft.client.Minecraft;

/**
 * CustomSky: eigenes Aussehen fuer Himmel und Licht.
 *
 * <p>Technisch ohne Shader umgesetzt: Nacht-Sicht als Grundlage und eine
 * einstellbare Helligkeit. Die Auswahl bestimmt den Farbton des Himmels,
 * indem die Zeit clientseitig vorgespult wird.</p>
 */
public class CustomSkyModule extends Module {
    private final ModeSetting theme = addMode("Himmel", "Nacht (Krypton)", "Nacht (Krypton)", "Sternenhimmel", "Wolkenmeer", "Sonnenuntergang", "Mittag", "Dunkelblau");
    private final NumberSetting brightness = addSetting("Helligkeit", 1.0, 0.3, 2.0, 0.1);

    private long baseTime = -1;
    private static CustomSkyModule instance;

    /** Aktuell geladenes Modul (fuer den Himmel-Renderer). */
    public static CustomSkyModule instance() { return instance; }

    /** Himmelsfarbe oben (RGB) je Theme - wird vom Renderer gelesen. */
    public int topColor() {
        return switch (theme.get()) {
            case "Sonnenuntergang" -> 0xFF3B2A6B;
            case "Mittag" -> 0xFF4C9BE8;
            case "Dunkelblau" -> 0xFF050A1A;
            case "Sternenhimmel" -> 0xFF060A18;
            case "Wolkenmeer" -> 0xFF0B1530;
            default -> 0xFF070B16;   // Nacht (Krypton)
        };
    }

    /** Himmelsfarbe unten (RGB) je Theme. */
    public int bottomColor() {
        return switch (theme.get()) {
            case "Sonnenuntergang" -> 0xFFE8734A;
            case "Mittag" -> 0xFFBFE3FF;
            case "Dunkelblau" -> 0xFF12203D;
            case "Sternenhimmel" -> 0xFF1A2444;
            case "Wolkenmeer" -> 0xFF4A5F8C;
            default -> 0xFF101A2E;   // Nacht (Krypton)
        };
    }

    /** Nebel-Farbe (RGB) passend zum Himmel. */
    public int fogColor() { return bottomColor(); }

    public CustomSkyModule() {
        super("CustomSky", "Eigener Himmel & Licht", Category.RENDER);
        instance = this;
    }

    @Override
    protected void onEnable() {
        baseTime = -1;
    }

    @Override
    public void onTick(Minecraft mc) {
        var p = mc.player;
        if (p == null || mc.level == null) return;

        long time = switch (theme.get()) {
            case "Sonnenuntergang" -> 12500L;
            case "Mittag" -> 6000L;
            case "Dunkelblau" -> 18000L;
            case "Sternenhimmel" -> 15000L;
            case "Wolkenmeer" -> 15500L;
            default -> 14000L; // Nacht (Krypton)
        };
        if (baseTime != time) {
            baseTime = time;
            mc.level.setTimeFromServer(mc.level.getDayTime(), time, false);
        }

        // Himmelsfarbe: die Vanilla-Skybox wird ueber die Nebel-/Himmelsfarbe des
        // ClientLevels gesetzt (Methode je Version unterschiedlich -> per Reflection).
        applySkyColor(mc, topColor() & 0xFFFFFF);

        // Helligkeit: Nacht-Sicht-Effekt als Lichtverstaerker
        if (brightness.get() > 1.0) {
            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(
                    net.minecraft.world.effect.MobEffects.NIGHT_VISION, 400, 0, false, false));
        }
    }

    private static java.lang.reflect.Method skyMethod;

    /** Setzt die Himmelsfarbe des aktuellen Levels, sofern die Methode existiert. */
    private static void applySkyColor(Minecraft mc, int rgb) {
        try {
            if (skyMethod == null) {
                for (String n : new String[]{"setSkyColor", "setSkyColorOverride", "setCustomSkyColor"}) {
                    try {
                        skyMethod = mc.level.getClass().getMethod(n, int.class);
                        break;
                    } catch (NoSuchMethodException ignored) {}
                }
            }
            if (skyMethod != null) skyMethod.invoke(mc.level, rgb);
        } catch (Exception ignored) {}
    }

    /** Wolkenmeer: Himmel wie auf den Referenzbildern (hoch, dunkelblau, dichte Wolken). */
    public boolean seaOfClouds() {
        return isEnabled() && "Wolkenmeer".equals(theme.get());
    }

    /** Sterne deutlich heller und dichter. */
    public boolean starryNight() {
        return isEnabled() && ("Sternenhimmel".equals(theme.get()) || "Nacht (Krypton)".equals(theme.get()));
    }

    @Override
    public String getHudInfo() {
        return theme.get();
    }
}
