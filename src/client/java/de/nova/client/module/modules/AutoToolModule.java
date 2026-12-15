package de.nova.client.module.modules;

import de.nova.client.module.Category;
import de.nova.client.module.Module;
import de.nova.client.module.settings.BoolSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Waehlt automatisch das beste Werkzeug fuer den Block, den du gerade abbaust. */
public class AutoToolModule extends Module {
    private final BoolSetting onlyWhileMining = addBool("Nur beim Abbauen", true);
    private int lastSlot = -1;

    public AutoToolModule() {
        super("AutoTool", "Bestes Werkzeug automatisch", Category.PLAYER);
    }

    @Override
    public void onTick(Minecraft mc) {
        var p = mc.player;
        if (p == null) return;

        boolean mining = mc.options.keyAttack.isDown();
        if (onlyWhileMining.get() && !mining) return;

        if (!(mc.hitResult instanceof BlockHitResult bhr) || mc.hitResult.getType() != HitResult.Type.BLOCK) return;
        var state = mc.level.getBlockState(bhr.getBlockPos());
        if (state.isAir()) return;

        int best = -1;
        float bestSpeed = 1.0f;
        var inv = p.getInventory();
        for (int slot = 0; slot < 9; slot++) {
            var stack = inv.getItem(slot);
            if (stack.isEmpty()) continue;
            float speed = stack.getDestroySpeed(state);
            if (speed > bestSpeed) {
                bestSpeed = speed;
                best = slot;
            }
        }
        if (best == -1 || inv.getSelectedSlot() == best) return;

        lastSlot = inv.getSelectedSlot();
        inv.setSelectedSlot(best);
    }

    @Override
    protected void onDisable() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && lastSlot >= 0) {
            mc.player.getInventory().setSelectedSlot(lastSlot);
            lastSlot = -1;
        }
    }
}
