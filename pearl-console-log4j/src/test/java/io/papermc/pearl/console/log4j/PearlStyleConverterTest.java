package io.papermc.pearl.console.log4j;

import static io.papermc.pearl.console.log4j.TestLogging.event;
import static io.papermc.pearl.console.log4j.TestLogging.format;
import static org.junit.jupiter.api.Assertions.assertEquals;

import net.kyori.ansi.ColorLevel;
import org.apache.logging.log4j.Level;
import org.junit.jupiter.api.Test;

class PearlStyleConverterTest {
    @Test
    void stylesThePattern() {
        assertEquals("\u001B[36;1ma\u001B[m b", format("%pearlStyle{%msg}{cyan bold} b", event(Level.INFO, "a")));
    }

    @Test
    void hexColorsFollowTheColorLevel() {
        final String red = ColorLevel.INDEXED_16.determineEscape(0xff0000);
        assertEquals("\u001B[" + red + "ma\u001B[m", format("%pearlStyle{%msg}{#ff0000}", event(Level.INFO, "a")));
    }
}
