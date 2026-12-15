package de.nova.client.config;

import de.nova.client.module.Module;
import de.nova.client.module.ModuleManager;
import de.nova.client.module.settings.BoolSetting;
import de.nova.client.module.settings.ModeSetting;
import de.nova.client.module.settings.NumberSetting;
import de.nova.client.module.settings.Setting;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * Profile ("Slots"): speichert den kompletten Zustand des Clients -
 * welche Module an sind, alle Einstellungen, Tastenbelegungen und die Akzentfarbe.
 *
 * <p>5 Slots, dazu ein Start-Slot: der wird beim Anmelden automatisch geladen.</p>
 */
public final class Profiles {
    public static final int SLOTS = 5;

    private static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve("1515client-profiles");
    private static final Path SETTINGS = FabricLoader.getInstance().getConfigDir().resolve("1515client-client.properties");

    private static final String[] NAMES = new String[SLOTS + 1];
    private static final long[] SAVED_AT = new long[SLOTS + 1];
    private static int startSlot = 0;   // 0 = aus, 1..5 = Slot

    private Profiles() {}

    private static Path file(int slot) { return DIR.resolve("slot" + slot + ".properties"); }

    public static String name(int slot) {
        if (slot < 1 || slot > SLOTS) return "";
        if (NAMES[slot] != null) return NAMES[slot];
        return "Slot " + slot;
    }

    public static long savedAt(int slot) { return SAVED_AT[slot]; }

    public static boolean isEmpty(int slot) {
        return slot < 1 || slot > SLOTS || !Files.exists(file(slot));
    }

    public static int startSlot() { return startSlot; }

    public static void setStartSlot(int slot) {
        startSlot = Math.max(0, Math.min(SLOTS, slot));
        writeMeta();
    }

    public static void rename(int slot, String name) {
        if (slot < 1 || slot > SLOTS) return;
        NAMES[slot] = name == null || name.isBlank() ? null : name.trim();
        writeMeta();
    }

    /** Kopiert die aktuelle Konfiguration in den Slot. */
    public static boolean save(int slot) {
        if (slot < 1 || slot > SLOTS) return false;
        try {
            Files.createDirectories(DIR);
            if (Files.exists(SETTINGS)) Files.copy(SETTINGS, file(slot), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            SAVED_AT[slot] = System.currentTimeMillis();
            writeMeta();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /** Laedt den Slot als aktuelle Konfiguration. */
    public static boolean load(int slot) {
        if (isEmpty(slot)) return false;
        try {
            Files.copy(file(slot), SETTINGS, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            ClientConfig.load();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /** Wird beim Anmelden aufgerufen: laedt den Start-Slot, falls einer gesetzt ist. */
    public static void applyStartSlot() {
        if (startSlot >= 1 && startSlot <= SLOTS) load(startSlot);
    }

    // ---- Metadaten (Namen + Start-Slot) ----

    private static Path meta() { return DIR.resolve("profiles.properties"); }

    public static void loadMeta() {
        if (!Files.exists(meta())) return;
        Properties p = new Properties();
        try (var in = Files.newInputStream(meta())) {
            p.load(in);
            startSlot = Integer.parseInt(p.getProperty("startSlot", "0"));
            for (int i = 1; i <= SLOTS; i++) {
                String n = p.getProperty("name." + i);
                NAMES[i] = n == null || n.isBlank() ? null : n;
                String t = p.getProperty("time." + i);
                SAVED_AT[i] = t == null ? 0 : Long.parseLong(t);
            }
        } catch (Exception ignored) {}
    }

    private static void writeMeta() {
        Properties p = new Properties();
        p.setProperty("startSlot", Integer.toString(startSlot));
        for (int i = 1; i <= SLOTS; i++) {
            if (NAMES[i] != null) p.setProperty("name." + i, NAMES[i]);
            if (SAVED_AT[i] > 0) p.setProperty("time." + i, Long.toString(SAVED_AT[i]));
        }
        try {
            Files.createDirectories(DIR);
            try (var out = Files.newOutputStream(meta())) {
                p.store(out, "1515 Client - Slots");
            }
        } catch (Exception ignored) {}
    }

    /** Fuer die Anzeige: Anzahl aktiver Module im Slot (aus der Datei gelesen). */
    public static int activeCount(int slot) {
        if (isEmpty(slot)) return 0;
        Properties p = new Properties();
        try (var in = Files.newInputStream(file(slot))) {
            p.load(in);
        } catch (Exception e) {
            return 0;
        }
        int n = 0;
        for (Module m : ModuleManager.all()) {
            String key = m.getName().replace(' ', '_');
            if (Boolean.parseBoolean(p.getProperty("mod." + key, "false"))) n++;
        }
        return n;
    }
}
