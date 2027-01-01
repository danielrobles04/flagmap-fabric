package dev.flagmap.mod;

import java.util.ArrayList;
import java.util.List;
import dev.flagmap.core.Waypoint;
import dev.flagmap.core.WaypointStore;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.PersistentState;

/** Saved in <world>/data/flagmap.dat */
public class FlagData extends PersistentState {
    public final WaypointStore store = new WaypointStore();
    private final List<NbtCompound> unreadable = new ArrayList<>(); // kept, never destroyed

    private static final Type<FlagData> TYPE = new Type<>(FlagData::new, FlagData::fromNbt, null);

    public static FlagData get(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager().getOrCreate(TYPE, FlagMapMod.ID);
    }

    private static FlagData fromNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        FlagData data = new FlagData();
        NbtList list = nbt.getList("waypoints", NbtElement.COMPOUND_TYPE);
        for (int i = 0; i < list.size(); i++) {
            NbtCompound entry = list.getCompound(i);
            try { data.store.put(NbtMaps.read(entry)); }
            catch (RuntimeException e) { data.unreadable.add(entry); }
        }
        return data;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound nbt, RegistryWrapper.WrapperLookup registries) {
        NbtList list = new NbtList();
        for (Waypoint w : store.all()) list.add(NbtMaps.write(w));
        list.addAll(unreadable);
        nbt.put("waypoints", list);
        return nbt;
    }
}
