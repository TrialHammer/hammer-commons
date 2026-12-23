package ink.ziip.hammer.commons.dialog.text;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.TranslatableComponent;
import net.kyori.adventure.text.format.Style;
import net.kyori.adventure.text.format.TextDecoration;

import java.util.ArrayList;
import java.util.List;

/**
 * Unified pixel-accurate typography, line wrapping, CJK Kinsoku punctuation handling, Nexo
 * {@code nexo:shift} spacing, and left-edge alignment for Paper dialogs across workspace plugins.
 */
public final class DialogTextLayout {
    public static final Key SHIFT_FONT = Key.key("nexo", "shift");
    /** FocusableTextWidget has 4px inner padding per side + 4px rounding headroom. */
    public static final int WIDGET_INSET = 12;

    private static final int[] ASCII = {
        4, 2, 4, 6, 6, 6, 6, 2, 4, 4, 4, 6, 2, 6, 2, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 2, 2, 5, 6, 5,
        6, 7, 6, 6, 6, 6, 6, 6, 6, 6, 4, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 6, 4, 6, 4,
        6, 6, 3, 6, 6, 6, 6, 6, 5, 6, 6, 2, 6, 5, 3, 6, 6, 6, 6, 6, 6, 6, 4, 6, 6, 6, 6, 6, 6, 4, 2,
        4, 7
    };

    private static final char[] POSITIVE_SHIFT = {
        '\uE112', '\uE113', '\uE114', '\uE115', '\uE116',
        '\uE117', '\uE118', '\uE119', '\uE120', '\uE121'
    };

    private static final char[] NEGATIVE_SHIFT = {
        '\uE101', '\uE102', '\uE103', '\uE104', '\uE105',
        '\uE106', '\uE107', '\uE108', '\uE109', '\uE110'
    };

    private static final String SMALL_CAPS = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘꞯʀꜱᴛᴜᴠᴡxʏᴢ";
    private static final String CLOSING_PUNCTUATION = "，。、；：！？）」』】》”";

    public record FitResult(Component content, boolean truncated) {}

    private record Glyph(int codePoint, Component object, Style style, float width) {
        boolean space() { return codePoint == ' '; }
    }

    private record Row(int start, int end, float width) {}

    private DialogTextLayout() {}

    /** Zero-width non-joiner preventing Minecraft from trimming trailing spaces on padded rows. */
    public static Component blank() {
        return Component.text("\u200c");
    }

    /** Emits an exact horizontal pixel advance (positive or negative) via Nexo's {@code nexo:shift} font. */
    public static Component shift(int pixels) {
        if (pixels == 0) return Component.empty();
        char[] table = pixels > 0 ? POSITIVE_SHIFT : NEGATIVE_SHIFT;
        int remaining = Math.abs(pixels);
        StringBuilder sb = new StringBuilder();
        for (int bit = table.length - 1; bit >= 0; bit--) {
            int step = 1 << bit;
            while (remaining >= step) {
                sb.append(table[bit]);
                remaining -= step;
            }
        }
        return Component.text(sb.toString()).font(SHIFT_FONT).decoration(TextDecoration.BOLD, false);
    }

    /** Measures the GUI pixel advance of a single Unicode code point in Minecraft's default font. */
    public static float glyphWidth(int cp, boolean bold) {
        if (cp == 0x200C || cp == '\n') return 0f;
        if (cp >= 32 && cp <= 126) return ASCII[cp - 32] + (bold ? 1 : 0);
        // Custom 8x8 Nexo PUA radar/badge glyphs (9px advance)
        if ((cp >= 0xF200 && cp <= 0xF23F) || (cp >= 0xF300 && cp <= 0xF348)) return 9f;
        var script = Character.UnicodeScript.of(cp);
        if (script == Character.UnicodeScript.HAN
                || script == Character.UnicodeScript.HANGUL
                || script == Character.UnicodeScript.HIRAGANA
                || script == Character.UnicodeScript.KATAKANA
                || (cp >= 0x3000 && cp <= 0x30FF)
                || (cp >= 0xFF01 && cp <= 0xFF5E)) {
            int advance = (cp >= 0xAC00 && cp <= 0xD7AF) ? 8 : 9;
            return advance + (bold ? 0.5f : 0f);
        }
        int advance = switch (cp) {
            case '·' -> 2;
            case 'ɪ' -> 4;
            case '…', '→', '↑', '↓', '←', '↗', '↘', '↙', '↖' -> 8;
            case '—', '▶', '◀', '★', '✎', '▸', '▲', '▼', '✔', '✖', '↺', '◎', '◈', '◆', '●', '◇', '○', '⊕', 0xFE0F -> 9;
            default -> (cp >= 0x2190 && cp <= 0x2BFF) || cp >= 0x1F000 ? 9 : 6;
        };
        return advance + (bold ? 1 : 0);
    }

    private static float shiftAdvance(int cp) {
        for (int i = 0; i < POSITIVE_SHIFT.length; i++) {
            if (cp == POSITIVE_SHIFT[i]) return 1 << i;
        }
        for (int i = 0; i < NEGATIVE_SHIFT.length; i++) {
            if (cp == NEGATIVE_SHIFT[i]) return -(1 << i);
        }
        return 0f;
    }

    private static void collect(Component c, Style parent, List<Glyph> glyphs) {
        if (c == null) return;
        Style style = c.style().merge(parent, Style.Merge.Strategy.IF_ABSENT_ON_TARGET);
        boolean bold = style.decoration(TextDecoration.BOLD) == TextDecoration.State.TRUE;
        boolean isShift = SHIFT_FONT.equals(style.font());
        if (c instanceof TextComponent t) {
            t.content().codePoints().forEach(cp -> {
                float w = isShift ? shiftAdvance(cp) : glyphWidth(cp, bold);
                glyphs.add(new Glyph(cp, null, style, w));
            });
        } else {
            glyphs.add(new Glyph(-1, c.children(List.of()), style, bold ? 9f : 8f));
        }
        for (Component child : c.children()) {
            collect(child, style, glyphs);
        }
    }

    private static boolean isLatinWordChar(int cp) {
        return cp > ' ' && cp < 0x2000;
    }

    private static List<Row> computeRows(List<Glyph> glyphs, int maxPixels, boolean kinsoku) {
        List<Row> rows = new ArrayList<>();
        int start = 0;
        while (start < glyphs.size()) {
            int end = start;
            int lastSpace = -1;
            float advance = 0f;
            float advanceBeforeSpace = 0f;
            while (end < glyphs.size()) {
                Glyph g = glyphs.get(end);
                if (g.codePoint == '\n' || (end > start && advance + g.width > maxPixels)) break;
                if (g.space()) {
                    lastSpace = end;
                    advanceBeforeSpace = advance;
                }
                advance += g.width;
                end++;
            }
            int next = end;
            if (end < glyphs.size()) {
                Glyph boundary = glyphs.get(end);
                if (boundary.codePoint == '\n' || boundary.space()) {
                    next++;
                } else if (lastSpace > start && (!kinsoku
                        || lastSpace == end - 1
                        || (isLatinWordChar(boundary.codePoint) && isLatinWordChar(glyphs.get(end - 1).codePoint)))) {
                    end = lastSpace;
                    advance = advanceBeforeSpace;
                    next = lastSpace + 1;
                } else if (kinsoku && end - start > 1 && CLOSING_PUNCTUATION.indexOf(boundary.codePoint) >= 0) {
                    end--;
                    advance -= glyphs.get(end).width;
                    next = end;
                }
            }
            rows.add(new Row(start, end, advance));
            start = next;
        }
        return rows;
    }

    private static void appendRow(TextComponent.Builder out, List<Glyph> glyphs, int start, int end) {
        for (int i = start; i < end; ) {
            Glyph g = glyphs.get(i++);
            if (g.object != null) {
                out.append(g.object.style(g.style));
                continue;
            }
            StringBuilder run = new StringBuilder().appendCodePoint(g.codePoint);
            while (i < end && glyphs.get(i).object == null && g.style.equals(glyphs.get(i).style)) {
                run.appendCodePoint(glyphs.get(i++).codePoint);
            }
            out.append(Component.text(run.toString(), g.style));
        }
    }

    /** Measures the single-line GUI pixel width of {@code component} (including shift-font advances). */
    public static float measureWidth(Component component) {
        List<Glyph> glyphs = new ArrayList<>();
        collect(component, Style.empty(), glyphs);
        float sum = 0f;
        for (Glyph g : glyphs) sum += g.width;
        return sum;
    }

    /** Wraps {@code component} into visual lines within {@code maxPixels}, honoring Latin words and CJK punctuation. */
    public static List<Component> wrap(Component component, int maxPixels) {
        List<Glyph> glyphs = new ArrayList<>();
        collect(component, Style.empty(), glyphs);
        List<Component> out = new ArrayList<>();
        for (Row row : computeRows(glyphs, maxPixels, true)) {
            if (row.start == row.end) {
                out.add(blank());
            } else {
                TextComponent.Builder b = Component.text();
                appendRow(b, glyphs, row.start, row.end);
                out.add(b.asComponent());
            }
        }
        return out;
    }

    /** Flows indivisible inline items (links, tabs, option pills) across lines separated by {@code spaceGap} spaces. */
    public static List<Component> flow(List<Component> items, int maxPixels, int spaceGap) {
        List<Component> rows = new ArrayList<>();
        if (items == null || items.isEmpty()) return rows;
        Component spacer = Component.text(" ".repeat(Math.max(0, spaceGap)));
        float gapWidth = measureWidth(spacer);
        TextComponent.Builder row = Component.text();
        float used = 0f;
        for (Component item : items) {
            float size = measureWidth(item);
            if (used > 0f && used + gapWidth + size > maxPixels) {
                rows.add(row.asComponent());
                row = Component.text();
                used = 0f;
            }
            if (used > 0f) {
                row.append(spacer);
                used += gapWidth;
            }
            row.append(item);
            used += size;
        }
        if (used > 0f) rows.add(row.asComponent());
        return rows;
    }

    /** Pads {@code component} with vanilla spaces + {@link #blank()} to reach {@code targetPixels} within ~2px. */
    public static Component pad(Component component, int targetPixels) {
        int missing = Math.round(targetPixels - measureWidth(component));
        if (missing < 2) return component;
        return Component.text()
                .append(component)
                .append(Component.text(" ".repeat((missing + 2) / 4)))
                .append(blank())
                .asComponent();
    }

    /** Fixed-width table cell: truncates overwide content with an ellipsis and pads to {@code targetPixels}. */
    public static Component cell(Component component, int targetPixels) {
        if (measureWidth(component) <= targetPixels) return pad(component, targetPixels);
        List<Glyph> glyphs = new ArrayList<>();
        collect(component, Style.empty(), glyphs);
        if (glyphs.isEmpty()) return pad(component, targetPixels);
        float used = glyphWidth('…', false);
        int end = 0;
        while (end < glyphs.size() && used + glyphs.get(end).width <= targetPixels) {
            used += glyphs.get(end++).width;
        }
        Style style = glyphs.getFirst().style();
        TextComponent.Builder b = Component.text();
        appendRow(b, glyphs, 0, end);
        return pad(b.append(Component.text("…", style)).asComponent(), targetPixels);
    }

    /** Wraps inside a two-space indent margin while preserving styles and click targets. */
    public static Component indented(Component text, int widgetWidth) {
        List<Glyph> glyphs = new ArrayList<>();
        collect(text, Style.empty(), glyphs);
        int textWidth = Math.max(32, widgetWidth - WIDGET_INSET - 8);
        TextComponent.Builder result = Component.text();
        boolean first = true;
        for (Row row : computeRows(glyphs, textWidth, false)) {
            if (!first) result.append(Component.newline());
            first = false;
            if (row.start < row.end) {
                result.append(Component.text("  "));
                appendRow(result, glyphs, row.start, row.end);
            }
        }
        return result.asComponent();
    }

    /** Forces a common left edge inside centered Minecraft dialogs by padding each wrapped line to usable width. */
    public static Component leftAligned(Component text, int widgetWidth, boolean useShiftFont) {
        int target = Math.max(40, widgetWidth - WIDGET_INSET);
        List<Glyph> glyphs = new ArrayList<>();
        collect(text, Style.empty(), glyphs);
        if (glyphs.isEmpty()) return text;
        TextComponent.Builder out = Component.text();
        boolean first = true;
        for (Row row : computeRows(glyphs, target, false)) {
            if (!first) out.append(Component.newline());
            first = false;
            appendRow(out, glyphs, row.start, row.end);
            if (glyphs.subList(row.start, row.end).stream().anyMatch(g -> g.object instanceof TranslatableComponent)) {
                continue;
            }
            int padding = Math.round(target - row.width);
            if (padding > 0) {
                out.append(useShiftFont
                        ? shift(padding)
                        : Component.text(" ".repeat((padding + 2) / 4)).append(blank()));
            }
        }
        return out.asComponent();
    }

    /** Renders an exact number of left-aligned rows, clipping overwide lines to 1 row so dialog height never jumps. */
    public static Component fixedLeftRows(
            List<Component> sourceRows, int exactRows, int widgetWidth, boolean useShiftFont) {
        int target = Math.max(40, widgetWidth - WIDGET_INSET);
        TextComponent.Builder out = Component.text();
        for (int i = 0; i < exactRows; i++) {
            if (i > 0) out.append(Component.newline());
            if (sourceRows == null || i >= sourceRows.size() || sourceRows.get(i) == null) {
                out.append(blank());
                continue;
            }
            List<Glyph> glyphs = new ArrayList<>();
            collect(sourceRows.get(i), Style.empty(), glyphs);
            int end = 0;
            float advance = 0f;
            while (end < glyphs.size()) {
                Glyph g = glyphs.get(end);
                if (g.codePoint == '\n') break;
                if (end > 0 && advance + g.width > target) break;
                advance += g.width;
                end++;
            }
            if (end == 0) {
                out.append(blank());
            } else {
                appendRow(out, glyphs, 0, end);
                int padding = Math.round(target - advance);
                if (padding > 0) {
                    out.append(useShiftFont
                            ? shift(padding)
                            : Component.text(" ".repeat((padding + 2) / 4)).append(blank()));
                }
            }
        }
        return out.asComponent();
    }

    /** Fits {@code text} to a strict row budget, appending {@code ellipsis} when truncated. */
    public static FitResult fit(
            Component text, int widgetWidth, int maxRows, boolean exactRows, Component ellipsis) {
        int target = Math.max(40, widgetWidth - WIDGET_INSET);
        List<Glyph> glyphs = new ArrayList<>();
        collect(text, Style.empty(), glyphs);
        List<Row> rows = computeRows(glyphs, target, false);
        List<Glyph> ending = new ArrayList<>();
        collect(ellipsis, Style.empty(), ending);
        double endingWidth = ending.stream().mapToDouble(Glyph::width).sum();
        boolean truncated = rows.size() > maxRows;
        if (!truncated && !exactRows) return new FitResult(text, false);

        TextComponent.Builder out = Component.text();
        for (int i = 0; i < maxRows; i++) {
            if (i > 0) out.append(Component.newline());
            if (i >= rows.size()) {
                out.append(blank());
                continue;
            }
            Row row = rows.get(i);
            int end = row.end;
            if (truncated && i == maxRows - 1) {
                float lineWidth = row.width;
                while (end > row.start && (lineWidth + endingWidth > target || glyphs.get(end - 1).space())) {
                    lineWidth -= glyphs.get(--end).width;
                }
            }
            if (end == row.start && !(truncated && i == maxRows - 1)) out.append(blank());
            else appendRow(out, glyphs, row.start, end);
        }
        if (truncated && ellipsis != null) out.append(ellipsis);
        return new FitResult(out.asComponent(), truncated);
    }

    /** Clips {@code label} to {@code maxChars} & {@code maxPixels} keeping styles/emoji whole, or falls back to {@code shortFallback}. */
    public static Component compactLabel(Component label, int maxChars, float maxPixels, String shortFallback) {
        List<Glyph> glyphs = new ArrayList<>();
        collect(label, Style.empty(), glyphs);
        float width = 0f;
        int end = 0;
        while (end < glyphs.size() && end < maxChars && width + glyphs.get(end).width <= maxPixels) {
            width += glyphs.get(end++).width;
        }
        if (end == glyphs.size()) return label;
        if (shortFallback != null) {
            return compactLabel(Component.text(shortFallback, label.style()), maxChars, maxPixels, null);
        }
        float ellipsis = glyphWidth('…', false);
        while (end > 0 && (end >= maxChars || width + ellipsis > maxPixels)) {
            width -= glyphs.get(--end).width;
        }
        TextComponent.Builder out = Component.text();
        appendRow(out, glyphs, 0, end);
        return out.append(Component.text("…", label.style())).asComponent();
    }

    /** UTF-16 surrogate-pair-safe truncation for Paper {@code DialogInput} initial text values. */
    public static String clip(String value, int maxLength) {
        if (value == null || value.isEmpty() || maxLength <= 0) return "";
        if (value.length() <= maxLength) return value;
        return value.substring(0, Character.isHighSurrogate(value.charAt(maxLength - 1)) ? maxLength - 1 : maxLength);
    }

    /** Single-line plain excerpt clipped by Unicode code points. */
    public static String excerpt(String plainText, int maxCodePoints, String ellipsis) {
        if (plainText == null) return "";
        String normalized = plainText.replaceAll("\\s+", " ").strip();
        if (normalized.codePointCount(0, normalized.length()) <= maxCodePoints) return normalized;
        return normalized.substring(0, normalized.offsetByCodePoints(0, maxCodePoints))
                + (ellipsis == null ? "…" : ellipsis);
    }

    /** Strips control characters, legacy {@code §}, and reserved Nexo shift-font PUA code points from user text. */
    public static String sanitizeLiteral(String text) {
        if (text == null) return "";
        StringBuilder out = new StringBuilder(text.length());
        text.replace("\r\n", "\n").replace('\r', '\n').codePoints()
                .filter(cp -> (cp == '\n' || cp == '\t' || !Character.isISOControl(cp))
                        && cp != '§'
                        && (cp < 0xE101 || cp > 0xE121))
                .forEach(cp -> out.appendCodePoint(cp == '\t' ? ' ' : cp));
        return out.toString();
    }

    /** Renders ASCII player/identifier names in Unicode small caps without requiring a custom font pack. */
    public static String smallCaps(String name) {
        String clean = sanitizeLiteral(name);
        if (!clean.matches("[.*]?[A-Za-z0-9_]{1,16}")) return clean;
        StringBuilder out = new StringBuilder(clean.length());
        for (int i = 0; i < clean.length(); i++) {
            char c = Character.toLowerCase(clean.charAt(i));
            out.append(c >= 'a' && c <= 'z' ? SMALL_CAPS.charAt(c - 'a') : c);
        }
        return out.toString();
    }
}
