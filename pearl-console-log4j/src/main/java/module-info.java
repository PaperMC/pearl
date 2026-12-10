/**
 * Log4j support for the console: its appender, pattern converters, pattern selector, and shutdown.
 */
module io.papermc.pearl.console.log4j {
    requires transitive io.papermc.pearl.console;
    requires transitive org.apache.logging.log4j.core;
    requires static transitive org.jspecify;

    exports io.papermc.pearl.console.log4j;
}
