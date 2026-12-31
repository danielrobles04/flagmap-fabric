package dev.flagmap.core;

/**
 * Builds the circular terrain image on the CPU: no stencil, no custom shader, so nothing
 * here breaks when the renderer changes. A circle stays a circle under rotation, so the
 * adapter only rotates and tints one textured quad.
 */
public final class MinimapCompositor {
    private MinimapCompositor() {}
    public static final int UNKNOWN = 0x202020;

    /** Writes size*size ARGB pixels centered on (centerX, centerZ). */
    public static void compose(int[] out, int size, ChunkColorCache cache,
                               double centerX, double centerZ, double blocksPerPixel) {
        double r = size / 2.0;
        for (int py = 0; py < size; py++) {
            for (int px = 0; px < size; px++) {
                double dx = px + 0.5 - r, dy = py + 0.5 - r;
                if (dx * dx + dy * dy > r * r) { out[py * size + px] = 0; continue; }
                int wx = (int) Math.floor(centerX + dx * blocksPerPixel);
                int wz = (int) Math.floor(centerZ + dy * blocksPerPixel);
                int[] chunk = cache.get(wx >> 4, wz >> 4);
                int rgb = chunk == null ? UNKNOWN : chunk[(wz & 15) * 16 + (wx & 15)];
                out[py * size + px] = 0xFF000000 | rgb;
            }
        }
    }
}
