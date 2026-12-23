package kickc.ide.compiler;

import java.nio.file.Path;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Source location from KickC's GCC-style output. Lines and columns start at one. */
public record Diagnostic(Path file, int line, int column, boolean warning, String message) {
    private static final Pattern LOCATION = Pattern.compile(
            "^(.+?):(\\d+):(?:(\\d+):)?\\s*(error|warning):\\s*(.*)$", Pattern.CASE_INSENSITIVE);

    static Optional<Diagnostic> parse(Path root, String text) {
        Matcher match = LOCATION.matcher(text);
        if (!match.matches()) return Optional.empty();
        try {
            Path file = root.resolve(match.group(1)).normalize();
            int line = Integer.parseInt(match.group(2));
            int column = match.group(3) == null ? 1 : Integer.parseInt(match.group(3));
            return Optional.of(new Diagnostic(file, line, column, match.group(4).equalsIgnoreCase("warning"),
                    match.group(5)));
        } catch (IllegalArgumentException ex) {
            // An invalid path or an out-of-range position still appears in the console.
            return Optional.empty();
        }
    }
}
