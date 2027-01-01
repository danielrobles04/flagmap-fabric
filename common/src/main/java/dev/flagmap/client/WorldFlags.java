package dev.flagmap.client;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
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
    private static final float LABEL_Y = 1.35f, ABOVE_LABEL = 1.5f, LABEL_DISTANCE = 24;

    private static final Map<UUID, Long> APPEARED = new HashMap<>();
    private static final int SEGMENTS = 8;
    private static final float UNFURL_MS = 900;

    public static void reset() { APPEARED.clear(); }

    /** The cloth unrolls from the pole when the flag first appears, then waves gently. */
    private static void cloth(VertexConsumer quads, Matrix4f m, Waypoint w) {
        long now = System.currentTimeMillis();
        float t = Math.min(1, (now - APPEARED.computeIfAbsent(w.id(), k -> now)) / UNFURL_MS);
        float open = t * t * (3 - 2 * t);
        int color = Colors.argb(w.rgb(), 1);
        float time = (now % 100000) / 1000f;
        for (int i = 0; i < SEGMENTS; i++) {
            float a = i / (float) SEGMENTS, b = (i + 1) / (float) SEGMENTS;
            float xa = 0.06f + 0.69f * open * a, xb = 0.06f + 0.69f * open * b;
            float za = 0.05f * a * (float) Math.sin(time * 3 - a * 5);
            float zb = 0.05f * b * (float) Math.sin(time * 3 - b * 5);
            quads.vertex(m, xa, 0.95f, za).color(color);
            quads.vertex(m, xb, 0.95f, zb).color(color);
            quads.vertex(m, xb, 0.50f, zb).color(color);
            quads.vertex(m, xa, 0.50f, za).color(color);
        }
    }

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

            boolean labelled = distance < LABEL_DISTANCE && !w.name().isEmpty();
            matrices.push();
            matrices.translate(dx, dy, dz);
            Matrix4f m = matrices.peek().getPositionMatrix();
            VertexConsumer quads = consumers.getBuffer(RenderLayer.getDebugQuads());
            if (w.physical()) cloth(quads, m, w); // debug quads are not culled: visible from both sides
            if (cfg.beams && w.beam()) {
                float alpha = 0.25f * (float) Math.min(1, distance / 8); // fades when close
                int bottom = Colors.argb(w.rgb(), alpha), top = Colors.argb(w.rgb(), 0);
                // Start above the name plate, so the beam never crosses the letters.
                float from = labelled ? ABOVE_LABEL : 1;
                float[][] c = {{-HALF, -HALF}, {HALF, -HALF}, {HALF, HALF}, {-HALF, HALF}};
                for (int i = 0; i < 4; i++) {
                    float[] a = c[i], b = c[(i + 1) % 4];
                    quads.vertex(m, a[0], from, a[1]).color(bottom);
                    quads.vertex(m, b[0], from, b[1]).color(bottom);
                    quads.vertex(m, b[0], 1 + BEAM_HEIGHT, b[1]).color(top);
                    quads.vertex(m, a[0], 1 + BEAM_HEIGHT, a[1]).color(top);
                }
            }
            if (labelled) {
                matrices.translate(0, LABEL_Y, 0);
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
