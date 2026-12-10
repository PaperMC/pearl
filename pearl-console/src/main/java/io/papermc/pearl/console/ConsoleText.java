package io.papermc.pearl.console;

/**
 * Rules for text printed to the console, shared by every way it's printed.
 */
final class ConsoleText {
    private ConsoleText() {}

    /**
     * Ends {@code text} with a line break, adding one if it has none. The same rule as JLine's
     * {@code printAbove}, so every mode prints whole lines.
     *
     * @param text the text
     * @return {@code text}, ending in a line break
     */
    static String withNewline(final String text) {
        final boolean endsWithNewline = text.endsWith("\n") || text.endsWith("\n\033[m") || text.endsWith("\n\033[0m");
        return endsWithNewline ? text : text + System.lineSeparator();
    }
}
