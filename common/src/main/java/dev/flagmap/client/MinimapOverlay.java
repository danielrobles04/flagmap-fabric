package dev.flagmap.client;

import java.util.List;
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
import net.minecraft.entity.passive.HorseEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;

/** Everything drawn over the terrain: border, compass, flags, entities and the text below. */
final class MinimapOverlay {
    private MinimapOverlay() {}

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

        float shrink = headScale(zoom);

        // Villagers and pets: only inside the circle.
        for (Entity e : mc.world.getEntities()) {
            boolean pet = Inspector.isPet(e);
            if (!e.isAlive() || e.isInvisible() || !(pet || e instanceof VillagerEntity)) continue;
            MinimapMath.Marker m = MinimapMath.project(e.getX() - originX, e.getZ() - originZ, zoom, angle, radius);
            if (m.onEdge()) continue;
            int x = Math.round(cx + m.x()), y = Math.round(cy + m.y());
            String type = Registries.ENTITY_TYPE.getId(e.getType()).getPath();
            MobIcons.Icon icon = MobIcons.get(type);
            float half;
            if (icon == null) {
                context.fill(x - 2, y - 2, x + 2, y + 2, 0xFFE0C090); // modded pet
                half = 2;
            } else {
                Identifier texture = mc.getEntityRenderDispatcher().getRenderer(e).getTexture(e);
                half = MobIcons.draw(context, icon, texture, x, y, shrink, layers(e));
            }
            if (pet) label(context, mc, Inspector.petName(e), x, y - Math.round(half) - 6);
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

        // Bosses: head and name, also on the rim.
        for (ClientState.Contact b : ClientState.BOSSES) {
            MinimapMath.Marker m = MinimapMath.project(b.x() - originX, b.z() - originZ, zoom, angle, radius);
            int x = Math.round(cx + m.x()), y = Math.round(cy + m.y());
            Identifier type = Identifier.of(b.type());
            float half = MobIcons.boss(context, type.getPath(), x, y, shrink);
            String name = b.name().isEmpty()
                ? Registries.ENTITY_TYPE.get(type).getName().getString() : b.name();
            label(context, mc, name, x, y - Math.round(half) - 7);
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
            context.getMatrices().push();
            context.getMatrices().translate(x, y, 0);
            context.getMatrices().scale(shrink, shrink, 1);
            context.fill(-5, -5, 5, 5, 0xFF000000);
            PlayerSkinDrawer.draw(context, skin, -4, -4, 8);
            context.getMatrices().pop();
            if (!m.onEdge()) label(context, mc, p.name(), x, y - 11);
        }
    }

    /** Villager clothes, hats and horse markings live in separate textures. */
    private static List<Identifier> layers(Entity e) {
        if (e instanceof HorseEntity horse) {
            String marking = switch (horse.getMarking().name()) {
                case "WHITE" -> "white";
                case "WHITE_FIELD" -> "whitefield";
                case "WHITE_DOTS" -> "whitedots";
                case "BLACK_DOTS" -> "blackdots";
                default -> null;
            };
            return marking == null ? List.of()
                : List.of(Identifier.ofVanilla("textures/entity/horse/horse_markings_" + marking + ".png"));
        }
        if (!(e instanceof VillagerEntity villager) || villager.isBaby()) return List.of();
        var data = villager.getVillagerData();
        String type = Registries.VILLAGER_TYPE.getId(data.getType()).getPath();
        String job = Registries.VILLAGER_PROFESSION.getId(data.getProfession()).getPath();
        Identifier clothes = Identifier.ofVanilla("textures/entity/villager/type/" + type + ".png");
        if (job.equals("none")) return List.of(clothes);
        return List.of(clothes, Identifier.ofVanilla("textures/entity/villager/profession/" + job + ".png"));
    }

    /** Heads shrink a little only when zoomed far out (zoom is blocks per pixel, up to 4). */
    private static float headScale(double zoom) {
        return zoom >= 4 ? 0.88f : zoom >= 2 ? 0.95f : 1f;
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
        onScreen(context, mc, pos.getX() + ", " + pos.getY() + ", " + pos.getZ(), x, y, 0xFFFFFF);
        String biome = mc.world.getBiome(pos).getKey()
            .map(key -> net.minecraft.text.Text.translatable("biome." + key.getValue().getNamespace() + "."
                + key.getValue().getPath()).getString())
            .orElse("?");
        onScreen(context, mc, biome, x, y + 10, 0xC8E6A0);
        String line = Inspector.line(mc);
        if (line != null) onScreen(context, mc, line, x, y + 20, 0xFFFFFF);
    }

    /** Centred text, pushed sideways when needed so it never leaves the screen. */
    private static void onScreen(DrawContext context, MinecraftClient mc, String text, int x, int y, int color) {
        int half = mc.textRenderer.getWidth(text) / 2 + 2;
        int clamped = Math.max(half, Math.min(context.getScaledWindowWidth() - half, x));
        context.drawCenteredTextWithShadow(mc.textRenderer, text, clamped, y, color);
    }
}
