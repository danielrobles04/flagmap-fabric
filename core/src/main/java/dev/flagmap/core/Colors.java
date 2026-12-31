package dev.flagmap.core;

/** All colors are 0xRRGGBB ints; alpha is applied only at draw time. */
public final class Colors {
    private Colors() {}

    /** Vanilla dye order (white..black). */
    public static final int[] DYES = {
        0xF9FFFE, 0xF9801D, 0xC74EBD, 0x3AB3DA, 0xFED83D, 0x80C71F, 0xF38BAA, 0x474F52,
        0x9D9D97, 0x169C9C, 0x8932B8, 0x3C44AA, 0x835432, 0x5E7C16, 0xB02E26, 0x1D1D21 };

    public static int parseHex(String s) {
        String h = s.trim().replaceFirst("^#", "");
        if (!h.matches("[0-9a-fA-F]{6}|[0-9a-fA-F]{3}")) throw new IllegalArgumentException("Bad color: " + s);
        if (h.length() == 3)
            h = "" + h.charAt(0) + h.charAt(0) + h.charAt(1) + h.charAt(1) + h.charAt(2) + h.charAt(2);
        return Integer.parseInt(h, 16);
    }
    public static String toHex(int rgb) { return String.format("#%06X", rgb & 0xFFFFFF); }
    public static int argb(int rgb, float alpha) {
        int a = Math.round(Math.max(0, Math.min(1, alpha)) * 255);
        return (a << 24) | (rgb & 0xFFFFFF);
    }
    /** For vanilla-only fallbacks that offer just 16 colors. */
    public static int nearestDye(int rgb) {
        int best = 0; long bestD = Long.MAX_VALUE;
        for (int i = 0; i < DYES.length; i++) {
            long r = (rgb >> 16 & 255) - (DYES[i] >> 16 & 255);
            long g = (rgb >> 8 & 255) - (DYES[i] >> 8 & 255);
            long b = (rgb & 255) - (DYES[i] & 255);
            long d = 2 * r * r + 4 * g * g + 3 * b * b;
            if (d < bestD) { bestD = d; best = i; }
        }
        return best;
    }
}
