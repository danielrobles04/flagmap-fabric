package dev.flagmap.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import dev.flagmap.core.MapProjection;
import dev.flagmap.core.WaypointStore;
import dev.flagmap.mod.NbtMaps;
import dev.flagmap.mod.Net;
import net.minecraft.client.MinecraftClient;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;

/** The client's read-only copy of the server data. */
public final class ClientState {
    private ClientState() {}
    public static final WaypointStore STORE = new WaypointStore();
    public static final Map<Integer, MapProjection.Anchor> ANCHORS = new HashMap<>();
    private static final Map<Integer, Long> REQUESTED = new HashMap<>();
    public record Contact(UUID id, String type, String name, double x, double z) {}
    public record Owner(UUID id, String name) {}
    public static final List<Contact> PLAYERS = new ArrayList<>();
    public static final List<Contact> BOSSES = new ArrayList<>();
    public static final Map<Integer, Owner> PET_OWNERS = new HashMap<>();
    public static String radarDimension = "";
    /** Set by the loader entrypoint. */
    public static Consumer<Net.ToServer> sender;

    public static void send(NbtCompound data) { sender.accept(new Net.ToServer(data)); }

    public static String dimension() {
        var world = MinecraftClient.getInstance().world;
        return world == null ? "" : world.getRegistryKey().getValue().toString();
    }

    public static void accept(NbtCompound msg) {
        if (msg.getString("type").equals("snapshot")) {
            STORE.clear();
            NbtList list = msg.getList("list", NbtElement.COMPOUND_TYPE);
            for (int i = 0; i < list.size(); i++) STORE.put(NbtMaps.read(list.getCompound(i)));
        } else if (msg.getString("type").equals("radar")) {
            radarDimension = msg.getString("dim");
            contacts(PLAYERS, msg.getList("players", NbtElement.COMPOUND_TYPE));
            contacts(BOSSES, msg.getList("bosses", NbtElement.COMPOUND_TYPE));
            PET_OWNERS.clear();
            NbtList pets = msg.getList("pets", NbtElement.COMPOUND_TYPE);
            for (int i = 0; i < pets.size(); i++) {
                NbtCompound p = pets.getCompound(i);
                PET_OWNERS.put(p.getInt("entity"), new Owner(p.getUuid("owner"), p.getString("name")));
            }
        } else if (msg.getString("type").equals("anchor")) {
            int id = msg.getInt("map");
            ANCHORS.put(id, new MapProjection.Anchor(id, msg.getString("dim"), msg.getInt("cx"),
                msg.getInt("cz"), msg.getInt("scale")));
        }
    }

    private static void contacts(List<Contact> out, NbtList list) {
        out.clear();
        for (int i = 0; i < list.size(); i++) {
            NbtCompound c = list.getCompound(i);
            out.add(new Contact(c.getUuid("id"), c.getString("type"), c.getString("name"),
                c.getDouble("x"), c.getDouble("z")));
        }
    }

    public static void requestAnchor(int mapId) {
        long now = System.currentTimeMillis();
        if (now - REQUESTED.getOrDefault(mapId, 0L) < 5000) return;
        REQUESTED.put(mapId, now);
        NbtCompound msg = new NbtCompound();
        msg.putString("type", "anchor");
        msg.putInt("map", mapId);
        send(msg);
    }

    public static void reset() {
        STORE.clear();
        ANCHORS.clear();
        REQUESTED.clear();
        PLAYERS.clear();
        BOSSES.clear();
        PET_OWNERS.clear();
        radarDimension = "";
    }
}
