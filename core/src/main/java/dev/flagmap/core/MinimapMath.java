package dev.flagmap.core;

/** Pure geometry. Screen space: +x right, +y down. */
public final class MinimapMath {
    private MinimapMath() {}

    public record Marker(float x, float y, boolean onEdge) {}
    public enum Corner { TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT }
    public record Point(int x, int y) {}

    /** Rotation (radians, clockwise on screen) that puts the player's heading at the top. */
    public static float headingUp(float yawDegrees) { return (float) Math.toRadians(180 - yawDegrees); }

    /** Offset from minimap center; off-map waypoints are clamped to the rim. */
    public static Marker project(double dx, double dz, double blocksPerPixel, float angle, float radius) {
        double sx = dx / blocksPerPixel, sy = dz / blocksPerPixel;
        double cos = Math.cos(angle), sin = Math.sin(angle);
        double rx = sx * cos - sy * sin, ry = sx * sin + sy * cos;
        double len = Math.hypot(rx, ry);
        boolean edge = len > radius;
        if (edge) { rx *= radius / len; ry *= radius / len; }
        return new Marker((float) rx, (float) ry, edge);
    }

    /**
     * Top-left of the minimap square. bottomReserve keeps clear of hotbar, hearts, food, armor:
     * on narrow GUIs those reach into the corners (they span 91px each side of center).
     */
    public static Point anchor(Corner c, int screenW, int screenH, int size, int margin, int bottomReserve) {
        boolean right = c == Corner.TOP_RIGHT || c == Corner.BOTTOM_RIGHT;
        boolean bottom = c == Corner.BOTTOM_LEFT || c == Corner.BOTTOM_RIGHT;
        int x = right ? screenW - size - margin : margin;
        int y = margin;
        if (bottom) {
            boolean overlapsHud = x < screenW / 2 + 91 && x + size > screenW / 2 - 91;
            y = screenH - size - margin - (overlapsHud ? bottomReserve : 0);
        }
        return new Point(x, Math.max(0, y));
    }
}
