package io.papermc.pearl.sandbox;

import static net.kyori.adventure.text.Component.space;
import static net.kyori.adventure.text.Component.text;
import static net.kyori.adventure.text.format.NamedTextColor.AQUA;
import static net.kyori.adventure.text.format.NamedTextColor.BLUE;
import static net.kyori.adventure.text.format.NamedTextColor.GRAY;
import static net.kyori.adventure.text.format.NamedTextColor.GREEN;
import static net.kyori.adventure.text.format.NamedTextColor.RED;
import static net.kyori.adventure.text.format.NamedTextColor.YELLOW;
import static net.kyori.adventure.text.format.TextDecoration.BOLD;
import static net.kyori.adventure.text.format.TextDecoration.UNDERLINED;
import static net.kyori.adventure.text.minimessage.MiniMessage.miniMessage;

import io.papermc.pearl.console.ConsoleColorLevel;
import io.papermc.pearl.console.ConsoleKeys;
import io.papermc.pearl.console.PearlConsole;
import io.papermc.pearl.console.log4j.ConsoleShutdown;
import io.papermc.pearl.console.log4j.PearlConsoleAppender;
import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import net.kyori.adventure.text.logger.slf4j.ComponentLogger;
import org.jline.reader.LineReader;
import org.jline.reader.impl.completer.StringsCompleter;
import org.jline.terminal.Terminal;
import org.jline.utils.InfoCmp;

/**
 * A fake server for poking at pearl: a console fed by Log4j through {@link PearlConsoleAppender},
 * stopping the way a server should (on {@code stop}, {@code ^D}, or SIGTERM).
 */
public final class PearlSandbox {
    private static final String[] COMMANDS = {"help", "info", "say", "warn", "error", "colors", "ticks", "stop"};

    private final ComponentLogger logger;
    private final CountDownLatch stopRequested = new CountDownLatch(1);
    private final CountDownLatch stopped = new CountDownLatch(1);
    private final AtomicBoolean ticks = new AtomicBoolean(true);
    private final AtomicLong tick = new AtomicLong();

    private PearlSandbox(final ComponentLogger logger) {
        this.logger = logger;
    }

    public static void main(final String[] args) throws Exception {
        // First, before logging starts: keep logging and the terminal until the sandbox has stopped.
        ConsoleShutdown.disableDefaultHooks();
        final PearlSandbox instance = new PearlSandbox(ComponentLogger.logger("pearl-sandbox"));
        Runtime.getRuntime()
                .addShutdownHook(Thread.ofPlatform()
                        .name("pearl-sandbox Shutdown")
                        .unstarted(() -> {
                            instance.stopRequested.countDown();
                            try {
                                instance.stopped.await(10, TimeUnit.SECONDS);
                            } catch (final InterruptedException _) {
                                // give up waiting
                            } finally {
                                ConsoleShutdown.shutdown();
                            }
                        }));
        instance.run();
    }

    private void run() throws Exception {
        final PearlConsole console = PearlConsole.builder()
                .logger(this.logger)
                .commands(this::dispatch)
                .terminal(terminal -> terminal.reader(builder -> {
                            final LineReader reader = builder.appName("pearl-sandbox")
                                    .variable(LineReader.HISTORY_FILE, Path.of(".sandbox_history"))
                                    .completer(new StringsCompleter(COMMANDS))
                                    .option(LineReader.Option.DISABLE_EVENT_EXPANSION, true)
                                    .option(LineReader.Option.INSERT_TAB, false)
                                    .build();
                            ConsoleKeys.bindKeypad(reader);
                            this.logTerminal(reader.getTerminal());
                            return reader;
                        })
                        .onInterrupt(line -> {
                            if (line.isEmpty()) {
                                this.stopRequested.countDown();
                            }
                        })
                        .onEndOfFile(this.stopRequested::countDown))
                .build();
        PearlConsoleAppender.attach(console);
        Thread.ofPlatform().name("console").daemon().start(console::run);

        try (ScheduledExecutorService ticker = Executors.newSingleThreadScheduledExecutor(
                Thread.ofPlatform().name("ticker").daemon().factory())) {
            ticker.scheduleAtFixedRate(
                    () -> {
                        if (this.ticks.get()) {
                            this.logger.info("tick {}", this.tick.incrementAndGet());
                        }
                    },
                    2,
                    2,
                    TimeUnit.SECONDS);
            this.stopRequested.await();
        }

        // Like a server stopping: erase the prompt, then log while saving.
        console.stopping();
        this.logger.info("Stopping the sandbox");
        for (int i = 1; i <= 3; i++) {
            Thread.sleep(300);
            this.logger.info("Saving... {}/3", i);
        }
        this.logger.info("Stopped");
        this.stopped.countDown();
        System.exit(0);
    }

    private void logTerminal(final Terminal terminal) {
        this.logger.info(
                "Terminal {}: type={} size={}x{} max_colors={} COLORTERM={}",
                terminal.getClass().getSimpleName(),
                terminal.getType(),
                terminal.getSize().getColumns(),
                terminal.getSize().getRows(),
                terminal.getNumericCapability(InfoCmp.Capability.max_colors),
                terminal.getenv("COLORTERM"));
    }

    private void dispatch(final String input) {
        final String line = input.trim();
        if (line.isEmpty()) {
            return;
        }
        final String command = line.split("\\s+", 2)[0];
        final String rest = line.length() > command.length()
                ? line.substring(command.length()).trim()
                : "";
        switch (command) {
            case "help" ->
                this.logger.info(text().append(
                                text("commands: ", GRAY),
                                text(String.join(", ", COMMANDS)),
                                text(" (^C on an empty line, or ^D, stops)", GRAY))
                        .build());
            case "info" ->
                this.logger.info(text().append(
                                text("color level "),
                                text(ConsoleColorLevel.get().name(), AQUA))
                        .build());
            case "say" ->
                this.logger.info(text().append(text("<console> "), miniMessage().deserialize(rest))
                        .build());
            case "warn" -> this.logger.warn("console warns: {}", rest.isEmpty() ? "careful" : rest);
            case "error" ->
                this.logger.error(
                        "console reports a failure", new IllegalStateException(rest.isEmpty() ? "example" : rest));
            case "colors" -> {
                this.logger.info(miniMessage().deserialize("<gradient:#5e4fa2:#f79459:#ff5555>" + "\u2588".repeat(64)));
                this.logger.info(text().append(text("red ", RED), text("green ", GREEN), text("blue ", BLUE))
                        .append(text("bold", YELLOW, BOLD), space(), text("underlined", YELLOW, UNDERLINED))
                        .build());
            }
            case "ticks" -> {
                final boolean on = !this.ticks.getAndSet(!this.ticks.get());
                this.logger.info(text().append(text("ticks "), on ? text("on", GREEN) : text("off", RED))
                        .build());
            }
            case "stop" -> {
                this.logger.info("Stop requested from the console");
                this.stopRequested.countDown();
            }
            default -> this.logger.info(text("unknown command: " + command + " (try help)", RED));
        }
    }
}
