package io.papermc.pearl.console.log4j;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.kyori.ansi.ColorLevel;
import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.status.StatusLogger;
import org.jspecify.annotations.Nullable;

/**
 * A style in Log4j's syntax ({@code bright_red bold}, {@code #ff8800 bg_#202020}, ...), rendered as an
 * escape sequence for each {@link ColorLevel} up front, so picking one while formatting costs nothing.
 *
 * <p>Words, separated by spaces and in any case: the colors {@code black}, {@code red}, {@code green},
 * {@code yellow}, {@code blue}, {@code magenta}, {@code cyan}, {@code white} and {@code default}, each
 * with an optional {@code fg_} prefix, a {@code bright_} variant and a {@code bg_} (background) variant;
 * hex colors {@code #rrggbb} or {@code fg_#rrggbb}, and {@code bg_#rrggbb}; and the attributes
 * {@code bold} (or {@code bright}), {@code dim}, {@code underline}, {@code blink}, {@code reverse},
 * {@code hidden} and {@code normal}.</p>
 *
 * <p>With no colors, the style renders as nothing. Hex colors are converted to the closest color the
 * level has; at {@link ColorLevel#INDEXED_8}, bright colors become their normal ones.</p>
 */
final class AnsiStyle {
    /**
     * Ends any style.
     */
    static final String RESET = "\u001B[m";

    private static final Logger LOGGER = StatusLogger.getLogger();
    private static final ColorLevel[] LEVELS = ColorLevel.values();
    private static final Map<String, Integer> ATTRIBUTES = Map.of(
            "normal", 0,
            "bold", 1,
            "bright", 1,
            "dim", 2,
            "underline", 4,
            "blink", 5,
            "reverse", 7,
            "hidden", 8);
    private static final List<String> COLORS =
            List.of("black", "red", "green", "yellow", "blue", "magenta", "cyan", "white");
    /**
     * A style that renders as nothing at every level.
     */
    static final AnsiStyle NONE = new AnsiStyle(List.of());

    private final String[] escapes = new String[LEVELS.length];

    private AnsiStyle(final List<Part> parts) {
        for (final ColorLevel level : LEVELS) {
            this.escapes[level.ordinal()] = render(parts, level);
        }
    }

    /**
     * Parses a style, logging and skipping words that aren't part of the syntax.
     *
     * @param style the style's words, separated by spaces
     * @return the style
     */
    static AnsiStyle parse(final String style) {
        final List<Part> parts = new ArrayList<>();
        for (final String word : style.trim().split("\\s+")) {
            if (word.isEmpty()) {
                continue;
            }
            final Part part = parsePart(word.toLowerCase(Locale.ROOT));
            if (part == null) {
                LOGGER.error("Unknown style \"{}\" in \"{}\"", word, style);
            } else {
                parts.add(part);
            }
        }
        return parts.isEmpty() ? NONE : new AnsiStyle(parts);
    }

    /**
     * Gets the style's escape sequence.
     *
     * @param level the color level to render for
     * @return the escape sequence, or an empty string if the style renders as nothing at {@code level}
     */
    String escape(final ColorLevel level) {
        return this.escapes[level.ordinal()];
    }

    private static String render(final List<Part> parts, final ColorLevel level) {
        if (level == ColorLevel.NONE || parts.isEmpty()) {
            return "";
        }
        final StringBuilder escape = new StringBuilder("\u001B[");
        for (int i = 0; i < parts.size(); i++) {
            if (i > 0) {
                escape.append(';');
            }
            escape.append(parts.get(i).render(level));
        }
        return escape.append('m').toString();
    }

    private static @Nullable Part parsePart(final String word) {
        final Integer attribute = ATTRIBUTES.get(word);
        if (attribute != null) {
            return _ -> attribute.toString();
        }
        final boolean background = word.startsWith("bg_");
        final String color = background ? word.substring(3) : word.startsWith("fg_") ? word.substring(3) : word;
        if (color.startsWith("#")) {
            final int rgb;
            try {
                rgb = color.length() == 7 ? Integer.parseInt(color.substring(1), 16) : -1;
            } catch (final NumberFormatException _) {
                return null;
            }
            if (rgb < 0) {
                return null;
            }
            return level -> background ? toBackground(level.determineEscape(rgb)) : level.determineEscape(rgb);
        }
        if (color.equals("default")) {
            final String code = background ? "49" : "39";
            return _ -> code;
        }
        final boolean bright = color.startsWith("bright_");
        final int index = COLORS.indexOf(bright ? color.substring(7) : color);
        if (index < 0) {
            return null;
        }
        final int base = background ? 40 : 30;
        return level -> Integer.toString((bright && level != ColorLevel.INDEXED_8 ? base + 60 : base) + index);
    }

    /**
     * Turns a foreground color's escape parameters into the background's.
     *
     * @param foreground the parameters, from {@link ColorLevel#determineEscape}
     * @return the same color's parameters for the background
     */
    private static String toBackground(final String foreground) {
        if (foreground.startsWith("38;")) {
            return "48;" + foreground.substring(3);
        }
        return Integer.toString(Integer.parseInt(foreground) + 10);
    }

    @FunctionalInterface
    private interface Part {
        String render(ColorLevel level);
    }
}
