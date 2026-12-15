package de.nova.client.module.modules;

import de.nova.client.module.Category;
import de.nova.client.module.Module;
import de.nova.client.module.settings.BoolSetting;

/** NoRender: blendet Regen, Feuer-Overlay und Nebel aus. */
public class NoRenderModule extends Module {
    private final BoolSetting weather = addBool("Regen/Schnee", true);
    private final BoolSetting fire = addBool("Feuer-Overlay", true);

    public NoRenderModule() {
        super("NoRender", "Kein Regen/Feuer im Bild", Category.RENDER);
    }

    public boolean hideWeather() { return isEnabled() && weather.get(); }
    public boolean hideFire() { return isEnabled() && fire.get(); }
}
