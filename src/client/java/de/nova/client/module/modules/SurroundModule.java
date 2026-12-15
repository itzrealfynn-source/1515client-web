package de.nova.client.module.modules;

import de.nova.client.module.Category;
import de.nova.client.module.Module;
import de.nova.client.module.settings.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Surround: baut Obsidian um die Fuesse (Crystal-PvP-Schutz). */
public class SurroundModule extends Module {
    private final NumberSetting delay = addSetting("Verzoegerung (Ticks)", 2, 0, 20, 1);

    private int cooldown;

    public SurroundModule() {
        super("Surround", "Baut Obsidian um dich (Crystal-Schutz)", Category.COMBAT);
    }

    @Override
    public void onTick(Minecraft mc) {
        var p = mc.player;
        if (p == null || mc.level == null || mc.gameMode == null) return;
        if (cooldown-- > 0) return;

        BlockPos feet = p.blockPosition();
        BlockPos[] spots = {
                feet.offset(1, 0, 0), feet.offset(-1, 0, 0), feet.offset(0, 0, 1), feet.offset(0, 0, -1)
        };
        for (BlockPos pos : spots) {
            if (!mc.level.getBlockState(pos).canBeReplaced()) continue;
            if (p.getEyePosition().distanceTo(Vec3.atCenterOf(pos)) > 4.5) continue;
            // Platzieren gegen den Block darunter
            BlockPos below = pos.below();
            if (mc.level.getBlockState(below).canBeReplaced()) continue;
            var hit = new BlockHitResult(Vec3.atCenterOf(below).add(0, 0.5, 0), Direction.UP, below, false);
            mc.gameMode.useItemOn(p, InteractionHand.MAIN_HAND, hit);
            p.swing(InteractionHand.MAIN_HAND);
            cooldown = delay.getInt();
            return;
        }
    }

    @Override
    public String getHudInfo() { return null; }
}
