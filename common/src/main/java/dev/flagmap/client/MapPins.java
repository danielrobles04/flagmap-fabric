package dev.flagmap.client;

import dev.flagmap.core.Colors;
import dev.flagmap.core.MapProjection;
import dev.flagmap.core.Waypoint;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import org.joml.Matrix4f;

/** Colored pins drawn on top of vanilla maps (hand and item frame). */
public final class MapPins {
    private MapPins() {}

    public static void draw(MatrixStack matrices, VertexConsumerProvider consumers, int mapId, int light) {
        MapProjection.Anchor anchor = ClientState.ANCHORS.get(mapId);
        if (anchor == null) { ClientState.requestAnchor(mapId); return; }
        Matrix4f m = matrices.peek().getPositionMatrix();
        for (Waypoint w : ClientState.STORE.all()) {
            MapProjection.project(anchor, w).ifPresent(p -> {
                VertexConsumer v = consumers.getBuffer(RenderLayer.getTextBackground());
                square(v, m, p.x(), p.y(), 3f, -0.10f, 0xFF000000, light);
                square(v, m, p.x(), p.y(), 2f, -0.11f, Colors.argb(w.rgb(), 1), light);
            });
        }
    }

    private static void square(VertexConsumer v, Matrix4f m, float x, float y, float r, float z, int color, int light) {
        v.vertex(m, x - r, y + r, z).color(color).light(light);
        v.vertex(m, x + r, y + r, z).color(color).light(light);
        v.vertex(m, x + r, y - r, z).color(color).light(light);
        v.vertex(m, x - r, y - r, z).color(color).light(light);
    }
}
