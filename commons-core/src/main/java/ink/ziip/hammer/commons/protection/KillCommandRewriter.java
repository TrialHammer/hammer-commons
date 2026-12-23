package ink.ziip.hammer.commons.protection;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Quote-, bracket-, and brace-aware {@code /kill} and {@code /execute ... run kill} selector filter
 * shared across custom vehicle and entity-rig plugins.
 */
public final class KillCommandRewriter {
    private KillCommandRewriter() {}

    /**
     * Returns {@code null} when the command directly targets a managed entity UUID (veto),
     * or returns the command with {@code tag=!<excludeTag>} injected into {@code @e}/{@code @n} selectors.
     */
    public static String filterOrVeto(String raw, String excludeTag, Predicate<UUID> managedUuid) {
        if (raw == null || raw.isBlank()) return raw;
        String exclude = "tag=!" + excludeTag;
        List<String> words = new ArrayList<>();
        int start = -1;
        int depth = 0;
        char quote = 0;
        for (int i = 0; i <= raw.length(); i++) {
            char ch = i == raw.length() ? ' ' : raw.charAt(i);
            if (quote != 0) {
                if (ch == '\\') i++;
                else if (ch == quote) quote = 0;
            } else if (Character.isWhitespace(ch) && depth == 0) {
                if (start >= 0) {
                    words.add(raw.substring(start, i));
                    start = -1;
                }
            } else {
                if (start < 0) start = i;
                if (ch == '"' || ch == '\'') quote = ch;
                else if (ch == '[' || ch == '{') depth++;
                else if (ch == ']' || ch == '}') depth--;
            }
        }
        if (words.isEmpty()) return raw;
        int kill = 0;
        while (isCommand(words.get(kill), "execute")) {
            do {
                kill++;
            } while (kill < words.size() && !words.get(kill).equalsIgnoreCase("run"));
            if (++kill >= words.size()) return raw;
        }
        if (!isCommand(words.get(kill), "kill")) return raw;
        if (managedUuid != null && kill + 1 < words.size()) {
            try {
                if (managedUuid.test(UUID.fromString(words.get(kill + 1)))) return null;
            } catch (IllegalArgumentException ignored) {
            }
        }
        if (managedUuid != null && kill > 0 && (kill + 1 == words.size() || words.get(kill + 1).startsWith("@s"))) {
            for (int i = 1; i < kill; i++) {
                if (words.get(i - 1).equalsIgnoreCase("as")) {
                    try {
                        if (managedUuid.test(UUID.fromString(words.get(i)))) return null;
                    } catch (IllegalArgumentException ignored) {
                    }
                }
            }
        }
        boolean changed = false;
        for (int i = 1; i < words.size(); i++) {
            String w = words.get(i);
            if (!w.matches("@[en](\\[.*\\])?")) continue;
            String inner = w.length() == 2 ? "" : w.substring(3, w.length() - 1).trim();
            if (inner.startsWith(exclude + ",") || inner.equals(exclude) || inner.endsWith("," + exclude) || inner.contains("," + exclude + ",")) {
                continue;
            }
            words.set(i, w.substring(0, 2) + "[" + exclude + (inner.isEmpty() ? "" : "," + inner) + "]");
            changed = true;
        }
        return changed ? String.join(" ", words) : raw;
    }

    private static boolean isCommand(String word, String name) {
        String token = word.startsWith("/") ? word.substring(1) : word;
        return token.equalsIgnoreCase(name) || token.equalsIgnoreCase("minecraft:" + name);
    }
}
