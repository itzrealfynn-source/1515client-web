package de.nova.client.module.modules;

import de.nova.client.module.Category;
import de.nova.client.module.ChunkScanModule;
import de.nova.client.module.settings.ModeSetting;
import de.nova.client.module.settings.NumberSetting;
import de.nova.client.render.Renderer3D;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Block ESP: zeigt Erze (und optional Spawner) als Boxen durch Waende.
 * Gesucht wird im gesamten Chunk, auch unter der Erde.
 */
public class BlockEspModule extends ChunkScanModule<List<BlockEspModule.Hit>> {
    public record Hit(BlockPos pos, int color) {}

    private static final Set<Block> ORES = Set.of(
            Blocks.COAL_ORE, Blocks.DEEPSLATE_COAL_ORE,
            Blocks.IRON_ORE, Blocks.DEEPSLATE_IRON_ORE,
            Blocks.COPPER_ORE, Blocks.DEEPSLATE_COPPER_ORE,
            Blocks.GOLD_ORE, Blocks.DEEPSLATE_GOLD_ORE, Blocks.NETHER_GOLD_ORE,
            Blocks.REDSTONE_ORE, Blocks.DEEPSLATE_REDSTONE_ORE,
            Blocks.LAPIS_ORE, Blocks.DEEPSLATE_LAPIS_ORE,
            Blocks.DIAMOND_ORE, Blocks.DEEPSLATE_DIAMOND_ORE,
            Blocks.EMERALD_ORE, Blocks.DEEPSLATE_EMERALD_ORE,
            Blocks.ANCIENT_DEBRIS, Blocks.NETHER_QUARTZ_ORE
    );

    private final ModeSetting which = addMode("Zeigen", "Diamanten", "Diamanten", "Alle Erze", "Spawner");
    private final NumberSetting maxPerChunk = addSetting("Max. pro Chunk", 40, 5, 200, 5);

    public BlockEspModule() {
        super("BlockESP", "Erze & Spawner durch Waende sehen", Category.RENDER, 6, 12, 200);
    }

    private int colorOf(Block b) {
        if (b == Blocks.DIAMOND_ORE || b == Blocks.DEEPSLATE_DIAMOND_ORE) return 0x33FFFF;
        if (b == Blocks.EMERALD_ORE || b == Blocks.DEEPSLATE_EMERALD_ORE) return 0x33FF66;
        if (b == Blocks.GOLD_ORE || b == Blocks.DEEPSLATE_GOLD_ORE || b == Blocks.NETHER_GOLD_ORE) return 0xFFD700;
        if (b == Blocks.IRON_ORE || b == Blocks.DEEPSLATE_IRON_ORE) return 0xFFAA88;
        if (b == Blocks.REDSTONE_ORE || b == Blocks.DEEPSLATE_REDSTONE_ORE) return 0xFF3333;
        if (b == Blocks.LAPIS_ORE || b == Blocks.DEEPSLATE_LAPIS_ORE) return 0x3355FF;
        if (b == Blocks.COPPER_ORE || b == Blocks.DEEPSLATE_COPPER_ORE) return 0xFF8844;
        if (b == Blocks.ANCIENT_DEBRIS) return 0x995533;
        if (b == Blocks.SPAWNER) return 0xFF55FF;
        return 0xAAAAAA;
    }

    private boolean wanted(BlockState s) {
        Block b = s.getBlock();
        if (which.is("Spawner")) return b == Blocks.SPAWNER;
        if (which.is("Diamanten")) return b == Blocks.DIAMOND_ORE || b == Blocks.DEEPSLATE_DIAMOND_ORE
                || b == Blocks.ANCIENT_DEBRIS;
        return ORES.contains(b) || b == Blocks.SPAWNER;
    }

    @Override
    protected List<Hit> scan(ChunkAccess chunk, int cx, int cz) {
        List<Hit> hits = new ArrayList<>();
        int limit = maxPerChunk.getInt();
        LevelChunkSection[] sections = chunk.getSections();
        for (int i = 0; i < sections.length && hits.size() < limit; i++) {
            LevelChunkSection sec = sections[i];
            if (sec == null || sec.hasOnlyAir() || !sec.maybeHas(this::wanted)) continue;
            int baseY = chunk.getSectionYFromSectionIndex(i) << 4;
            for (int y = 0; y < 16 && hits.size() < limit; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        BlockState st = sec.getBlockState(x, y, z);
                        if (!wanted(st)) continue;
                        BlockPos pos = new BlockPos((cx << 4) + x, baseY + y, (cz << 4) + z);
                        hits.add(new Hit(pos, colorOf(st.getBlock())));
                        if (hits.size() >= limit) break;
                    }
                }
            }
        }
        return hits.isEmpty() ? null : hits;
    }

    @Override
    public void onRender(float partialTick) {
        for (List<Hit> list : results()) {
            for (Hit h : list) {
                Renderer3D.box(new AABB(h.pos()).inflate(0.002), h.color(), 235);
            }
        }
    }

    @Override
    public String getHudInfo() {
        int n = 0;
        for (List<Hit> l : results()) n += l.size();
        return Integer.toString(n);
    }
}
