/**
 * A server console: {@link io.papermc.pearl.console.PearlConsole} reads lines at a prompt in the
 * process's terminal and prints output above it, or uses plain standard input and output when there
 * is no terminal (see {@link io.papermc.pearl.console.ConsoleMode}).
 *
 * <p>{@link io.papermc.pearl.console.ConsoleColorLevel} is the color level console output is rendered
 * for, {@link io.papermc.pearl.console.StandardOutput} prints to the process's real standard
 * output before there is a console, {@link io.papermc.pearl.console.ConsoleKeys} fixes up key
 * bindings for the line reader, and {@link io.papermc.pearl.console.TerminalShutdown} restores the
 * terminal at the end of the host's shutdown hook.</p>
 */
@NullMarked
package io.papermc.pearl.console;

import org.jspecify.annotations.NullMarked;
