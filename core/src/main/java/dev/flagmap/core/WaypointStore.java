package dev.flagmap.core;

import java.util.*;

/** Single-threaded: server thread on the server, client thread for the client's mirror. */
public final class WaypointStore {
    public static final int MAX_PER_OWNER = 256;
    private final Map<UUID, Waypoint> byId = new LinkedHashMap<>();
    private long revision;

    public long revision() { return revision; }
    public Waypoint get(UUID id) { return byId.get(id); }
    public Collection<Waypoint> all() { return Collections.unmodifiableCollection(byId.values()); }
    public void clear() { byId.clear(); revision++; }
    public void put(Waypoint w) { byId.put(w.id(), w); revision++; }
    public void remove(UUID id) { if (byId.remove(id) != null) revision++; }

    public boolean canAdd(UUID owner) {
        return byId.values().stream().filter(w -> w.owner().equals(owner)).count() < MAX_PER_OWNER;
    }
    public boolean canEdit(UUID id, UUID actor, boolean operator) {
        Waypoint w = byId.get(id);
        return w != null && (operator || w.owner().equals(actor));
    }
    public List<Waypoint> visibleTo(UUID viewer, String dimension) {
        return byId.values().stream()
            .filter(w -> w.dimension().equals(dimension) && (w.physical() || w.shared() || w.owner().equals(viewer)))
            .toList();
    }
    public Optional<Waypoint> physicalAt(String dim, int x, int y, int z) {
        return byId.values().stream().filter(w -> w.physical() && w.dimension().equals(dim)
            && w.x() == x && w.y() == y && w.z() == z).findFirst();
    }
}
