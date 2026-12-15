package de.nova.client.module.modules;

import de.nova.client.module.Category;
import de.nova.client.module.Module;
import de.nova.client.module.settings.BoolSetting;
import net.minecraft.client.Minecraft;

/**
 * Obsec (Obfuscation): verschleiert den eigenen Namen, Skin und Bewegung
 * fuer die eigene Sicht und glaettet die Bewegung, damit man auf
 * Aufnahmen/Streams weniger auffaellt.
 *
 * <p>Rein clientseitig: andere Spieler sehen dich normal. Es wird nichts am
 * Server manipuliert.</p>
 */
public class ObsecModule extends Module {
    private final BoolSetting hideName = addBool("Namen verstecken", true);
    private final BoolSetting smoothRotation = addBool("Bewegung glaetten", true);
    private final BoolSetting hideParticles = addBool("Partikel aus", true);

    public ObsecModule() {
        super("Obsec", "Eigene Anzeige verschleiern (clientseitig)", Category.PLAYER);
    }

    public boolean hideOwnName() { return isEnabled() && hideName.get(); }
    public boolean smoothRotation() { return isEnabled() && smoothRotation.get(); }
    public boolean hideParticles() { return isEnabled() && hideParticles.get(); }

    @Override
    public void onTick(Minecraft mc) {
        var p = mc.player;
        if (p == null) return;
        if (isEnabled() && hideName.get()) {
            p.setCustomNameVisible(false);
        }
    }

    @Override
    public String getHudInfo() {
        return isEnabled() ? "on" : null;
    }
}
