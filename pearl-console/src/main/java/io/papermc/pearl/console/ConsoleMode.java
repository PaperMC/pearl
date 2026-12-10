package io.papermc.pearl.console;

/**
 * How a {@link PearlConsole} reads and prints. Without one chosen, the console uses
 * {@link #TERMINAL} if the process has a terminal (other than a dumb one), and {@link #PLAIN}
 * otherwise.
 */
public enum ConsoleMode {
    /**
     * A JLine terminal with a prompt and line editing; a dumb one if the process has only a dumb
     * terminal, or none.
     */
    TERMINAL,
    /**
     * Plain standard input and output.
     */
    PLAIN
}
