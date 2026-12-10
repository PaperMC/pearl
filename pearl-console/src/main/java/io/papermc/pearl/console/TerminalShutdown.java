package io.papermc.pearl.console;

import org.jline.utils.ShutdownHooks;

/**
 * Restores the terminal when the host's shutdown is done, instead of whenever JLine's own shutdown
 * hook happens to run.
 *
 * <p>The JVM runs shutdown hooks concurrently. By default, JLine registers one that restores the
 * terminal, which races the host's own shutdown hook: the terminal can be restored while the server
 * is still saving and logging. A host calls {@link #disableDefaultHook()} early, and
 * {@link #restore()} at the end of its own shutdown hook, after its logging has stopped.</p>
 */
public final class TerminalShutdown {
    private static boolean restored;

    private TerminalShutdown() {}

    /**
     * Disables JLine's shutdown hook. Call it before the console opens its terminal.
     */
    public static void disableDefaultHook() {
        System.setProperty(ShutdownHooks.PROP_DISABLE_SHUTDOWN_HOOK, "true");
    }

    /**
     * Runs JLine's cleanup, which restores the terminal, then puts back the Windows console mode
     * {@link StandardOutput} changed, if it did. Only the first call does anything.
     */
    public static void restore() {
        synchronized (TerminalShutdown.class) {
            if (restored) {
                return;
            }
            restored = true;
        }
        ShutdownHooks.runTasks();
        WindowsConsole.restore();
    }
}
