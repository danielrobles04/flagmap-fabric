package dev.flagmap.mod;

import java.util.UUID;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.passive.AbstractHorseEntity;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.TypeFilter;

/** Four times a second, tells each client what it cannot know alone: far players, bosses and pet owners. */
public final class RadarSync {
    private RadarSync() {}

    public static void tick(MinecraftServer server) {
        if (server.getTicks() % 5 != 0) return;
        for (ServerWorld world : server.getWorlds()) {
            if (world.getPlayers().isEmpty()) continue;
            NbtList bosses = new NbtList();
            for (LivingEntity boss : world.getEntitiesByType(TypeFilter.instanceOf(LivingEntity.class),
                    e -> e.isAlive() && isBoss(e))) {
                String name = boss.hasCustomName() ? boss.getCustomName().getString() : "";
                bosses.add(contact(boss, Registries.ENTITY_TYPE.getId(boss.getType()).toString(), name));
            }
            for (ServerPlayerEntity viewer : world.getPlayers()) send(server, world, viewer, bosses);
        }
    }

    private static boolean isBoss(Entity e) {
        EntityType<?> t = e.getType();
        return t == EntityType.ENDER_DRAGON || t == EntityType.WITHER
            || t == EntityType.WARDEN || t == EntityType.ELDER_GUARDIAN;
    }

    private static NbtCompound contact(Entity e, String type, String name) {
        NbtCompound c = new NbtCompound();
        c.putUuid("id", e.getUuid());
        c.putString("type", type);
        c.putString("name", name);
        c.putDouble("x", e.getX());
        c.putDouble("z", e.getZ());
        return c;
    }

    private static void send(MinecraftServer server, ServerWorld world, ServerPlayerEntity viewer, NbtList bosses) {
        NbtList players = new NbtList();
        for (ServerPlayerEntity other : world.getPlayers()) {
            if (other == viewer || other.isSpectator() || other.isInvisible()) continue;
            players.add(contact(other, "player", other.getGameProfile().getName()));
        }
        NbtList pets = new NbtList();
        for (LivingEntity pet : world.getEntitiesByClass(LivingEntity.class,
                viewer.getBoundingBox().expand(192),
                e -> e instanceof TameableEntity || e instanceof AbstractHorseEntity)) {
            UUID owner = pet instanceof TameableEntity t ? t.getOwnerUuid()
                : ((AbstractHorseEntity) pet).getOwnerUuid();
            if (owner == null) continue;
            NbtCompound p = new NbtCompound();
            p.putInt("entity", pet.getId());
            p.putUuid("owner", owner);
            p.putString("name", nameOf(server, owner));
            pets.add(p);
        }
        NbtCompound out = new NbtCompound();
        out.putString("type", "radar");
        out.putString("dim", world.getRegistryKey().getValue().toString());
        out.put("players", players);
        out.put("bosses", bosses);
        out.put("pets", pets);
        ServerLogic.sender.accept(viewer, new Net.ToClient(out));
    }

    private static String nameOf(MinecraftServer server, UUID id) {
        ServerPlayerEntity online = server.getPlayerManager().getPlayer(id);
        if (online != null) return online.getGameProfile().getName();
        var cache = server.getUserCache();
        if (cache == null) return "";
        return cache.getByUuid(id).map(profile -> profile.getName()).orElse("");
    }
}
