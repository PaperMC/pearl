package io.papermc.pearl.console;

import java.util.Objects;
import java.util.function.Consumer;
import org.jline.reader.LineReader;
import org.jline.reader.LineReaderBuilder;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;

/**
 * A server's console: reads commands from the process's terminal (or plain standard input) and
 * prints output above the prompt.
 *
 * <p>The console reads at a prompt in the process's terminal, or reads plain standard input and prints
 * to standard output when there is none; see {@link ConsoleMode} and {@link Builder#mode}.</p>
 *
 * <p>Output is printed as it is: whatever produces it renders its colors for
 * {@link ConsoleColorLevel}.</p>
 *
 * <p>Settings that only apply with a terminal, or only without one, are configured separately
 * ({@link Builder#terminal} and {@link Builder#plain}); the console uses whichever matches its
 * mode.</p>
 *
 * <p>Call {@link #stopping()} when the server starts shutting down: the prompt is erased, so the
 * shutdown log isn't interleaved with it and nothing is left on the screen afterwards.</p>
 */
public final class PearlConsole {
    private final Logger logger;
    private final CommandHandler commands;
    private final ConsoleBackend backend;

    private PearlConsole(final Logger logger, final CommandHandler commands, final ConsoleBackend backend) {
        this.logger = logger;
        this.commands = commands;
        this.backend = backend;
    }

    /**
     * Starts building a console.
     *
     * @return a new builder
     */
    public static Builder builder() {
        return new Builder();
    }

    /**
     * Reads commands until the console is {@link #stopping() stopping}. Blocks; run it on its own
     * thread. Without a terminal, reads lines from standard input until it ends.
     */
    public void run() {
        this.backend.read(this::runCommand);
    }

    /**
     * Prints {@code text} above the prompt, as whole lines: a final line break is added if it has
     * none, so the prompt is redrawn on its own line.
     *
     * @param text the text, with colors rendered for {@link ConsoleColorLevel}
     */
    public synchronized void printLines(final String text) {
        this.backend.printLines(text);
    }

    /**
     * The server is shutting down: erases the prompt, and stops running commands. Output keeps
     * reaching the console.
     */
    public synchronized void stopping() {
        this.backend.stopping();
    }

    /**
     * Passes an entered line to the command handler, logging it if it fails.
     *
     * @param line the entered line
     */
    private void runCommand(final String line) {
        try {
            this.commands.handle(line);
        } catch (final Exception e) {
            this.logger.error("Failed to run console command: {}", line, e);
        }
    }

    /**
     * Handles lines entered in the console. Blank lines and surrounding whitespace are passed on as
     * they are; what they mean is up to the host.
     */
    @FunctionalInterface
    public interface CommandHandler {
        /**
         * Handles an entered line, on the console's thread.
         *
         * @param line the line as entered, which may be blank or have surrounding whitespace
         * @throws Exception if the command fails; the console logs it and keeps reading
         */
        void handle(String line) throws Exception;
    }

    /**
     * Builds a {@link PearlConsole}. {@link #logger} and {@link #commands} are required.
     */
    public static final class Builder {
        // TerminalConsoleAppender's property, kept so existing setups keep working:
        // true is ConsoleMode.TERMINAL, false is ConsoleMode.PLAIN.
        private static final String JLINE_PROPERTY = "terminal.jline";

        private @Nullable Logger logger;
        private @Nullable CommandHandler commands;
        private @Nullable ConsoleMode mode;
        private final TerminalSettings terminal = new TerminalSettings();
        private final PlainSettings plain = new PlainSettings();

        private Builder() {}

        /**
         * Sets where failing commands and console input errors are reported. Required.
         *
         * @param logger the logger
         * @return this builder
         */
        public Builder logger(final Logger logger) {
            this.logger = Objects.requireNonNull(logger, "logger");
            return this;
        }

        /**
         * Sets what handles entered lines. Required.
         *
         * @param commands the command handler
         * @return this builder
         */
        public Builder commands(final CommandHandler commands) {
            this.commands = Objects.requireNonNull(commands, "commands");
            return this;
        }

        /**
         * Sets how the console reads and prints, overriding {@code -Dterminal.jline}. Unset, the console
         * uses the process's terminal if it has one, and plain standard input and output otherwise.
         *
         * @param mode the mode
         * @return this builder
         */
        public Builder mode(final ConsoleMode mode) {
            this.mode = Objects.requireNonNull(mode, "mode");
            return this;
        }

        /**
         * Configures how the console behaves when it has a terminal. Only used if it does.
         *
         * @param configure configures the terminal settings
         * @return this builder
         */
        public Builder terminal(final Consumer<TerminalSettings> configure) {
            Objects.requireNonNull(configure, "configure").accept(this.terminal);
            return this;
        }

        /**
         * Configures how the console behaves without a terminal, on plain standard input and output.
         * Only used if it has none.
         *
         * @param configure configures the plain settings
         * @return this builder
         */
        public Builder plain(final Consumer<PlainSettings> configure) {
            Objects.requireNonNull(configure, "configure").accept(this.plain);
            return this;
        }

        /**
         * Opens the terminal (unless the console is {@link ConsoleMode#PLAIN plain}) and builds the
         * console.
         *
         * @return the console
         * @throws NullPointerException if {@link #logger} or {@link #commands} wasn't set
         * @throws IllegalStateException if the {@linkplain TerminalSettings#reader reader factory}
         *     didn't build the reader from the builder it was given
         */
        public PearlConsole build() {
            final Logger logger = Objects.requireNonNull(this.logger, "logger is required");
            final CommandHandler commands = Objects.requireNonNull(this.commands, "commands is required");
            return new PearlConsole(logger, commands, this.openBackend(logger));
        }

        private ConsoleBackend openBackend(final Logger logger) {
            final ConsoleMode mode = this.mode != null ? this.mode : modeFromProperty(logger);
            if (mode != ConsoleMode.PLAIN) {
                final ConsoleBackend terminal = this.terminal.open(mode == ConsoleMode.TERMINAL, logger);
                if (terminal != null) {
                    return terminal;
                }
            }
            return this.plain.open(logger);
        }

        private static @Nullable ConsoleMode modeFromProperty(final Logger logger) {
            final String value = System.getProperty(JLINE_PROPERTY);
            if (value == null) {
                return null;
            } else if (value.equalsIgnoreCase("true")) {
                return ConsoleMode.TERMINAL;
            } else if (value.equalsIgnoreCase("false")) {
                return ConsoleMode.PLAIN;
            }
            logger.warn("Ignoring invalid {}={} (expected true or false)", JLINE_PROPERTY, value);
            return null;
        }

        /**
         * How a {@link PearlConsole} behaves when it has a terminal: see {@link Builder#terminal}.
         */
        public static final class TerminalSettings {
            private ReaderFactory readerFactory = LineReaderBuilder::build;
            private String prompt = "> ";
            private Consumer<String> onInterrupt = _ -> {};
            private Runnable onEndOfFile = () -> {};

            TerminalSettings() {}

            /**
             * Sets what builds the console's line reader. Defaults to a plain reader.
             *
             * @param readerFactory the reader factory
             * @return these settings
             */
            public TerminalSettings reader(final ReaderFactory readerFactory) {
                this.readerFactory = Objects.requireNonNull(readerFactory, "readerFactory");
                return this;
            }

            /**
             * Sets the prompt. Defaults to {@code "> "}.
             *
             * @param prompt the prompt
             * @return these settings
             */
            public TerminalSettings prompt(final String prompt) {
                this.prompt = Objects.requireNonNull(prompt, "prompt");
                return this;
            }

            /**
             * Sets what runs when the reader's {@value LineReader#INTERRUPT} widget ends a read, which
             * {@code ^C} is bound to by default; rebinding the key changes what runs this. The line being
             * edited is discarded, and the console keeps reading at a new prompt; to stop the server, start
             * stopping it and call {@link PearlConsole#stopping()}. Defaults to nothing.
             *
             * @param handler the handler, given the discarded line (empty if nothing was typed), run on the
             *     console's thread
             * @return these settings
             */
            public TerminalSettings onInterrupt(final Consumer<String> handler) {
                this.onInterrupt = Objects.requireNonNull(handler, "handler");
                return this;
            }

            /**
             * Sets what runs on {@code ^D} on an empty line. The console keeps reading; to stop the server,
             * start stopping it and call {@link PearlConsole#stopping()}. Defaults to nothing.
             *
             * @param handler the handler, run on the console's thread
             * @return these settings
             */
            public TerminalSettings onEndOfFile(final Runnable handler) {
                this.onEndOfFile = Objects.requireNonNull(handler, "handler");
                return this;
            }

            @Nullable
            ConsoleBackend open(final boolean forced, final Logger logger) {
                return TerminalBackend.open(
                        forced, this.readerFactory::create, this.prompt, this.onInterrupt, this.onEndOfFile, logger);
            }

            /**
             * Builds the console's line reader.
             */
            @FunctionalInterface
            public interface ReaderFactory {
                /**
                 * Configures {@code builder} (completer, highlighter, parser, history file, options, ...) and
                 * builds it. Key bindings can be added to the reader after it is built.
                 *
                 * @param builder a builder that already has the console's terminal
                 * @return the reader, built from {@code builder}
                 */
                LineReader create(LineReaderBuilder builder);
            }
        }

        /**
         * How a {@link PearlConsole} behaves without a terminal, on plain standard input and output: see
         * {@link Builder#plain}.
         */
        public static final class PlainSettings {
            private Runnable onInputEnd = () -> {};

            PlainSettings() {}

            /**
             * Sets what runs when standard input ends; the console then stops reading. Standard input also
             * ends right away for a server run with none (a service with {@code /dev/null} as input, or a
             * closed pipe), so this is no reason to stop the server. Defaults to nothing.
             *
             * @param handler the handler, run on the console's thread
             * @return these settings
             */
            public PlainSettings onInputEnd(final Runnable handler) {
                this.onInputEnd = Objects.requireNonNull(handler, "handler");
                return this;
            }

            ConsoleBackend open(final Logger logger) {
                return new PlainBackend(this.onInputEnd, logger);
            }
        }
    }
}
