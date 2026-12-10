/*
 * Adapted from TerminalConsoleAppender.
 *
 * The MIT License (MIT)
 *
 * Copyright (c) 2017 Minecrell <https://github.com/Minecrell>
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */
package io.papermc.pearl.console.log4j;

import io.papermc.pearl.console.ConsoleColorLevel;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.kyori.ansi.ColorLevel;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.config.Configuration;
import org.apache.logging.log4j.core.config.plugins.Plugin;
import org.apache.logging.log4j.core.layout.PatternLayout;
import org.apache.logging.log4j.core.pattern.ConverterKeys;
import org.apache.logging.log4j.core.pattern.LogEventPatternConverter;
import org.apache.logging.log4j.core.pattern.PatternConverter;
import org.apache.logging.log4j.core.pattern.PatternFormatter;
import org.apache.logging.log4j.core.pattern.PatternParser;
import org.apache.logging.log4j.util.PerformanceSensitive;
import org.apache.logging.log4j.util.PropertiesUtil;
import org.jspecify.annotations.Nullable;

/**
 * {@code %pearlLegacyMinecraftFormatting{pattern}}: renders legacy formatting codes ({@code §a},
 * {@code §l}, ... and {@code §#rrggbb}) in {@code pattern} as ANSI escapes for the
 * {@link ConsoleColorLevel console's color level}, or strips them when the console has no colors.
 * {@code %pearlLegacyMinecraftFormatting{pattern}{strip}} always strips them, and
 * {@code -Dterminal.keepMinecraftFormatting=true} leaves them as they are.
 */
@Plugin(name = PearlLegacyMinecraftFormattingConverter.KEY, category = PatternConverter.CATEGORY)
@ConverterKeys({PearlLegacyMinecraftFormattingConverter.KEY})
@PerformanceSensitive("allocation")
public final class PearlLegacyMinecraftFormattingConverter extends LogEventPatternConverter {
    static final String KEY = "pearlLegacyMinecraftFormatting";
    // TerminalConsoleAppender's property, kept so existing setups keep working.
    private static final String KEEP_FORMATTING_PROPERTY = "terminal.keepMinecraftFormatting";
    private static final boolean KEEP_FORMATTING =
            PropertiesUtil.getProperties().getBooleanProperty(KEEP_FORMATTING_PROPERTY);

    private static final String ANSI_RESET = "\u001B[m";

    private static final char COLOR_CHAR = '§';
    private static final String LOOKUP = "0123456789abcdefklmnor";

    private static final String RGB_ANSI = "\u001B[38;2;%d;%d;%dm";
    private static final String RESET_RGB_ANSI = ANSI_RESET + RGB_ANSI;
    private static final Pattern NAMED_PATTERN = Pattern.compile(COLOR_CHAR + "[0-9a-fk-orA-FK-OR]");
    private static final Pattern RGB_PATTERN = Pattern.compile(COLOR_CHAR + "#([0-9a-fA-F]){6}");

    @SuppressWarnings("checkstyle:NoWhitespaceAfter")
    private static final String[] RGB_ANSI_CODES = {
        formatHexAnsi(0x000000), // Black §0
        formatHexAnsi(0x0000AA), // Dark Blue §1
        formatHexAnsi(0x00AA00), // Dark Green §2
        formatHexAnsi(0x00AAAA), // Dark Aqua §3
        formatHexAnsi(0xAA0000), // Dark Red §4
        formatHexAnsi(0xAA00AA), // Dark Purple §5
        formatHexAnsi(0xFFAA00), // Gold §6
        formatHexAnsi(0xAAAAAA), // Gray §7
        formatHexAnsi(0x555555), // Dark Gray §8
        formatHexAnsi(0x5555FF), // Blue §9
        formatHexAnsi(0x55FF55), // Green §a
        formatHexAnsi(0x55FFFF), // Aqua §b
        formatHexAnsi(0xFF5555), // Red §c
        formatHexAnsi(0xFF55FF), // Light Purple §d
        formatHexAnsi(0xFFFF55), // Yellow §e
        formatHexAnsi(0xFFFFFF), // White §f
        "\u001B[5m", // Obfuscated §k
        "\u001B[1m", // Bold §l
        "\u001B[9m", // Strikethrough §m
        "\u001B[4m", // Underline §n
        "\u001B[3m", // Italic §o
        ANSI_RESET, // Reset §r
    };

    @SuppressWarnings("checkstyle:NoWhitespaceAfter")
    private static final String[] ANSI_ANSI_CODES = {
        ANSI_RESET + "\u001B[0;30m", // Black §0
        ANSI_RESET + "\u001B[0;34m", // Dark Blue §1
        ANSI_RESET + "\u001B[0;32m", // Dark Green §2
        ANSI_RESET + "\u001B[0;36m", // Dark Aqua §3
        ANSI_RESET + "\u001B[0;31m", // Dark Red §4
        ANSI_RESET + "\u001B[0;35m", // Dark Purple §5
        ANSI_RESET + "\u001B[0;33m", // Gold §6
        ANSI_RESET + "\u001B[0;37m", // Gray §7
        ANSI_RESET + "\u001B[0;30;1m", // Dark Gray §8
        ANSI_RESET + "\u001B[0;34;1m", // Blue §9
        ANSI_RESET + "\u001B[0;32;1m", // Green §a
        ANSI_RESET + "\u001B[0;36;1m", // Aqua §b
        ANSI_RESET + "\u001B[0;31;1m", // Red §c
        ANSI_RESET + "\u001B[0;35;1m", // Light Purple §d
        ANSI_RESET + "\u001B[0;33;1m", // Yellow §e
        ANSI_RESET + "\u001B[0;37;1m", // White §f
        "\u001B[5m", // Obfuscated §k
        "\u001B[1m", // Bold §l
        "\u001B[9m", // Strikethrough §m
        "\u001B[4m", // Underline §n
        "\u001B[3m", // Italic §o
        ANSI_RESET, // Reset §r
    };

    private final boolean ansi;
    private final PatternFormatter[] formatters;

    /**
     * Creates the converter.
     *
     * @param formatters the formatters for the pattern whose formatting codes are converted
     * @param strip whether to strip formatting codes instead of converting them
     */
    private PearlLegacyMinecraftFormattingConverter(final PatternFormatter[] formatters, final boolean strip) {
        super(KEY, null);
        this.formatters = formatters;
        this.ansi = !strip;
    }

    @Override
    public void format(final LogEvent event, final StringBuilder toAppendTo) {
        final int start = toAppendTo.length();
        for (final PatternFormatter formatter : this.formatters) {
            formatter.format(event, toAppendTo);
        }

        if (KEEP_FORMATTING || toAppendTo.indexOf(String.valueOf(COLOR_CHAR), start) == -1) {
            // Skip replacement if disabled or if there are no formatting codes
            return;
        }

        final ColorLevel level = ConsoleColorLevel.get();
        final boolean useAnsi = this.ansi && level != ColorLevel.NONE;
        String content = toAppendTo.substring(start);
        content = useAnsi ? convertRGBColors(content, level) : stripRGBColors(content);
        format(content, toAppendTo, start, useAnsi, level);
    }

    private static String convertRGBColors(final String input, final ColorLevel level) {
        return RGB_PATTERN.matcher(input).replaceAll(result -> {
            final int hex = Integer.decode(result.group().substring(1));
            // Follow the color level, down to 16 colors
            return ANSI_RESET + "\u001B[" + level.determineEscape(hex) + "m";
        });
    }

    private static String formatHexAnsi(final int color) {
        final int red = color >> 16 & 0xFF;
        final int green = color >> 8 & 0xFF;
        final int blue = color & 0xFF;
        return String.format(RESET_RGB_ANSI, red, green, blue);
    }

    private static String stripRGBColors(final String input) {
        return RGB_PATTERN.matcher(input).replaceAll("");
    }

    static void format(
            final String content,
            final StringBuilder result,
            final int start,
            final boolean ansi,
            final ColorLevel level) {
        final int next = content.indexOf(COLOR_CHAR);
        final int last = content.length() - 1;
        if (next == -1 || next == last) {
            result.setLength(start);
            result.append(content);
            if (ansi) {
                result.append(ANSI_RESET);
            }
            return;
        }

        final Matcher matcher = NAMED_PATTERN.matcher(content);
        final StringBuilder buffer = new StringBuilder();
        final String[] ansiCodes = level == ColorLevel.TRUE_COLOR ? RGB_ANSI_CODES : ANSI_ANSI_CODES;
        while (matcher.find()) {
            final int format =
                    LOOKUP.indexOf(Character.toLowerCase(matcher.group().charAt(1)));
            if (format != -1) {
                matcher.appendReplacement(buffer, ansi ? ansiCodes[format] : "");
            }
        }
        matcher.appendTail(buffer);

        result.setLength(start);
        result.append(buffer);
        if (ansi) {
            result.append(ANSI_RESET);
        }
    }

    /**
     * Creates the converter; Log4j calls this for {@code %pearlLegacyMinecraftFormatting}.
     *
     * @param config the configuration
     * @param options the converter's options: the pattern, and optionally {@code strip}
     * @return the converter, or {@code null} (after logging an error) if the options are invalid
     */
    public static @Nullable PearlLegacyMinecraftFormattingConverter newInstance(
            final Configuration config, final @Nullable String[] options) {
        if (options.length < 1 || options.length > 2) {
            LOGGER.error("Incorrect number of options on %" + KEY + ". Expected at least 1, max 2 received "
                    + options.length);
            return null;
        }
        if (options[0] == null) {
            LOGGER.error("No pattern supplied on %" + KEY);
            return null;
        }

        final PatternParser parser = PatternLayout.createPatternParser(config);
        final PatternFormatter[] formatters = parser.parse(options[0]).toArray(PatternFormatter[]::new);
        final boolean strip = options.length > 1 && "strip".equals(options[1]);
        return new PearlLegacyMinecraftFormattingConverter(formatters, strip);
    }
}
