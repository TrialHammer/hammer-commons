package ink.ziip.hammer.commons.nms;

import org.bukkit.entity.Player;

import java.util.UUID;

/** Native 1.21.6+ Locator Bar waypoint packets (graceful no-op on 1.21.4-1.21.5). */
public interface WaypointBridge {
    boolean isSupported();

    void track(Player viewer, UUID id, int x, int y, int z, String style, int rgb, boolean update);

    void untrack(Player viewer, UUID id);
}
