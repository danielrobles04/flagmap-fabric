package dev.flagmap.core;

import java.util.*;

/**
 * Versioned persistence format as plain maps. The adapter converts maps <-> NBT/JSON.
 * Rules: never reuse a key, add one migration per version bump, refuse newer data.
 */
public final class Schema {
    private Schema() {}
    public static final int VERSION = 2;

    public static Map<String, Object> write(Waypoint w) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("v", VERSION);
        m.put("id", w.id().toString());       m.put("owner", w.owner().toString());
        m.put("name", w.name());              m.put("dim", w.dimension());
        m.put("x", w.x()); m.put("y", w.y()); m.put("z", w.z());
        m.put("rgb", w.rgb());                m.put("beam", w.beam());
        m.put("shared", w.shared());          m.put("physical", w.physical());
        return m;
    }

    public static Waypoint read(Map<String, Object> raw) {
        Map<String, Object> m = new HashMap<>(raw);
        int v = ((Number) m.getOrDefault("v", 1)).intValue();
        if (v > VERSION) throw new IllegalStateException("Data is from a newer mod version: " + v);
        if (v < 2) {                                   // v1 stored a dye index
            int dye = ((Number) m.getOrDefault("dye", 0)).intValue();
            m.put("rgb", Colors.DYES[Math.floorMod(dye, 16)]);
            m.put("beam", true);
        }
        return new Waypoint(UUID.fromString((String) m.get("id")), UUID.fromString((String) m.get("owner")),
            (String) m.get("name"), (String) m.get("dim"), num(m, "x"), num(m, "y"), num(m, "z"),
            num(m, "rgb"), flag(m, "beam"), flag(m, "shared"), flag(m, "physical"));
    }
    private static int num(Map<String, Object> m, String k) { return ((Number) m.get(k)).intValue(); }
    private static boolean flag(Map<String, Object> m, String k) {
        Object o = m.get(k);                       // NBT booleans come back as bytes
        return o instanceof Boolean b ? b : o instanceof Number n && n.intValue() != 0;
    }
}
