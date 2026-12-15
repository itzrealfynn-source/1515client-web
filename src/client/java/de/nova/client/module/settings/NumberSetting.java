package de.nova.client.module.settings;

public class NumberSetting extends Setting {
    private final double min, max, step;
    private double value;

    public NumberSetting(String name, double def, double min, double max, double step) {
        super(name);
        this.value = def;
        this.min = min;
        this.max = max;
        this.step = step;
    }

    public double get() { return value; }
    public int getInt() { return (int) Math.round(value); }
    public float getFloat() { return (float) value; }

    public void increase() { set(value + step); }
    public void decrease() { set(value - step); }

    public void set(double v) {
        value = Math.max(min, Math.min(max, Math.round(v / step) * step));
    }

    /** 0..1, fuer den Regler im GUI. */
    public float fraction() {
        return (float) ((value - min) / (max - min));
    }

    public void setFraction(float f) {
        set(min + (max - min) * Math.max(0f, Math.min(1f, f)));
    }

    @Override public void scroll(double delta) {
        if (delta > 0) increase(); else decrease();
    }

    @Override
    public String display() {
        if (step >= 1) return Integer.toString(getInt());
        return String.format(java.util.Locale.ROOT, "%.2f", value);
    }
}
