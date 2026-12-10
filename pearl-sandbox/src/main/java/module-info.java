module io.papermc.pearl.sandbox {
    requires io.papermc.pearl.console.log4j;
    requires net.kyori.adventure.text.logger.slf4j;
    requires net.kyori.adventure.text.minimessage;
    requires net.kyori.adventure.text.serializer.ansi;
    requires static org.jspecify;

    provides net.kyori.adventure.text.logger.slf4j.ComponentLoggerProvider with
            io.papermc.pearl.sandbox.SandboxComponentLoggerProvider;
}
