package dev.flagmap.core;

import java.util.UUID;

/** Immutable. Dimension is a string id ("minecraft:overworld") so core never sees game types. */
public record Waypoint(UUID id, UUID owner, String name, String dimension,
                       int x, int y, int z, int rgb, boolean beam, boolean shared, boolean physical) {
    public static final int MAX_NAME = 32;
    public Waypoint {
        name = name == null ? "" : name.strip();
        if (name.length() > MAX_NAME) name = name.substring(0, MAX_NAME);
        rgb &= 0xFFFFFF;
    }
    public Waypoint edited(String newName, int newRgb, boolean newBeam, boolean newShared) {
        return new Waypoint(id, owner, newName, dimension, x, y, z, newRgb, newBeam, newShared, physical);
    }
}
