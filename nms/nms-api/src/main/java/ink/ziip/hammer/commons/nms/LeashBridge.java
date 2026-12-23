package ink.ziip.hammer.commons.nms;

import org.bukkit.entity.Player;

import java.util.Collection;

/** Client-only virtual leash cables and mooring lines without server entity ticks or PacketEvents. */
public interface LeashBridge {
    /** Spawns a 2-endpoint virtual mooring leash [knotId, hullId] for a single viewer. */
    int[] spawnPair(Player viewer, double postX, double postY, double postZ, double endX, double endY, double endZ);

    /** Moves the mobile end (ids[1]) of a pair spawned by {@link #spawnPair}. */
    void movePairEnd(Player viewer, int[] pairIds, double endX, double endY, double endZ);

    /** Destroys virtual entity IDs for a viewer. */
    void destroy(Player viewer, int... entityIds);

    /** Spawns a multi-segment virtual cable between A and B for a collection of viewers; returns an idempotent teardown handle. */
    Runnable spawnSegmentedCable(
            Collection<? extends Player> viewers,
            double ax, double ay, double az,
            double bx, double by, double bz,
            int segments);
}
