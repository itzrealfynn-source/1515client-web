package de.nova.client.module.modules;

import de.nova.client.module.Category;
import de.nova.client.module.Module;
import de.nova.client.module.settings.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.vehicle.boat.AbstractBoat;
import net.minecraft.world.phys.Vec3;

/** Fliegen im Boot: hoch mit Leertaste, runter mit Shift, vorwaerts mit W. */
public class BoatFlyModule extends Module {
    private final NumberSetting speed = addSetting("Speed", 0.7, 0.1, 3.0, 0.1);
    private final NumberSetting up = addSetting("Hoch/Runter", 0.5, 0.1, 2.0, 0.1);

    public BoatFlyModule() {
        super("BoatFly", "Im Boot durch die Luft fliegen", Category.MOVEMENT);
    }

    @Override
    public void onTick(Minecraft mc) {
        var p = mc.player;
        if (p == null) return;
        if (!(p.getVehicle() instanceof AbstractBoat boat)) return;

        var in = p.input.keyPresses;
        double yawRad = Math.toRadians(p.getYRot());
        Vec3 forward = new Vec3(-Math.sin(yawRad), 0, Math.cos(yawRad));
        Vec3 right = new Vec3(-Math.cos(yawRad), 0, -Math.sin(yawRad));

        Vec3 move = Vec3.ZERO;
        if (in.forward()) move = move.add(forward);
        if (in.backward()) move = move.subtract(forward);
        if (in.right()) move = move.add(right);
        if (in.left()) move = move.subtract(right);
        if (move.lengthSqr() > 0) move = move.normalize().scale(speed.get());

        double y = 0;
        if (in.jump()) y += up.get();
        if (in.shift()) y -= up.get();

        boat.setDeltaMovement(move.x, y, move.z);
        boat.fallDistance = 0;
        p.fallDistance = 0;
    }

    @Override
    public String getHudInfo() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.player.getVehicle() instanceof AbstractBoat ? "an" : null;
    }
}
