package de.nova.client.module.modules;

import de.nova.client.module.Category;
import de.nova.client.module.Module;
import de.nova.client.module.settings.NumberSetting;
import de.nova.client.render.Renderer3D;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class EntityEspModule extends Module {
    private final NumberSetting range = addSetting("Reichweite", 64, 16, 256, 16);

    public EntityEspModule() { super("ESP", Category.RENDER); }

    @Override
    public void onRender(float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        var self = mc.player;
        double r = range.get();

        var frustum = mc.levelRenderer.getCapturedFrustum();
        double camX = mc.gameRenderer.getMainCamera().position().x;
        double camY = mc.gameRenderer.getMainCamera().position().y;
        double camZ = mc.gameRenderer.getMainCamera().position().z;

        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof LivingEntity) || e == self || e instanceof ArmorStand) continue;
            if (self.distanceTo(e) > r) continue;

            // Nur zeichnen, was auch gerendert werden wuerde (sichtbar oder nicht ist egal,
            // aber nicht "weit hinter dir" -> das zieht auf Crystal-PvP die FPS runter)
            if (frustum != null && !mc.getEntityRenderDispatcher().shouldRender(e, frustum, camX, camY, camZ)) {
                // Spieler-ESP soll trotzdem zeigen, wer in der Naehe ist:
                if (!(e instanceof Player)) continue;
            }

            int color;
            if (e instanceof Player) color = 0xFF3333;
            else if (e instanceof Enemy) color = 0xFF9900;
            else color = 0x33FF66;

            Vec3 lerped = e.getPosition(partialTick);
            Vec3 offset = lerped.subtract(e.position());
            AABB box = e.getBoundingBox().move(offset);
            Renderer3D.box(box, color, 190);
        }
    }
}
