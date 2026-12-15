package de.nova.client.module.modules;

import de.nova.client.module.Category;
import de.nova.client.module.Module;
import de.nova.client.module.settings.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;

public class KillAuraModule extends Module {
    private final NumberSetting range = addSetting("Reichweite", 3.5, 2.0, 6.0, 0.1);

    public KillAuraModule() { super("KillAura", Category.COMBAT); }

    @Override
    public void onTick(Minecraft mc) {
        var p = mc.player;
        if (p == null || mc.level == null || mc.gameMode == null || mc.screen != null) return;
        if (p.getAttackStrengthScale(0.5f) < 1.0f) return;

        double r = range.get();
        LivingEntity best = null;
        float bestDist = Float.MAX_VALUE;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (!(e instanceof LivingEntity le) || le == p || !le.isAlive()) continue;
            if (le instanceof ArmorStand) continue;
            float d = p.distanceTo(le);
            if (d <= r && d < bestDist) {
                best = le;
                bestDist = d;
            }
        }
        if (best != null) {
            mc.gameMode.attack(p, best);
            p.swing(InteractionHand.MAIN_HAND);
        }
    }
}
