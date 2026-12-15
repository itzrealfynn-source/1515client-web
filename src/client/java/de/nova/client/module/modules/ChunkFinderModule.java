package de.nova.client.module.modules;

import de.nova.client.module.Category;
import de.nova.client.module.ChunkScanModule;
import de.nova.client.module.settings.NumberSetting;
import de.nova.client.render.Renderer3D;
import net.minecraft.client.Minecraft;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;

import java.util.Locale;
import java.util.Set;

/**
 * Chunk Finder: zaehlt pro Chunk "unnatuerliche" Bloecke (Bretter, Kisten, Fackeln,
 * Glas, Wolle, Betten ...) und markiert Chunks mit vielen davon als Platte durch die Wand.
 * Vorsicht: Doerfer, Minenschaechte und andere Strukturen loesen das ebenfalls aus.
 */
public class ChunkFinderModule extends ChunkScanModule<ChunkFinderModule.Hit> {
    public record Hit(int cx, int cz, int count, int avgY) {}

    private static final Set<Block> BUILT = Set.of(
            Blocks.CHEST, Blocks.TRAPPED_CHEST, Blocks.BARREL, Blocks.FURNACE, Blocks.BLAST_FURNACE,
            Blocks.SMOKER, Blocks.CRAFTING_TABLE, Blocks.TORCH, Blocks.WALL_TORCH, Blocks.LANTERN,
            Blocks.GLASS, Blocks.GLASS_PANE, Blocks.BOOKSHELF, Blocks.HOPPER, Blocks.ENCHANTING_TABLE,
            Blocks.ANVIL, Blocks.SHULKER_BOX
    );

    private final NumberSetting threshold = addSetting("Min. Bloecke", 20, 5, 200, 5);

    public ChunkFinderModule() {
        super("Chunk Finder", Category.WORLD, 6, 12, 1200);
    }

    static boolean artificial(BlockState s) {
        if (s.isAir()) return false;
        return BUILT.contains(s.getBlock())
                || s.is(BlockTags.PLANKS) || s.is(BlockTags.WOOL) || s.is(BlockTags.BEDS)
                || s.is(BlockTags.DOORS) || s.is(BlockTags.RAILS);
    }

    @Override
    protected Hit scan(ChunkAccess chunk, int cx, int cz) {
        int count = 0;
        long ySum = 0;
        LevelChunkSection[] sections = chunk.getSections();
        for (int i = 0; i < sections.length; i++) {
            LevelChunkSection sec = sections[i];
            if (sec == null || sec.hasOnlyAir() || !sec.maybeHas(ChunkFinderModule::artificial)) continue;

            int baseY = chunk.getSectionYFromSectionIndex(i) << 4;
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        if (artificial(sec.getBlockState(x, y, z))) {
                            count++;
                            ySum += baseY + y;
                        }
                    }
                }
            }
        }
        if (count < 5) return null;
        return new Hit(cx, cz, count, (int) (ySum / count));
    }

    @Override
    public void onRender(float partialTick) {
        int min = threshold.getInt();
        for (Hit h : results()) {
            if (h.count() < min) continue;
            double x0 = h.cx() * 16.0, z0 = h.cz() * 16.0;
            Renderer3D.box(new AABB(x0, h.avgY(), z0, x0 + 16, h.avgY() + 0.4, z0 + 16), 0xFFAA00, 255);
        }
    }

    @Override
    public String getHudInfo() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return null;
        int min = threshold.getInt();
        Hit best = null;
        double bestD = Double.MAX_VALUE;
        for (Hit h : results()) {
            if (h.count() < min) continue;
            double dx = h.cx() * 16.0 + 8 - mc.player.getX();
            double dz = h.cz() * 16.0 + 8 - mc.player.getZ();
            double d = Math.sqrt(dx * dx + dz * dz);
            if (d < bestD) {
                bestD = d;
                best = h;
            }
        }
        if (best == null) return null;
        return String.format(Locale.ROOT, "X %d Z %d (%dm)", best.cx() * 16 + 8, best.cz() * 16 + 8, (int) bestD);
    }
}
