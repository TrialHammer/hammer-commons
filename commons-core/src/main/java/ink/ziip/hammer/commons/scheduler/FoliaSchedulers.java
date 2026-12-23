package ink.ziip.hammer.commons.scheduler;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;

import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/** Unified Folia and Paper region/entity/global/async scheduler utilities. */
public final class FoliaSchedulers {
    private FoliaSchedulers() {}

    public static ScheduledTask runAtEntity(Plugin plugin, Entity entity, Runnable action) {
        return entity.getScheduler().run(plugin, ignored -> action.run(), null);
    }

    public static ScheduledTask runAtEntityFixedRate(
            Plugin plugin, Entity entity, long initialDelayTicks, long periodTicks, Consumer<ScheduledTask> action) {
        return entity.getScheduler().runAtFixedRate(
                plugin, action, null, Math.max(1L, initialDelayTicks), Math.max(1L, periodTicks));
    }

    public static ScheduledTask runAtLocation(Plugin plugin, Location location, Runnable action) {
        return Bukkit.getRegionScheduler().run(plugin, location, ignored -> action.run());
    }

    public static ScheduledTask runAtLocationDelayed(
            Plugin plugin, Location location, long delayTicks, Runnable action) {
        return Bukkit.getRegionScheduler().runDelayed(
                plugin, location, ignored -> action.run(), Math.max(1L, delayTicks));
    }

    public static ScheduledTask runGlobal(Plugin plugin, Runnable action) {
        return Bukkit.getGlobalRegionScheduler().run(plugin, ignored -> action.run());
    }

    public static ScheduledTask runGlobalDelayed(Plugin plugin, long delayTicks, Runnable action) {
        return Bukkit.getGlobalRegionScheduler().runDelayed(
                plugin, ignored -> action.run(), Math.max(1L, delayTicks));
    }

    public static ScheduledTask runAsync(Plugin plugin, Runnable action) {
        return Bukkit.getAsyncScheduler().runNow(plugin, ignored -> action.run());
    }

    public static ScheduledTask runAsyncFixedRate(
            Plugin plugin, long initialDelayMs, long periodMs, Runnable action) {
        return Bukkit.getAsyncScheduler().runAtFixedRate(
                plugin, ignored -> action.run(), Math.max(1L, initialDelayMs), Math.max(1L, periodMs), TimeUnit.MILLISECONDS);
    }
}
