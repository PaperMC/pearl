package io.papermc.pearl.console;

import java.io.IOError;
import java.io.IOException;
import java.util.function.Consumer;
import java.util.function.Function;
import org.jline.reader.EndOfFileException;
import org.jline.reader.LineReader;
import org.jline.reader.LineReaderBuilder;
import org.jline.reader.UserInterruptException;
import org.jline.terminal.Terminal;
import org.jline.terminal.TerminalBuilder;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

/**
 * The console's backend on a JLine terminal and line reader: reads at a prompt and prints above it.
 */
final class TerminalBackend implements ConsoleBackend {
    private final Terminal terminal;
    private final LineReader reader;
    private final String prompt;
    private final Consumer<String> onInterrupt;
    private final Runnable onEndOfFile;
    private volatile boolean stopping;

    private TerminalBackend(
            final Terminal terminal,
            final LineReader reader,
            final String prompt,
            final Consumer<String> onInterrupt,
            final Runnable onEndOfFile) {
        this.terminal = terminal;
        this.reader = reader;
        this.prompt = prompt;
        this.onInterrupt = onInterrupt;
        this.onEndOfFile = onEndOfFile;
    }

    /**
     * Opens the process's terminal and builds its reader.
     *
     * @param forced whether the terminal mode was chosen rather than detected: then a dumb terminal is
     *     used too, including when the process has no terminal at all
     * @param readerFactory builds the line reader from a builder that has the terminal
     * @param prompt the prompt
     * @param onInterrupt runs when the reader's interrupt widget ends a read, given the discarded line
     * @param onEndOfFile runs on end of file at the prompt
     * @param logger where to report failing to open the terminal
     * @return the backend, or {@code null} if it failed to open, or (unless {@code forced}) the
     *     process has no terminal or only a dumb one
     * @throws IllegalStateException if the reader factory didn't build the reader from the builder it
     *     was given
     */
    static @Nullable TerminalBackend open(
            final boolean forced,
            final Function<LineReaderBuilder, LineReader> readerFactory,
            final String prompt,
            final Consumer<String> onInterrupt,
            final Runnable onEndOfFile,
            final Logger logger) {
        // ^C reaches the reader only as a key, bound to its interrupt widget. JLine's software signals would also raise
        // it as a signal, and then one ^C can interrupt two reads (jline/jline3#2488).
        if (System.getProperty(TerminalBuilder.PROP_SOFTWARE_SIGNALS) == null) {
            System.setProperty(TerminalBuilder.PROP_SOFTWARE_SIGNALS, "false");
        }
        final Terminal terminal;
        try {
            terminal = TerminalBuilder.builder().system(true).dumb(forced).build();
        } catch (final IllegalStateException _) {
            // No terminal: JLine refuses to fall back to a dumb one unless asked.
            logger.info("No terminal; using plain console input and output");
            return null;
        } catch (final IOException e) {
            logger.error("Failed to open the terminal; using plain console input and output", e);
            return null;
        }
        if (!forced && isDumb(terminal)) {
            // Without the terminal's capabilities JLine can't edit lines or keep the prompt below output.
            logger.info("Dumb terminal; using plain console input and output");
            try {
                terminal.close();
            } catch (final IOException e) {
                logger.warn("Failed to close the dumb terminal", e);
            }
            return null;
        }
        final LineReader reader =
                readerFactory.apply(LineReaderBuilder.builder().terminal(terminal));
        if (reader.getTerminal() != terminal) {
            throw new IllegalStateException("ReaderFactory must build the reader from the builder it is given");
        }
        return new TerminalBackend(terminal, reader, prompt, onInterrupt, onEndOfFile);
    }

    private static boolean isDumb(final Terminal terminal) {
        return Terminal.TYPE_DUMB.equals(terminal.getType()) || Terminal.TYPE_DUMB_COLOR.equals(terminal.getType());
    }

    @Override
    public void read(final Consumer<String> lines) {
        while (!this.stopping) {
            final String line;
            try {
                line = this.reader.readLine(this.prompt);
            } catch (final UserInterruptException e) {
                this.onInterrupt.accept(e.getPartialLine());
                continue;
            } catch (final EndOfFileException _) {
                this.onEndOfFile.run();
                continue;
            } catch (final RuntimeException | IOError e) {
                if (this.stopping) {
                    return; // the terminal was closed under us
                }
                throw e;
            }
            if (!this.stopping) {
                lines.accept(line);
            }
        }
    }

    @Override
    public void printLines(final String text) {
        if (this.stopping) {
            // Erase the prompt (if the read loop brought it back), and don't bring it back.
            this.erasePrompt();
            this.terminal.writer().print(ConsoleText.withNewline(text));
            this.terminal.flush();
        } else {
            this.printAbove(text);
        }
    }

    @Override
    public void stopping() {
        this.stopping = true;
        this.erasePrompt();
    }

    private void erasePrompt() {
        if (!this.reader.isReading()) {
            return;
        }
        try {
            this.reader.callWidget(LineReader.CLEAR);
            this.terminal.flush();
        } catch (final IllegalStateException _) {
            // the read just finished
        }
    }

    /**
     * Prints {@code text} above the prompt as one frame. Clearing the prompt, printing, and redrawing the prompt are
     * separate writes; in a synchronized update (DEC mode 2026) supporting terminals render them together, instead of
     * briefly showing the cleared prompt line. Other terminals ignore it, and JLine skips it for dumb terminals.
     *
     * @param text the text, already rendered for the console
     */
    private void printAbove(final String text) {
        this.terminal.beginSynchronizedUpdate();
        try {
            this.reader.printAbove(text);
        } finally {
            this.terminal.endSynchronizedUpdate();
            this.terminal.flush();
        }
    }
}
