package ink.ziip.hammer.commons.dialog.widget;

import ink.ziip.hammer.commons.dialog.support.DialogCallbackRegistry;
import ink.ziip.hammer.commons.dialog.support.DialogSupport;
import ink.ziip.hammer.commons.dialog.text.DialogTextLayout;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.action.DialogAction;
import io.papermc.paper.registry.data.dialog.action.DialogActionCallback;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickCallback;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.entity.Player;

import java.util.function.IntFunction;

/**
 * Reusable high-contrast {@link ActionButton}, inline clickable link, pill, section header,
 * divider, and pagination builders for Paper dialogs.
 */
public final class DialogButtons {
    private DialogButtons() {}

    /** Computes per-column button width so {@code columns} buttons align with a {@code dialogWidth} body. */
    public static int columnWidth(int dialogWidth, int columns, int gapPixels) {
        int cols = Math.max(1, columns);
        return Math.max(60, (dialogWidth - (cols - 1) * Math.max(0, gapPixels)) / cols);
    }

    public static ActionButton action(Component label, Component tooltip, int width, DialogAction action) {
        ActionButton.Builder builder = ActionButton.builder(label).width(width).action(action);
        if (tooltip != null) {
            builder.tooltip(tooltip);
        }
        return builder.build();
    }

    public static ActionButton custom(
            Component label,
            Component tooltip,
            int width,
            ClickCallback.Options options,
            DialogActionCallback callback) {
        ClickCallback.Options opts = options != null ? options : DialogCallbackRegistry.DEFAULT_OPTIONS;
        return action(label, tooltip, width, DialogAction.customClick(callback, opts));
    }

    /**
     * Stateless, plugin-unload-safe close button that works across Paper 1.21.7 ~ 26.4.1+
     * (including 1.21.7/1.21.8 via {@link DialogSupport#closeDialogNow(Player)}).
     */
    public static ActionButton close(Component label, int width) {
        return close(label, width, DialogCallbackRegistry.DEFAULT_OPTIONS);
    }

    public static ActionButton close(Component label, int width, ClickCallback.Options options) {
        return custom(
                label,
                null,
                width,
                options,
                (view, audience) -> {
                    if (audience instanceof Player player) {
                        DialogSupport.closeDialogNow(player);
                    }
                });
    }

    /** Underlined clickable inline text component with optional hover tooltip. */
    public static Component inlineLink(Component label, Component tooltip, ClickEvent<?> clickEvent) {
        Component link = label.decorate(TextDecoration.UNDERLINED).clickEvent(clickEvent);
        return tooltip == null ? link : link.hoverEvent(HoverEvent.showText(tooltip));
    }

    /** Selectable tab or filter pill: highlighted bold {@code 【label】} when active, clickable {@code [label]} otherwise. */
    public static Component optionPill(
            String label,
            boolean selected,
            TextColor activeColor,
            TextColor inactiveColor,
            Component tooltip,
            ClickEvent<?> clickEvent) {
        if (selected) {
            Component current = Component.text("【" + label + "】", activeColor, TextDecoration.BOLD);
            return tooltip == null ? current : current.hoverEvent(HoverEvent.showText(tooltip));
        }
        return inlineLink(Component.text("[" + label + "]", inactiveColor), tooltip, clickEvent);
    }

    /** Inline prev / counter / next pagination component. */
    public static Component pager(
            int page,
            int totalPages,
            String prevLabel,
            String nextLabel,
            String counterText,
            TextColor mutedColor,
            IntFunction<Component> activeLinkFactory) {
        int safeTotal = Math.max(1, totalPages);
        int safePage = Math.clamp(page, 0, safeTotal - 1);
        return Component.text()
                .append(safePage > 0 ? activeLinkFactory.apply(safePage - 1) : Component.text(prevLabel, mutedColor))
                .append(Component.text(counterText, mutedColor))
                .append(safePage + 1 < safeTotal ? activeLinkFactory.apply(safePage + 1) : Component.text(nextLabel, mutedColor))
                .asComponent();
    }

    /** Strikethrough horizontal rule sized to {@code widgetWidth}. */
    public static Component dividerRule(int widgetWidth, TextColor color) {
        int spaces = Math.max(8, (widgetWidth - DialogTextLayout.WIDGET_INSET - 8) / 4);
        return Component.text(" ".repeat(spaces), color).decoration(TextDecoration.STRIKETHROUGH, true);
    }

    /** Titled section header {@code ▌ heading} with optional hover {@code (?)} details badge. */
    public static Component sectionHeader(
            String heading, TextColor accentColor, TextColor hintColor, Component detailsHover) {
        Component line = Component.text("▌ " + heading, accentColor, TextDecoration.BOLD);
        if (detailsHover == null) return line;
        return Component.text()
                .append(line)
                .append(Component.text(" (?)", hintColor))
                .hoverEvent(HoverEvent.showText(detailsHover))
                .asComponent();
    }

    /** Clean key-value summary row {@code   key: value}. */
    public static Component kvRow(String key, Component value, TextColor keyColor) {
        return Component.text()
                .append(Component.text("  " + key + "  ", keyColor))
                .append(value)
                .asComponent();
    }
}
