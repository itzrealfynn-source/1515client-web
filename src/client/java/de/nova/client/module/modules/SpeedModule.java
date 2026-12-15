package de.nova.client.module.modules;

import de.nova.client.module.Category;
import de.nova.client.module.Module;
import de.nova.client.module.settings.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

public class SpeedModule extends Module {
    private final NumberSetting factor = addSetting("Faktor", 1.15, 1.0, 2.0, 0.05);

    public SpeedModule() { super("Speed", Category.MOVEMENT); }

    @Override
    public void onTick(Minecraft mc) {
        var p = mc.player;
        if (p == null) return;
        var o = mc.options;
        boolean moving = o.keyUp.isDown() || o.keyDown.isDown() || o.keyLeft.isDown() || o.keyRight.isDown();
        if (!moving || !p.onGround()) return;

        Vec3 v = p.getDeltaMovement();
        double f = factor.get();
        double hx = v.x * f, hz = v.z * f;
        double len = Math.sqrt(hx * hx + hz * hz);
        double max = 0.6;
        if (len > max) {
            hx = hx / len * max;
            hz = hz / len * max;
        }
        p.setDeltaMovement(hx, v.y, hz);
    }
}
