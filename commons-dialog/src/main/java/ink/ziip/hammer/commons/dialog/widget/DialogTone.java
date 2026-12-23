package ink.ziip.hammer.commons.dialog.widget;

import net.kyori.adventure.text.format.TextColor;

/**
 * Semantic button/text tones and high-contrast color palette tuned against Minecraft's dark
 * translucent dialog backdrop and gray/blue-gray button textures.
 */
public enum DialogTone {
    NORMAL,
    PRIMARY,
    DANGER,
    ACCENT,
    MUTED;

    public record Palette(
            TextColor normal,
            TextColor primary,
            TextColor danger,
            TextColor accent,
            TextColor muted,
            TextColor divider,
            TextColor hint) {
        public static final Palette DEFAULT = new Palette(
                TextColor.color(0xF3EFE6), // warm cream / crisp white
                TextColor.color(0xFFD56B), // warm gold primary
                TextColor.color(0xFF7B7B), // coral red danger
                TextColor.color(0x6AF2D0), // aqua/mint accent
                TextColor.color(0x9BA7B4), // cool muted slate
                TextColor.color(0x495462), // subtle divider
                TextColor.color(0x88B8E8)  // soft blue tooltip cue
        );

        public static final Palette BOARDGAME = new Palette(
                TextColor.color(0xF2EAD8), // CREAM
                TextColor.color(0xF4C563), // GOLD_ACCENT
                TextColor.color(0xFF7B7B),
                TextColor.color(0xF4C563), // GOLD_ACCENT
                TextColor.color(0x9E9A8E), // MUTED
                TextColor.color(0x55524A),
                TextColor.color(0x8EB8E5)  // SOFT_BLUE
        );

        public TextColor color(DialogTone tone) {
            return switch (tone == null ? NORMAL : tone) {
                case PRIMARY -> primary;
                case DANGER -> danger;
                case ACCENT -> accent;
                case MUTED -> muted;
                case NORMAL -> normal;
            };
        }
    }
}
