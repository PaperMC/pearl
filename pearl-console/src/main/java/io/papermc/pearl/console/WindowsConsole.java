package io.papermc.pearl.console;

import static java.lang.foreign.ValueLayout.ADDRESS;
import static java.lang.foreign.ValueLayout.JAVA_INT;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.invoke.MethodHandle;
import java.util.Locale;
import org.jspecify.annotations.Nullable;

/**
 * Turns on virtual terminal processing for a Windows console on standard output, so it renders ANSI
 * escape sequences. The classic Windows console only renders them once a program turns this on; JLine
 * does when it opens its terminal, but output can come before that, or without it.
 */
final class WindowsConsole {
    private static final boolean WINDOWS =
            System.getProperty("os.name", "").toLowerCase(Locale.ROOT).startsWith("windows");
    private static final int STD_OUTPUT_HANDLE = -11;
    private static final int ENABLE_VIRTUAL_TERMINAL_PROCESSING = 0x0004;

    private static @Nullable MemorySegment changedHandle;
    private static int originalMode;

    private WindowsConsole() {}

    /**
     * Turns on virtual terminal processing for standard output, if it's a Windows console without it.
     */
    static synchronized void enableVirtualTerminalProcessing() {
        if (!WINDOWS) {
            return;
        }
        try (Arena arena = Arena.ofConfined()) {
            final MemorySegment handle = (MemorySegment) Kernel32.GET_STD_HANDLE.invokeExact(STD_OUTPUT_HANDLE);
            final MemorySegment mode = arena.allocate(JAVA_INT);
            if ((int) Kernel32.GET_CONSOLE_MODE.invokeExact(handle, mode) == 0) {
                return; // not a console: redirected, or none
            }
            final int current = mode.get(JAVA_INT, 0);
            if ((current & ENABLE_VIRTUAL_TERMINAL_PROCESSING) != 0) {
                return;
            }
            if ((int) Kernel32.SET_CONSOLE_MODE.invokeExact(handle, current | ENABLE_VIRTUAL_TERMINAL_PROCESSING)
                    != 0) {
                changedHandle = handle;
                originalMode = current;
            }
        } catch (final Throwable _) {
            // Native calls unavailable: the console stays as it is.
        }
    }

    /**
     * Puts back the console mode {@link #enableVirtualTerminalProcessing()} changed, if it changed it.
     */
    static synchronized void restore() {
        final MemorySegment handle = changedHandle;
        if (handle == null) {
            return;
        }
        changedHandle = null;
        try {
            final int _ = (int) Kernel32.SET_CONSOLE_MODE.invokeExact(handle, originalMode);
        } catch (final Throwable _) {
            // The console may be gone already; nothing left to restore.
        }
    }

    /**
     * The kernel32 functions used, looked up when first needed, so other platforms never load them.
     */
    @SuppressWarnings("restricted") // native access is required, as for JLine's provider
    private static final class Kernel32 {
        private static final MethodHandle GET_STD_HANDLE;
        private static final MethodHandle GET_CONSOLE_MODE;
        private static final MethodHandle SET_CONSOLE_MODE;

        static {
            final Linker linker = Linker.nativeLinker();
            final SymbolLookup kernel32 = SymbolLookup.libraryLookup("kernel32", Arena.global());
            GET_STD_HANDLE = linker.downcallHandle(
                    kernel32.findOrThrow("GetStdHandle"), FunctionDescriptor.of(ADDRESS, JAVA_INT));
            GET_CONSOLE_MODE = linker.downcallHandle(
                    kernel32.findOrThrow("GetConsoleMode"), FunctionDescriptor.of(JAVA_INT, ADDRESS, ADDRESS));
            SET_CONSOLE_MODE = linker.downcallHandle(
                    kernel32.findOrThrow("SetConsoleMode"), FunctionDescriptor.of(JAVA_INT, ADDRESS, JAVA_INT));
        }

        private Kernel32() {}
    }
}
