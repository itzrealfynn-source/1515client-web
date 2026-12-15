package de.nova.client.module;

import de.nova.client.module.settings.NumberSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Scannt geladene Chunks verteilt ueber mehrere Ticks (2 Chunks pro Tick),
 * damit das Spiel nicht ruckelt. Die Ergebnisse werden pro Chunk gecacht.
 */
public abstract class ChunkScanModule<T> extends Module {
    private static final int CHUNKS_PER_TICK = 2;

    protected final NumberSetting radius;
    private final int rescanTicks;
    private final Map<Long, T> results = new HashMap<>();
    private final Map<Long, Long> scannedAt = new HashMap<>();
    private final ArrayDeque<Long> queue = new ArrayDeque<>();
    private Level lastLevel;
    private long tickCount;

    protected ChunkScanModule(String name, Category category, int defRadius, int maxRadius, int rescanTicks) {
        this(name, "", category, defRadius, maxRadius, rescanTicks);
    }

    protected ChunkScanModule(String name, String description, Category category, int defRadius, int maxRadius, int rescanTicks) {
        super(name, description, category);
        this.radius = addSetting("Radius (Chunks)", defRadius, 1, maxRadius, 1);
        this.rescanTicks = rescanTicks;
    }

    /** Scannt einen Chunk. Rueckgabe null = nichts gefunden. */
    protected abstract T scan(ChunkAccess chunk, int chunkX, int chunkZ);

    protected Collection<T> results() { return results.values(); }

    private static long key(int x, int z) { return ((long) x << 32) | (z & 0xFFFFFFFFL); }
    private static int keyX(long k) { return (int) (k >> 32); }
    private static int keyZ(long k) { return (int) k; }

    @Override
    protected final void onDisable() {
        results.clear();
        scannedAt.clear();
        queue.clear();
        onDeactivate();
    }

    /** Fuer Unterklassen: wird beim Ausschalten aufgerufen, nachdem der Cache geleert wurde. */
    protected void onDeactivate() {}

    /** Setzt den Scan-Cache zurueck (naechster Tick scannt neu). */
    protected final void clearScanned() {
        results.clear();
        scannedAt.clear();
        queue.clear();
    }

    @Override
    public void onTick(Minecraft mc) {
        if (mc.level != lastLevel) {
            // Weltwechsel: erst eigene Ressourcen freigeben (alte Welt!), dann Cache leeren
            onDeactivate();
            clearScanned();
            lastLevel = mc.level;
        }
        tickCount++;

        final int r = radius.getInt();
        final int pcx = mc.player.getBlockX() >> 4;
        final int pcz = mc.player.getBlockZ() >> 4;

        if (tickCount % 20 == 0) {
            if (queue.isEmpty()) {
                List<Long> todo = new ArrayList<>();
                for (int dx = -r; dx <= r; dx++) {
                    for (int dz = -r; dz <= r; dz++) {
                        long k = key(pcx + dx, pcz + dz);
                        Long t = scannedAt.get(k);
                        if (t == null || tickCount - t > rescanTicks) todo.add(k);
                    }
                }
                todo.sort((a, b) -> Integer.compare(dist2(a, pcx, pcz), dist2(b, pcx, pcz)));
                queue.addAll(todo);
            }
            results.keySet().removeIf(k -> far(k, pcx, pcz, r + 1));
            scannedAt.keySet().removeIf(k -> far(k, pcx, pcz, r + 1));
        }

        for (int i = 0; i < CHUNKS_PER_TICK && !queue.isEmpty(); i++) {
            long k = queue.poll();
            ChunkAccess chunk = mc.level.getChunk(keyX(k), keyZ(k), ChunkStatus.FULL, false);
            if (chunk == null) continue;
            T res = scan(chunk, keyX(k), keyZ(k));
            scannedAt.put(k, tickCount);
            if (res == null) results.remove(k); else results.put(k, res);
        }
    }

    private static int dist2(long k, int pcx, int pcz) {
        int dx = keyX(k) - pcx, dz = keyZ(k) - pcz;
        return dx * dx + dz * dz;
    }

    private static boolean far(long k, int pcx, int pcz, int r) {
        return Math.abs(keyX(k) - pcx) > r || Math.abs(keyZ(k) - pcz) > r;
    }
}
