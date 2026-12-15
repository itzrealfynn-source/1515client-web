package de.nova.client.module.modules;

import de.nova.client.module.Category;
import de.nova.client.module.Module;
import de.nova.client.module.settings.NumberSetting;
import de.nova.client.render.Renderer3D;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Tracer: eine Linie vom eigenen Koerper zu jedem Spieler in Reichweite.
 * Zeichnet nur duenn (1 Block breite Box) -> faellt optisch wie eine Linie aus.
 */
public class TracerModule extends Module {
    private final NumberSetting range = addSetting("Reichweite", 96, 16, 256, 16);

    public TracerModule() { super("Tracer", Category.RENDER); }

    @Override
    public void onRender(float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        var self = mc.player;
        if (self == null || mc.level == null) return;

        double r = range.get();
        Vec3 eye = self.getEyePosition(partialTick);

        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof Player) || e == self || !e.isAlive()) continue;
            if (self.distanceTo(e) > r) continue;

            Vec3 target = e.getPosition(partialTick).add(0, e.getBbHeight() * 0.5, 0);
            Renderer3D.box(lineBox(eye, target), 0xFF3333, 200);
        }
    }

    /** Sehr duenne Box entlang der Strecke a->b (so wird daraus optisch eine Linie). */
    private static AABB lineBox(Vec3 a, Vec3 b) {
        double t = 0.02;
        return new AABB(
                Math.min(a.x, b.x) - t, Math.min(a.y, b.y) - t, Math.min(a.z, b.z) - t,
                Math.max(a.x, b.x) + t, Math.max(a.y, b.y) + t, Math.max(a.z, b.z) + t
        );
    }
}
