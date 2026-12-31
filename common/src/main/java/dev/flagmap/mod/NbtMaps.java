package dev.flagmap.mod;

import java.util.LinkedHashMap;
import java.util.Map;
import dev.flagmap.core.Schema;
import dev.flagmap.core.Waypoint;
import net.minecraft.nbt.AbstractNbtNumber;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;

public final class NbtMaps {
    private NbtMaps() {}

    public static NbtCompound write(Waypoint w) {
        NbtCompound nbt = new NbtCompound();
        Schema.write(w).forEach((key, value) -> {
            if (value instanceof Boolean b) nbt.putBoolean(key, b);
            else if (value instanceof Integer i) nbt.putInt(key, i);
            else nbt.putString(key, value.toString());
        });
        return nbt;
    }

    public static Waypoint read(NbtCompound nbt) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (String key : nbt.getKeys()) {
            NbtElement e = nbt.get(key);
            map.put(key, e instanceof AbstractNbtNumber n ? (Object) n.intValue() : e.asString());
        }
        return Schema.read(map);
    }
}
