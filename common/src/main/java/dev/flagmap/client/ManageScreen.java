package dev.flagmap.client;

import java.util.List;
import java.util.UUID;
import dev.flagmap.core.Colors;
import dev.flagmap.core.MinimapMath.Corner;
import dev.flagmap.core.Waypoint;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;

/** Waypoint list on the left, editor on the right, minimap settings at the bottom. Fits 320x240. */
public class ManageScreen extends Screen {
    private static final int ROWS = 6, HUES = 18, SHADES = 4;
    private final BlockPos focus;
    private UUID selected;
    private String name = "Punto";
    private int rgb = Colors.DYES[14];
    private boolean beam = true, shared = false, confirmDelete, focusDone;
    private int page;
    private long revision;
    private TextFieldWidget nameField, hexField;
    private boolean syncingHex;

    public ManageScreen(BlockPos focus) {
        super(Text.translatable("screen.flagmap.title"));
        this.focus = focus;
    }

    private int left() { return (width - 310) / 2; }

    private List<Waypoint> list() {
        String dimension = ClientState.dimension();
        return ClientState.STORE.all().stream().filter(w -> w.dimension().equals(dimension)).toList();
    }

    private void select(Waypoint w) {
        selected = w.id();
        name = w.name();
        rgb = w.rgb();
        beam = w.beam();
        shared = w.shared();
        confirmDelete = false;
    }

    private void button(String label, int x, int y, int w, Runnable action) {
        addDrawableChild(ButtonWidget.builder(Text.literal(label), b -> action.run()).dimensions(x, y, w, 18).build());
    }

    private void toggle(String label, int x, int y, int w, Runnable action) {
        button(label, x, y, w, () -> { action.run(); clearAndInit(); });
    }

    private static String onOff(boolean value) { return value ? "Sí" : "No"; }

    @Override
    protected void init() {
        revision = ClientState.STORE.revision();
        List<Waypoint> all = list();
        if (focus != null && !focusDone) {
            all.stream().filter(w -> w.physical() && w.x() == focus.getX() && w.y() == focus.getY()
                && w.z() == focus.getZ()).findFirst().ifPresent(w -> { select(w); focusDone = true; });
        }
        int x = left();
        page = Math.max(0, Math.min(page, (all.size() - 1) / ROWS));
        for (int i = 0; i < ROWS && page * ROWS + i < all.size(); i++) {
            Waypoint w = all.get(page * ROWS + i);
            String label = (w.id().equals(selected) ? "> " : "") + textRenderer.trimToWidth(w.name(), 85);
            toggle(label, x + 12, 22 + i * 19, 100, () -> select(w));
        }
        toggle("<", x, 137, 30, () -> page--);
        toggle(">", x + 82, 137, 30, () -> page++);

        int e = x + 125;
        nameField = new TextFieldWidget(textRenderer, e, 22, 185, 18, Text.translatable("screen.flagmap.name"));
        nameField.setMaxLength(Waypoint.MAX_NAME);
        nameField.setText(name);
        nameField.setChangedListener(s -> name = s);
        addDrawableChild(nameField);

        hexField = new TextFieldWidget(textRenderer, e, 44, 70, 18, Text.literal("HEX"));
        hexField.setMaxLength(7);
        hexField.setText(Colors.toHex(rgb));
        hexField.setChangedListener(s -> {
            if (syncingHex) return;
            try { rgb = Colors.parseHex(s); hexField.setEditableColor(0xE0E0E0); }
            catch (IllegalArgumentException ex) { hexField.setEditableColor(0xFF5555); }
        });
        addDrawableChild(hexField);

        toggle("Haz: " + onOff(beam), e, 140, 90, () -> beam = !beam);
        toggle("Público: " + onOff(shared), e + 95, 140, 90, () -> shared = !shared);
        button("Guardar", e, 161, 60, this::save);
        toggle(confirmDelete ? "¿Seguro?" : "Borrar", e + 62, 161, 60, this::delete);
        button("Nuevo aquí", e + 124, 161, 61, this::add);

        Config c = Config.get();
        toggle("Mapa: " + onOff(c.minimap), x, 195, 75, () -> { c.minimap = !c.minimap; c.save(); });
        toggle(cornerName(c.corner), x + 78, 195, 90, () -> {
            c.corner = Corner.values()[(c.corner.ordinal() + 1) % 4]; c.save(); });
        toggle("Tamaño " + c.size, x + 171, 195, 68, () -> { c.size = c.size >= 128 ? 64 : c.size + 16; c.save(); });
        toggle("Zoom " + c.zoom, x + 242, 195, 68, c::cycleZoom);
        toggle("Gira: " + onOff(c.rotate), x, 216, 75, () -> { c.rotate = !c.rotate; c.save(); });
        toggle("Opacidad " + Math.round(c.opacity * 100) + "%", x + 78, 216, 90, () -> {
            c.opacity = c.opacity >= 0.99f ? 0.3f : Math.min(1, c.opacity + 0.1f); c.save(); });
        toggle("Haces: " + onOff(c.beams), x + 171, 216, 68, () -> { c.beams = !c.beams; c.save(); });
        toggle("Alcance " + c.beamDistance, x + 242, 216, 68, () -> {
            c.beamDistance = c.beamDistance >= 512 ? 64 : c.beamDistance * 2; c.save(); });
    }

    private static String cornerName(Corner c) {
        return switch (c) {
            case TOP_LEFT -> "Arriba izq.";
            case TOP_RIGHT -> "Arriba der.";
            case BOTTOM_LEFT -> "Abajo izq.";
            case BOTTOM_RIGHT -> "Abajo der.";
        };
    }

    private NbtCompound message(String type) {
        NbtCompound msg = new NbtCompound();
        msg.putString("type", type);
        msg.putString("name", name);
        msg.putInt("rgb", rgb);
        msg.putBoolean("beam", beam);
        msg.putBoolean("shared", shared);
        if (selected != null) msg.putUuid("id", selected);
        return msg;
    }

    private void save() {
        if (selected == null) add();
        else ClientState.send(message("edit"));
    }

    private void add() {
        ClientState.send(message("add"));
        selected = null;
    }

    private void delete() {
        if (selected == null) return;
        if (!confirmDelete) { confirmDelete = true; return; }
        ClientState.send(message("remove"));
        selected = null;
        confirmDelete = false;
    }

    @Override
    public void tick() {
        if (revision != ClientState.STORE.revision()) clearAndInit();
    }

    private static int paletteColor(int hue, int shade) {
        float saturation = shade == 0 ? 0.45f : 1f;
        float value = shade == 3 ? 0.55f : shade == 2 ? 0.8f : 1f;
        return MathHelper.hsvToRgb(hue / (float) HUES, saturation, value) & 0xFFFFFF;
    }

    private void pick(int color) {
        rgb = color;
        syncingHex = true;
        hexField.setText(Colors.toHex(rgb));
        hexField.setEditableColor(0xE0E0E0);
        syncingHex = false;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int e = left() + 125;
        int x = (int) Math.floor(mouseX) - e, y = (int) Math.floor(mouseY);
        if (button == 0 && x >= 0) {
            if (y >= 68 && y < 92 && x / 12 < 8) { pick(Colors.DYES[(y - 68) / 12 * 8 + x / 12]); return true; }
            if (y >= 98 && y < 98 + SHADES * 9 && x / 10 < HUES) { pick(paletteColor(x / 10, (y - 98) / 9)); return true; }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta); // background and widgets first
        int x = left(), e = x + 125;
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 8, 0xFFFFFF);
        List<Waypoint> all = list();
        for (int i = 0; i < ROWS && page * ROWS + i < all.size(); i++) {
            context.fill(x, 26 + i * 19, x + 9, 35 + i * 19, Colors.argb(all.get(page * ROWS + i).rgb(), 1));
        }
        context.fill(e + 75, 44, e + 185, 62, Colors.argb(rgb, 1));
        for (int i = 0; i < 16; i++) {
            int sx = e + (i % 8) * 12, sy = 68 + (i / 8) * 12;
            context.fill(sx, sy, sx + 11, sy + 11, Colors.argb(Colors.DYES[i], 1));
        }
        for (int h = 0; h < HUES; h++) {
            for (int s = 0; s < SHADES; s++) {
                context.fill(e + h * 10, 98 + s * 9, e + h * 10 + 9, 106 + s * 9, Colors.argb(paletteColor(h, s), 1));
            }
        }
    }

    @Override
    public boolean shouldPause() { return false; }
}
