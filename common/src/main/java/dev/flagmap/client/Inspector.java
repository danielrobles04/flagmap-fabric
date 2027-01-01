package dev.flagmap.client;

import java.util.Map;
import java.util.UUID;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.AbstractHorseEntity;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.passive.VillagerEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.registry.Registries;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/** The villager or pet under the crosshair. */
public final class Inspector {
    private Inspector() {}
    private static final double RANGE = 24;
    private static final Map<String, String> PROFESSIONS = Map.ofEntries(
        Map.entry("none", "Sin profesión"), Map.entry("armorer", "Armero"),
        Map.entry("butcher", "Carnicero"), Map.entry("cartographer", "Cartógrafo"),
        Map.entry("cleric", "Clérigo"), Map.entry("farmer", "Granjero"),
        Map.entry("fisherman", "Pescador"), Map.entry("fletcher", "Flechero"),
        Map.entry("leatherworker", "Peletero"), Map.entry("librarian", "Bibliotecario"),
        Map.entry("mason", "Albañil"), Map.entry("nitwit", "Bobo"),
        Map.entry("shepherd", "Pastor"), Map.entry("toolsmith", "Herrero de herramientas"),
        Map.entry("weaponsmith", "Herrero de armas"));

    private static Entity target;

    public static Entity target() { return target; }
    public static void reset() { target = null; }

    public static boolean isPet(Entity e) {
        return e instanceof TameableEntity t && t.isTamed() || e instanceof AbstractHorseEntity h && h.isTame();
    }

    public static String petName(Entity e) {
        return e.hasCustomName() ? e.getCustomName().getString() : e.getType().getName().getString();
    }

    public static void tick(MinecraftClient mc) {
        target = null;
        if (mc.player == null || mc.world == null || mc.currentScreen != null) return;
        Vec3d start = mc.player.getCameraPosVec(1);
        Vec3d look = mc.player.getRotationVec(1);
        // Stop at the first block, so nothing is inspected through walls.
        double reach = Math.sqrt(mc.player.raycast(RANGE, 1, false).getPos().squaredDistanceTo(start));
        Vec3d end = start.add(look.multiply(reach));
        Box box = mc.player.getBoundingBox().stretch(look.multiply(reach)).expand(1);
        EntityHitResult hit = ProjectileUtil.raycast(mc.player, start, end, box,
            e -> !e.isSpectator() && e.canHit(), reach * reach);
        if (hit != null && (hit.getEntity() instanceof VillagerEntity || isPet(hit.getEntity()))) {
            target = hit.getEntity();
        }
    }

    /** HUD line for the target, or null. */
    public static String line(MinecraftClient mc) {
        if (target == null || !target.isAlive()) return null;
        if (target instanceof VillagerEntity villager) {
            String id = Registries.VILLAGER_PROFESSION.getId(villager.getVillagerData().getProfession()).getPath();
            String job = PROFESSIONS.get(id);
            return job == null ? "Aldeano" : "Aldeano: " + job;
        }
        ClientState.Owner info = ClientState.PET_OWNERS.get(target.getId());
        UUID owner = info != null ? info.id()
            : target instanceof TameableEntity t ? t.getOwnerUuid() : null;
        String who = "Mascota";
        if (owner != null && !owner.equals(mc.player.getUuid())) {
            String name = info == null ? "" : info.name();
            who = "Mascota de " + (name.isEmpty() ? "otro jugador" : name);
        }
        return petName(target) + ": " + who;
    }
}
