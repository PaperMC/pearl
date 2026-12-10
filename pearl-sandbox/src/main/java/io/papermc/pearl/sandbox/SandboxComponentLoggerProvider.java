package io.papermc.pearl.sandbox;

import io.papermc.pearl.console.ConsoleColorLevel;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.logger.slf4j.ComponentLogger;
import net.kyori.adventure.text.logger.slf4j.ComponentLoggerProvider;
import net.kyori.adventure.text.serializer.ansi.ANSIComponentSerializer;
import org.slf4j.LoggerFactory;

/**
 * Renders {@link ComponentLogger} messages for the console's color level, as a server's provider does.
 */
public final class SandboxComponentLoggerProvider implements ComponentLoggerProvider {
    private static final ANSIComponentSerializer SERIALIZER = ANSIComponentSerializer.builder()
            .colorLevel(ConsoleColorLevel.get())
            .build();

    @Override
    public ComponentLogger logger(final LoggerHelper helper, final String name) {
        return helper.delegating(LoggerFactory.getLogger(name), SandboxComponentLoggerProvider::serialize);
    }

    private static String serialize(final Component message) {
        return SERIALIZER.serialize(message);
    }
}
