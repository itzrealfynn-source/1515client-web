package de.nova.client.module.modules;

import de.nova.client.module.Category;
import de.nova.client.module.Module;
import de.nova.client.module.settings.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/** Einfacher Creative-Style-Flug. Verhaelt sich wie ein normaler Flug-Hack und ist NICHT getarnt. */
public class FlightModule extends Module {
    private final NumberSetting speed = addSetting("Speed", 0.6, 0.1, 2.0, 0.1);

    public FlightModule() { super("Flight", Category.MOVEMENT); }

    @Override
    public void onTick(Minecraft mc) {
        var p = mc.player;
        if (p == null) return;
        var o = mc.options;
        double s = speed.get();

        double yawRad = Math.toRadians(p.getYRot());
        Vec3 forward = new Vec3(-Math.sin(yawRad), 0, Math.cos(yawRad));
        Vec3 right = new Vec3(-Math.cos(yawRad), 0, -Math.sin(yawRad));

        Vec3 move = Vec3.ZERO;
        if (o.keyUp.isDown())    move = move.add(forward);
        if (o.keyDown.isDown())  move = move.subtract(forward);
        if (o.keyRight.isDown()) move = move.add(right);
        if (o.keyLeft.isDown())  move = move.subtract(right);
        if (move.lengthSqr() > 0) move = move.normalize().scale(s);

        double y = 0;
        if (o.keyJump.isDown())  y += s;
        if (o.keyShift.isDown()) y -= s;

        p.setDeltaMovement(move.x, y, move.z);
        p.fallDistance = 0;
    }
}
