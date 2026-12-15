package de.nova.client.module.modules;

import de.nova.client.module.Category;
import de.nova.client.module.Module;
import net.minecraft.client.Minecraft;

/** Setzt den Fallschaden zurueck, damit man ohne Schaden tief fallen kann. */
public class NoFallModule extends Module {
    public NoFallModule() {
        super("NoFall", "Kein Fallschaden", Category.MOVEMENT);
    }

    @Override
    public void onTick(Minecraft mc) {
        var p = mc.player;
        if (p == null) return;
        if (p.getDeltaMovement().y < -0.5) p.fallDistance = 0;
    }
}
