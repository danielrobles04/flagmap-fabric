package dev.flagmap.core;

import java.util.*;

/** LRU of 16x16 top-down colors. Clear on dimension change and disconnect. */
public final class ChunkColorCache {
    private final LinkedHashMap<Long, int[]> map;
    public ChunkColorCache(int maxChunks) {
        map = new LinkedHashMap<>(256, 0.75f, true) {
            @Override protected boolean removeEldestEntry(Map.Entry<Long, int[]> e) { return size() > maxChunks; }
        };
    }
    public static long key(int cx, int cz) { return ((long) cx << 32) | (cz & 0xFFFFFFFFL); }
    public int[] get(int cx, int cz) { return map.get(key(cx, cz)); }
    public void put(int cx, int cz, int[] rgb256) {
        if (rgb256.length != 256) throw new IllegalArgumentException("need 256 colors");
        map.put(key(cx, cz), rgb256);
    }
    public void clear() { map.clear(); }
    public int size() { return map.size(); }
}
