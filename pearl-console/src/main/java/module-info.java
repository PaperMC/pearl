/**
 * The console: {@link io.papermc.pearl.console.PearlConsole}, its color level, and terminal shutdown.
 */
module io.papermc.pearl.console {
    requires transitive net.kyori.ansi;
    requires transitive org.jline.reader;
    requires transitive org.slf4j;
    requires static transitive org.jspecify;

    exports io.papermc.pearl.console;
}
