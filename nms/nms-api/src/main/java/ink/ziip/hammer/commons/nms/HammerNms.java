package ink.ziip.hammer.commons.nms;

/** Root multi-version NMS facade shared by workspace plugins. */
public interface HammerNms {
    ServerVersion version();

    EntityBridge entities();

    LeashBridge leashes();

    WaypointBridge waypoints();

    ChunkBridge chunks();

    void verify();
}
