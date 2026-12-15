package de.nova.client.render;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import de.nova.client.module.ModuleManager;

import java.util.ArrayList;
import java.util.List;

/**
 * Zeichnet Draht-Gitter-Boxen in der Welt (durch Waende sichtbar).
 *
 * <p>Bewusst schlicht: es wird die normale Linien-RenderType von Minecraft benutzt, statt eine
 * eigene Render-Pipeline mit GPU-Buffern aufzubauen. Das ist deutlich robuster gegen
 * Minecraft-Updates und vertraegt sich mit Sodium/Iris (Shader).</p>
 */
public final class Renderer3D {
    private record Box(double minX, double minY, double minZ, double maxX, double maxY, double maxZ, int rgb, int alpha) {}

    private static final int MAX_BOXES = 4000;
    private static final List<Box> QUEUE = new ArrayList<>();

    private Renderer3D() {}

    /** Meldet eine Box fuer dieses Frame an (nur aus Module#onRender aufrufen). */
    public static void box(AABB bb, int rgb, int alpha255) {
        if (QUEUE.size() >= MAX_BOXES) return;
        QUEUE.add(new Box(bb.minX, bb.minY, bb.minZ, bb.maxX, bb.maxY, bb.maxZ, rgb, Math.max(40, Math.min(255, alpha255))));
    }

    public static void onWorldRender(WorldRenderContext context) {
        Minecraft mc = Minecraft.getInstance();
        QUEUE.clear();
        if (mc.player == null || mc.level == null) return;

        float partialTick = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        ModuleManager.render(partialTick);
        if (QUEUE.isEmpty()) return;

        PoseStack matrices = context.matrices();
        Vec3 camera = context.worldState().cameraRenderState.pos;

        matrices.pushPose();
        matrices.translate(-camera.x, -camera.y, -camera.z);

        ByteBufferBuilder allocator = new ByteBufferBuilder(RenderType.SMALL_BUFFER_SIZE);
        MultiBufferSource.BufferSource buffers = MultiBufferSource.immediate(allocator);

        // 1. Durch Waende: mit Tiefentest, aber ohne Tiefenschreiben
        VertexConsumer through = buffers.getBuffer(RenderTypes.lines());
        for (Box b : QUEUE) addBox(matrices, through, b);
        buffers.endBatch();

        // 2. Direkt sichtbar: kraeftiger, ohne Tiefentest
        VertexConsumer always = buffers.getBuffer(RenderTypes.debugQuads());
        for (Box b : QUEUE) addBox(matrices, always, b);
        buffers.endBatch();

        allocator.close();
        matrices.popPose();
    }

    private static void addBox(PoseStack matrices, VertexConsumer vc, Box b) {
        PoseStack.Pose pose = matrices.last();
        int r = (b.rgb() >> 16) & 0xFF, g = (b.rgb() >> 8) & 0xFF, bl = b.rgb() & 0xFF, a = b.alpha();

        float x0 = (float) b.minX(), y0 = (float) b.minY(), z0 = (float) b.minZ();
        float x1 = (float) b.maxX(), y1 = (float) b.maxY(), z1 = (float) b.maxZ();

        // 12 Kanten
        edge(vc, pose, x0, y0, z0, x1, y0, z0, r, g, bl, a);
        edge(vc, pose, x1, y0, z0, x1, y0, z1, r, g, bl, a);
        edge(vc, pose, x1, y0, z1, x0, y0, z1, r, g, bl, a);
        edge(vc, pose, x0, y0, z1, x0, y0, z0, r, g, bl, a);

        edge(vc, pose, x0, y1, z0, x1, y1, z0, r, g, bl, a);
        edge(vc, pose, x1, y1, z0, x1, y1, z1, r, g, bl, a);
        edge(vc, pose, x1, y1, z1, x0, y1, z1, r, g, bl, a);
        edge(vc, pose, x0, y1, z1, x0, y1, z0, r, g, bl, a);

        edge(vc, pose, x0, y0, z0, x0, y1, z0, r, g, bl, a);
        edge(vc, pose, x1, y0, z0, x1, y1, z0, r, g, bl, a);
        edge(vc, pose, x1, y0, z1, x1, y1, z1, r, g, bl, a);
        edge(vc, pose, x0, y0, z1, x0, y1, z1, r, g, bl, a);
    }

    private static void edge(VertexConsumer vc, PoseStack.Pose pose,
                             float x1, float y1, float z1, float x2, float y2, float z2,
                             int r, int g, int b, int a) {
        float nx = x2 - x1, ny = y2 - y1, nz = z2 - z1;
        float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (len > 0) {
            nx /= len;
            ny /= len;
            nz /= len;
        }

        vc.addVertex(pose, x1, y1, z1).setColor(r, g, b, a).setNormal(pose, nx, ny, nz);
        vc.addVertex(pose, x2, y2, z2).setColor(r, g, b, a).setNormal(pose, nx, ny, nz);
    }
}
