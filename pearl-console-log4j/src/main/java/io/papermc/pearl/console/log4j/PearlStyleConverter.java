package io.papermc.pearl.console.log4j;

import io.papermc.pearl.console.ConsoleColorLevel;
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
 * {@code %pearlStyle{pattern}{style}}: renders {@code pattern} in {@code style}, for the
 * {@link ConsoleColorLevel console's color level}. Log4j's {@code %style}, deciding on colors per line
 * instead of once.
 *
 * <p>A style is words separated by spaces, in any case:</p>
 * <ul>
 *   <li>colors: {@code black}, {@code red}, {@code green}, {@code yellow}, {@code blue},
 *   {@code magenta}, {@code cyan}, {@code white}, {@code default}; each with an optional {@code fg_}
 *   prefix, a {@code bright_} variant ({@code bright_red}) and a background variant ({@code bg_red},
 *   {@code bg_bright_red});</li>
 *   <li>hex colors: {@code #rrggbb} (or {@code fg_#rrggbb}) and {@code bg_#rrggbb}, converted to the
 *   closest color the console has;</li>
 *   <li>attributes: {@code bold} (or {@code bright}), {@code dim}, {@code underline}, {@code blink},
 *   {@code reverse}, {@code hidden}, {@code normal}.</li>
 * </ul>
 *
 * <pre>{@code
 * %pearlStyle{[%logger]}{cyan}
 * %pearlStyle{[%logger]}{#ff8800 bold}
 * %pearlStyle{[%logger]}{white bg_blue}
 * }</pre>
 */
@Plugin(name = PearlStyleConverter.KEY, category = PatternConverter.CATEGORY)
@ConverterKeys({PearlStyleConverter.KEY})
@PerformanceSensitive("allocation")
public final class PearlStyleConverter extends LogEventPatternConverter {
    static final String KEY = "pearlStyle";

    private final PatternFormatter[] formatters;
    private final AnsiStyle style;

    private PearlStyleConverter(final PatternFormatter[] formatters, final AnsiStyle style) {
        super(KEY, null);
        this.formatters = formatters;
        this.style = style;
    }

    @Override
    public void format(final LogEvent event, final StringBuilder toAppendTo) {
        final String escape = this.style.escape(ConsoleColorLevel.get());
        final int start = toAppendTo.length();
        toAppendTo.append(escape);
        final int end = toAppendTo.length();
        for (final PatternFormatter formatter : this.formatters) {
            formatter.format(event, toAppendTo);
        }
        if (!escape.isEmpty()) {
            if (toAppendTo.length() == end) {
                toAppendTo.setLength(start); // nothing to style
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
     * Creates the converter; Log4j calls this for {@code %pearlStyle}.
     *
     * @param config the configuration
     * @param options the converter's options: the pattern to style, and the style
     * @return the converter, or {@code null} (after logging an error) if the options are invalid
     */
    public static @Nullable PearlStyleConverter newInstance(
            final Configuration config, final @Nullable String[] options) {
        if (options.length != 2 || options[0] == null || options[1] == null) {
            LOGGER.error("%" + KEY + " takes the pattern to style, and the style");
            return null;
        }
        final PatternFormatter[] formatters =
                PatternLayout.createPatternParser(config).parse(options[0]).toArray(PatternFormatter[]::new);
        return new PearlStyleConverter(formatters, AnsiStyle.parse(options[1]));
    }
}
