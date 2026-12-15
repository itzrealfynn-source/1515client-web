package de.nova.client.module.settings;

/** Basisklasse fuer alle Einstellungen eines Moduls (Zahl, Schalter, Auswahl). */
public abstract class Setting {
    private final String name;

    protected Setting(String name) { this.name = name; }

    public String getName() { return name; }

    /** Kurzer Text fuer die Anzeige hinter dem Namen. */
    public abstract String display();

    /** Wird beim Klick auf die Zeile aufgerufen (Schalter/Weiter). */
    public void click() {}

    /** Wird beim Klick mit der rechten Maustaste aufgerufen. */
    public void rightClick() {}

    /** Wird beim Scrollen ueber der Zeile aufgerufen. */
    public void scroll(double delta) {}
}
