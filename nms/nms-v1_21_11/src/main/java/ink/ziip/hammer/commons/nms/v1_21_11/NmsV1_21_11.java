package ink.ziip.hammer.commons.nms.v1_21_11;

import ink.ziip.hammer.commons.nms.ChunkBridge;
import ink.ziip.hammer.commons.nms.EntityBridge;
import ink.ziip.hammer.commons.nms.HammerNms;
import ink.ziip.hammer.commons.nms.LeashBridge;
import ink.ziip.hammer.commons.nms.ServerVersion;
import ink.ziip.hammer.commons.nms.WaypointBridge;
import io.netty.buffer.Unpooled;
import net.minecraft.core.Vec3i;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import net.minecraft.network.protocol.game.ClientboundBundlePacket;
import net.minecraft.network.protocol.game.ClientboundEntityPositionSyncPacket;
import net.minecraft.network.protocol.game.ClientboundLevelChunkWithLightPacket;
import net.minecraft.network.protocol.game.ClientboundRemoveEntitiesPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityDataPacket;
import net.minecraft.network.protocol.game.ClientboundSetEntityLinkPacket;
import net.minecraft.network.protocol.game.ClientboundTrackedWaypointPacket;
import net.minecraft.network.protocol.game.ClientboundUpdateAttributesPacket;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PositionMoveRotation;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.waypoints.Waypoint;
import net.minecraft.world.waypoints.WaypointStyleAsset;
import net.minecraft.world.waypoints.WaypointStyleAssets;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.craftbukkit.CraftChunk;
import org.bukkit.craftbukkit.CraftWorld;
import org.bukkit.craftbukkit.entity.CraftEntity;
import org.bukkit.craftbukkit.entity.CraftPlayer;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

public class NmsV1_21_11 implements HammerNms, EntityBridge, LeashBridge, WaypointBridge, ChunkBridge {
    @Override
    public ServerVersion version() {
        return ServerVersion.V1_21_11;
    }

    @Override
    public EntityBridge entities() {
        return this;
    }

    @Override
    public LeashBridge leashes() {
        return this;
    }

    @Override
    public WaypointBridge waypoints() {
        return this;
    }

    @Override
    public ChunkBridge chunks() {
        return this;
    }

    @Override
    public void verify() {
        if (WaypointStyleAssets.DEFAULT == null) {
            throw new IllegalStateException("WaypointStyleAssets.DEFAULT unavailable");
        }
    }

    protected EntityType<?> itemDisplayType() {
        return EntityType.ITEM_DISPLAY;
    }

    protected EntityType<?> pigType() {
        return EntityType.PIG;
    }

    @Override
    public int nextEntityId(World world) {
        return Entity.nextEntityId();
    }

    @Override
    public int nextEntityId(Player contextPlayer) {
        return Entity.nextEntityId();
    }

    private static final java.lang.reflect.Method FOLIA_DETACH;
    static {
        java.lang.reflect.Method m = null;
        try {
            m = Entity.class.getDeclaredMethod("detachPassengers");
            m.setAccessible(true);
        } catch (NoSuchMethodException ignored) {
        }
        FOLIA_DETACH = m;
    }

    @Override
    public void detachPassengers(org.bukkit.entity.Entity entity) {
        if (entity == null) return;
        Entity handle = ((CraftEntity) entity).getHandle();
        if (FOLIA_DETACH != null) {
            try {
                FOLIA_DETACH.invoke(handle);
                return;
            } catch (ReflectiveOperationException ignored) {
            }
        }
        handle.ejectPassengers();
    }

    @Override
    public void sendRemoveEntities(Player viewer, int... entityIds) {
        if (viewer == null || !viewer.isOnline() || entityIds == null || entityIds.length == 0) return;
        ((CraftPlayer) viewer).getHandle().connection.send(new ClientboundRemoveEntitiesPacket(entityIds));
    }

    @Override
    public void sendTeleport(Player viewer, int entityId, double x, double y, double z, float yaw, float pitch, boolean onGround) {
        if (viewer == null || !viewer.isOnline()) return;
        var pmr = new PositionMoveRotation(new Vec3(x, y, z), Vec3.ZERO, yaw, pitch);
        ((CraftPlayer) viewer).getHandle().connection.send(new ClientboundEntityPositionSyncPacket(entityId, pmr, onGround));
    }

    @Override
    public void closeDialog(Player viewer) {
        if (viewer == null || !viewer.isOnline()) return;
        ((CraftPlayer) viewer).getHandle().connection.send(
                net.minecraft.network.protocol.common.ClientboundClearDialogPacket.INSTANCE);
    }

    protected static ClientboundSetEntityLinkPacket linkPacket(int sourceId, int destId) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer(8));
        try {
            buf.writeInt(sourceId);
            buf.writeInt(destId);
            return ClientboundSetEntityLinkPacket.STREAM_CODEC.decode(buf);
        } finally {
            buf.release();
        }
    }

    protected static List<SynchedEntityData.DataValue<?>> hiddenLeashMobMeta() {
        return List.of(
                new SynchedEntityData.DataValue<>(0, EntityDataSerializers.BYTE, (byte) 0x20),
                new SynchedEntityData.DataValue<>(4, EntityDataSerializers.BOOLEAN, true),
                new SynchedEntityData.DataValue<>(5, EntityDataSerializers.BOOLEAN, true)
        );
    }

    protected static ClientboundUpdateAttributesPacket tinyScalePacket(int entityId) {
        AttributeInstance inst = new AttributeInstance(Attributes.SCALE, ignored -> {});
        inst.setBaseValue(0.0625);
        return new ClientboundUpdateAttributesPacket(entityId, List.of(inst));
    }

    @Override
    public int[] spawnPair(Player viewer, double postX, double postY, double postZ, double endX, double endY, double endZ) {
        int knot = nextEntityId(viewer);
        int hull = nextEntityId(viewer);
        int[] ids = {knot, hull};
        if (viewer == null || !viewer.isOnline()) return ids;
        List<Packet<? super ClientGamePacketListener>> bundle = List.of(
                new ClientboundAddEntityPacket(knot, UUID.randomUUID(), postX, postY, postZ, 0f, 0f, itemDisplayType(), 0, Vec3.ZERO, 0.0),
                new ClientboundAddEntityPacket(hull, UUID.randomUUID(), endX, endY, endZ, 0f, 0f, pigType(), 0, Vec3.ZERO, 0.0),
                new ClientboundSetEntityDataPacket(hull, hiddenLeashMobMeta()),
                tinyScalePacket(hull),
                linkPacket(hull, knot)
        );
        ((CraftPlayer) viewer).getHandle().connection.send(new ClientboundBundlePacket(bundle));
        return ids;
    }

    @Override
    public void movePairEnd(Player viewer, int[] pairIds, double endX, double endY, double endZ) {
        if (pairIds == null || pairIds.length < 2) return;
        sendTeleport(viewer, pairIds[1], endX, endY, endZ, 0f, 0f, false);
    }

    @Override
    public void destroy(Player viewer, int... entityIds) {
        sendRemoveEntities(viewer, entityIds);
    }

    @Override
    public Runnable spawnSegmentedCable(
            Collection<? extends Player> viewers,
            double ax, double ay, double az,
            double bx, double by, double bz,
            int segments) {
        if (viewers == null || viewers.isEmpty() || segments <= 0) {
            return () -> {};
        }
        Player first = viewers.iterator().next();
        int[] holderIds = new int[segments + 1];
        int[] leasheeIds = new int[segments];
        int[] allIds = new int[segments * 2 + 1];
        for (int i = 0; i <= segments; i++) {
            holderIds[i] = nextEntityId(first);
            allIds[i] = holderIds[i];
        }
        for (int i = 0; i < segments; i++) {
            leasheeIds[i] = nextEntityId(first);
            allIds[segments + 1 + i] = leasheeIds[i];
        }

        List<Packet<? super ClientGamePacketListener>> packets = new ArrayList<>(segments * 5 + 1);
        var meta = hiddenLeashMobMeta();
        double[] px = new double[segments + 1];
        double[] py = new double[segments + 1];
        double[] pz = new double[segments + 1];
        for (int i = 0; i <= segments; i++) {
            double t = (double) i / segments;
            px[i] = ax + (bx - ax) * t;
            py[i] = ay + (by - ay) * t;
            pz[i] = az + (bz - az) * t;
            packets.add(new ClientboundAddEntityPacket(
                    holderIds[i], UUID.randomUUID(), px[i], py[i], pz[i], 0f, 0f, itemDisplayType(), 0, Vec3.ZERO, 0.0));
        }
        for (int i = 0; i < segments; i++) {
            packets.add(new ClientboundAddEntityPacket(
                    leasheeIds[i], UUID.randomUUID(), px[i], py[i], pz[i], 0f, 0f, pigType(), 0, Vec3.ZERO, 0.0));
            packets.add(new ClientboundSetEntityDataPacket(leasheeIds[i], meta));
            packets.add(tinyScalePacket(leasheeIds[i]));
            packets.add(linkPacket(leasheeIds[i], holderIds[i + 1]));
        }

        ClientboundBundlePacket bundle = new ClientboundBundlePacket(packets);
        Set<UUID> viewerIds = new HashSet<>();
        for (Player v : viewers) {
            if (v != null && v.isOnline()) {
                viewerIds.add(v.getUniqueId());
                ((CraftPlayer) v).getHandle().connection.send(bundle);
            }
        }
        return () -> {
            if (viewerIds.isEmpty()) return;
            ClientboundRemoveEntitiesPacket destroy = new ClientboundRemoveEntitiesPacket(allIds);
            for (UUID uid : viewerIds) {
                Player v = Bukkit.getPlayer(uid);
                if (v != null && v.isOnline()) {
                    ((CraftPlayer) v).getHandle().connection.send(destroy);
                }
            }
            viewerIds.clear();
        };
    }

    @Override
    public boolean isSupported() {
        return true;
    }

    private static ResourceKey<WaypointStyleAsset> resolveStyle(String raw) {
        if (raw == null || raw.isBlank()) return WaypointStyleAssets.DEFAULT;
        String candidate = raw.indexOf(':') >= 0 ? raw : ("minecraft:" + raw);
        Identifier id = Identifier.tryParse(candidate);
        return id == null ? WaypointStyleAssets.DEFAULT : ResourceKey.create(WaypointStyleAssets.ROOT_ID, id);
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
    public void sendRealChunk(Player viewer, Chunk chunk) {
        if (viewer == null || !viewer.isOnline() || chunk == null) return;
        ServerPlayer sp = ((CraftPlayer) viewer).getHandle();
        ServerLevel level = ((CraftWorld) chunk.getWorld()).getHandle();
        var access = ((CraftChunk) chunk).getHandle(ChunkStatus.FULL);
        if (!(access instanceof LevelChunk levelChunk)) return;
        boolean shouldModify = level.chunkPacketBlockController != null
                && level.chunkPacketBlockController.shouldModify(sp, levelChunk);
        sp.connection.send(new ClientboundLevelChunkWithLightPacket(
                levelChunk, level.getLightEngine(), null, null, shouldModify));
    }
}
