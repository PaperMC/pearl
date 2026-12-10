package io.papermc.pearl.console.log4j;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.config.DefaultConfiguration;
import org.apache.logging.log4j.core.impl.Log4jLogEvent;
import org.apache.logging.log4j.core.layout.PatternLayout;
import org.apache.logging.log4j.message.SimpleMessage;

/**
 * Layouts and events for tests. The test JVM runs with {@code net.kyori.ansi.colorLevel=indexed16}
 * (see build.gradle.kts).
 */
final class TestLogging {
    private TestLogging() {}

    static String format(final String pattern, final LogEvent event) {
        return PatternLayout.newBuilder()
                .setConfiguration(new DefaultConfiguration())
                .setPattern(pattern)
                .build()
                .toSerializable(event);
    }

    static LogEvent event(final Level level, final String message) {
        return event("", level, message);
    }

    static LogEvent event(final String logger, final Level level, final String message) {
        return Log4jLogEvent.newBuilder()
                .setLoggerName(logger)
                .setLevel(level)
                .setMessage(new SimpleMessage(message))
                .build();
    }
}
