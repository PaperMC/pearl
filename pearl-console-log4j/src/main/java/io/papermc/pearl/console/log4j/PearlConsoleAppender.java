package io.papermc.pearl.console.log4j;

import io.papermc.pearl.console.PearlConsole;
import io.papermc.pearl.console.StandardOutput;
import java.io.Serializable;
import java.util.Objects;
import org.apache.logging.log4j.core.Appender;
import org.apache.logging.log4j.core.Core;
import org.apache.logging.log4j.core.Filter;
import org.apache.logging.log4j.core.Layout;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;
import org.apache.logging.log4j.core.config.plugins.Plugin;
import org.apache.logging.log4j.core.config.plugins.PluginBuilderFactory;
import org.jspecify.annotations.Nullable;

/**
 * {@code <PearlConsole>}: logs to the {@link #attach attached} {@link PearlConsole}, above its
 * prompt. Until a console is attached (and after it is detached), logs to the process's real
 * standard output.
 *
 * <p>For example, with pearl's converters:</p>
 * <pre>{@code
 * <PearlConsole name="Console">
 *   <PatternLayout pattern="%pearlHighlight{[%d{HH:mm:ss} %level]:} %msg%n"/>
 * </PearlConsole>
 * }</pre>
 */
@Plugin(
        name = PearlConsoleAppender.PLUGIN_NAME,
        category = Core.CATEGORY_NAME,
        elementType = Appender.ELEMENT_TYPE,
        printObject = true)
public final class PearlConsoleAppender extends AbstractAppender {
    /**
     * The appender's element name in Log4j configurations.
     */
    public static final String PLUGIN_NAME = "PearlConsole";

    private static volatile @Nullable PearlConsole console;

    private PearlConsoleAppender(
            final String name,
            final @Nullable Filter filter,
            final Layout<? extends Serializable> layout,
            final boolean ignoreExceptions,
            final Property[] properties) {
        super(name, filter, layout, ignoreExceptions, properties);
    }

    /**
     * Logs to {@code console} from now on.
     *
     * @param console the console
     */
    public static void attach(final PearlConsole console) {
        PearlConsoleAppender.console = Objects.requireNonNull(console, "console");
    }

    /**
     * Goes back to logging to standard output, if {@code console} is the attached console.
     *
     * @param console the console to detach
     */
    public static void detach(final PearlConsole console) {
        if (PearlConsoleAppender.console == console) {
            PearlConsoleAppender.console = null;
        }
    }

    @Override
    public void append(final LogEvent event) {
        final String text = this.getLayout().toSerializable(event).toString();
        final PearlConsole console = PearlConsoleAppender.console;
        if (console == null) {
            StandardOutput.printLines(text);
        } else {
            console.printLines(text);
        }
    }

    /**
     * Creates a builder; Log4j calls this for {@code <PearlConsole>} elements.
     *
     * @param <B> the builder type
     * @return a new builder
     */
    @PluginBuilderFactory
    public static <B extends Builder<B>> B newBuilder() {
        return new Builder<B>().asBuilder();
    }

    /**
     * Builds a {@link PearlConsoleAppender} from its configuration.
     *
     * @param <B> the builder type
     */
    public static class Builder<B extends Builder<B>> extends AbstractAppender.Builder<B>
            implements org.apache.logging.log4j.core.util.Builder<PearlConsoleAppender> {
        Builder() {}

        @Override
        public PearlConsoleAppender build() {
            final Layout<? extends Serializable> layout = this.getOrCreateLayout();
            return new PearlConsoleAppender(
                    this.getName(), this.getFilter(), layout, this.isIgnoreExceptions(), this.getPropertyArray());
        }
    }
}
