package de.nova.client.module.modules;

import de.nova.client.module.Category;
import de.nova.client.module.Module;
import de.nova.client.module.settings.BoolSetting;

/** Schaltet die Modul-Liste oben rechts im Spiel ein/aus. */
public class HudModule extends Module {
    private final BoolSetting watermark = addBool("Watermark", true);
    private final BoolSetting list = addBool("Modul-Liste", true);
    private final BoolSetting spotify = addBool("Spotify (unten rechts)", true);

    public HudModule() {
        super("HUD", "Modul-Liste & Watermark im Spiel", Category.MISC);
    }

    public boolean showWatermark() { return watermark.get(); }

    /** Spotify-Anzeige unten rechts. */
    public boolean showSpotify() { return spotify.get(); }
    public boolean showList() { return list.get(); }
}
