package ink.ziip.hammer.commons.dialog.widget;

import ink.ziip.hammer.commons.dialog.text.DialogTextLayout;
import io.papermc.paper.dialog.DialogResponseView;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.input.SingleOptionDialogInput.OptionEntry;
import io.papermc.paper.registry.data.dialog.input.TextDialogInput.MultilineOptions;
import net.kyori.adventure.text.Component;

import java.util.List;
import java.util.Objects;
import java.util.OptionalInt;

/**
 * Safe {@link DialogInput} builders and response extractors (surrogate-safe initial text clipping,
 * step-snapped integer sliders, and finite bounds validation).
 */
public final class DialogInputs {
    private DialogInputs() {}

    public static DialogInput text(
            String key, Component label, int width, String initial, int maxLength) {
        return text(key, label, width, initial, maxLength, true);
    }

    public static DialogInput text(
            String key, Component label, int width, String initial, int maxLength, boolean labelVisible) {
        int cap = Math.max(1, maxLength);
        return DialogInput.text(key, label)
                .width(width)
                .labelVisible(labelVisible)
                .maxLength(cap)
                .initial(DialogTextLayout.clip(initial, cap))
                .build();
    }

    public static DialogInput multiline(
            String key,
            Component label,
            int width,
            String initial,
            int maxLength,
            int maxLines,
            int height) {
        int cap = Math.max(1, maxLength);
        return DialogInput.text(key, label)
                .width(width)
                .labelVisible(true)
                .maxLength(cap)
                .initial(DialogTextLayout.clip(initial, cap))
                .multiline(MultilineOptions.create(Math.max(1, maxLines), Math.max(24, height)))
                .build();
    }

    public static DialogInput singleOption(
            String key, Component label, int width, List<OptionEntry> options) {
        return DialogInput.singleOption(key, label, options).width(width).build();
    }

    public static DialogInput bool(String key, Component label, boolean initial) {
        return DialogInput.bool(key, label).initial(initial).build();
    }

    public static DialogInput bool(
            String key, Component label, boolean initial, String onTrue, String onFalse) {
        return DialogInput.bool(key, label)
                .initial(initial)
                .onTrue(onTrue)
                .onFalse(onFalse)
                .build();
    }

    /** Integer range slider whose initial value is snapped to a valid {@code min + k * step} tick. */
    public static DialogInput intRange(
            String key, Component label, int width, int min, int max, int step, int current) {
        int safeStep = Math.max(1, step);
        int snapped = min + Math.round((float) (current - min) / safeStep) * safeStep;
        return DialogInput.numberRange(key, label, min, max)
                .width(width)
                .step((float) safeStep)
                .initial((float) Math.clamp(snapped, min, max))
                .build();
    }

    public static String readText(DialogResponseView view, String key) {
        return view == null ? "" : Objects.requireNonNullElse(view.getText(key), "");
    }

    public static OptionalInt readClampedInt(DialogResponseView view, String key, int min, int max) {
        if (view == null) return OptionalInt.empty();
        Float raw = view.getFloat(key);
        if (raw == null || !Float.isFinite(raw)) return OptionalInt.empty();
        return OptionalInt.of(Math.clamp(Math.round(raw), min, max));
    }
}
