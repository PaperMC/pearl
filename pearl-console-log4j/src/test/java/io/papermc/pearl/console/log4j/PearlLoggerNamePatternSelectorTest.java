package io.papermc.pearl.console.log4j;

import static io.papermc.pearl.console.log4j.TestLogging.event;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.core.config.DefaultConfiguration;
import org.apache.logging.log4j.core.layout.PatternLayout;
import org.apache.logging.log4j.core.layout.PatternMatch;
import org.junit.jupiter.api.Test;

class PearlLoggerNamePatternSelectorTest {
    @Test
    void selectsPatternsByLoggerName() {
        final DefaultConfiguration config = new DefaultConfiguration();
        final PatternLayout layout = PatternLayout.newBuilder()
                .setConfiguration(config)
                .setPatternSelector(PearlLoggerNamePatternSelector.createSelector(
                        "[%logger] %msg",
                        new PatternMatch[] {
                            PatternMatch.newBuilder()
                                    .setKey(",Main,net.minecraft.")
                                    .setPattern("%msg")
                                    .build()
                        },
                        true,
                        false,
                        false,
                        config))
                .build();
        assertEquals("[com.example.Plugin] a", layout.toSerializable(event("com.example.Plugin", Level.INFO, "a")));
        assertEquals("b", layout.toSerializable(event("", Level.INFO, "b")));
        assertEquals("c", layout.toSerializable(event("Main", Level.INFO, "c")));
        assertEquals("d", layout.toSerializable(event("net.minecraft.server.MinecraftServer", Level.INFO, "d")));
        assertEquals("[MainThing] e", layout.toSerializable(event("MainThing", Level.INFO, "e")));
    }
}
