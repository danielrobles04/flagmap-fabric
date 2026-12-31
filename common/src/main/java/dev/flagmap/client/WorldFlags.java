package dev.flagmap.client;

import dev.flagmap.core.Colors;
import dev.flagmap.core.Waypoint;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;

/** Flag cloth, soft light beam and name label. */
public final class WorldFlags {
    private WorldFlags() {}
    private static final float HALF = 0.06f, BEAM_HEIGHT = 96;

    public static void render(MatrixStack matrices, VertexConsumerProvider consumers, Camera camera) {
        Config cfg = Config.get();
        MinecraftClient mc = MinecraftClient.getInstance();
        String dimension = ClientState.dimension();
        Vec3d cam = camera.getPos();
        for (Waypoint w : ClientState.STORE.all()) {
            if (!w.dimension().equals(dimension)) continue;
            double dx = w.x() + 0.5 - cam.x, dy = w.y() - cam.y, dz = w.z() + 0.5 - cam.z;
            double distance = Math.sqrt(dx * dx + dz * dz);
            if (distance > cfg.beamDistance) continue;

            matrices.push();
            matrices.translate(dx, dy, dz);
            Matrix4f m = matrices.peek().getPositionMatrix();
            VertexConsumer quads = consumers.getBuffer(RenderLayer.getDebugQuads());
            if (w.physical()) { // debug quads are not culled, so one face is visible from both sides
                int color = Colors.argb(w.rgb(), 1);
                quads.vertex(m, 0.06f, 0.95f, 0).color(color);
                quads.vertex(m, 0.75f, 0.95f, 0).color(color);
                quads.vertex(m, 0.75f, 0.50f, 0).color(color);
                quads.vertex(m, 0.06f, 0.50f, 0).color(color);
            }
            if (cfg.beams && w.beam()) {
                float alpha = 0.25f * (float) Math.min(1, distance / 8); // fades when close
                int bottom = Colors.argb(w.rgb(), alpha), top = Colors.argb(w.rgb(), 0);
                float[][] c = {{-HALF, -HALF}, {HALF, -HALF}, {HALF, HALF}, {-HALF, HALF}};
                for (int i = 0; i < 4; i++) {
                    float[] a = c[i], b = c[(i + 1) % 4];
                    quads.vertex(m, a[0], 1, a[1]).color(bottom);
                    quads.vertex(m, b[0], 1, b[1]).color(bottom);
                    quads.vertex(m, b[0], 1 + BEAM_HEIGHT, b[1]).color(top);
                    quads.vertex(m, a[0], 1 + BEAM_HEIGHT, a[1]).color(top);
                }
            }
            if (distance < 24 && !w.name().isEmpty()) {
                matrices.translate(0, 1.35, 0);
                matrices.multiply(camera.getRotation());
                matrices.scale(0.025f, -0.025f, 0.025f);
                TextRenderer text = mc.textRenderer;
                text.draw(w.name(), -text.getWidth(w.name()) / 2f, 0, 0xFFFFFFFF, false,
                    matrices.peek().getPositionMatrix(), consumers, TextRenderer.TextLayerType.NORMAL,
                    0x60000000, LightmapTextureManager.MAX_LIGHT_COORDINATE);
            }
            matrices.pop();
        }
    }
}
