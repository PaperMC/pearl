package io.papermc.pearl.console.log4j;

import java.util.regex.Pattern;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.config.Configuration;
import org.apache.logging.log4j.core.config.plugins.Plugin;
import org.apache.logging.log4j.core.layout.PatternLayout;
import org.apache.logging.log4j.core.pattern.ConverterKeys;
import org.apache.logging.log4j.core.pattern.LogEventPatternConverter;
import org.apache.logging.log4j.core.pattern.PatternConverter;
import org.apache.logging.log4j.core.pattern.PatternFormatter;
import org.jspecify.annotations.Nullable;

/**
 * {@code %pearlStripAnsi{pattern}}: renders {@code pattern} without ANSI escape sequences. For
 * outputs that are never a terminal, like log files.
 */
@Plugin(name = PearlStripAnsiConverter.KEY, category = PatternConverter.CATEGORY)
@ConverterKeys({PearlStripAnsiConverter.KEY})
public final class PearlStripAnsiConverter extends LogEventPatternConverter {
    static final String KEY = "pearlStripAnsi";
    // ECMA-48 escape sequences.
    private static final Pattern ANSI = Pattern.compile("\u001B(?:"
            + "\\[[\\x30-\\x3F]*+[\\x20-\\x2F]*+[\\x40-\\x7E]" // CSI: parameters, intermediates, final byte
            + "|][^\\x07\\x1B]*+(?:\\x07|\\x1B\\\\)" // OSC: up to BEL or ST
            + "|[\\x20-\\x2F]*+[\\x30-\\x7E])"); // other escapes: intermediates, final byte

    private final PatternFormatter[] formatters;

    private PearlStripAnsiConverter(final PatternFormatter[] formatters) {
        super(KEY, null);
        this.formatters = formatters;
    }

    /**
     * Removes ANSI escape sequences from {@code text}.
     *
     * @param text the text
     * @return {@code text} without ANSI escape sequences
     */
    public static String strip(final String text) {
        return text.indexOf('\u001B') < 0 ? text : ANSI.matcher(text).replaceAll("");
    }

    @Override
    public void format(final LogEvent event, final StringBuilder toAppendTo) {
        final int start = toAppendTo.length();
        for (final PatternFormatter formatter : this.formatters) {
            formatter.format(event, toAppendTo);
        }
        final String content = strip(toAppendTo.substring(start));
        toAppendTo.setLength(start);
        toAppendTo.append(content);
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
     * Creates the converter; Log4j calls this for {@code %pearlStripAnsi}.
     *
     * @param config the configuration
     * @param options the converter's options: the pattern to strip
     * @return the converter, or {@code null} (after logging an error) if the options are invalid
     */
    public static @Nullable PearlStripAnsiConverter newInstance(
            final Configuration config, final @Nullable String[] options) {
        if (options.length != 1 || options[0] == null) {
            LOGGER.error("%" + KEY + " takes exactly one option: the pattern to strip");
            return null;
        }
        return new PearlStripAnsiConverter(
                PatternLayout.createPatternParser(config).parse(options[0]).toArray(PatternFormatter[]::new));
    }
}
