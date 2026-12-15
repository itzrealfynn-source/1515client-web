package de.nova.client.module.modules;

import de.nova.client.module.Category;
import de.nova.client.module.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

public class FullbrightModule extends Module {
    public FullbrightModule() { super("Fullbright", Category.RENDER); }

    @Override
    public void onTick(Minecraft mc) {
        var p = mc.player;
        if (p == null) return;
        MobEffectInstance current = p.getEffect(MobEffects.NIGHT_VISION);
        // Vanilla-Bloecke haben "infinity"; nicht jede Tick neu setzen, sonst flackert die Anzeige
        if (current == null) {
            p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 100000, 0, false, false));
        }
    }

    @Override
    protected void onDisable() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) mc.player.removeEffect(MobEffects.NIGHT_VISION);
    }

    @Override
    public String getHudInfo() {
        return "Gamma";
    }
}
