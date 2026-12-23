package ink.ziip.hammer.commons.nms.v26_4;

import ink.ziip.hammer.commons.nms.ServerVersion;
import ink.ziip.hammer.commons.nms.v26_3.NmsV26_3;
import net.minecraft.network.protocol.game.ClientboundEntityPositionSyncPacket;
import net.minecraft.world.entity.PositionPath;
import net.minecraft.world.phys.Vec3;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.entity.Player;

public class NmsV26_4 extends NmsV26_3 {
    @Override
    public ServerVersion version() {
        return ServerVersion.V26_4;
    }

    @Override
    public void sendTeleport(Player viewer, int entityId, double x, double y, double z, float yaw, float pitch, boolean onGround) {
        if (viewer == null || !viewer.isOnline()) return;
        PositionPath path = PositionPath.of(new Vec3(x, y, z));
        ((CraftPlayer) viewer).getHandle().connection.send(
                new ClientboundEntityPositionSyncPacket(entityId, path, yaw, pitch, yaw, onGround));
    }
}
