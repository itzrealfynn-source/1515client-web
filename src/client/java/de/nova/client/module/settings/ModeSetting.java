package de.nova.client.module.settings;

import java.util.List;

public class ModeSetting extends Setting {
    private final List<String> modes;
    private int index;

    public ModeSetting(String name, String def, String... modes) {
        super(name);
        this.modes = List.of(modes);
        int i = this.modes.indexOf(def);
        this.index = Math.max(0, i);
    }

    public String get() { return modes.get(index); }

    /** Alle Auswahlmoeglichkeiten (fuer die GUI). */
    public List<String> getModes() { return modes; }

    /** Direkt setzen (Laden aus der Config). */
    public void set(String mode) {
        int i = modes.indexOf(mode);
        if (i >= 0) index = i;
    }
    public boolean is(String m) { return get().equalsIgnoreCase(m); }

    @Override public void click() { index = (index + 1) % modes.size(); }
    @Override public void rightClick() { index = (index + modes.size() - 1) % modes.size(); }
    @Override public String display() { return get(); }
}
