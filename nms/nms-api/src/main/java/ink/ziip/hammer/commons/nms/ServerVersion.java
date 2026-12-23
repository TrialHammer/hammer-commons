package ink.ziip.hammer.commons.nms;

import org.bukkit.Bukkit;

/** Supported Mojang-mapped Paper/Folia ABI tiers from 1.21.4 through 26.4.1+. */
public enum ServerVersion {
    V1_21_4("v1_21_4", "1.21.4-1.21.5"),
    V1_21_8("v1_21_8", "1.21.6-1.21.10"),
    V1_21_11("v1_21_11", "1.21.11-26.1.x"),
    V26_3("v26_3", "26.2-26.3.x"),
    V26_4("v26_4", "26.4+");

    private final String packageSuffix;
    private final String rangeLabel;

    ServerVersion(String packageSuffix, String rangeLabel) {
        this.packageSuffix = packageSuffix;
        this.rangeLabel = rangeLabel;
    }

    public String packageSuffix() {
        return packageSuffix;
    }

    public String rangeLabel() {
        return rangeLabel;
    }

    @SuppressWarnings("deprecation")
    public static ServerVersion detect() {
        int dataVersion = -1;
        try {
            dataVersion = Bukkit.getUnsafe().getDataVersion();
        } catch (Throwable ignored) {
        }
        String mcVersion;
        try {
            mcVersion = Bukkit.getMinecraftVersion();
        } catch (Throwable ignored) {
            mcVersion = Bukkit.getBukkitVersion().split("-", 2)[0];
        }
        return resolve(dataVersion, mcVersion);
    }

    public static ServerVersion resolve(int dataVersion, String mcVersion) {
        if (dataVersion >= 5136) return V26_4;
        if (dataVersion >= 4900) return V26_3;
        if (dataVersion >= 4670) return V1_21_11;
        if (dataVersion >= 4400) return V1_21_8;
        if (dataVersion >= 4189) return V1_21_4;

        String v = mcVersion == null ? "" : mcVersion.trim();
        int[] parts = parseVersionParts(v);
        if (parts.length >= 2) {
            int major = parts[0];
            int minor = parts[1];
            int patch = parts.length >= 3 ? parts[2] : 0;
            if (major > 26 || (major == 26 && minor >= 4)) return V26_4;
            if (major == 26 && (minor == 2 || minor == 3)) return V26_3;
            if (major == 26 && minor == 1) return V1_21_11;
            if (major == 1 && minor == 21) {
                if (patch >= 11) return V1_21_11;
                if (patch >= 6) return V1_21_8;
                if (patch >= 4) return V1_21_4;
            }
        }
        throw new UnsupportedOperationException(
                "Unsupported Minecraft server version: " + mcVersion + " (DataVersion=" + dataVersion + "). Requires 1.21.4 through 26.4.1+.");
    }

    private static int[] parseVersionParts(String version) {
        if (version.isEmpty()) return new int[0];
        String core = version.split("[-+]", 2)[0];
        String[] tokens = core.split("\\.");
        int[] nums = new int[tokens.length];
        for (int i = 0; i < tokens.length; i++) {
            if (tokens[i].isEmpty()) return new int[0];
            try {
                nums[i] = Integer.parseInt(tokens[i]);
            } catch (NumberFormatException ignored) {
                return new int[0];
            }
        }
        return nums;
    }
}
