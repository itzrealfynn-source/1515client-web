package de.nova.client.module.modules;

import de.nova.client.module.Category;
import de.nova.client.module.Module;
import de.nova.client.module.settings.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/** Velocity: reduziert Rueckstoss (Knockback). */
public class VelocityModule extends Module {
    private final NumberSetting horizontal = addSetting("Horizontal %", 0, 0, 100, 5);
    private final NumberSetting vertical = addSetting("Vertikal %", 0, 0, 100, 5);

    private Vec3 last;

    public VelocityModule() {
        super("Velocity", "Weniger Knockback", Category.MOVEMENT);
    }

    @Override
    public void onTick(Minecraft mc) {
        var p = mc.player;
        if (p == null) return;
        Vec3 v = p.getDeltaMovement();
        if (last != null) {
            double dx = v.x - last.x, dy = v.y - last.y, dz = v.z - last.z;
            // Nur bei ploetzlichen Ausschlaegen eingreifen (Rueckstoss, nicht eigene Bewegung)
            if (Math.abs(dx) > 0.08 || Math.abs(dz) > 0.08 || dy > 0.2) {
                double hx = last.x + dx * (horizontal.get() / 100.0);
                double hz = last.z + dz * (horizontal.get() / 100.0);
                double hy = last.y + dy * (vertical.get() / 100.0);
                p.setDeltaMovement(hx, hy, hz);
                v = p.getDeltaMovement();
            }
        }
        last = v;
    }

    @Override
    protected void onDisable() {
        last = null;
    }
}
