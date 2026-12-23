package ink.ziip.hammer.commons.nms.common;

import ink.ziip.hammer.commons.nms.HammerNms;
import ink.ziip.hammer.commons.nms.ServerVersion;

/** Instantiates and verifies the active {@link HammerNms} adapter once per runtime. */
public final class HammerNmsLoader {
    private static volatile HammerNms active;

    private HammerNmsLoader() {}

    public static HammerNms get() {
        HammerNms current = active;
        if (current != null) {
            return current;
        }
        synchronized (HammerNmsLoader.class) {
            if (active == null) {
                active = load(ServerVersion.detect());
            }
            return active;
        }
    }

    public static HammerNms load(ServerVersion version) {
        String className = switch (version) {
            case V1_21_4 -> "ink.ziip.hammer.commons.nms.v1_21_4.NmsV1_21_4";
            case V1_21_8 -> "ink.ziip.hammer.commons.nms.v1_21_8.NmsV1_21_8";
            case V1_21_11 -> "ink.ziip.hammer.commons.nms.v1_21_11.NmsV1_21_11";
            case V26_3 -> "ink.ziip.hammer.commons.nms.v26_3.NmsV26_3";
            case V26_4 -> "ink.ziip.hammer.commons.nms.v26_4.NmsV26_4";
        };
        try {
            HammerNms instance = (HammerNms) Class.forName(className).getConstructor().newInstance();
            instance.verify();
            return instance;
        } catch (ReflectiveOperationException | LinkageError failure) {
            throw new IllegalStateException(
                    "Failed to initialize HammerNms adapter " + className + " for " + version, failure);
        }
    }
}
