package io.papermc.pearl.console;

import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.nio.charset.Charset;

/**
 * The process's real standard output, unaffected by {@link System#setOut} (servers redirect
 * {@code System.out} into their logger). For output before there is a {@link PearlConsole}.
 */
public final class StandardOutput {
    private static final PrintStream STDOUT = new PrintStream(
            new FileOutputStream(FileDescriptor.out),
            true,
            Charset.forName(System.getProperty("stdout.encoding", ""), Charset.defaultCharset()));

    static {
        // The classic Windows console renders escape sequences only once this is on.
        WindowsConsole.enableVirtualTerminalProcessing();
    }

    private StandardOutput() {}

    /**
     * Prints {@code text} as whole lines (adding a final line break if it has none).
     *
     * @param text the text, with colors rendered for {@link ConsoleColorLevel}
     */
    public static void printLines(final String text) {
        write(ConsoleText.withNewline(text));
    }

    /**
     * Writes {@code text} as it is.
     *
     * @param text the text, already rendered for the console
     */
    static void write(final String text) {
        synchronized (STDOUT) {
            STDOUT.print(text);
            STDOUT.flush();
        }
    }
}
