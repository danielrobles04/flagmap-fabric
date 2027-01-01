package dev.flagmap.client;

import java.util.List;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

/** Minimap heads, assembled from the front faces of the vanilla model pieces. */
final class MobIcons {
    private MobIcons() {}

    /** A front face at (u, v) in the texture, placed at (x, y) inside the head. All in texels. */
    record Part(int u, int v, int w, int h, float x, float y, boolean raised) {
        Part(int u, int v, int w, int h, float x, float y) { this(u, v, w, h, x, y, false); }
    }

    /** width and height of the whole head in texels; scale is screen pixels per texel. */
    record Icon(int texW, int texH, float width, float height, float scale, Part... parts) {}

    private static final Icon VILLAGER = new Icon(64, 64, 8, 11, 1f,
        new Part(8, 8, 8, 10, 0, 0),      // head
        new Part(26, 2, 2, 4, 3, 7, true));     // nose
    private static final Icon WOLF = new Icon(64, 32, 6, 8, 1.25f,
        new Part(17, 15, 2, 2, 0, 0),     // ears
        new Part(17, 15, 2, 2, 4, 0),
        new Part(4, 4, 6, 6, 0, 2),       // head
        new Part(4, 14, 3, 3, 1.5f, 5, true));  // snout
    private static final Icon CAT = new Icon(64, 32, 5, 5, 1.7f,
        new Part(2, 12, 1, 1, 0.5f, 0),   // ears
        new Part(8, 12, 1, 1, 3.5f, 0),
        new Part(5, 5, 5, 4, 0, 1),       // head
        new Part(2, 26, 3, 2, 1, 3, true));     // nose
    private static final Icon WARDEN = new Icon(128, 128, 48, 25, 0.4f,
        new Part(52, 32, 16, 16, 0, 0),   // full tendrils
        new Part(58, 0, 16, 16, 32, 0),
        new Part(10, 42, 16, 16, 16, 9)); // head
    private static final Icon DRAGON = new Icon(256, 256, 16, 20, 0.6f,
        new Part(6, 6, 2, 4, 3, 0),       // horns
        new Part(6, 6, 2, 4, 11, 0),
        new Part(128, 46, 16, 16, 0, 4),  // head
        new Part(192, 60, 12, 5, 2, 11, true),  // upper lip
        new Part(116, 4, 2, 2, 3, 9, true),     // nostrils
        new Part(116, 4, 2, 2, 11, 9, true),
        new Part(192, 81, 12, 4, 2, 16)); // jaw
    private static final Icon WITHER = new Icon(64, 64, 24, 10, 0.65f,
        new Part(38, 6, 6, 6, 0, 4),      // side heads
        new Part(38, 6, 6, 6, 18, 4),
        new Part(8, 8, 8, 8, 8, 0));      // middle head
    private static final Icon ELDER_GUARDIAN = new Icon(64, 64, 16, 16, 0.65f,
        new Part(16, 16, 12, 12, 2, 2),   // head
        new Part(12, 40, 2, 12, 0, 2),    // sides
        new Part(12, 40, 2, 12, 14, 2),
        new Part(28, 52, 12, 2, 2, 0),    // top and bottom
        new Part(28, 52, 12, 2, 2, 14),
        new Part(9, 1, 2, 2, 7, 7),       // eye
        new Part(2, 2, 2, 2, 0, 0),       // spikes
        new Part(2, 2, 2, 2, 14, 0),
        new Part(2, 2, 2, 2, 0, 14),
        new Part(2, 2, 2, 2, 14, 14));

    private static final Icon HORSE = new Icon(64, 64, 6, 11, 0.9f,
        new Part(20, 17, 2, 3, 0, 0),     // ears
        new Part(20, 17, 2, 3, 4, 0),
        new Part(7, 20, 6, 5, 0, 3),      // head
        new Part(5, 30, 4, 5, 1, 6, true));     // muzzle
    private static final Icon DONKEY = new Icon(64, 64, 6, 14, 0.75f,
        new Part(1, 13, 2, 7, 0, 0),      // long ears
        new Part(1, 13, 2, 7, 4, 0),
        new Part(7, 20, 6, 5, 0, 6),      // head
        new Part(5, 30, 4, 5, 1, 9, true));     // muzzle
    private static final Icon LLAMA = new Icon(128, 64, 8, 11, 1f,
        new Part(19, 2, 3, 3, 0, 0),      // ears
        new Part(19, 2, 3, 3, 5, 0),
        new Part(6, 20, 8, 8, 0, 3),      // face
        new Part(9, 9, 4, 4, 2, 5, true));      // snout
    private static final Icon CAMEL = new Icon(128, 128, 9, 9, 1f,
        new Part(47, 2, 3, 1, 0, 1),      // ears
        new Part(47, 2, 3, 1, 6, 1),
        new Part(28, 7, 7, 9, 1, 0),      // face
        new Part(56, 6, 5, 5, 2, 4, true));     // snout
    // A parrot's eyes are on the sides of its head, so both sides are laid flat next to the front.
    private static final Icon PARROT = new Icon(32, 32, 6, 4, 1.6f,
        new Part(2, 4, 2, 3, 0, 1),       // left side
        new Part(4, 4, 2, 3, 2, 1),       // front
        new Part(6, 4, 2, 3, 4, 1),       // right side
        new Part(14, 4, 2, 1, 2, 0),      // top of the head
        new Part(12, 8, 1, 2, 2.5f, 2, true));  // beak

    /** Composed head for a villager or any vanilla pet; null for modded animals. */
    static Icon get(String type) {
        return switch (type) {
            case "villager" -> VILLAGER;
            case "wolf" -> WOLF;
            case "cat" -> CAT;
            case "parrot" -> PARROT;
            case "horse", "skeleton_horse", "zombie_horse" -> HORSE;
            case "donkey", "mule" -> DONKEY;
            case "llama", "trader_llama" -> LLAMA;
            case "camel" -> CAMEL;
            default -> null;
        };
    }

    /**
     * Draws the head centred on (x, y) and returns half of its height on screen.
     * Layers are extra textures with the same layout (villager clothes and hat, horse markings).
     */
    static float draw(DrawContext context, Icon icon, Identifier texture, int x, int y, float size,
                      List<Identifier> layers) {
        float scale = icon.scale() * size;
        RenderSystem.enableBlend();
        context.getMatrices().push();
        context.getMatrices().translate(x, y, 0);
        context.getMatrices().scale(scale, scale, 1);
        context.getMatrices().translate(-icon.width() / 2, -icon.height() / 2, 0);
        for (Part p : icon.parts()) {
            if (!p.raised()) {
                part(context, texture, icon, p, p.u(), p.v());
                // Horse markings and warden glow use the same areas as the base texture.
                if (icon != VILLAGER) {
                    for (Identifier layer : layers) part(context, layer, icon, p, p.u(), p.v());
                }
                // Clothes and hat go right after the head, so the nose stays on top.
                if (icon == VILLAGER) {
                    for (Identifier layer : layers) {
                        part(context, layer, icon, p, 8, 8);
                        part(context, layer, icon, p, 40, 8);
                    }
                }
            }
        }
        for (Part p : icon.parts()) {
            if (!p.raised()) continue;
            shadow(context, p);
            part(context, texture, icon, p, p.u(), p.v());
            if (icon != VILLAGER) {
                for (Identifier layer : layers) part(context, layer, icon, p, p.u(), p.v());
            }
        }
        // Flat details: a slightly darker nose for the villager, and eyes where the front texture has none.
        if (icon == VILLAGER) context.fill(3, 7, 5, 11, 0x38000000);
        if (icon == HORSE) eyes(context, 0, 5, 4);
        if (icon == DONKEY) eyes(context, 0, 5, 7);
        if (icon == CAMEL) eyes(context, 2, 6, 2);
        context.getMatrices().pop();
        return icon.height() * scale / 2;
    }

    private static void part(DrawContext context, Identifier texture, Icon icon, Part p, int u, int v) {
        context.getMatrices().push();
        context.getMatrices().translate(p.x(), p.y(), 0);
        context.drawTexture(texture, 0, 0, p.w(), p.h(), u, v, p.w(), p.h(), icon.texW(), icon.texH());
        context.getMatrices().pop();
    }

    /** Thin dark edge behind a nose or snout so it stands out from the face. Still flat 2D. */
    private static void shadow(DrawContext context, Part p) {
        context.getMatrices().push();
        context.getMatrices().translate(p.x() - 0.4f, p.y() - 0.2f, 0);
        context.getMatrices().scale(p.w() + 0.8f, p.h() + 0.8f, 1);
        context.fill(0, 0, 1, 1, 0xA0000000);
        context.getMatrices().pop();
    }

    private static void eyes(DrawContext context, int left, int right, int y) {
        context.fill(left, y, left + 1, y + 1, 0xFF101010);
        context.fill(right, y, right + 1, y + 1, 0xFF101010);
    }

    /** Boss head, with no outline or background. Returns half of its height on screen. */
    static float boss(DrawContext context, String type, int x, int y, float shrink) {
        Icon icon;
        String path;
        switch (type) {
            case "ender_dragon" -> { icon = DRAGON; path = "textures/entity/enderdragon/dragon.png"; }
            case "wither" -> { icon = WITHER; path = "textures/entity/wither/wither.png"; }
            case "warden" -> { icon = WARDEN; path = "textures/entity/warden/warden.png"; }
            case "elder_guardian" -> { icon = ELDER_GUARDIAN; path = "textures/entity/guardian_elder.png"; }
            default -> { return 0; }
        }
        int halfH = (int) Math.ceil(icon.height() * icon.scale() * shrink / 2);
        List<Identifier> glow = icon != WARDEN ? List.of() : List.of(
            Identifier.ofVanilla("textures/entity/warden/warden_bioluminescent_layer.png"),
            Identifier.ofVanilla("textures/entity/warden/warden_pulsating_spots_1.png"),
            Identifier.ofVanilla("textures/entity/warden/warden_pulsating_spots_2.png"));
        draw(context, icon, Identifier.ofVanilla(path), x, y, shrink, glow);
        if (icon == DRAGON) { // glowing eyes live in their own texture
            Icon eyes = new Icon(256, 256, DRAGON.width(), DRAGON.height(), DRAGON.scale(),
                new Part(128, 46, 16, 16, 0, 4));
            draw(context, eyes, Identifier.ofVanilla("textures/entity/enderdragon/dragon_eyes.png"), x, y, shrink, List.of());
        }
        return halfH;
    }
}
