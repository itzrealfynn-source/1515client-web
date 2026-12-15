package de.nova.client.config;

import de.nova.client.module.Module;
import de.nova.client.module.ModuleManager;
import de.nova.client.module.settings.BoolSetting;
import de.nova.client.module.settings.ModeSetting;
import de.nova.client.module.settings.NumberSetting;
import de.nova.client.module.settings.Setting;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Speichert Client-Einstellungen in config/1515client-client.properties:
 * Akzentfarbe, an/aus-Zustand aller Module und jede einzelne Einstellung.
 */
public final class ClientConfig {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("1515client-client.properties");

    private static final int[] PRESETS = {
            0x4DD0E1, 0xFF55FF, 0x7EE787, 0xFFD700, 0xFF5555, 0x9B5DE5, 0xFF8844, 0xFFFFFF
    };

    /** 0xRRGGBB */
    private static int accent = PRESETS[0];

    private ClientConfig() {}

    public static void load() {
        if (!Files.exists(FILE)) return;
        Properties p = new Properties();
        try (var in = Files.newInputStream(FILE)) {
            p.load(in);
            accent = Integer.parseInt(p.getProperty("accent", "4DD0E1").replace("0x", ""), 16) & 0xFFFFFF;
            for (Module m : ModuleManager.all()) {
                String key = key(m.getName());
                String on = p.getProperty("mod." + key);
                if (on != null) m.setEnabled(Boolean.parseBoolean(on));
                String kb = p.getProperty("key." + key);
                if (kb != null) {
                    try { m.getKeybind().setKey(Integer.parseInt(kb)); } catch (NumberFormatException ignored) {}
                }
                for (Setting s : m.getSettings()) {
                    String v = p.getProperty("set." + key + "." + key(s.getName()));
                    if (v == null) continue;
                    if (s instanceof BoolSetting b) b.set(Boolean.parseBoolean(v));
                    else if (s instanceof NumberSetting n) {
                        try { n.set(Double.parseDouble(v)); } catch (NumberFormatException ignored) {}
                    } else if (s instanceof ModeSetting mo) {
                        mo.set(v);
                    }
                }
            }
        } catch (Exception ignored) {}
    }

    public static void save() {
        Properties p = new Properties();
        p.setProperty("accent", String.format("%06X", accent));
        for (Module m : ModuleManager.all()) {
            String key = key(m.getName());
            p.setProperty("mod." + key, Boolean.toString(m.isEnabled()));
            p.setProperty("key." + key, Integer.toString(m.getKeybind().getKey()));
            for (Setting s : m.getSettings()) {
                p.setProperty("set." + key + "." + key(s.getName()), s.display());
            }
        }
        try (var out = Files.newOutputStream(FILE)) {
            p.store(out, "1515 Client - Akzentfarbe, Module und Einstellungen");
        } catch (IOException ignored) {}
    }

    private static String key(String s) {
        return s.replace(' ', '_').replace('ä', 'a').replace('ö', 'o').replace('ü', 'u').replace('ß', 's');
    }

    public static int getAccent() { return accent; }

    public static void setAccent(int rgb) {
        accent = rgb & 0xFFFFFF;
        save();
    }

    /** Akzentfarbe mit Alpha. */
    public static int accent(int alpha) {
        return (alpha << 24) | accent;
    }

    private static int index() {
        for (int i = 0; i < PRESETS.length; i++) if (PRESETS[i] == accent) return i;
        return 0;
    }

    public static void nextAccent() {
        setAccent(PRESETS[(index() + 1) % PRESETS.length]);
    }
}
