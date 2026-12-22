package dk.camelot64.kickc.fragment;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Records provisional corpus entries before parsing or running the generator. */
public final class TemporaryFragments {
    private static final String FILE = "temporary.txt";
    private final List<String> signatures = new ArrayList<>();

    public boolean exclude(String signature) {
        if (!signature.endsWith("_temp")) return false;
        signatures.add(signature);
        return true;
    }

    public void write(Path directory) throws IOException {
        Files.write(directory.resolve(FILE), signatures);
    }

    /** New corpus runs already omit provisional entries from the summary. */
    public void writeFromArchive(Path summary, Path directory) throws IOException {
        Path previous = summary.resolveSibling(FILE);
        if (signatures.isEmpty() && Files.isRegularFile(previous))
            Files.readAllLines(previous).forEach(this::exclude);
        write(directory);
    }
}
