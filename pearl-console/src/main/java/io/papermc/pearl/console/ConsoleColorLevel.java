package io.papermc.pearl.console;

import net.kyori.ansi.ColorLevel;

/**
 * How many colors the console shows. Whatever produces console output renders its colors for this
 * level; the console prints output as it is.
 */
public final class ConsoleColorLevel {
    private static final ColorLevel LEVEL = ColorLevel.compute();

    private ConsoleColorLevel() {}

    /**
     * Gets the console's color level.
     *
     * @return the color level; {@link ColorLevel#NONE} when the console shows no colors
     */
    public static ColorLevel get() {
        return LEVEL;
    }
}
