package io.papermc.pearl.console.log4j;

import static io.papermc.pearl.console.log4j.TestLogging.event;
import static io.papermc.pearl.console.log4j.TestLogging.format;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.apache.logging.log4j.Level;
import org.junit.jupiter.api.Test;

class PearlLegacyMinecraftFormattingConverterTest {
    @Test
    void convertsFormattingCodes() {
        assertEquals(
                "\u001B[m\u001B[0;31;1mred\u001B[m",
                format("%pearlLegacyMinecraftFormatting{%msg}", event(Level.INFO, "§cred")));
        assertEquals("plain", format("%pearlLegacyMinecraftFormatting{%msg}", event(Level.INFO, "plain")));
    }

    @Test
    void stripsFormattingCodes() {
        assertEquals("red", format("%pearlLegacyMinecraftFormatting{%msg}{strip}", event(Level.INFO, "§cred")));
    }
}
