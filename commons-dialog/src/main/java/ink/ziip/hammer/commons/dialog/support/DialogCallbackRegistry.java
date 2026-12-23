package ink.ziip.hammer.commons.dialog.support;

import io.papermc.paper.dialog.DialogResponseView;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.event.ClickCallback;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;

import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;

/**
 * Folia-safe, leak-free button and inline text callback registry for Paper {@code Dialog}s.
 *
 * <p>Paper caches {@link ClickCallback} closures until their lifetime expires (typically 15–30 minutes).
 * Wrapping handlers in weak {@link AtomicReference} cells allows {@link #close()} on plugin disable,
 * reload, or session end to immediately sever all references to domain/session objects while ensuring
 * stale clicks cleanly dismiss the open dialog via {@link DialogSupport#closeDialogNow(Player)}.</p>
 */
public final class DialogCallbackRegistry implements AutoCloseable {
    public static final ClickCallback.Options DEFAULT_OPTIONS =
            ClickCallback.Options.builder()
                    .uses(ClickCallback.UNLIMITED_USES)
                    .lifetime(Duration.ofMinutes(30))
                    .build();

    private final Plugin plugin;
    private final ClickCallback.Options options;
    private final Map<AtomicReference<BiConsumer<Player, DialogResponseView>>, Boolean> pending =
            new WeakHashMap<>();
    private boolean closed;

    public DialogCallbackRegistry(Plugin plugin) {
        this(plugin, DEFAULT_OPTIONS);
    }

    public DialogCallbackRegistry(Plugin plugin, ClickCallback.Options options) {
        this.plugin = plugin;
        this.options = Objects.requireNonNullElse(options, DEFAULT_OPTIONS);
    }

    public ClickCallback.Options options() {
        return options;
    }

    public synchronized boolean isClosed() {
        return closed;
    }

    /** Creates a {@link DialogAction} that delivers form input values on the clicking player's scheduler. */
    public DialogAction button(BiConsumer<Player, DialogResponseView> handler) {
        Objects.requireNonNull(handler, "handler");
        var ref = track(handler);
        return DialogAction.customClick((view, audience) -> dispatch(ref, audience, view), options);
    }

    /** Creates a viewer-bound {@link DialogAction} guarded by {@code usable} (closes dialog if false). */
    public DialogAction buttonFor(
            Player expectedViewer,
            Predicate<Player> usable,
            Consumer<DialogResponseView> handler) {
        Objects.requireNonNull(handler, "handler");
        return button((player, view) -> {
            if (expectedViewer != null && !player.equals(expectedViewer)) return;
            if (usable != null && !usable.test(player)) {
                DialogSupport.closeDialogNow(player);
                return;
            }
            handler.accept(view);
        });
    }

    /** Creates an inline text {@link ClickEvent} (does not submit dialog input fields). */
    public ClickEvent<?> text(Consumer<Player> handler) {
        Objects.requireNonNull(handler, "handler");
        var ref = track((player, ignored) -> handler.accept(player));
        return ClickEvent.callback(audience -> dispatch(ref, audience, null), options);
    }

    /** Creates a viewer-bound inline text {@link ClickEvent} guarded by {@code usable}. */
    public ClickEvent<?> textFor(Player expectedViewer, Predicate<Player> usable, Runnable handler) {
        Objects.requireNonNull(handler, "handler");
        return text(player -> {
            if (expectedViewer != null && !player.equals(expectedViewer)) return;
            if (usable != null && !usable.test(player)) {
                DialogSupport.closeDialogNow(player);
                return;
            }
            handler.run();
        });
    }

    private synchronized AtomicReference<BiConsumer<Player, DialogResponseView>> track(
            BiConsumer<Player, DialogResponseView> handler) {
        var ref = new AtomicReference<>(closed ? null : handler);
        if (!closed) {
            pending.put(ref, Boolean.TRUE);
        }
        return ref;
    }

    private void dispatch(
            AtomicReference<BiConsumer<Player, DialogResponseView>> ref,
            Audience audience,
            DialogResponseView view) {
        if (!(audience instanceof Player player)) return;
        if (ref.get() == null || (plugin != null && !plugin.isEnabled())) {
            DialogSupport.closeDialogNow(player);
            return;
        }
        if (plugin == null) {
            var fn = ref.get();
            if (fn != null) fn.accept(player, view);
            else DialogSupport.closeDialogNow(player);
            return;
        }
        player.getScheduler().run(
                plugin,
                task -> {
                    var fn = ref.get();
                    if (fn != null && plugin.isEnabled()) {
                        fn.accept(player, view);
                    } else {
                        DialogSupport.closeDialogNow(player);
                    }
                },
                null);
    }

    /** Severs all tracked callbacks so retained Adventure callback entries cannot leak plugin state. */
    @Override
    public synchronized void close() {
        closed = true;
        pending.keySet().forEach(ref -> ref.set(null));
        pending.clear();
    }
}
