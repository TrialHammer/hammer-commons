package ink.ziip.hammer.commons.dialog.widget;

import ink.ziip.hammer.commons.dialog.support.DialogCallbackRegistry;
import ink.ziip.hammer.commons.dialog.support.DialogSupport;
import ink.ziip.hammer.commons.dialog.text.DialogTextLayout;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.dialog.DialogResponseView;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntConsumer;

/**
 * Fluent sectioned Paper {@link Dialog} page builder supporting tabs, left-aligned padded text
 * sections, flowed clickable link rows, height locking, sliders, and zero-flicker page transitions.
 */
public final class DialogPageBuilder {
    public static final int DEFAULT_WIDTH = 340;
    public static final int DEFAULT_BUTTON_WIDTH = 150;

    private final DialogCallbackRegistry callbacks;
    private final Player viewer;
    private final Component title;
    private final BooleanSupplier usable;
    private final int width;
    private final int rowWidth;
    private final int buttonWidth;
    private final DialogTone.Palette palette;

    private final List<DialogBody> body = new ArrayList<>();
    private final List<DialogInput> inputs = new ArrayList<>();
    private final List<ActionButton> buttons = new ArrayList<>();
    private List<Component> rows = new ArrayList<>();
    private int flushedRows;
    private ActionButton exit;

    public DialogPageBuilder(
            DialogCallbackRegistry callbacks,
            Player viewer,
            Component title,
            BooleanSupplier usable) {
        this(callbacks, viewer, title, usable, DEFAULT_WIDTH, DEFAULT_BUTTON_WIDTH, DialogTone.Palette.DEFAULT);
    }

    public DialogPageBuilder(
            DialogCallbackRegistry callbacks,
            Player viewer,
            Component title,
            BooleanSupplier usable,
            int width,
            int buttonWidth,
            DialogTone.Palette palette) {
        this.callbacks = Objects.requireNonNull(callbacks, "callbacks");
        this.viewer = Objects.requireNonNull(viewer, "viewer");
        this.title = Objects.requireNonNull(title, "title");
        this.usable = usable != null ? usable : () -> true;
        this.width = Math.max(160, width);
        this.rowWidth = this.width - DialogTextLayout.WIDGET_INSET;
        this.buttonWidth = Math.max(80, buttonWidth);
        this.palette = palette != null ? palette : DialogTone.Palette.DEFAULT;
    }

    public int width() { return width; }
    public int rowWidth() { return rowWidth; }
    public DialogTone.Palette palette() { return palette; }

    private boolean isViewerUsable(Player player) {
        return viewer.equals(player) && usable.getAsBoolean();
    }

    /** Underlined clickable text link that runs {@code action} or dismisses if no longer usable. */
    public Component link(String label, TextColor color, String tooltip, Runnable action) {
        return link(
                Component.text(label, color != null ? color : palette.normal()),
                tooltip == null ? null : Component.text(tooltip, palette.normal()),
                action);
    }

    public Component link(Component label, Component tooltip, Runnable action) {
        return DialogButtons.inlineLink(
                label, tooltip, callbacks.textFor(viewer, this::isViewerUsable, action));
    }

    /** Selectable pill option: bold {@code 【label】} when selected, clickable {@code [label]} otherwise. */
    public Component option(String label, boolean selected, String tooltip, Runnable action) {
        Component tip = tooltip == null ? null : Component.text(tooltip, palette.normal());
        return DialogButtons.optionPill(
                label,
                selected,
                palette.primary(),
                palette.normal(),
                tip,
                selected ? null : callbacks.textFor(viewer, this::isViewerUsable, action));
    }

    /** Centered tab bar at the top of a page. */
    public <V> DialogPageBuilder tabs(
            List<V> tabs, V current, Function<V, String> labelFn, Consumer<V> onSelect) {
        flush();
        List<Component> items = new ArrayList<>(tabs.size());
        for (V tab : tabs) {
            items.add(option(labelFn.apply(tab), Objects.equals(tab, current), null, () -> onSelect.accept(tab)));
        }
        List<Component> flowed = DialogTextLayout.flow(items, rowWidth, 2);
        flushedRows += flowed.size();
        body.add(DialogBody.plainMessage(joinLines(flowed), width));
        return this;
    }

    public DialogPageBuilder section(String heading) {
        return section(heading, null);
    }

    public DialogPageBuilder section(String heading, String details) {
        flush();
        Component tip = details == null ? null : Component.text(details, palette.normal());
        return paragraph(DialogButtons.sectionHeader(heading, palette.accent(), palette.hint(), tip));
    }

    public DialogPageBuilder gap() {
        flush();
        return this;
    }

    public DialogPageBuilder paragraph(Component content) {
        rows.addAll(DialogTextLayout.wrap(content, rowWidth));
        return this;
    }

    public DialogPageBuilder note(String content) {
        return paragraph(Component.text(content, palette.muted()));
    }

    public DialogPageBuilder line(List<Component> items) {
        rows.addAll(DialogTextLayout.flow(items, rowWidth, 2));
        return this;
    }

    public DialogPageBuilder line(Component... items) {
        return line(List.of(items));
    }

    public <V> DialogPageBuilder options(
            List<V> values, V current, Function<V, String> labelFn, Consumer<V> onPick) {
        List<Component> items = new ArrayList<>(values.size());
        for (V value : values) {
            items.add(option(labelFn.apply(value), Objects.equals(value, current), null, () -> onPick.accept(value)));
        }
        return line(items);
    }

    public DialogPageBuilder fill(int minRows) {
        while (rows.size() < minRows) {
            rows.add(DialogTextLayout.blank());
        }
        return this;
    }

    public DialogPageBuilder height(int targetRows) {
        int controls = inputs.size() + Math.ceilDiv(buttons.size(), 2);
        int used = flushedRows + body.size() + controls * 3;
        return fill(targetRows - used);
    }

    public DialogPageBuilder input(DialogInput input) {
        inputs.add(input);
        return this;
    }

    public DialogPageBuilder button(Component label, Consumer<DialogResponseView> click) {
        buttons.add(actionButton(label, click));
        return this;
    }

    public DialogPageBuilder slider(
            String id,
            Component label,
            int min,
            int max,
            int step,
            int current,
            Component submitLabel,
            IntConsumer apply) {
        input(DialogInputs.intRange(id, label, Math.min(240, rowWidth), min, max, step, current));
        return button(submitLabel, view -> {
            OptionalInt parsed = DialogInputs.readClampedInt(view, id, min, max);
            if (parsed.isEmpty()) {
                DialogSupport.closeDialogNow(viewer);
            } else {
                apply.accept(parsed.getAsInt());
            }
        });
    }

    public DialogPageBuilder back(Component label, Runnable action) {
        exit = actionButton(label, ignored -> action.run());
        return this;
    }

    public DialogPageBuilder close(Component label) {
        exit = DialogButtons.close(label, buttonWidth, callbacks.options());
        return this;
    }

    private ActionButton actionButton(Component label, Consumer<DialogResponseView> click) {
        return DialogButtons.action(
                label,
                null,
                buttonWidth,
                callbacks.buttonFor(viewer, this::isViewerUsable, click));
    }

    private void flush() {
        if (rows.isEmpty()) return;
        List<Component> padded = rows.stream().map(r -> DialogTextLayout.pad(r, rowWidth)).toList();
        flushedRows += rows.size();
        body.add(DialogBody.plainMessage(joinLines(padded), width));
        rows = new ArrayList<>();
    }

    private static Component joinLines(List<Component> lines) {
        var out = Component.text();
        for (int i = 0; i < lines.size(); i++) {
            if (i > 0) out.appendNewline();
            out.append(lines.get(i));
        }
        return out.asComponent();
    }

    public Dialog build() {
        flush();
        if (exit == null) {
            throw new IllegalStateException("Expected a close or back button on DialogPageBuilder");
        }
        int cols = buttons.isEmpty() ? 1 : Math.min(2, buttons.size());
        return DialogFactory.create(title, body, inputs, buttons, exit, true, true, false, cols);
    }

    /** Shows or hot-swaps the dialog on the viewer. */
    public void show() {
        viewer.showDialog(build());
    }
}
