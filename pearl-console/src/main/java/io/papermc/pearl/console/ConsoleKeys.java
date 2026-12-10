package io.papermc.pearl.console;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.jline.keymap.KeyMap;
import org.jline.reader.Binding;
import org.jline.reader.LineReader;
import org.jline.reader.Macro;
import org.jline.reader.Reference;

/**
 * Key bindings for a console's line reader.
 */
public final class ConsoleKeys {
    // In application keypad mode, a keypad key sends the escape character and "O", then a letter: p to y for the
    // digits, j to o for * + , - . /, X for =, and M for Enter.
    private static final String KEYPAD = "\u001BO";
    // What the sequences ending in j to o type. The one ending in l is the keypad comma's, which types + (see
    // bindKeypad).
    private static final String KEYPAD_SYMBOLS = "*++-./";

    private ConsoleKeys() {}

    /**
     * Makes the numeric keypad type what its keys show.
     *
     * <p>While it reads a line, JLine switches the terminal to application keypad mode. Many terminals then send an
     * escape sequence for each keypad key instead of its character, and JLine leaves those sequences unbound by design
     * (<a href="https://github.com/jline/jline3/issues/160">jline/jline3#160</a>), so the keypad types stray letters.
     * This binds the keypad's digits, {@code * + - . / =}, and Enter, which accepts the line, in the reader's Emacs
     * and vi keymaps.</p>
     *
     * <p>The bindings follow xterm, which most terminals match. PuTTY's default keypad mode follows the VT100 layout
     * instead: its digits, {@code .}, and Enter send the same sequences, and its {@code +} sends the keypad comma's,
     * which is bound to {@code +} since PC keyboards have no keypad comma. Its {@code / * -} send the sequences xterm
     * uses for F2 to F4, so those stay unbound, and the function keys keep working. Telling the terminals apart would
     * mean checking the environment, which isn't worth it for those three keys.</p>
     *
     * @param reader the reader
     */
    public static void bindKeypad(final LineReader reader) {
        final Map<String, KeyMap<Binding>> keyMaps = reader.getKeyMaps();
        final Set<KeyMap<Binding>> targets = Collections.newSetFromMap(new IdentityHashMap<>());
        for (final String name : List.of(LineReader.MAIN, LineReader.EMACS, LineReader.VIINS, LineReader.VICMD)) {
            final KeyMap<Binding> keys = keyMaps.get(name);
            if (keys != null) {
                targets.add(keys);
            }
        }
        for (final KeyMap<Binding> keys : targets) {
            for (int digit = 0; digit <= 9; digit++) {
                keys.bind(new Macro(Integer.toString(digit)), KEYPAD + (char) ('p' + digit));
            }
            for (int i = 0; i < KEYPAD_SYMBOLS.length(); i++) {
                keys.bind(new Macro(String.valueOf(KEYPAD_SYMBOLS.charAt(i))), KEYPAD + (char) ('j' + i));
            }
            keys.bind(new Macro("="), KEYPAD + 'X');
            keys.bind(new Reference(LineReader.ACCEPT_LINE), KEYPAD + 'M');
        }
    }
}
