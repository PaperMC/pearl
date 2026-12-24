# pearl

[![license](https://img.shields.io/badge/license-MIT-blue)](LICENSE)

An interactive console for Java servers and other long-running programs.

## What pearl does

pearl runs the console of a server or any other long-running Java program that takes commands. In a terminal, it reads
commands with a JLine line reader and prints log output above the prompt, so what you're typing stays at the bottom
while the server logs. Without a terminal, such as under a service manager or a hosting panel, it reads and writes plain
lines on standard input and output instead. Colors follow what the console can show. On shutdown, the prompt is cleared
and logging keeps going until the server has finished stopping.

Paper, Velocity, and Better Fabric Console use pearl for their consoles.

pearl leaves each job to the library that already does it. Your server builds the `LineReader`, so completion,
highlighting, history, and key bindings are configured the usual JLine way. Logging goes through an ordinary Log4j
appender and pattern converters, configured in `log4j2.xml`.

| Module | What it has |
|--------|-------------|
| `pearl-console` | The console: `PearlConsole`, color level detection, and terminal shutdown. Depends on `jline-reader`, `slf4j-api`, and kyori's `ansi`. |
| `pearl-console-log4j` | Log4j support: the `PearlConsole` appender, pattern converters, a pattern selector, and shutdown. Depends on `pearl-console` and `log4j-core`. |
| `pearl-bom` | A bill of materials: import it as a platform to get matching versions of all pearl modules without giving each one a version. |

## Adding pearl

pearl requires Java 25 and is published to PaperMC's repository.

```kotlin
repositories {
    maven("https://repo.papermc.io/repository/maven-public/")
}

dependencies {
    implementation(platform("io.papermc.pearl:pearl-bom:0.0.2"))
    implementation("io.papermc.pearl:pearl-console-log4j")
    runtimeOnly("org.jline:jline-terminal-ffm:4.7.1")
}
```

pearl depends only on `jline-reader`, so choose a JLine terminal provider yourself, normally `jline-terminal-ffm`. Run
with `--enable-native-access=ALL-UNNAMED` so the JVM allows its native calls, and pearl's own on Windows, or
`org.jline.terminal.ffm,io.papermc.pearl.console` instead of `ALL-UNNAMED` on the module path. Without a provider, JLine
falls back to its exec provider, which is slower and runs external commands like `stty`.

The modules are named `io.papermc.pearl.console` and `io.papermc.pearl.console.log4j`, and work on the class path or
the module path.

## Try it

`pearl-sandbox` is a fake server for trying the console: it logs a tick every couple of seconds, and its commands log
in color, so you can see how output and the prompt behave.

```sh
pearl-sandbox/run.sh
```

The script builds the sandbox and runs it in your terminal, from `run/`. `help` lists its commands, `say` takes
MiniMessage (`say <gradient:#0f4f4a:#5fd3b3>hello`), and `stop` or `^D` stops it. JVM options go in
`PEARL_SANDBOX_OPTS`; for example, `PEARL_SANDBOX_OPTS=-Dterminal.jline=false` runs it without a terminal.

## Embedding the console

### Shutdown hooks

The JVM runs shutdown hooks concurrently, and Log4j and JLine each register one. When a service manager stops the
server, they race the server's own hook: logging can stop, or the terminal be restored, while the server is still
saving. pearl leaves shutdown to your hook instead. Call this first, before logging or the console starts:

```java
ConsoleShutdown.disableDefaultHooks();
Runtime.getRuntime().addShutdownHook(new Thread(() -> {
    server.stopAndWait();
    ConsoleShutdown.shutdown(); // stops Log4j, flushing async appenders, then restores the terminal
}));
```

Also set `shutdownHook="disable"` in your Log4j configuration, which covers logger contexts started later.

Servers that don't use Log4j can use `TerminalShutdown` from `pearl-console` instead, which does the JLine part:
`disableDefaultHook()` and `restore()`.

### Building the console

```java
PearlConsole.Builder builder = PearlConsole.builder()
        .logger(logger) // where pearl reports its own problems, like a command that throws
        .commands(server::runCommand) // each line as entered, blank or not, on the console's thread
        // Used with a terminal:
        .terminal(terminal -> terminal.prompt("> ")
                .reader(builder -> {
                    LineReader reader = builder.variable(LineReader.HISTORY_FILE, Path.of(".console_history"))
                            .completer(completer)
                            .highlighter(highlighter)
                            .parser(parser)
                            .build();
                    ConsoleKeys.bindKeypad(reader); // see "Keys"
                    return reader;
                })
                // ^C discards the line being typed; on an empty line, it stops the server here
                .onInterrupt(line -> {
                    if (line.isEmpty()) {
                        server.runCommand("stop");
                    }
                })
                // ^D on an empty line
                .onEndOfFile(() -> server.runCommand("stop")))
        // Used without a terminal. Input ends at once for a server started without any, so don't stop here.
        .plain(plain -> plain.onInputEnd(() -> logger.info("Console input ended")));
if (noJline) {
    builder.mode(ConsoleMode.PLAIN); // see "Choosing a mode"
}
PearlConsole console = builder.build();
PearlConsoleAppender.attach(console);
new Thread(console::run, "Console thread").start();

// When the server starts stopping: erases the prompt and stops running commands.
console.stopping();
```

The console uses only the settings for its mode: `terminal(...)` or `plain(...)`. The reader factory gets a builder that
already has the terminal.

### Printing

`PearlConsoleAppender.attach` sends the `PearlConsole` appenders' output to the console; before that, and after
`detach`, they write to standard output. To print without Log4j, call `console.printLines(text)`: it prints above the
prompt as whole lines, adding a final line break if there isn't one, in a single update that terminals supporting
synchronized output (DEC mode 2026) draw without flashing the prompt. Render colors in the text for
`ConsoleColorLevel.get()`, the console's color level; the console prints text as it is.

### Choosing a mode

`build()` picks the first of these that's set:

1. The server's `mode(ConsoleMode.TERMINAL)` or `mode(ConsoleMode.PLAIN)`, for its own flags like `--nojline`.
2. `-Dterminal.jline=true` (terminal) or `false` (plain).
3. Detection: a terminal if the process has one, plain otherwise. A dumb terminal (`TERM=dumb`) counts as plain, since
   JLine can't edit lines or keep the prompt below output there.

A forced terminal mode with no terminal to open uses a dumb terminal.

### Keys

In terminal mode, pearl binds these keys at the prompt:

| Key | Does |
|-----|------|
| `^C` | Discards the line being typed and runs `onInterrupt` with it. The example above stops the server when the line is empty. |
| `^D` | On an empty line, runs `onEndOfFile`. |
| `^\`, `^Z` | Nothing. To send the server a signal, use `kill`. |

These are keys, not signals. pearl sets `org.jline.terminal.softwareSignals=false` before opening the terminal, unless
it's already set: with software signals on, JLine raises `^C` as a signal as well as passing it to the reader, and one
press can interrupt two reads ([jline/jline3#2488](https://github.com/jline/jline3/issues/2488)).

The numeric keypad needs one more call. JLine puts the terminal in application keypad mode while reading, where many
terminals send escape sequences for keypad keys that JLine doesn't bind, so they type stray letters instead. Call
`ConsoleKeys.bindKeypad(reader)` in the reader factory, after building the reader, as the example does, and the keypad
types digits and operators and its Enter submits the line.

## Log4j configuration

```xml
<?xml version="1.0" encoding="UTF-8"?>
<!-- shutdownHook="disable": the server's own shutdown hook stops logging, with ConsoleShutdown.shutdown(), once the
     server has stopped. ConsoleShutdown.disableDefaultHooks() removes Log4j's hook too, but only for contexts that
     are already running, so this covers the rest. -->
<Configuration status="WARN" shutdownHook="disable">
  <Appenders>
    <PearlConsole name="Console">
      <PatternLayout pattern="%pearlHighlight{[%d{HH:mm:ss} %level]:} %msg%n"/>
    </PearlConsole>
    <RollingRandomAccessFile name="File" fileName="logs/latest.log" filePattern="logs/%d{yyyy-MM-dd}-%i.log.gz">
      <PatternLayout pattern="[%d{HH:mm:ss}] [%t/%level]: %pearlStripAnsi{%msg}%n"/>
      <Policies>
        <TimeBasedTriggeringPolicy/>
        <OnStartupTriggeringPolicy/>
      </Policies>
    </RollingRandomAccessFile>
    <Async name="Async">
      <AppenderRef ref="Console"/>
      <AppenderRef ref="File"/>
    </Async>
  </Appenders>
  <Loggers>
    <Root level="info">
      <AppenderRef ref="Async"/>
    </Root>
  </Loggers>
</Configuration>
```

`<PearlConsole>` is the console's appender. It formats each event with its layout and prints it through the attached
console, above the prompt. Until a console is attached, and after it's detached, it prints to the process's real
standard output instead, even if `System.out` has been redirected into logging, so nothing logged at startup is lost.
It takes the usual appender settings: `name`, a layout, a filter, and `ignoreExceptions`.

pearl's converters color their output for the console's color level (`ConsoleColorLevel`), so the same configuration
works whether the console shows full color, 256 colors, 16, or none, and hex colors become the closest color it can
show. Log4j's own `%highlight` and `%style` decide on colors once, when the configuration loads, and always write hex
colors as 24-bit color, so use pearl's for the console. Messages can carry colors of their own, rendered for the
console's level, so log files use `%pearlStripAnsi` to remove them.

| Converter | Does |
|-----------|------|
| `%pearlHighlight{pattern}{LEVEL=style, ...}` | Colors `pattern` by level. By default, errors are bold red and warnings bold yellow. Options set a style per level (`{WARN=#ffaa00, INFO=green}`) or start from Log4j's presets (`{STYLE=default}`, `{STYLE=logback}`). |
| `%pearlStyle{pattern}{style}` | Styles `pattern`, like `%pearlStyle{%logger}{cyan}`. |
| `%pearlLegacyMinecraftFormatting{pattern}` | Turns Minecraft's legacy `§` formatting codes, including `§#rrggbb`, into colors. Strips them without colors, or always with `{strip}`. |
| `%pearlStripAnsi{pattern}` | Removes ANSI escape sequences, for log files. |

Styles are words separated by spaces: colors (`red`, `bright_red`, `bg_red`, `default`, ...), hex colors (`#ff8800`,
`bg_#202020`), which become the closest color the console can show, and attributes (`bold`, `dim`, `underline`,
`blink`, `reverse`, `hidden`, `normal`).

`<PearlLoggerNamePatternSelector>` picks a pattern by logger name; Log4j's own selectors pick by level, marker, or
script. Keys are logger names separated by commas, where a name ending in `.` matches the whole package and an empty
name matches the root logger. Loggers that match none of them use the default pattern:

```xml
<PatternLayout>
  <PearlLoggerNamePatternSelector defaultPattern="%pearlHighlight{[%d{HH:mm:ss} %level]:} [%logger] %msg%n">
    <PatternMatch key=",com.example." pattern="%pearlHighlight{[%d{HH:mm:ss} %level]:} %msg%n"/>
  </PearlLoggerNamePatternSelector>
</PatternLayout>
```

### System properties

| Property | Does |
|----------|------|
| `terminal.jline` | `true` or `false` forces terminal or plain mode. |
| [`net.kyori.ansi.colorLevel`](https://docs.papermc.io/adventure/serializer/ansi/#usage) | Overrides color detection: `none`, `indexed8`, `indexed16`, `indexed256`, or `truecolor`. Useful for a panel that shows colors but starts the server without a terminal. |
| `terminal.ansi` | `false` turns colors off. |
| `terminal.keepMinecraftFormatting` | `true` leaves legacy `§` codes in the output as they are. |
| `org.jline.terminal.softwareSignals` | Left as set; pearl sets it to `false` otherwise (see [Keys](#keys)). |

### Coming from TerminalConsoleAppender

| TerminalConsoleAppender | pearl |
|-------------------------|-------|
| `<TerminalConsole>` | `<PearlConsole>` |
| `<LoggerNamePatternSelector>` | `<PearlLoggerNamePatternSelector>` |
| `%highlightError` | `%pearlHighlight` |
| `%minecraftFormatting` | `%pearlLegacyMinecraftFormatting` |
| `%stripAnsi` | `%pearlStripAnsi` |
| `terminal.ansi=true` | `net.kyori.ansi.colorLevel` |
| `${tca:disableAnsi}` with `%highlight` or `%style` | `%pearlHighlight` or `%pearlStyle`, which follow the console's color level |

`terminal.jline`, `terminal.keepMinecraftFormatting`, and `terminal.ansi=false` work as before.

`SimpleTerminalConsole` disabled JLine's event expansion, which expands `!!` and removes backslashes. pearl leaves the
reader's options to you, so to keep it off, set `LineReader.Option.DISABLE_EVENT_EXPANSION` in your reader factory.

## Building

```sh
./gradlew build            # compiles, tests, and checks formatting
./gradlew immaculateApply  # formats the code with palantir-java-format
pearl-sandbox/run.sh       # builds and runs the sandbox
```

## License

pearl is released under the [MIT License](LICENSE).

Parts of its Log4j support are adapted from Minecrell's
[TerminalConsoleAppender](https://github.com/Minecrell/TerminalConsoleAppender), which gave Minecraft servers their
JLine consoles for years.
