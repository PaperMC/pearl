package io.papermc.pearl.console.log4j;

import io.papermc.pearl.console.ConsoleColorLevel;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.config.Configuration;
import org.apache.logging.log4j.core.config.plugins.Plugin;
import org.apache.logging.log4j.core.layout.PatternLayout;
import org.apache.logging.log4j.core.pattern.ConverterKeys;
import org.apache.logging.log4j.core.pattern.LogEventPatternConverter;
import org.apache.logging.log4j.core.pattern.PatternConverter;
import org.apache.logging.log4j.core.pattern.PatternFormatter;
import org.apache.logging.log4j.util.PerformanceSensitive;
import org.jspecify.annotations.Nullable;

/**
 * {@code %pearlHighlight{pattern}{LEVEL=style, ...}}: renders {@code pattern} in a style chosen by the
 * event's level, for the {@link ConsoleColorLevel console's color level}. Log4j's {@code %highlight},
 * deciding on colors per line instead of once.
 *
 * <p>Without options, errors (and fatal errors) are bold red, warnings bold yellow, and other levels
 * unstyled. Options are {@code LEVEL=style} pairs separated by commas, styles in the syntax of
 * {@link PearlStyleConverter %pearlStyle}, and {@code STYLE=default} or {@code STYLE=logback} to
 * start from one of Log4j's presets instead; levels not named keep the preset's style.</p>
 *
 * <pre>{@code
 * %pearlHighlight{[%level]}
 * %pearlHighlight{[%level]}{WARN=#ffaa00, INFO=green}
 * %pearlHighlight{[%level]}{STYLE=logback, INFO=default}
 * }</pre>
 */
@Plugin(name = PearlHighlightConverter.KEY, category = PatternConverter.CATEGORY)
@ConverterKeys({PearlHighlightConverter.KEY})
@PerformanceSensitive("allocation")
public final class PearlHighlightConverter extends LogEventPatternConverter {
    static final String KEY = "pearlHighlight";
    private static final String PRESET_KEY = "STYLE";
    private static final Map<String, Map<String, String>> PRESETS = Map.of(
            "PEARL", Map.of("FATAL", "red bold", "ERROR", "red bold", "WARN", "yellow bold"),
            // Log4j's presets for %highlight.
            "DEFAULT",
                    Map.of(
                            "FATAL",
                            "bright red",
                            "ERROR",
                            "bright red",
                            "WARN",
                            "yellow",
                            "INFO",
                            "green",
                            "DEBUG",
                            "cyan",
                            "TRACE",
                            "black"),
            "LOGBACK", Map.of("FATAL", "blink bright red", "ERROR", "bright red", "WARN", "red", "INFO", "blue"));

    private final PatternFormatter[] formatters;
    private final Map<String, AnsiStyle> styles;

    private PearlHighlightConverter(final PatternFormatter[] formatters, final Map<String, AnsiStyle> styles) {
        super(KEY, null);
        this.formatters = formatters;
        this.styles = styles;
    }

    @Override
    public void format(final LogEvent event, final StringBuilder toAppendTo) {
        final AnsiStyle style = this.styles.getOrDefault(event.getLevel().name(), AnsiStyle.NONE);
        final String escape = style.escape(ConsoleColorLevel.get());
        final int start = toAppendTo.length();
        toAppendTo.append(escape);
        final int end = toAppendTo.length();
        for (final PatternFormatter formatter : this.formatters) {
            formatter.format(event, toAppendTo);
        }
        if (!escape.isEmpty()) {
            if (toAppendTo.length() == end) {
                toAppendTo.setLength(start); // nothing to highlight
            } else {
                toAppendTo.append(AnsiStyle.RESET);
            }
        }
    }

    @Override
    public boolean handlesThrowable() {
        for (final PatternFormatter formatter : this.formatters) {
            if (formatter.handlesThrowable()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Creates the converter; Log4j calls this for {@code %pearlHighlight}.
     *
     * @param config the configuration
     * @param options the converter's options: the pattern to highlight, and optionally the styles
     * @return the converter, or {@code null} (after logging an error) if the options are invalid
     */
    public static @Nullable PearlHighlightConverter newInstance(
            final Configuration config, final @Nullable String[] options) {
        if (options.length < 1 || options.length > 2 || options[0] == null) {
            LOGGER.error("%" + KEY + " takes the pattern to highlight, and optionally the styles");
            return null;
        }
        final PatternFormatter[] formatters =
                PatternLayout.createPatternParser(config).parse(options[0]).toArray(PatternFormatter[]::new);
        return new PearlHighlightConverter(formatters, styles(options.length > 1 ? options[1] : null));
    }

    private static Map<String, AnsiStyle> styles(final @Nullable String option) {
        final Map<String, String> levels = new HashMap<>();
        final Map<String, String> overrides = new HashMap<>();
        String preset = "PEARL";
        if (option != null) {
            for (final String entry : option.split(",")) {
                final int equals = entry.indexOf('=');
                if (equals < 0) {
                    LOGGER.error("Expected LEVEL=style in %{} options, got \"{}\"", KEY, entry.trim());
                    continue;
                }
                final String key = entry.substring(0, equals).trim().toUpperCase(Locale.ROOT);
                final String value = entry.substring(equals + 1).trim();
                if (key.equals(PRESET_KEY)) {
                    preset = value.toUpperCase(Locale.ROOT);
                } else {
                    final Level level = Level.getLevel(key);
                    overrides.put(level != null ? level.name() : key, value);
                }
            }
        }
        final Map<String, String> presetStyles = PRESETS.get(preset);
        if (presetStyles == null) {
            LOGGER.error("Unknown %{} style preset \"{}\"; expected default or logback", KEY, preset);
        } else {
            levels.putAll(presetStyles);
        }
        levels.putAll(overrides);
        final Map<String, AnsiStyle> styles = new HashMap<>();
        levels.forEach((level, style) -> styles.put(level, AnsiStyle.parse(style)));
        return Map.copyOf(styles);
    }
}
