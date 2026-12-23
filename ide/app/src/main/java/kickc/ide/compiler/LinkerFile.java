package kickc.ide.compiler;

import javax.json.JsonString;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.List;

/** A linker script as the compiler sees it, with a safe project destination for edits. */
public final class LinkerFile {
    private final String name, original;
    private final Path source, destination;

    LinkerFile(Path root, Path sdk, Path machine, String name, Path file) throws IOException {
        if (!file.startsWith(root) && !file.startsWith(sdk) || !file.toRealPath().equals(file) || Files.isSymbolicLink(file))
            throw new IOException("Only project and SDK layout scripts can be edited. " + file);
        this.name = name;
        source = file;
        original = Files.readString(source);
        destination = source.startsWith(sdk) ? localCopy(root, sdk, machine.getFileName()) : source;
    }

    public String name() { return name; }
    public Path source() { return source; }
    public Path destination() { return destination; }
    public String text() { return original.replace("\r\n", "\n"); }
    public boolean fromSdk() { return !source.equals(destination); }
    public String projectName() { return fromSdk() ? destination.getFileName().toString() : name; }

    /** Keep shared scripts such as rt.ld (RT and RTX) untouched for other targets. */
    private Path localCopy(Path root, Path sdk, Path machine) throws IOException {
        String id = machine.toString().substring(0, machine.toString().length() - ".tgt".length());
        for (int i = 0; ; i++) {
            String suffix = i == 0 ? "" : i == 1 ? "-local" : "-local-" + i;
            String candidate = id + suffix + ".ld";
            Path path = root.resolve("target").resolve(candidate);
            if (Files.exists(path, LinkOption.NOFOLLOW_LINKS) || Files.exists(root.resolve(candidate), LinkOption.NOFOLLOW_LINKS))
                continue;
            Path builtIn = sdk.resolve(candidate);
            if (Files.exists(builtIn) && (!source.equals(builtIn) || shared(machine, root, sdk))) continue;
            return path;
        }
    }

    private boolean shared(Path machine, Path root, Path sdk) throws IOException {
        for (Path dir : List.of(root, root.resolve("target"), sdk)) {
            if (!Files.isDirectory(dir) || Files.isSymbolicLink(dir)) continue;
            try (var files = Files.newDirectoryStream(dir, "*.tgt")) {
                for (Path file : files) {
                    if (machine.equals(file.getFileName()) || !Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS)) continue;
                    try {
                        if (MachineFile.read(file).get("link") instanceof JsonString link
                                && source.getFileName().equals(Path.of(link.getString()).normalize())) return true;
                    } catch (IOException | IllegalArgumentException ignored) {
                        // An unrelated malformed target cannot select a script.
                    }
                }
            }
        }
        return false;
    }

    boolean matches(LinkerFile current) {
        return source.equals(current.source) && destination.equals(current.destination) && original.equals(current.original);
    }

    String forDisk(String text) {
        String normalized = text.replace("\r\n", "\n");
        return original.contains("\r\n") ? normalized.replace("\n", "\r\n") : normalized;
    }

    String original() { return original; }
}
