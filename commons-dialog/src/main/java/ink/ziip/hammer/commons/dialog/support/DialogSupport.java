package ink.ziip.hammer.commons.dialog.support;

import ink.ziip.hammer.commons.nms.common.HammerNmsLoader;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

/**
 * Version- and Folia-safe Paper Dialog runtime capability detection and dismissal helpers.
 *
 * <p>This class deliberately avoids compile-time field/signature references to
 * {@code io.papermc.paper.dialog.*} so callers on Paper {@code 1.21.4}–{@code 1.21.6} can safely probe
 * {@link #isSupported()} without triggering {@link NoClassDefFoundError}.</p>
 */
public final class DialogSupport {
    private DialogSupport() {}

    /** Returns {@code true} when Paper's native Dialog API (1.21.7+) is present on this runtime. */
    public static boolean isSupported() {
        return isSupported(DialogSupport.class.getClassLoader());
    }

    /** Returns {@code true} when Paper's native Dialog API (1.21.7+) is resolvable from {@code loader}. */
    public static boolean isSupported(ClassLoader loader) {
        try {
            ClassLoader cl = loader != null ? loader : DialogSupport.class.getClassLoader();
            Class.forName("io.papermc.paper.dialog.Dialog", false, cl);
            Class.forName("io.papermc.paper.registry.data.dialog.action.DialogActionCallback", false, cl);
            return true;
        } catch (ClassNotFoundException | LinkageError absent) {
            return false;
        }
    }

    /**
     * Immediately closes any open dialog for {@code player} on the caller thread.
     *
     * <p>Uses {@code HammerNms} ({@code ClientboundClearDialogPacket.INSTANCE}) first so Paper 1.21.7
     * (which lacked {@code Player#closeDialog()}) and Paper 1.21.8 (where {@code Audience#closeDialog()}
     * was an unimplemented default method) actually dismiss {@code afterAction(NONE)} dialogs, falling
     * back to {@code player.closeDialog()} in headless tests or future runtimes.</p>
     */
    public static void closeDialogNow(Player player) {
        if (player == null) return;
        try {
            HammerNmsLoader.get().entities().closeDialog(player);
            return;
        } catch (Throwable ignored) {
            // Headless unit test or non-CraftBukkit runtime: fall back to Adventure/Paper API.
        }
        try {
            player.closeDialog();
        } catch (Throwable ignored) {
        }
    }

    /** Folia region-safe dialog dismissal: dispatches on the player's owning scheduler when needed. */
    public static void closeDialog(Plugin plugin, Player player) {
        if (player == null) return;
        runOnPlayer(plugin, player, () -> closeDialogNow(player));
    }

    /** Runs {@code action} on {@code player}'s owning Folia entity thread (or inline if already owned / headless). */
    public static void runOnPlayer(Plugin plugin, Player player, Runnable action) {
        if (player == null || action == null) return;
        boolean headlessOrOwned;
        try {
            headlessOrOwned = Bukkit.getServer() == null || Bukkit.isOwnedByCurrentRegion(player);
        } catch (LinkageError legacyServer) {
            headlessOrOwned = Bukkit.isPrimaryThread();
        } catch (RuntimeException probeFailed) {
            headlessOrOwned = false;
        }
        if (headlessOrOwned) {
            action.run();
            return;
        }
        if (plugin != null && plugin.isEnabled()) {
            player.getScheduler().run(plugin, task -> action.run(), null);
        }
    }
}
