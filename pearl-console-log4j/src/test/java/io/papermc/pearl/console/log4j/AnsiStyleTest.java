package io.papermc.pearl.console.log4j;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.kyori.ansi.ColorLevel;
import org.junit.jupiter.api.Test;

class AnsiStyleTest {
    @Test
    void namedColorsAndAttributes() {
        final AnsiStyle style = AnsiStyle.parse("Bright_Red bold underline bg_blue");
        assertEquals("\u001B[91;1;4;44m", style.escape(ColorLevel.TRUE_COLOR));
        assertEquals("\u001B[91;1;4;44m", style.escape(ColorLevel.INDEXED_16));
        assertEquals("\u001B[31;1;4;44m", style.escape(ColorLevel.INDEXED_8));
        assertEquals("", style.escape(ColorLevel.NONE));
    }

    @Test
    void hexColorsFollowTheLevel() {
        final AnsiStyle style = AnsiStyle.parse("#ff8800 bg_#202020");
        assertEquals("\u001B[38;2;255;136;0;48;2;32;32;32m", style.escape(ColorLevel.TRUE_COLOR));
        assertEquals(
                "\u001B[38;5;"
                        + ColorLevel.INDEXED_256.determineEscape(0xff8800).substring(5) + ";48;5;"
                        + ColorLevel.INDEXED_256.determineEscape(0x202020).substring(5) + "m",
                style.escape(ColorLevel.INDEXED_256));
        final int fg = Integer.parseInt(ColorLevel.INDEXED_16.determineEscape(0xff8800));
        final int bg = Integer.parseInt(ColorLevel.INDEXED_16.determineEscape(0x202020)) + 10;
        assertEquals("\u001B[" + fg + ";" + bg + "m", style.escape(ColorLevel.INDEXED_16));
        assertEquals("", style.escape(ColorLevel.NONE));
    }

    @Test
    void unknownWordsAreSkipped() {
        assertEquals("\u001B[36m", AnsiStyle.parse("cyan sparkly").escape(ColorLevel.INDEXED_16));
        assertEquals("", AnsiStyle.parse("sparkly").escape(ColorLevel.INDEXED_16));
    }
}
