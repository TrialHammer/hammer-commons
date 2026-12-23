package ink.ziip.hammer.commons.nms;

import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

/** Version-safe entity ID allocation, passenger detachment, and client entity sync/removal packets. */
public interface EntityBridge {
    int nextEntityId(World world);

    int nextEntityId(Player contextPlayer);

    void detachPassengers(Entity entity);

    void sendRemoveEntities(Player viewer, int... entityIds);

    void sendTeleport(Player viewer, int entityId, double x, double y, double z, float yaw, float pitch, boolean onGround);

    void closeDialog(Player viewer);
}
