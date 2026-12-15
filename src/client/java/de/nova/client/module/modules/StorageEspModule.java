package de.nova.client.module.modules;

import de.nova.client.module.Category;
import de.nova.client.module.Module;
import de.nova.client.module.settings.NumberSetting;
import de.nova.client.render.Renderer3D;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.DispenserBlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.entity.TrappedChestBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.List;

/** Markiert Kisten, Fass, Shulker, Enderkisten, Trichter und Werfer/Spender durch Waende. */
public class StorageEspModule extends Module {
    private record Target(BlockPos pos, int color) {}

    private final NumberSetting range = addSetting("Radius (Chunks)", 6, 1, 12, 1);
    private List<Target> targets = new ArrayList<>();
    private int cooldown;

    public StorageEspModule() { super("Storage ESP", Category.RENDER); }

    @Override
    protected void onDisable() {
        targets = new ArrayList<>();
    }

    @Override
    public String getHudInfo() {
        return Integer.toString(targets.size());
    }

    @Override
    public void onTick(Minecraft mc) {
        if (cooldown-- > 0) return;
        cooldown = 10;

        int r = range.getInt();
        int pcx = mc.player.getBlockX() >> 4;
        int pcz = mc.player.getBlockZ() >> 4;

        List<Target> found = new ArrayList<>();
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                LevelChunk chunk = mc.level.getChunkSource().getChunk(pcx + dx, pcz + dz, false);
                if (chunk == null) continue;
                for (BlockEntity be : new ArrayList<>(chunk.getBlockEntities().values())) {
                    int color = colorOf(be);
                    if (color != -1) found.add(new Target(be.getBlockPos(), color));
                }
            }
        }
        targets = found;
    }

    private static int colorOf(BlockEntity be) {
        if (be instanceof TrappedChestBlockEntity) return 0xFF3333;
        if (be instanceof ChestBlockEntity) return 0xFFAA00;
        if (be instanceof BarrelBlockEntity) return 0xA0652D;
        if (be instanceof ShulkerBoxBlockEntity) return 0xFF55FF;
        if (be instanceof EnderChestBlockEntity) return 0xAA00FF;
        if (be instanceof HopperBlockEntity) return 0xAAAAAA;
        if (be instanceof DispenserBlockEntity) return 0x55AAFF;
        return -1;
    }

    @Override
    public void onRender(float partialTick) {
        for (Target t : targets) {
            Renderer3D.box(new AABB(t.pos()).inflate(0.002), t.color(), 230);
        }
    }
}
