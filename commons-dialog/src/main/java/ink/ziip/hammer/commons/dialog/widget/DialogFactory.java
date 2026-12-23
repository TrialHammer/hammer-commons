package ink.ziip.hammer.commons.dialog.widget;

import ink.ziip.hammer.commons.dialog.text.DialogTextLayout;
import io.papermc.paper.dialog.Dialog;
import io.papermc.paper.registry.data.dialog.ActionButton;
import io.papermc.paper.registry.data.dialog.DialogBase;
import io.papermc.paper.registry.data.dialog.body.DialogBody;
import io.papermc.paper.registry.data.dialog.input.DialogInput;
import io.papermc.paper.registry.data.dialog.type.DialogType;
import net.kyori.adventure.text.Component;
import org.bukkit.inventory.ItemStack;

import java.util.List;

/**
 * Concise {@link Dialog} and {@link DialogBody} factory unifying notice vs. multi-action assembly
 * and left-aligned / item-card body blocks.
 */
public final class DialogFactory {
    private DialogFactory() {}

    public static Dialog create(
            Component title,
            List<DialogBody> body,
            List<DialogInput> inputs,
            List<ActionButton> buttons,
            ActionButton exit,
            boolean keepOpen,
            boolean canCloseWithEscape,
            boolean pause,
            int columns) {
        List<DialogBody> safeBody = body == null ? List.of() : body;
        List<DialogInput> safeInputs = inputs == null ? List.of() : inputs;
        List<ActionButton> safeButtons = buttons == null ? List.of() : buttons;
        DialogBase base = DialogBase.builder(title)
                .body(safeBody)
                .inputs(safeInputs)
                .canCloseWithEscape(canCloseWithEscape)
                .pause(pause)
                .afterAction(keepOpen
                        ? DialogBase.DialogAfterAction.NONE
                        : DialogBase.DialogAfterAction.CLOSE)
                .build();
        DialogType type = safeButtons.isEmpty()
                ? DialogType.notice(exit)
                : DialogType.multiAction(safeButtons, exit, Math.max(1, columns));
        return Dialog.create(factory -> factory.empty().base(base).type(type));
    }

    public static DialogBody plainMessage(Component text, int width) {
        return DialogBody.plainMessage(text, width);
    }

    public static DialogBody leftAlignedMessage(Component text, int width, boolean useShiftFont) {
        return DialogBody.plainMessage(DialogTextLayout.leftAligned(text, width, useShiftFont), width);
    }

    public static DialogBody itemCard(
            ItemStack item, Component label, int dialogWidth, int iconWidth, int iconHeight) {
        int textWidth = Math.max(60, dialogWidth - iconWidth - 2);
        return DialogBody.item(
                item,
                DialogBody.plainMessage(label.hoverEvent(item.asHoverEvent()), textWidth),
                false,
                true,
                iconWidth,
                iconHeight);
    }
}
