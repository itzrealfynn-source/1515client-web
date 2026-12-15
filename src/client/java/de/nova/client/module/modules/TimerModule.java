package de.nova.client.module.modules;

import de.nova.client.module.Category;
import de.nova.client.module.Module;
import de.nova.client.module.settings.NumberSetting;
import net.minecraft.client.Minecraft;

/**
 * Timer: beschleunigt das Spieltempo clientseitig.
 * Nur sichtbar in der eigenen Bewegung/Animation - der Server bleibt unberuehrt.
 */
public class TimerModule extends Module {
    private final NumberSetting speed = addSetting("Geschwindigkeit", 1.2, 0.5, 2.0, 0.05);

    public TimerModule() {
        super("Timer", "Spieltempo (clientseitig)", Category.MISC);
    }

    public float factor() {
        return isEnabled() ? speed.getFloat() : 1.0f;
    }

    @Override
    public String getHudInfo() {
        return String.format(java.util.Locale.ROOT, "%.2fx", speed.get());
    }
}
