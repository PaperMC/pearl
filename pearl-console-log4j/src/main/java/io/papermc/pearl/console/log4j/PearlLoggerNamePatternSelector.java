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
 * The above copyright notice and this permission notice shall be included in
 * all copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
 * THE SOFTWARE.
 */
package io.papermc.pearl.console.log4j;

import java.util.ArrayList;
import java.util.List;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.config.Configuration;
import org.apache.logging.log4j.core.config.Node;
import org.apache.logging.log4j.core.config.plugins.Plugin;
import org.apache.logging.log4j.core.config.plugins.PluginAttribute;
import org.apache.logging.log4j.core.config.plugins.PluginConfiguration;
import org.apache.logging.log4j.core.config.plugins.PluginElement;
import org.apache.logging.log4j.core.config.plugins.PluginFactory;
import org.apache.logging.log4j.core.config.plugins.validation.constraints.Required;
import org.apache.logging.log4j.core.layout.PatternLayout;
import org.apache.logging.log4j.core.layout.PatternMatch;
import org.apache.logging.log4j.core.layout.PatternSelector;
import org.apache.logging.log4j.core.pattern.PatternFormatter;
import org.apache.logging.log4j.core.pattern.PatternParser;
import org.apache.logging.log4j.util.PerformanceSensitive;

/**
 * A {@link PatternSelector} that selects patterns based on the logger name.
 * Can be used to log messages from different loggers using different patterns.
 *
 * <p>Multiple logger names may be separated using comma in the
 * {@link PatternMatch#getKey() PatternMatch "key"}. The pattern will be applied
 * if the logger name matches at least one of them. A name ending in {@code .}
 * matches every logger in that package.</p>
 *
 * <p><b>Example usage:</b></p>
 * <pre>{@code  <PatternLayout>
 *     <PearlLoggerNamePatternSelector defaultPattern="[%d{HH:mm:ss} %level] [%logger]: %msg%n">
 *         <!-- Log root (empty logger name), "Main", and com.example.* without logger prefix -->
 *         <PatternMatch key=",Main,com.example." pattern="[%d{HH:mm:ss} %level]: %msg%n"/>
 *     </PearlLoggerNamePatternSelector>
 * </PatternLayout>}</pre>
 */
@Plugin(
        name = PearlLoggerNamePatternSelector.PLUGIN_NAME,
        category = Node.CATEGORY,
        elementType = PatternSelector.ELEMENT_TYPE)
@PerformanceSensitive("allocation")
public final class PearlLoggerNamePatternSelector implements PatternSelector {
    /**
     * The selector's element name in Log4j configurations.
     */
    public static final String PLUGIN_NAME = "PearlLoggerNamePatternSelector";

    private final PatternFormatter[] defaultFormatters;
    private final LoggerNameSelector[] selectors;

    private PearlLoggerNamePatternSelector(
            final String defaultPattern,
            final PatternMatch[] properties,
            final boolean alwaysWriteExceptions,
            final boolean disableAnsi,
            final boolean noConsoleNoAnsi,
            final Configuration config) {
        final PatternParser parser = PatternLayout.createPatternParser(config);
        this.defaultFormatters = parser.parse(defaultPattern, alwaysWriteExceptions, disableAnsi, noConsoleNoAnsi)
                .toArray(PatternFormatter[]::new);
        final List<LoggerNameSelector> selectors = new ArrayList<>();
        for (final PatternMatch property : properties) {
            final PatternFormatter[] formatters = parser.parse(
                            property.getPattern(), alwaysWriteExceptions, disableAnsi, noConsoleNoAnsi)
                    .toArray(PatternFormatter[]::new);
            for (final String name : property.getKey().split(",")) {
                selectors.add(new LoggerNameSelector(name, formatters));
            }
        }
        this.selectors = selectors.toArray(LoggerNameSelector[]::new);
    }

    @Override
    public PatternFormatter[] getFormatters(final LogEvent event) {
        final String loggerName = event.getLoggerName();
        if (loggerName != null) {
            for (final LoggerNameSelector selector : this.selectors) {
                if (selector.test(loggerName)) {
                    return selector.formatters();
                }
            }
        }
        return this.defaultFormatters;
    }

    /**
     * Creates a new {@link PearlLoggerNamePatternSelector}.
     *
     * @param defaultPattern The default pattern to use if no logger name matches
     * @param properties The pattern match rules to use
     * @param alwaysWriteExceptions Write exceptions even if pattern does not include exception conversion
     * @param disableAnsi If true, disable all ANSI escape codes
     * @param noConsoleNoAnsi If true and {@link System#console()} is null, disable ANSI escape codes
     * @param config The configuration
     * @return The new pattern selector
     */
    @PluginFactory
    public static PearlLoggerNamePatternSelector createSelector(
            @Required(message = "Default pattern is required") @PluginAttribute("defaultPattern")
                    final String defaultPattern,
            @PluginElement("PatternMatch") final PatternMatch[] properties,
            @PluginAttribute(value = "alwaysWriteExceptions", defaultBoolean = true)
                    final boolean alwaysWriteExceptions,
            @PluginAttribute("disableAnsi") final boolean disableAnsi,
            @PluginAttribute("noConsoleNoAnsi") final boolean noConsoleNoAnsi,
            @PluginConfiguration final Configuration config) {
        return new PearlLoggerNamePatternSelector(
                defaultPattern, properties, alwaysWriteExceptions, disableAnsi, noConsoleNoAnsi, config);
    }

    private record LoggerNameSelector(String name, boolean isPackage, PatternFormatter[] formatters) {
        LoggerNameSelector(final String name, final PatternFormatter[] formatters) {
            this(name, name.endsWith("."), formatters);
        }

        boolean test(final String loggerName) {
            return this.isPackage ? loggerName.startsWith(this.name) : loggerName.equals(this.name);
        }
    }
}
