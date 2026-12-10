/**
 * Log4j support for {@link io.papermc.pearl.console.PearlConsole}.
 *
 * <ul>
 *   <li>{@link io.papermc.pearl.console.log4j.PearlConsoleAppender}: the {@code <PearlConsole>}
 *   appender, which logs to the console.</li>
 *   <li>{@link io.papermc.pearl.console.log4j.PearlHighlightConverter} and
 *   {@link io.papermc.pearl.console.log4j.PearlStyleConverter}: Log4j's {@code %highlight} and
 *   {@code %style}, following the console's color level.</li>
 *   <li>{@link io.papermc.pearl.console.log4j.PearlLegacyMinecraftFormattingConverter}: legacy
 *   formatting codes, for the console's color level.</li>
 *   <li>{@link io.papermc.pearl.console.log4j.PearlStripAnsiConverter}: removes color codes, for log
 *   files.</li>
 *   <li>{@link io.papermc.pearl.console.log4j.PearlLoggerNamePatternSelector}: picks a pattern by
 *   logger name.</li>
 *   <li>{@link io.papermc.pearl.console.log4j.ConsoleShutdown}: stops logging, then restores the
 *   terminal, at the end of the host's shutdown hook.</li>
 * </ul>
 */
@NullMarked
package io.papermc.pearl.console.log4j;

import org.jspecify.annotations.NullMarked;
