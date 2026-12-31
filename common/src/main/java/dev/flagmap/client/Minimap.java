package dev.flagmap.client;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.flagmap.core.ChunkColorCache;
import dev.flagmap.core.Colors;
import dev.flagmap.core.MinimapCompositor;
import dev.flagmap.core.MinimapMath;
import dev.flagmap.core.Waypoint;
import net.minecraft.block.BlockState;
import net.minecraft.block.MapColor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.world.Heightmap;
import net.minecraft.world.chunk.WorldChunk;

public final class Minimap {
    private static final int CHUNKS_PER_TICK = 8;
    private final ChunkColorCache cache = new ChunkColorCache(2048);
    private NativeImageBackedTexture texture;
    private Identifier textureId;
    private int[] pixels = new int[0];
    private int textureSize, cursor;
    private double imageX, imageZ;
    private Object world;

    public void reset() {
        cache.clear();
        cursor = 0;
    }

    public void tick(MinecraftClient mc) {
        if (mc.player == null || mc.world == null || !Config.get().minimap) return;
        if (world != mc.world) { reset(); world = mc.world; }
        Config cfg = Config.get();

        int radius = (int) Math.ceil(cfg.size * cfg.zoom / 2 / 16) + 1;
        int width = radius * 2 + 1;
        int pcx = mc.player.getBlockX() >> 4, pcz = mc.player.getBlockZ() >> 4;
        sample(mc, pcx, pcz);                       // the chunk you stand in, every tick
        for (int i = 0; i < CHUNKS_PER_TICK; i++) { // the rest, a few at a time
            cursor = (cursor + 1) % (width * width);
            sample(mc, pcx - radius + cursor % width, pcz - radius + cursor / width);
        }

        if (texture == null || textureSize != cfg.size) createTexture(mc, cfg.size);
        imageX = mc.player.getBlockX() + 0.5;
        imageZ = mc.player.getBlockZ() + 0.5;
        MinimapCompositor.compose(pixels, textureSize, cache, imageX, imageZ, cfg.zoom);
        NativeImage image = texture.getImage();
        for (int y = 0; y < textureSize; y++) {
            for (int x = 0; x < textureSize; x++) {
                int argb = pixels[y * textureSize + x];
                // NativeImage wants ABGR: swap red and blue.
                image.setColor(x, y, (argb & 0xFF00FF00) | (argb >> 16 & 0xFF) | (argb & 0xFF) << 16);
            }
        }
        texture.upload();
    }

    private void createTexture(MinecraftClient mc, int size) {
        if (textureId != null) mc.getTextureManager().destroyTexture(textureId);
        textureSize = size;
        pixels = new int[size * size];
        texture = new NativeImageBackedTexture(size, size, true);
        textureId = mc.getTextureManager().registerDynamicTexture("flagmap_minimap", texture);
    }

    private void sample(MinecraftClient mc, int cx, int cz) {
        WorldChunk chunk = mc.world.getChunkManager().getWorldChunk(cx, cz, false);
        if (chunk == null) return;
        boolean roofed = mc.world.getDimension().hasCeiling(); // Nether: scan near the player
        int[] colors = new int[256];
        int[] north = new int[16];
        BlockPos.Mutable pos = new BlockPos.Mutable();
        for (int z = 0; z < 16; z++) {
            for (int x = 0; x < 16; x++) {
                int top = roofed ? mc.player.getBlockY() + 1
                    : chunk.sampleHeightmap(Heightmap.Type.WORLD_SURFACE, x, z);
                int lowest = Math.max(mc.world.getBottomY(), top - 48);
                int color = 0, height = top;
                for (int y = top; y >= lowest; y--) {
                    pos.set(cx * 16 + x, y, cz * 16 + z);
                    BlockState state = chunk.getBlockState(pos);
                    MapColor mapColor = state.getMapColor(mc.world, pos);
                    if (mapColor != MapColor.CLEAR) { color = mapColor.color; height = y; break; }
                }
                float shade = z == 0 || height == north[x] ? 0.88f : height > north[x] ? 1.0f : 0.72f;
                north[x] = height;
                int r = (int) ((color >> 16 & 255) * shade);
                int g = (int) ((color >> 8 & 255) * shade);
                int b = (int) ((color & 255) * shade);
                colors[z * 16 + x] = r << 16 | g << 8 | b;
            }
        }
        cache.put(cx, cz, colors);
    }

    public void draw(DrawContext context, float tickDelta) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Config cfg = Config.get();
        if (!cfg.minimap || texture == null || mc.player == null || mc.options.hudHidden
            || mc.getDebugHud().shouldShowDebugHud()) return;

        int size = textureSize;
        MinimapMath.Point at = MinimapMath.anchor(cfg.corner, context.getScaledWindowWidth(),
            context.getScaledWindowHeight(), size, 6, 50);
        int top = at.y();
        if (cfg.corner == MinimapMath.Corner.TOP_RIGHT && !mc.player.getStatusEffects().isEmpty()) top += 52;
        float cx = at.x() + size / 2f, cy = top + size / 2f;
        float angle = cfg.rotate ? MinimapMath.headingUp(mc.player.getYaw(tickDelta)) : 0;

        context.getMatrices().push();
        context.getMatrices().translate(cx, cy, 0);
        context.getMatrices().multiply(RotationAxis.POSITIVE_Z.rotation(angle));
        RenderSystem.enableBlend();
        context.setShaderColor(1, 1, 1, cfg.opacity);
        context.drawTexture(textureId, -size / 2, -size / 2, 0, 0, size, size, size, size);
        context.setShaderColor(1, 1, 1, 1);
        RenderSystem.disableBlend();
        context.getMatrices().pop();

        String dimension = ClientState.dimension();
        for (Waypoint w : ClientState.STORE.all()) {
            if (!w.dimension().equals(dimension)) continue;
            MinimapMath.Marker m = MinimapMath.project(w.x() + 0.5 - imageX, w.z() + 0.5 - imageZ,
                cfg.zoom, angle, size / 2f - 3);
            int x = Math.round(cx + m.x()), y = Math.round(cy + m.y()), r = m.onEdge() ? 1 : 2;
            context.fill(x - r - 1, y - r - 1, x + r + 1, y + r + 1, 0xFF000000);
            context.fill(x - r, y - r, x + r, y + r, Colors.argb(w.rgb(), 1));
        }

        // Player arrow: points up when the map rotates, otherwise in the look direction.
        context.getMatrices().push();
        context.getMatrices().translate(cx, cy, 0);
        if (!cfg.rotate) {
            context.getMatrices().multiply(RotationAxis.POSITIVE_Z.rotation(-MinimapMath.headingUp(mc.player.getYaw(tickDelta))));
        }
        for (int row = 0; row < 5; row++) context.fill(-row / 2 - 1, row - 3, row / 2 + 1, row - 2, 0xFFFFFFFF);
        context.getMatrices().pop();
        context.drawCenteredTextWithShadow(mc.textRenderer,
            mc.player.getBlockX() + ", " + mc.player.getBlockZ(), Math.round(cx), top + size + 2, 0xFFFFFF);
    }
}
