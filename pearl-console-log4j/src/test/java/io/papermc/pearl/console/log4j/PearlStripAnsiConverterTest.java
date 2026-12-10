package io.papermc.pearl.console.log4j;

import static io.papermc.pearl.console.log4j.TestLogging.event;
import static io.papermc.pearl.console.log4j.TestLogging.format;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.apache.logging.log4j.Level;
import org.junit.jupiter.api.Test;

class PearlStripAnsiConverterTest {
    @Test
    void strip() {
        assertEquals("a b", PearlStripAnsiConverter.strip("\u001B[31;1ma\u001B[m \u001B[38;2;1;2;3mb"));
    }

    @Test
    void stripsOtherEscapeSequences() {
        assertEquals("red", PearlStripAnsiConverter.strip("\u001B[38:2::255:0:0mred\u001B[m"));
        assertEquals("x", PearlStripAnsiConverter.strip("\u001B[?25lx"));
        assertEquals("link", PearlStripAnsiConverter.strip("\u001B]8;;https://example.com\u0007link\u001B]8;;\u0007"));
        assertEquals(
                "link", PearlStripAnsiConverter.strip("\u001B]8;;https://example.com\u001B\\link\u001B]8;;\u001B\\"));
        assertEquals("x", PearlStripAnsiConverter.strip("\u001B]2;title\u0007x"));
        assertEquals("x", PearlStripAnsiConverter.strip("\u001B(Bx"));
    }

    @Test
    void leavesOtherTextAlone() {
        assertEquals("a [b] c; 1;2m", PearlStripAnsiConverter.strip("a [b] c; 1;2m"));
        assertEquals("2;oops", PearlStripAnsiConverter.strip("\u001B]2;oops"));
    }

    @Test
    void stripsThePattern() {
        assertEquals("a", format("%pearlStripAnsi{%msg}", event(Level.INFO, "\u001B[31ma\u001B[m")));
    }
}
