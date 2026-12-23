package kickc.ide.compiler;

import kickc.NumberParser;
import kickc.SourceLoader;
import kickc.model.CompileError;
import kickc.model.TargetCpu;
import kickc.model.VariableBuilderConfig;
import kickc.model.statements.StatementSource;
import kickc.model.values.StringEncoding;

import javax.json.*;
import javax.json.stream.JsonGenerator;
import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.nio.file.*;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** An editable snapshot of the effective KickC target. SDK definitions stay read-only. */
public final class MachineFile {
    private final Path root, sdk, source, destination;
    private final String original;
    private final JsonObject values;

    private MachineFile(Path root, Path sdk, Path source) throws IOException {
        this.root = root;
        this.sdk = sdk;
        this.source = source;
        this.destination = source.getParent().equals(root) ? source : root.resolve("target").resolve(source.getFileName());
        original = Files.readString(source);
        values = parse(source, original);
    }

    public static MachineFile load(Path root, Path sdkTargetDirectory, String id) throws IOException {
        if (id == null || id.isBlank() || id.contains("/") || id.contains("\\") || id.contains(":"))
            throw new IOException("Choose a valid machine name.");
        if (sdkTargetDirectory == null) throw new IOException("Cannot locate the KickC target directory.");
        Path project = root.toRealPath();
        Path sdk = sdkTargetDirectory.toRealPath();
        Path file = resolve(project, sdk, id + ".tgt");
        if (Files.isSymbolicLink(file) || (file.getParent().equals(project.resolve("target")) && Files.isSymbolicLink(file.getParent())))
            throw new IOException("Cannot edit a linked machine definition " + file);
        return new MachineFile(project, sdk, file);
    }

    private static Path resolve(Path root, Path sdk, String name) throws IOException {
        var file = SourceLoader.loadFile(name, root, List.of(root.resolve("target").toString(), sdk.toString()));
        if (file == null || !file.isFile() || !file.canRead()) throw new IOException("Cannot find or read " + name);
        return file.toPath().normalize();
    }

    public static JsonObject read(Path path) throws IOException {
        return parse(path, Files.readString(path));
    }

    private static JsonObject parse(Path path, String content) throws IOException {
        try (var reader = Json.createReader(new StringReader(content))) {
            return reader.readObject();
        } catch (JsonException ex) {
            throw new IOException("Invalid machine definition in " + path + ". " + ex.getMessage(), ex);
        }
    }

    public JsonObject values() { return values; }
    public Path source() { return source; }
    public Path destination() { return destination; }

    public LinkerFile linker(String name) throws IOException {
        if (name == null || !name.toLowerCase(Locale.ROOT).endsWith(".ld")
                || Arrays.asList(name.replace('\\', '/').split("/")).contains(".."))
            throw new IOException("Choose a project or SDK .ld file.");
        return new LinkerFile(root, sdk, source, name, resolve(root, sdk, name));
    }

    /** Save edited text only to the script it came from, then commit any machine changes. */
    public void save(JsonObject data, LinkerFile script, String text) throws IOException {
        if (script == null || text == null || script.original().equals(script.forDisk(text))) {
            if (!values.equals(data)) save(data);
            return;
        }
        validate(data);
        checkCurrent();
        if (!script.name().equals(data.getString("link")) || !script.matches(linker(script.name())))
            throw new IOException("The layout script changed. Reopen machine properties.");
        JsonObject updated = Json.createObjectBuilder(data).add("link", script.projectName()).build();
        String content = script.forDisk(text);
        write(script.destination(), content, !script.fromSdk());
        try {
            if (!updated.equals(values)) save(updated);
        } catch (IOException failure) {
            // A failed target update must not leave a new override or a mismatched project script.
            try {
                if (!content.equals(Files.readString(script.destination())))
                    throw new IOException("The layout script changed again on disk.");
                if (script.fromSdk()) Files.delete(script.destination());
                else write(script.destination(), script.original(), true);
            } catch (IOException rollback) {
                failure.addSuppressed(rollback);
                throw new IOException("Could not restore " + script.destination() + ". " + failure.getMessage(), failure);
            }
            throw failure;
        }
    }

    public void save(JsonObject values) throws IOException {
        validate(values);
        StringWriter buffer = new StringWriter();
        var factory = Json.createWriterFactory(Map.of(JsonGenerator.PRETTY_PRINTING, true));
        try (var writer = factory.createWriter(buffer)) {
            writer.writeObject(values);
        }
        checkCurrent();
        String text = buffer.toString().strip() + "\n";
        if (original.contains("\r\n")) text = text.replace("\r\n", "\n").replace("\n", "\r\n");
        write(destination, text, source.equals(destination));
    }

    /** Recheck both the selected file and its contents, since a local override may have appeared. */
    private void checkCurrent() throws IOException {
        if (!source.equals(resolve(root, sdk, source.getFileName().toString())) || !source.toRealPath().equals(source)
                || !original.equals(Files.readString(source)))
            throw new IOException("The machine definition changed on disk. Reopen machine properties.");
    }

    private void write(Path file, String content, boolean replace) throws IOException {
        Path dir = file.getParent();
        if (!dir.startsWith(root) || dir.startsWith(sdk) || Files.isSymbolicLink(dir) || Files.isSymbolicLink(file))
            throw new IOException("Cannot write outside the project or into the SDK. " + file);
        Files.createDirectories(dir);
        if (!dir.toRealPath().equals(dir))
            throw new IOException("Cannot save through a linked folder. " + dir);
        Path temp = Files.createTempFile(dir, ".machine-", ".tmp");
        try {
            Files.writeString(temp, content);
            if (replace) {
                try {
                    Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
                } catch (AtomicMoveNotSupportedException ex) {
                    Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
                }
            } else {
                Files.move(temp, file);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    private void validate(JsonObject data) throws IOException {
        for (String key : List.of("description", "cpu", "link", "extension", "start_address", "encoding",
                "interrupt", "emulator", "var_model", "struct_model")) {
            if (data.containsKey(key) && !(data.get(key) instanceof JsonString))
                throw new IOException(key + " must be a string.");
        }
        if (TargetCpu.getTargetCpu(data.getString("cpu", ""), true) == null)
            throw new IOException("Select a supported KickC CPU.");
        if (!data.getString("extension", "").matches("[A-Za-z0-9][A-Za-z0-9_.-]*"))
            throw new IOException("Enter an output extension without a leading dot or path.");
        String link = data.getString("link", "");
        if (link.isBlank()) throw new IOException("Choose a script in Layout.");
        resolve(root, sdk, link);
        if (data.containsKey("start_address")) address(data.getString("start_address"), 65535, "Start address");
        if (data.containsKey("zp_reserve")) {
            if (!(data.get("zp_reserve") instanceof JsonArray reserved))
                throw new IOException("Zero-page reservations must be an array.");
            for (JsonValue entry : reserved) {
                if (entry instanceof JsonNumber number && number.isIntegral()) {
                    address(number.toString(), 255, "Zero-page address");
                } else if (entry instanceof JsonString text) {
                    String[] range = text.getString().split("\\.\\.", 2);
                    long first = address(range[0], 255, "Zero-page address");
                    if (range.length == 2 && first > address(range[1], 255, "Zero-page address"))
                        throw new IOException("Reversed zero-page range " + text.getString());
                } else throw new IOException("Expected a zero-page address or range.");
            }
        }
        if (data.containsKey("defines")) {
            if (!(data.get("defines") instanceof JsonObject defines))
                throw new IOException("Defines must be an object.");
            for (String name : defines.keySet())
                if (!name.matches("[A-Za-z_][A-Za-z0-9_]*")) throw new IOException("Invalid macro name " + name);
        }
        try {
            if (data.containsKey("encoding")) StringEncoding.fromName(data.getString("encoding").toUpperCase(Locale.ROOT));
            if (data.containsKey("var_model"))
                VariableBuilderConfig.fromSettings(Arrays.stream(data.getString("var_model").split(","))
                        .map(String::strip).toList(), StatementSource.NONE);
        } catch (IllegalArgumentException | CompileError ex) {
            throw new IOException("Invalid encoding or variable model. " + ex.getMessage(), ex);
        }
    }

    private static long address(String text, int max, String field) throws IOException {
        try {
            long value = NumberParser.parseLiteral(text).longValue();
            if (value >= 0 && value <= max) return value;
        } catch (NumberFormatException ignored) {
            // Include the actual machine property in the validation error.
        }
        throw new IOException(field + " must be an integer from 0 to " + max + ". Received " + text);
    }
}
