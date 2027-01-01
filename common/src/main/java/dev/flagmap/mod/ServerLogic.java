package dev.flagmap.mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.BiConsumer;
import dev.flagmap.core.Waypoint;
import dev.flagmap.core.Colors;
import net.minecraft.block.BlockState;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.component.type.MapIdComponent;
import net.minecraft.item.map.MapState;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

/** The server owns all data and validates every request. */
public final class ServerLogic {
    private ServerLogic() {}
    /** Set by the loader entrypoint. */
    public static BiConsumer<ServerPlayerEntity, Net.ToClient> sender;
    private static final Map<UUID, long[]> RATE = new HashMap<>(); // {window start, count}

    private static String dim(ServerWorld world) { return world.getRegistryKey().getValue().toString(); }

    public static void createFlag(ServerWorld world, BlockPos pos, ServerPlayerEntity player, String name, int rgb) {
        FlagData data = FlagData.get(world.getServer());
        if (!data.store.canAdd(player.getUuid())) return;
        data.store.put(new Waypoint(UUID.randomUUID(), player.getUuid(), name, dim(world),
            pos.getX(), pos.getY(), pos.getZ(), rgb, true, true, true));
        changed(world.getServer(), data);
    }

    public static boolean dyeFlag(ServerWorld world, BlockPos pos, ServerPlayerEntity player, int rgb) {
        FlagData data = FlagData.get(world.getServer());
        Waypoint w = data.store.physicalAt(dim(world), pos.getX(), pos.getY(), pos.getZ()).orElse(null);
        if (w == null) { createFlag(world, pos, player, "Bandera", rgb); return true; } // placed by command
        if (!data.store.canEdit(w.id(), player.getUuid(), player.hasPermissionLevel(2)) || w.rgb() == rgb) return false;
        data.store.put(w.edited(w.name(), rgb, w.beam(), w.shared()));
        changed(world.getServer(), data);
        return true;
    }

    /** Removes the waypoint of the flag at pos and returns it, or null if there was none. */
    public static Waypoint removeFlag(ServerWorld world, BlockPos pos) {
        FlagData data = FlagData.get(world.getServer());
        Waypoint w = data.store.physicalAt(dim(world), pos.getX(), pos.getY(), pos.getZ()).orElse(null);
        if (w != null) {
            data.store.remove(w.id());
            changed(world.getServer(), data);
        }
        return w;
    }

    public static void handle(ServerPlayerEntity player, NbtCompound msg) {
        long now = System.currentTimeMillis();
        long[] rate = RATE.computeIfAbsent(player.getUuid(), k -> new long[2]);
        if (now - rate[0] > 1000) { rate[0] = now; rate[1] = 0; }
        if (++rate[1] > 30) return;

        MinecraftServer server = player.getServer();
        FlagData data = FlagData.get(server);
        ServerWorld world = player.getServerWorld();
        boolean op = player.hasPermissionLevel(2);
        switch (msg.getString("type")) {
            case "plant" -> plant(player);
            case "edit" -> {
                if (!msg.containsUuid("id") || !data.store.canEdit(msg.getUuid("id"), player.getUuid(), op)) return;
                Waypoint w = data.store.get(msg.getUuid("id"));
                // Editing only happens by right-clicking the flag, so the editor must be next to it.
                if (!w.physical() || !w.dimension().equals(dim(world))
                    || player.squaredDistanceTo(w.x() + 0.5, w.y() + 0.5, w.z() + 0.5) > 64) return;
                data.store.put(w.edited(msg.getString("name"), msg.getInt("rgb"), msg.getBoolean("beam"), true));
                changed(server, data);
            }
            case "anchor" -> sendAnchor(player, msg.getInt("map"));
            default -> { }
        }
    }

    /** Held B: put a real flag block where the player stands. Costs nothing in any game mode. */
    private static void plant(ServerPlayerEntity player) {
        ServerWorld world = player.getServerWorld();
        BlockPos pos = player.getBlockPos();
        if (player.isSpectator() || !player.getAbilities().allowModifyWorld
            || !world.canPlayerModifyAt(player, pos)) return;
        BlockState state = world.getBlockState(pos);
        if (!state.isReplaceable() || !state.getFluidState().isEmpty()) {
            tell(player, "Aquí no se puede plantar la bandera");
            return;
        }
        FlagData data = FlagData.get(world.getServer());
        if (!data.store.canAdd(player.getUuid())) {
            tell(player, "Llegaste al límite de banderas");
            return;
        }
        int rgb = Colors.DYES[14];
        String name = "Bandera";

        // An old point without a block (made with the previous B key) becomes this flag.
        Waypoint old = data.store.all().stream().filter(w -> !w.physical() && w.owner().equals(player.getUuid())
            && w.dimension().equals(dim(world)) && w.x() == pos.getX() && w.z() == pos.getZ()
            && Math.abs(w.y() - pos.getY()) <= 1).findFirst().orElse(null);
        if (old != null) {
            name = old.name();
            rgb = old.rgb();
            data.store.remove(old.id());
        }

        world.setBlockState(pos, FlagMapMod.FLAG_BLOCK.getDefaultState());
        createFlag(world, pos, player, name, rgb);
        player.swingHand(Hand.MAIN_HAND, true);
        world.playSound(null, pos, SoundEvents.BLOCK_WOOD_PLACE, SoundCategory.BLOCKS, 1f, 1f);
    }

    private static void tell(ServerPlayerEntity player, String text) {
        player.sendMessage(Text.literal(text), true);
    }

    /** Vanilla never tells the client where a map is centered, so we do. */
    private static void sendAnchor(ServerPlayerEntity player, int mapId) {
        MapState map = player.getServerWorld().getMapState(new MapIdComponent(mapId));
        if (map == null) return;
        NbtCompound out = new NbtCompound();
        out.putString("type", "anchor");
        out.putInt("map", mapId);
        out.putString("dim", map.dimension.getValue().toString());
        out.putInt("cx", map.centerX);
        out.putInt("cz", map.centerZ);
        out.putInt("scale", map.scale);
        sender.accept(player, new Net.ToClient(out));
    }

    public static void sync(ServerPlayerEntity player) {
        FlagData data = FlagData.get(player.getServer());
        NbtList list = new NbtList();
        for (Waypoint w : data.store.visibleTo(player.getUuid(), dim(player.getServerWorld()))) {
            list.add(NbtMaps.write(w));
        }
        NbtCompound out = new NbtCompound();
        out.putString("type", "snapshot");
        out.put("list", list);
        sender.accept(player, new Net.ToClient(out));
    }

    private static void changed(MinecraftServer server, FlagData data) {
        data.markDirty();
        server.getPlayerManager().getPlayerList().forEach(ServerLogic::sync);
    }
}
