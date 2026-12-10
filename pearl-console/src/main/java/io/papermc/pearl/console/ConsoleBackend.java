package io.papermc.pearl.console;

import java.util.function.Consumer;

/**
 * What a console runs on in one {@link ConsoleMode mode}: reads lines (with the mode's prompt and
 * handlers) and prints output, on a terminal or on plain standard input and output.
 */
interface ConsoleBackend {
    /**
     * Reads lines until {@link #stopping()} or the input ends. Blocks.
     *
     * @param lines receives each entered line, on the reading thread
     */
    void read(Consumer<String> lines);

    /**
     * Prints {@code text} as whole lines (see {@link ConsoleText#withNewline}). Calls are serialized
     * with each other and with {@link #stopping()}.
     *
     * @param text the text, already rendered for the console
     */
    void printLines(String text);

    /**
     * The server is shutting down: stops passing on lines, and erases the prompt, if there is one, for
     * good. Calls are serialized with {@link #printLines}.
     */
    void stopping();
}
