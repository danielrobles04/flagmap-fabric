package dev.flagmap.client;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import com.google.gson.GsonBuilder;
import dev.flagmap.core.MinimapMath.Corner;

/** config/flagmap.json */
public class Config {
    public Corner corner = Corner.TOP_RIGHT;
    public int size = 80;
    public double zoom = 1.0;          // blocks per pixel
    public float opacity = 0.9f;
    public boolean minimap = true, rotate = true, beams = true;
    public int beamDistance = 192;

    private static Path file;
    private static Config current = new Config();
    public static Config get() { return current; }

    public static void load(Path path) {
        file = path;
        try {
            if (Files.exists(file)) {
                Config read = new GsonBuilder().create().fromJson(Files.readString(file), Config.class);
                if (read != null) current = read;
            }
        } catch (IOException | RuntimeException e) {
            current = new Config();
        }
        current.clamp();
    }

    public void save() {
        clamp();
        try { Files.writeString(file, new GsonBuilder().setPrettyPrinting().create().toJson(this)); }
        catch (IOException e) { System.err.println("[flagmap] config not saved: " + e); }
    }

    private void clamp() {
        if (corner == null) corner = Corner.TOP_RIGHT;
        size = Math.max(48, Math.min(160, size));
        zoom = Math.max(0.5, Math.min(4, zoom));
        opacity = Math.max(0.2f, Math.min(1, opacity));
        beamDistance = Math.max(32, Math.min(512, beamDistance));
    }

    public void cycleZoom() { zoom = zoom >= 4 ? 0.5 : zoom * 2; save(); }
}
