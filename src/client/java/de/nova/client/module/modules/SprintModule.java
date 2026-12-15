package de.nova.client.module.modules;

import de.nova.client.module.Category;
import de.nova.client.module.Module;
import net.minecraft.client.Minecraft;

public class SprintModule extends Module {
    public SprintModule() { super("Sprint", Category.MOVEMENT); }

    @Override
    public void onTick(Minecraft mc) {
        var p = mc.player;
        if (p == null) return;
        if (mc.options.keyUp.isDown() && !p.isShiftKeyDown() && !p.horizontalCollision && p.getFoodData().getFoodLevel() > 6) {
            p.setSprinting(true);
        }
    }
}
