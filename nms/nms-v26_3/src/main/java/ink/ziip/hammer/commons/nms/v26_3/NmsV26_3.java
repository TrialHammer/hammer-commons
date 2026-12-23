package ink.ziip.hammer.commons.nms.v26_3;

import ink.ziip.hammer.commons.nms.ServerVersion;
import ink.ziip.hammer.commons.nms.v1_21_11.NmsV1_21_11;
import net.minecraft.network.protocol.game.ClientboundEntityPositionSyncPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.PositionPath;
import net.minecraft.world.phys.Vec3;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.entity.Player;

import java.util.concurrent.atomic.AtomicInteger;

public class NmsV26_3 extends NmsV1_21_11 {
    private static final AtomicInteger FALLBACK_IDS = new AtomicInteger(1_850_000_000);

    @Override
    public ServerVersion version() {
        return ServerVersion.V26_3;
    }

    @Override
    public void verify() {
        super.verify();
        if (EntityTypes.ITEM_DISPLAY == null || EntityTypes.PIG == null) {
            throw new IllegalStateException("EntityTypes constants unavailable");
        }
    }

    @Override
    protected EntityType<?> itemDisplayType() {
        return EntityTypes.ITEM_DISPLAY;
    }

    @Override
    protected EntityType<?> pigType() {
        return EntityTypes.PIG;
    }

    @Override
    public int nextEntityId(World world) {
        if (world != null) {
            return ((CraftWorld) world).getHandle().getNextEntityId();
        }
        var worlds = Bukkit.getWorlds();
        if (!worlds.isEmpty()) {
            return ((CraftWorld) worlds.getFirst()).getHandle().getNextEntityId();
        }
        return FALLBACK_IDS.incrementAndGet();
    }

    @Override
    public int nextEntityId(Player contextPlayer) {
        if (contextPlayer != null) {
            ServerLevel level = ((CraftPlayer) contextPlayer).getHandle().level();
            return level.getNextEntityId();
        }
        return nextEntityId((World) null);
    }

    @Override
    public void sendTeleport(Player viewer, int entityId, double x, double y, double z, float yaw, float pitch, boolean onGround) {
        if (viewer == null || !viewer.isOnline()) return;
        PositionPath path = PositionPath.of(new Vec3(x, y, z));
        ((CraftPlayer) viewer).getHandle().connection.send(
                new ClientboundEntityPositionSyncPacket(entityId, path, yaw, pitch, onGround));
    }
}
