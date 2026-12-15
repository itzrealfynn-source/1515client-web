package de.nova.client.module;

import de.nova.client.module.settings.BoolSetting;
import de.nova.client.module.settings.KeybindSetting;
import de.nova.client.module.settings.ModeSetting;
import de.nova.client.module.settings.NumberSetting;
import de.nova.client.module.settings.Setting;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public abstract class Module {
    private final String name;
    private final String description;
    private final Category category;
    private final List<Setting> settings = new ArrayList<>();
    private boolean enabled;
    /** Fuer die GUI: Einstellungen ausgeklappt? */
    private boolean expanded;
    /** Taste, die das Modul ein-/ausschaltet (0 = keine). */
    private KeybindSetting keybind;
    private boolean keyWasDown;

    protected Module(String name, Category category) {
        this(name, null, category);
    }

    protected Module(String name, String description, Category category) {
        this.name = name;
        this.description = description;
        this.category = category;
    }

    protected NumberSetting addSetting(String name, double def, double min, double max, double step) {
        NumberSetting s = new NumberSetting(name, def, min, max, step);
        settings.add(s);
        return s;
    }

    protected BoolSetting addBool(String name, boolean def) {
        BoolSetting s = new BoolSetting(name, def);
        settings.add(s);
        return s;
    }

    protected ModeSetting addMode(String name, String def, String... modes) {
        ModeSetting s = new ModeSetting(name, def, modes);
        settings.add(s);
        return s;
    }

    public String getName() { return name; }

    /** Tastenbelegung dieses Moduls; wird beim ersten Zugriff angelegt. */
    public KeybindSetting getKeybind() {
        if (keybind == null) keybind = new KeybindSetting("Taste", 0);
        return keybind;
    }

    public boolean hasKeybind() { return keybind != null && keybind.getKey() > 0; }

    /** Wird jeden Tick aufgerufen: schaltet bei Tastendruck um (Flankenerkennung). */
    public void pollKeybind() {
        if (keybind == null || keybind.getKey() <= 0) { keyWasDown = false; return; }
        boolean down = keybind.isDown();
        if (down && !keyWasDown) toggle();
        keyWasDown = down;
    }
    /** Kurzbeschreibung fuer die GUI; ohne eigene Angabe ein sinnvoller Standardtext. */
    public String getDescription() {
        if (description != null && !description.isBlank()) return description;
        return Defaults.of(name);
    }

    /** Standard-Beschreibungen fuer Module ohne eigenen Text. */
    private static final class Defaults {
        static String of(String name) {
            return switch (name) {
                case "KillAura" -> "Greift Gegner in Reichweite automatisch an";
                case "Sprint" -> "Rennt dauerhaft, ohne Sprint-Taste";
                case "Speed" -> "Schneller laufen";
                case "Flight" -> "Frei durch die Luft fliegen";
                case "ESP" -> "Zeigt Spieler und Mobs durch Waende";
                case "Fullbright" -> "Volle Helligkeit, keine dunklen Ecken";
                case "Tracer" -> "Linien zu Spielern und Mobs";
                case "X-Ray" -> "Zeigt nur wertvolle Erze";
                case "Chunk Finder" -> "Sucht neue Chunks in der Umgebung";
                default -> "Modul von 1515 Client";
            };
        }
    }
    public Category getCategory() { return category; }
    public boolean isEnabled() { return enabled; }
    public boolean isExpanded() { return expanded; }
    public void setExpanded(boolean v) { expanded = v; }
    public List<Setting> getSettings() { return Collections.unmodifiableList(settings); }
    public boolean hasSettings() { return !settings.isEmpty(); }

    public void toggle() { setEnabled(!enabled); }

    public void setEnabled(boolean value) {
        if (value == enabled) return;
        enabled = value;
        if (enabled) onEnable(); else onDisable();
    }

    protected void onEnable() {}
    protected void onDisable() {}

    /** Wird jeden Client-Tick aufgerufen, solange das Modul aktiv ist. */
    public void onTick(Minecraft mc) {}

    /** Wird pro Frame aufgerufen. Hier Boxen ueber Renderer3D.box(...) anmelden. */
    public void onRender(float partialTick) {}

    /** Zusatztext fuer die HUD-Liste (oder null). */
    public String getHudInfo() { return null; }
}
