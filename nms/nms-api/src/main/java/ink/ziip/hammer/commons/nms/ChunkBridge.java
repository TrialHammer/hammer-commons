package ink.ziip.hammer.commons.nms;

import org.bukkit.Chunk;
import org.bukkit.entity.Player;

/** Single-player real chunk packet sender preserving Paper anti-xray. */
public interface ChunkBridge {
    void sendRealChunk(Player viewer, Chunk chunk);
}
