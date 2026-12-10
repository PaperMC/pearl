package io.papermc.pearl.console;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.Charset;
import java.util.function.Consumer;
import org.slf4j.Logger;

/**
 * The console's backend without a terminal: reads plain standard input and prints to standard
 * output.
 */
final class PlainBackend implements ConsoleBackend {
    private final Runnable onEnd;
    private final Logger logger;
    private volatile boolean stopping;

    /**
     * Creates plain standard input and output.
     *
     * @param onEnd runs when standard input ends
     * @param logger where to report failing to read standard input
     */
    PlainBackend(final Runnable onEnd, final Logger logger) {
        this.onEnd = onEnd;
        this.logger = logger;
    }

    @Override
    public void read(final Consumer<String> lines) {
        final Charset charset = Charset.forName(System.getProperty("stdin.encoding", ""), Charset.defaultCharset());
        try (BufferedReader in = new BufferedReader(new InputStreamReader(System.in, charset))) {
            while (!this.stopping) {
                final String line = in.readLine();
                if (line == null) {
                    this.onEnd.run();
                    return;
                }
                if (!this.stopping) {
                    lines.accept(line);
                }
            }
        } catch (final IOException e) {
            this.logger.error("Failed to read console input", e);
        }
    }

    @Override
    public void printLines(final String text) {
        StandardOutput.write(ConsoleText.withNewline(text));
    }

    @Override
    public void stopping() {
        this.stopping = true;
    }
}
