package io.papermc.pearl.console.log4j;

import static io.papermc.pearl.console.log4j.TestLogging.event;
import static io.papermc.pearl.console.log4j.TestLogging.format;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.apache.logging.log4j.Level;
import org.junit.jupiter.api.Test;

class PearlHighlightConverterTest {
    @Test
    void highlightsWarningsAndErrorsByDefault() {
        final String pattern = "%pearlHighlight{[%level]} %msg";
        assertEquals("\u001B[31;1m[ERROR]\u001B[m a", format(pattern, event(Level.ERROR, "a")));
        assertEquals("\u001B[33;1m[WARN]\u001B[m a", format(pattern, event(Level.WARN, "a")));
        assertEquals("[INFO] a", format(pattern, event(Level.INFO, "a")));
    }

    @Test
    void levelStylesOverrideTheDefault() {
        final String pattern = "%pearlHighlight{[%level]}{WARN=cyan, INFO=green}";
        assertEquals("\u001B[31;1m[ERROR]\u001B[m", format(pattern, event(Level.ERROR, "")));
        assertEquals("\u001B[36m[WARN]\u001B[m", format(pattern, event(Level.WARN, "")));
        assertEquals("\u001B[32m[INFO]\u001B[m", format(pattern, event(Level.INFO, "")));
    }

    @Test
    void log4jPresets() {
        final String pattern = "%pearlHighlight{[%level]}{STYLE=default}";
        assertEquals("\u001B[1;31m[ERROR]\u001B[m", format(pattern, event(Level.ERROR, "")));
        assertEquals("\u001B[32m[INFO]\u001B[m", format(pattern, event(Level.INFO, "")));
    }

    @Test
    void nothingToHighlight() {
        assertEquals("a", format("%pearlHighlight{%marker}a", event(Level.ERROR, "")));
    }
}
