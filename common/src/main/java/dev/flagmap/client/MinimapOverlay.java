package dev.flagmap.client;

import dev.flagmap.core.Colors;
import dev.flagmap.core.MinimapMath;
import dev.flagmap.core.Waypoint;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.util.DefaultSkinHelper;
import net.minecraft.client.util.SkinTextures;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

/** Everything drawn over the terrain: border, compass, flags, entities and the text below. */
final class MinimapOverlay {
    private MinimapOverlay() {}

    /** Front of the head inside a vanilla entity texture. */
    private record Face(int u, int v, int w, int h, int texW, int texH) {}

    static void border(DrawContext context, MinecraftClient mc, float cx, float cy, int half, float angle) {
        int x = Math.round(cx), y = Math.round(cy);
        ring(context, x, y, half - 1, half + 2, 0xFFC9AE6A);
        ring(context, x, y, half + 2, half + 3, 0xFF2B2416);
        String[] letters = {"N", "E", "S", "O"};
        int[][] directions = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};
        for (int i = 0; i < 4; i++) {
            MinimapMath.Marker m = MinimapMath.project(directions[i][0] * 1e6, directions[i][1] * 1e6,
                1, angle, half + 1);
            int lx = Math.round(cx + m.x()), ly = Math.round(cy + m.y());
            context.fill(lx - 4, ly - 5, lx + 5, ly + 5, 0xE02B2416);
            context.drawCenteredTextWithShadow(mc.textRenderer, letters[i], lx + 1, ly - 4,
                i == 0 ? 0xFFFF6060 : 0xFFFFFFFF);
        }
    }

    private static void ring(DrawContext context, int cx, int cy, int inner, int outer, int color) {
        for (int dy = -outer; dy < outer; dy++) {
            double y = dy + 0.5;
            int o = (int) Math.round(Math.sqrt(outer * outer - y * y));
            int i = Math.abs(y) < inner ? (int) Math.round(Math.sqrt(inner * inner - y * y)) : 0;
            context.fill(cx - o, cy + dy, cx - i, cy + dy + 1, color);
            context.fill(cx + i, cy + dy, cx + o, cy + dy + 1, color);
        }
    }

    static void markers(DrawContext context, MinecraftClient mc, float cx, float cy, float radius, float angle,
                        double originX, double originZ, float tickDelta) {
        double zoom = Config.get().zoom;
        String dimension = ClientState.dimension();

        // Villagers and pets: only inside the circle.
        for (Entity e : mc.world.getEntities()) {
            boolean pet = Inspector.isPet(e);
            if (!e.isAlive() || e.isInvisible() || !(pet || e instanceof VillagerEntity)) continue;
            MinimapMath.Marker m = MinimapMath.project(e.getX() - originX, e.getZ() - originZ, zoom, angle, radius);
            if (m.onEdge()) continue;
            int x = Math.round(cx + m.x()), y = Math.round(cy + m.y());
            Face face = face(Registries.ENTITY_TYPE.getId(e.getType()).getPath());
            if (face == null) {
                context.fill(x - 2, y - 2, x + 2, y + 2, 0xFFE0C090);
            } else {
                drawFace(context, mc.getEntityRenderDispatcher().getRenderer(e).getTexture(e), face, x, y);
            }
            if (pet) label(context, mc, Inspector.petName(e), x, y - 10);
        }

        // Flags: clamped to the rim when far.
        for (Waypoint w : ClientState.STORE.all()) {
            if (!w.dimension().equals(dimension)) continue;
            MinimapMath.Marker m = MinimapMath.project(w.x() + 0.5 - originX, w.z() + 0.5 - originZ,
                zoom, angle, radius);
            int x = Math.round(cx + m.x()), y = Math.round(cy + m.y()), r = m.onEdge() ? 1 : 2;
            context.fill(x - r - 1, y - r - 1, x + r + 1, y + r + 1, 0xFF000000);
            context.fill(x - r, y - r, x + r, y + r, Colors.argb(w.rgb(), 1));
            label(context, mc, w.name(), x, y - 9);
        }

        if (!ClientState.radarDimension.equals(dimension)) return;

        // Bosses: red frame and name, also on the rim.
        for (ClientState.Contact b : ClientState.BOSSES) {
            MinimapMath.Marker m = MinimapMath.project(b.x() - originX, b.z() - originZ, zoom, angle, radius);
            int x = Math.round(cx + m.x()), y = Math.round(cy + m.y());
            Identifier type = Identifier.of(b.type());
            context.fill(x - 6, y - 6, x + 6, y + 6, 0xFFFF2020);
            context.fill(x - 4, y - 4, x + 4, y + 4, 0xFF000000);
            Face face = face(type.getPath());
            String texture = switch (type.getPath()) {
                case "ender_dragon" -> "textures/entity/enderdragon/dragon.png";
                case "wither" -> "textures/entity/wither/wither.png";
                case "warden" -> "textures/entity/warden/warden.png";
                case "elder_guardian" -> "textures/entity/guardian_elder.png";
                default -> null;
            };
            if (face != null && texture != null) drawFace(context, Identifier.ofVanilla(texture), face, x, y);
            String name = b.name().isEmpty()
                ? Registries.ENTITY_TYPE.get(type).getName().getString() : b.name();
            label(context, mc, name, x, y - 12);
        }

        // Other players: face stays on the rim, the name only inside the circle.
        for (ClientState.Contact p : ClientState.PLAYERS) {
            PlayerEntity loaded = mc.world.getPlayerByUuid(p.id());
            double px = loaded == null ? p.x() : loaded.getLerpedPos(tickDelta).x;
            double pz = loaded == null ? p.z() : loaded.getLerpedPos(tickDelta).z;
            MinimapMath.Marker m = MinimapMath.project(px - originX, pz - originZ, zoom, angle, radius);
            int x = Math.round(cx + m.x()), y = Math.round(cy + m.y());
            PlayerListEntry entry = mc.getNetworkHandler() == null ? null
                : mc.getNetworkHandler().getPlayerListEntry(p.id());
            SkinTextures skin = entry == null ? DefaultSkinHelper.getSkinTextures(p.id()) : entry.getSkinTextures();
            context.fill(x - 5, y - 5, x + 5, y + 5, 0xFF000000);
            PlayerSkinDrawer.draw(context, skin, x - 4, y - 4, 8);
            if (!m.onEdge()) label(context, mc, p.name(), x, y - 11);
        }
    }

    private static Face face(String type) {
        return switch (type) {
            case "villager" -> new Face(8, 8, 8, 10, 64, 64);
            case "wolf" -> new Face(4, 4, 6, 6, 64, 32);
            case "cat" -> new Face(5, 5, 5, 4, 64, 32);
            case "parrot" -> new Face(4, 4, 2, 3, 32, 32);
            case "horse", "donkey", "mule", "skeleton_horse", "zombie_horse" -> new Face(7, 20, 6, 5, 64, 64);
            case "llama", "trader_llama" -> new Face(9, 9, 4, 4, 128, 64);
            case "ender_dragon" -> new Face(128, 46, 16, 16, 256, 256);
            case "wither" -> new Face(8, 8, 8, 8, 64, 64);
            case "warden" -> new Face(10, 42, 16, 16, 128, 128);
            case "elder_guardian" -> new Face(16, 16, 12, 12, 64, 64);
            default -> null;
        };
    }

    private static void drawFace(DrawContext context, Identifier texture, Face f, int x, int y) {
        context.drawTexture(texture, x - 4, y - 4, 8, 8, f.u(), f.v(), f.w(), f.h(), f.texW(), f.texH());
    }

    /** Half-size text, so names do not cover the map. */
    private static void label(DrawContext context, MinecraftClient mc, String text, int x, int y) {
        context.getMatrices().push();
        context.getMatrices().translate(x, y + 1, 0);
        context.getMatrices().scale(0.5f, 0.5f, 1);
        context.drawCenteredTextWithShadow(mc.textRenderer, text, 0, 0, 0xFFFFFFFF);
        context.getMatrices().pop();
    }

    static void info(DrawContext context, MinecraftClient mc, int x, int y) {
        BlockPos pos = mc.player.getBlockPos();
        context.drawCenteredTextWithShadow(mc.textRenderer,
            pos.getX() + ", " + pos.getY() + ", " + pos.getZ(), x, y, 0xFFFFFF);
        String biome = mc.world.getBiome(pos).getKey()
            .map(key -> net.minecraft.text.Text.translatable("biome." + key.getValue().getNamespace() + "."
                + key.getValue().getPath()).getString())
            .orElse("?");
        context.drawCenteredTextWithShadow(mc.textRenderer, biome, x, y + 10, 0xC8E6A0);
        String line = Inspector.line(mc);
        if (line != null) {
            // Keep long lines on screen in the corners.
            int half = mc.textRenderer.getWidth(line) / 2 + 2;
            int lx = Math.max(half, Math.min(context.getScaledWindowWidth() - half, x));
            context.drawCenteredTextWithShadow(mc.textRenderer, line, lx, y + 20, 0xFFFFFF);
        }
    }
}
