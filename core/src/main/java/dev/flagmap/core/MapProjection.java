package dev.flagmap.core;

import java.util.Optional;

/** Vanilla filled map: 128px square, 1<<scale blocks per pixel. */
public final class MapProjection {
    private MapProjection() {}
    public record Anchor(int mapId, String dimension, int centerX, int centerZ, int scale) {}
    public record Pixel(float x, float y) {}

    public static Optional<Pixel> project(Anchor a, Waypoint w) {
        if (!a.dimension().equals(w.dimension())) return Optional.empty();
        float per = 1 << a.scale();
        float x = 64 + (w.x() + 0.5f - a.centerX()) / per;
        float y = 64 + (w.z() + 0.5f - a.centerZ()) / per;
        return x < 0 || x >= 128 || y < 0 || y >= 128 ? Optional.empty() : Optional.of(new Pixel(x, y));
    }
}
