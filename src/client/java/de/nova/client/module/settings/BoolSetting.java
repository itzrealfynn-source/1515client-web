package de.nova.client.module.settings;

public class BoolSetting extends Setting {
    private boolean value;

    public BoolSetting(String name, boolean def) {
        super(name);
        this.value = def;
    }

    public boolean get() { return value; }
    public void set(boolean v) { value = v; }

    @Override public void click() { value = !value; }
    @Override public String display() { return value ? "an" : "aus"; }
}
