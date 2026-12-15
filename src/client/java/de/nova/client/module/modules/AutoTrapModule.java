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

/** AutoTrap: baut einen Kaefig um das naechste Ziel. */
public class AutoTrapModule extends Module {
    private final NumberSetting range = addSetting("Reichweite", 4.5, 2.0, 6.0, 0.1);
    private final NumberSetting delay = addSetting("Verzoegerung (Ticks)", 2, 0, 20, 1);

    private int cooldown;

    public AutoTrapModule() {
        super("AutoTrap", "Baut einen Kaefig um Gegner", Category.COMBAT);
    }

    @Override
    public void onTick(Minecraft mc) {
        var p = mc.player;
        if (p == null || mc.level == null || mc.gameMode == null) return;
        if (cooldown-- > 0) return;

        net.minecraft.world.entity.Entity target = p;
        double best = range.get();
        for (var e : mc.level.players()) {
            if (e == p) continue;
            double d = p.distanceTo(e);
            if (d < best) { best = d; target = e; }
        }
        if (target == p) return;

        BlockPos feet = target.blockPosition();
        BlockPos[] spots = {
                feet.offset(1, 0, 0), feet.offset(-1, 0, 0), feet.offset(0, 0, 1), feet.offset(0, 0, -1),
                feet.offset(1, 1, 0), feet.offset(-1, 1, 0), feet.offset(0, 1, 1), feet.offset(0, 1, -1)
        };
        for (BlockPos pos : spots) {
            if (!mc.level.getBlockState(pos).canBeReplaced()) continue;
            if (p.getEyePosition().distanceTo(Vec3.atCenterOf(pos)) > range.get() + 1.0) continue;
            BlockPos below = pos.below();
            if (mc.level.getBlockState(below).canBeReplaced()) continue;
            var hit = new BlockHitResult(Vec3.atCenterOf(below).add(0, 0.5, 0), Direction.UP, below, false);
            mc.gameMode.useItemOn(p, InteractionHand.MAIN_HAND, hit);
            p.swing(InteractionHand.MAIN_HAND);
            cooldown = delay.getInt();
            return;
        }
    }
}
