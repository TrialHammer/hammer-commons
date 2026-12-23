package ink.ziip.hammer.commons.protection;

import java.util.Locale;

/** Pure command-line analyzer detecting broad {@code /kill @e} invocations that could destroy rig entities. */
public final class KillSelectorInspector {
    private KillSelectorInspector() {}

    public static boolean isBroadEntityKillCommand(String rawCommandLine) {
        if (rawCommandLine == null || rawCommandLine.isBlank()) {
            return false;
        }
        String trimmed = rawCommandLine.strip();
        if (trimmed.startsWith("/")) {
            trimmed = trimmed.substring(1).stripLeading();
        }
        String[] parts = trimmed.split("\\s+", 3);
        if (parts.length < 2) {
            return false;
        }
        String verb = parts[0].toLowerCase(Locale.ROOT);
        if (!verb.equals("kill") && !verb.equals("minecraft:kill")) {
            return false;
        }
        String selector = parts[1];
        return selector.startsWith("@e");
    }
}
