package io.papermc.pearl.console.log4j;

import io.papermc.pearl.console.TerminalShutdown;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.impl.Log4jContextFactory;
import org.apache.logging.log4j.core.util.DefaultShutdownCallbackRegistry;
import org.apache.logging.log4j.spi.LoggerContextFactory;

/**
 * Stops logging, then restores the terminal, when the host's shutdown is done, instead of whenever
 * Log4j's and JLine's own shutdown hooks happen to run.
 *
 * <p>The JVM runs shutdown hooks concurrently. By default, Log4j and JLine register hooks of their
 * own, which race the host's: logging can stop, or the terminal be restored, while the server is
 * still saving. A host calls {@link #disableDefaultHooks()} early, and {@link #shutdown()} at the end
 * of its own shutdown hook.</p>
 */
public final class ConsoleShutdown {
    private static boolean shutDown;

    private ConsoleShutdown() {}

    /**
     * Disables Log4j's and JLine's shutdown hooks. Call it before the console opens its terminal, and
     * set {@code shutdownHook="disable"} in the Log4j configuration as well: this removes Log4j's hook
     * for contexts started so far, but not for ones started later.
     */
    public static void disableDefaultHooks() {
        TerminalShutdown.disableDefaultHook();
        final LoggerContextFactory factory = LogManager.getFactory();
        if (factory instanceof Log4jContextFactory log4j
                && log4j.getShutdownCallbackRegistry() instanceof DefaultShutdownCallbackRegistry registry) {
            // Removes Log4j's JVM hook; contexts that registered with it are stopped by shutdown() instead.
            registry.stop();
        }
    }

    /**
     * Stops logging (flushing asynchronous appenders), then {@link TerminalShutdown#restore() restores
     * the terminal}. Only the first call does anything.
     */
    public static void shutdown() {
        synchronized (ConsoleShutdown.class) {
            if (shutDown) {
                return;
            }
            shutDown = true;
        }
        LogManager.shutdown();
        TerminalShutdown.restore();
    }
}
