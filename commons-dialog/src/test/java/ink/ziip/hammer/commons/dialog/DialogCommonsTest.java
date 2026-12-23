package ink.ziip.hammer.commons.dialog;

import ink.ziip.hammer.commons.dialog.support.DialogCallbackRegistry;
import ink.ziip.hammer.commons.dialog.support.DialogSupport;
import ink.ziip.hammer.commons.dialog.text.DialogTextLayout;
import ink.ziip.hammer.commons.dialog.widget.DialogButtons;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DialogCommonsTest {
    private static final PlainTextComponentSerializer PLAIN = PlainTextComponentSerializer.plainText();

    @Test
    void detectsPaperDialogApiOn264Classpath() {
        assertTrue(DialogSupport.isSupported());
    }

    @Test
    void shiftPositiveAndNegativeAdvancesRoundTripExactPixels() {
        assertEquals(0f, DialogTextLayout.measureWidth(DialogTextLayout.shift(0)), 1e-6f);
        assertEquals(37f, DialogTextLayout.measureWidth(DialogTextLayout.shift(37)), 1e-6f);
        assertEquals(-9f, DialogTextLayout.measureWidth(DialogTextLayout.shift(-9)), 1e-6f);
        Component layered = Component.text("\uF225")
                .append(DialogTextLayout.shift(-9))
                .append(Component.text("\uF214"));
        assertEquals(9f, DialogTextLayout.measureWidth(layered), 1e-6f);
    }

    @Test
    void leftAlignedAndFixedRowsMaintainWidthAndRowCount() {
        Component aligned = DialogTextLayout.leftAligned(Component.text("北门站点"), 360, true);
        assertEquals(360 - DialogTextLayout.WIDGET_INSET, DialogTextLayout.measureWidth(aligned), 1.5f);

        Component rows = DialogTextLayout.fixedLeftRows(List.of(Component.text("单行")), 5, 360, true);
        assertEquals(4, PLAIN.serialize(rows).chars().filter(c -> c == '\n').count());

        Component clipped = DialogTextLayout.fixedLeftRows(List.of(Component.text("超".repeat(80))), 1, 360, true);
        assertTrue(DialogTextLayout.measureWidth(clipped) <= 360 - DialogTextLayout.WIDGET_INSET + 1.5f);
    }

    @Test
    void wrapHonorsKinsokuClosingPunctuationAndFlowKeepsLinksWhole() {
        // 4 CJK chars = 36px; adding '。' at width 36 should pull the 4th char onto the next line with '。'
        List<Component> wrapped = DialogTextLayout.wrap(Component.text("甲乙丙丁。"), 36);
        assertEquals(2, wrapped.size());
        assertFalse(PLAIN.serialize(wrapped.get(1)).startsWith("。"));

        List<Component> flowed = DialogTextLayout.flow(
                List.of(Component.text("[第一项]"), Component.text("[第二项]"), Component.text("[第三项]")),
                100,
                2);
        assertEquals(2, flowed.size());
    }

    @Test
    void fitCompactLabelSurrogateClipAndSmallCapsWork() {
        var fit = DialogTextLayout.fit(
                Component.text("第一行\n第二行\n第三行"),
                200,
                2,
                true,
                Component.text("…", NamedTextColor.GRAY));
        assertTrue(fit.truncated());
        assertTrue(PLAIN.serialize(fit.content()).endsWith("…"));

        Component shortFallback = DialogTextLayout.compactLabel(
                Component.text("Tower #251"), 8, 65f, "#251");
        assertEquals("#251", PLAIN.serialize(shortFallback));

        // High+low surrogate pair for 🌲 (U+1F332) at index 1..2: clipping to length 2 must not split surrogate!
        String withEmoji = "A🌲B";
        assertEquals("A", DialogTextLayout.clip(withEmoji, 2));
        assertEquals("A🌲", DialogTextLayout.clip(withEmoji, 3));

        assertEquals("ʜᴇʀᴍᴇꜱ_1", DialogTextLayout.smallCaps("Hermes_1"));
        assertEquals("a你好", DialogTextLayout.sanitizeLiteral("§a你\uE112好"));
    }

    @Test
    void callbackRegistryClosesAndColumnWidthComputesCleanly() {
        assertEquals(169, DialogButtons.columnWidth(340, 2, 2));
        AtomicInteger counter = new AtomicInteger();
        DialogCallbackRegistry registry = new DialogCallbackRegistry(null);
        assertFalse(registry.isClosed());
        registry.text(p -> counter.incrementAndGet());
        registry.close();
        assertTrue(registry.isClosed());
    }
}
