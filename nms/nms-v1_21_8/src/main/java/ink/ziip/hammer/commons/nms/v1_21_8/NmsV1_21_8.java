package ink.ziip.hammer.commons.nms.v1_21_8;

import ink.ziip.hammer.commons.nms.ServerVersion;
import ink.ziip.hammer.commons.nms.v1_21_4.NmsV1_21_4;
import net.minecraft.core.Vec3i;
import net.minecraft.network.protocol.game.ClientboundTrackedWaypointPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.waypoints.Waypoint;
import net.minecraft.world.waypoints.WaypointStyleAsset;
import net.minecraft.world.waypoints.WaypointStyleAssets;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.entity.Player;

import java.util.Optional;
import java.util.UUID;

public class NmsV1_21_8 extends NmsV1_21_4 {
    @Override
    public ServerVersion version() {
        return ServerVersion.V1_21_8;
    }

    @Override
    public void verify() {
        super.verify();
        if (WaypointStyleAssets.DEFAULT == null) {
            throw new IllegalStateException("WaypointStyleAssets.DEFAULT unavailable");
        }
    }

    @Override
    public boolean isSupported() {
        return true;
    }

    private static ResourceKey<WaypointStyleAsset> resolveStyle(String raw) {
        if (raw == null || raw.isBlank()) return WaypointStyleAssets.DEFAULT;
        String candidate = raw.indexOf(':') >= 0 ? raw : ("minecraft:" + raw);
        ResourceLocation rl = ResourceLocation.tryParse(candidate);
        return rl == null ? WaypointStyleAssets.DEFAULT : ResourceKey.create(WaypointStyleAssets.ROOT_ID, rl);
    }

    @Override
    public void track(Player viewer, UUID id, int x, int y, int z, String style, int rgb, boolean update) {
        if (viewer == null || !viewer.isOnline() || id == null) return;
        Waypoint.Icon icon = new Waypoint.Icon();
        icon.style = resolveStyle(style);
        icon.color = Optional.of(rgb & 0xFFFFFF);
        Vec3i pos = new Vec3i(x, y, z);
        ClientboundTrackedWaypointPacket pkt = update
                ? ClientboundTrackedWaypointPacket.updateWaypointPosition(id, icon, pos)
                : ClientboundTrackedWaypointPacket.addWaypointPosition(id, icon, pos);
        ((CraftPlayer) viewer).getHandle().connection.send(pkt);
    }

    @Override
    public void untrack(Player viewer, UUID id) {
        if (viewer == null || !viewer.isOnline() || id == null) return;
        ((CraftPlayer) viewer).getHandle().connection.send(ClientboundTrackedWaypointPacket.removeWaypoint(id));
    }

    @Override
    public void closeDialog(Player viewer) {
        if (viewer == null || !viewer.isOnline()) return;
        ((CraftPlayer) viewer).getHandle().connection.send(
                net.minecraft.network.protocol.common.ClientboundClearDialogPacket.INSTANCE);
    }
}
