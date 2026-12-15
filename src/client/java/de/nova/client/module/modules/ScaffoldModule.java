package de.nova.client.module.modules;

import de.nova.client.module.Category;
import de.nova.client.module.Module;
import de.nova.client.module.settings.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Scaffold: legt Bloecke unter die Fuesse, waehrend du laeufst. */
public class ScaffoldModule extends Module {
    private final NumberSetting delay = addSetting("Verzoegerung (Ticks)", 1, 0, 10, 1);

    private int cooldown;

    public ScaffoldModule() {
        super("Scaffold", "Bloecke automatisch unter die Fuesse", Category.MOVEMENT);
    }

    @Override
    public void onTick(Minecraft mc) {
        var p = mc.player;
        if (p == null || mc.level == null || mc.gameMode == null) return;
        if (cooldown-- > 0) return;

        BlockPos below = p.blockPosition().below();
        if (!mc.level.getBlockState(below).canBeReplaced()) return;

        // Nachbarblock suchen, gegen den wir platzieren koennen
        for (Direction d : Direction.values()) {
            if (d == Direction.UP) continue;
            BlockPos support = below.relative(d);
            if (mc.level.getBlockState(support).canBeReplaced()) continue;
            Vec3 hitVec = Vec3.atCenterOf(support).add(
                    d.getStepX() * 0.5, d.getStepY() * 0.5, d.getStepZ() * 0.5);
            var hit = new BlockHitResult(hitVec, d.getOpposite(), support, false);
            mc.gameMode.useItemOn(p, InteractionHand.MAIN_HAND, hit);
            p.swing(InteractionHand.MAIN_HAND);
            cooldown = delay.getInt();
            return;
        }
    }
}
