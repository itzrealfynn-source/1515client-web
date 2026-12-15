package de.nova.client.module.modules;

import de.nova.client.module.Category;
import de.nova.client.module.Module;
import de.nova.client.module.settings.BoolSetting;
import de.nova.client.module.settings.ModeSetting;
import de.nova.client.module.settings.NumberSetting;
import de.nova.client.render.Renderer3D;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Nuker: baut Bloecke in der Naehe automatisch ab (nur bestimmte Sorten). */
public class NukerModule extends Module {
    private final ModeSetting which = addMode("Was", "Nur Erze", "Nur Erze", "Alles", "Nur Holz");
    private final NumberSetting range = addSetting("Reichweite", 4.5, 2.0, 6.0, 0.1);
    private final NumberSetting delay = addSetting("Verzoegerung (Ticks)", 1, 0, 10, 1);
    private final BoolSetting render = addBool("Boxen zeichnen", false);

    private int cooldown;
    private final List<BlockPos> shown = new ArrayList<>();

    public NukerModule() {
        super("Nuker", "Baut Bloecke in der Naehe ab", Category.WORLD);
    }

    private boolean wanted(BlockState s) {
        if (s.isAir()) return false;
        String mode = which.get();
        if (mode.equals("Alles")) return !s.isAir();
        if (mode.equals("Nur Holz")) return s.is(net.minecraft.tags.BlockTags.LOGS) || s.is(net.minecraft.tags.BlockTags.PLANKS);
        // Erze
        return s.is(net.minecraft.tags.BlockTags.COAL_ORES) || s.is(net.minecraft.tags.BlockTags.IRON_ORES)
                || s.is(net.minecraft.tags.BlockTags.COPPER_ORES) || s.is(net.minecraft.tags.BlockTags.GOLD_ORES)
                || s.is(net.minecraft.tags.BlockTags.REDSTONE_ORES) || s.is(net.minecraft.tags.BlockTags.LAPIS_ORES)
                || s.is(net.minecraft.tags.BlockTags.DIAMOND_ORES) || s.is(net.minecraft.tags.BlockTags.EMERALD_ORES)
                || s.is(Blocks.ANCIENT_DEBRIS) || s.is(Blocks.NETHER_QUARTZ_ORE);
    }

    @Override
    public void onTick(Minecraft mc) {
        var p = mc.player;
        if (p == null || mc.level == null || mc.gameMode == null) return;
        if (cooldown-- > 0) return;

        double r = range.get();
        BlockPos origin = p.blockPosition();
        int ri = (int) Math.ceil(r);
        for (int dx = -ri; dx <= ri; dx++) {
            for (int dy = -ri; dy <= ri; dy++) {
                for (int dz = -ri; dz <= ri; dz++) {
                    BlockPos pos = origin.offset(dx, dy, dz);
                    if (p.getEyePosition().distanceTo(Vec3.atCenterOf(pos)) > r) continue;
                    BlockState st = mc.level.getBlockState(pos);
                    if (!wanted(st)) continue;
                    if (render.get()) shown.add(pos);
                    mc.gameMode.startDestroyBlock(pos, Direction.UP);
                    p.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                    cooldown = delay.getInt();
                    return;
                }
            }
        }
    }

    @Override
    public void onRender(float partialTick) {
        for (BlockPos pos : shown) Renderer3D.box(new AABB(pos), 0xFF8844, 180);
        if (!shown.isEmpty()) shown.clear();
    }
}
