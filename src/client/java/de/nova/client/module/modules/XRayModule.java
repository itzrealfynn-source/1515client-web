package de.nova.client.module.modules;

import de.nova.client.module.Category;
import de.nova.client.module.ChunkScanModule;
import de.nova.client.module.settings.NumberSetting;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;

import java.util.HashMap;
import java.util.Map;

/**
 * X-Ray: ersetzt im geladenen Bereich alle Bloecke ausser Erzen durch Luft und schaltet
 * die betroffenen Chunk-Abschnitte neu zusammen. Ausschalten stellt die Originalbloecke
 * wieder her.
 *
 * <p>Das ist ein echter X-Ray (nicht nur ESP), wirkt also auch fuer Erze hinter Stein.
 * Diese Modul-Variante kann vom Server nicht als Cheat erkannt werden, weil sie nur
 * lokal rendert - auf Servern mit Anti-Cheat-Regeln ist die Benutzung aber trotzdem
 * meist verboten.</p>
 */
public class XRayModule extends ChunkScanModule<Void> {
    /** Erze, die sichtbar bleiben: Identifier -> Farbe (nur fuer die Anzeige). */
    private static final Map<String, Integer> ORES = new HashMap<>();
    static {
        ORES.put("coal_ore", 0x555555);
        ORES.put("deepslate_coal_ore", 0x555555);
        ORES.put("iron_ore", 0xD8AF93);
        ORES.put("deepslate_iron_ore", 0xD8AF93);
        ORES.put("copper_ore", 0xE07A3A);
        ORES.put("deepslate_copper_ore", 0xE07A3A);
        ORES.put("gold_ore", 0xFFD700);
        ORES.put("deepslate_gold_ore", 0xFFD700);
        ORES.put("nether_gold_ore", 0xFFD700);
        ORES.put("redstone_ore", 0xFF2222);
        ORES.put("deepslate_redstone_ore", 0xFF2222);
        ORES.put("lapis_ore", 0x2244FF);
        ORES.put("deepslate_lapis_ore", 0x2244FF);
        ORES.put("diamond_ore", 0x33FFFF);
        ORES.put("deepslate_diamond_ore", 0x33FFFF);
        ORES.put("emerald_ore", 0x33FF33);
        ORES.put("deepslate_emerald_ore", 0x33FF33);
        ORES.put("quartz_ore", 0xEEEEEE);
        ORES.put("nether_quartz_ore", 0xEEEEEE);
        ORES.put("ancient_debris", 0xB5651D);
    }

    private final NumberSetting radius = addSetting("Radius (Chunks)", 4, 1, 12, 1);

    /** Original-Bloecke: Chunk -> (Position im Chunk -> BlockState). */
    private final Map<Long, Map<BlockPos, BlockState>> saved = new HashMap<>();

    public XRayModule() {
        super("X-Ray", Category.WORLD, 4, 12, 40);
    }

    /** Bleibt dieser Block sichtbar? */
    public static boolean isVisible(BlockState state) {
        if (state.isAir()) return false;
        Block block = state.getBlock();
        if (block == Blocks.ANCIENT_DEBRIS) return true;
        if (state.is(BlockTags.DIAMOND_ORES) || state.is(BlockTags.EMERALD_ORES)
                || state.is(BlockTags.GOLD_ORES) || state.is(BlockTags.IRON_ORES)
                || state.is(BlockTags.REDSTONE_ORES) || state.is(BlockTags.LAPIS_ORES)
                || state.is(BlockTags.COPPER_ORES) || state.is(BlockTags.COAL_ORES)) {
            return true;
        }
        Identifier id = BuiltInRegistries.BLOCK.getKey(block);
        return id != null && ORES.containsKey(id.getPath());
    }

    public static int colorOf(BlockState state) {
        Identifier id = BuiltInRegistries.BLOCK.getKey(state.getBlock());
        if (id == null) return 0xFFFFFF;
        Integer c = ORES.get(id.getPath());
        return c != null ? c : 0xFFFFFF;
    }

    @Override
    protected Void scan(ChunkAccess chunk, int cx, int cz) {
        Minecraft mc = Minecraft.getInstance();
        if (!(chunk instanceof LevelChunk levelChunk)) return null;
        if (levelChunk.isEmpty()) return null;

        long key = (((long) cx) << 32) | (cz & 0xFFFFFFFFL);
        Map<BlockPos, BlockState> orig = saved.computeIfAbsent(key, k -> new HashMap<>());

        LevelChunkSection[] sections = chunk.getSections();
        for (int i = 0; i < sections.length; i++) {
            LevelChunkSection section = sections[i];
            if (section == null || section.hasOnlyAir()) continue;

            int baseY = chunk.getSectionYFromSectionIndex(i) << 4;
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        BlockState state = section.getBlockState(x, y, z);
                        if (state.isAir() || isVisible(state)) continue;

                        BlockPos pos = new BlockPos(cx * 16 + x, baseY + y, cz * 16 + z);
                        orig.putIfAbsent(pos, state);
                        section.setBlockState(x, y, z, Blocks.AIR.defaultBlockState());
                    }
                }
            }
        }
        markDirty(mc, cx, cz);
        return null;
    }

    private static void markDirty(Minecraft mc, int cx, int cz) {
        if (mc.levelRenderer == null || mc.level == null) return;
        for (int y = mc.level.getMinY() >> 4; y <= mc.level.getMaxY() >> 4; y++) {
            mc.levelRenderer.setSectionDirty(cx, y, cz);
        }
    }

    @Override
    protected void onDeactivate() {
        restoreAll();
    }

    /** Stellt alle veraenderten Bloecke wieder her (z. B. beim Ausschalten oder Weltwechsel). */
    public void restoreAll() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            for (Map.Entry<Long, Map<BlockPos, BlockState>> e : saved.entrySet()) {
                int cx = (int) (e.getKey() >> 32);
                int cz = (int) (e.getKey() & 0xFFFFFFFFL);
                LevelChunk chunk = mc.level.getChunkSource().getChunk(cx, cz, false);
                if (chunk == null) continue;
                for (Map.Entry<BlockPos, BlockState> b : e.getValue().entrySet()) {
                    BlockPos pos = b.getKey();
                    chunk.setBlockState(pos, b.getValue());
                }
                markDirty(mc, cx, cz);
            }
        }
        saved.clear();
    }

    @Override
    public String getHudInfo() {
        return saved.isEmpty() ? null : saved.size() + " Chunks";
    }
}
