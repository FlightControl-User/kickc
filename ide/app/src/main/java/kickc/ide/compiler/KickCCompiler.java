package kickc.ide.compiler;

import kickc.FileNameUtils;
import kickc.KickC;
import kickc.SourceLoader;
import kickc.parser.CTargetPlatformParser;

import javax.json.Json;
import java.io.File;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Consumer;
import java.util.stream.Collectors;

/** Runs the compiler CLI in its own JVM so KickAssembler's global state and System.exit stay isolated. */
public final class KickCCompiler {
    private final Path sdk = findSdk();
    private Process running;

    private static Path findSdk() {
        try {
            var location = KickCCompiler.class.getProtectionDomain().getCodeSource().getLocation();
            Path origin = Path.of(location.toURI());
            Path directory = origin.getParent();
            // The application bundle ships kc/ and fragment/ alongside the JAR.
            if (Files.isRegularFile(origin) && Files.isDirectory(directory.resolve("kc/target")))
                return directory.resolve("kc");
            // Reactor classes must see new targets even before prepare-package
            // refreshes the previous distribution in target/kc.
            for (Path base = directory; base != null; base = base.getParent()) {
                Path source = base.resolve("compiler/src/main/kc");
                if (Files.isDirectory(source.resolve("target"))) return source;
            }
            if (Files.isDirectory(directory.resolve("kc/target"))) return directory.resolve("kc");
        } catch (URISyntaxException ex) {
            throw new IllegalStateException("Cannot locate KickC-IQ", ex);
        }
        return null;
    }

    public Path includeDirectory() {
        return sdk == null ? null : sdk.resolve("include");
    }

    /** The same ordered -I directories are used for builds and editor navigation. */
    private List<String> includePaths(Path root, Path entry) {
        var paths = new ArrayList<String>();
        if (entry != null) paths.add(root.resolve(entry).getParent().toString());
        paths.add(root.resolve("include").toString());
        paths.add(root.resolve("src").toString());
        paths.add(root.toString());
        if (sdk != null) paths.add(includeDirectory().toString());
        return paths;
    }

    public Path resolveInclude(Path root, Path entry, Path source, String literal) {
        String name = literal.substring(1, literal.length() - 1);
        Path local = literal.startsWith("<") ? null : source.getParent();
        File file = SourceLoader.loadFile(name, local, includePaths(root, entry));
        return file != null && file.isFile() ? file.toPath().normalize() : null;
    }

    public Path targetDirectory() {
        return sdk == null ? null : sdk.resolve("target");
    }

    /** Display metadata only. KickC resolves and applies the complete definition when building. */
    public record Machine(String description, String cpu, String link, String extension, String emulator) {
        static Machine read(File file) throws IOException {
            var target = MachineFile.read(file.toPath());
            return new Machine(target.getString("description", file.getName()),
                    target.getString("cpu", "default"), target.getString("link", "default"),
                    target.getString("extension", "prg"), target.getString("emulator", ""));
        }
    }

    /** Match KickC's current directory and -P search order, including local overrides. */
    public Map<String, Machine> targets(Path root) {
        var machines = new TreeMap<String, Machine>();
        if (sdk == null) return machines;
        var paths = new java.util.ArrayList<String>();
        if (root != null) paths.add(root.resolve("target").toString());
        paths.add(targetDirectory().toString());
        for (File file : SourceLoader.listFiles(root, paths, CTargetPlatformParser.FILE_EXTENSION)) {
            File definition = SourceLoader.loadFile(file.getName(), root, paths);
            if (definition == null || !definition.isFile()) continue;
            try {
                machines.put(FileNameUtils.removeExtension(file.getName()), Machine.read(definition));
            } catch (IOException | ClassCastException ignored) {
                // A broken definition must not hide other targets or fall through to a shadowed SDK file.
            }
        }
        return machines;
    }

    /** Expected path for targets that produce PRGs, including rt and c64. */
    public Path program(Path projectRoot, Path entryFile) {
        return program(projectRoot, entryFile, "prg");
    }

    public Path program(Path projectRoot, Path entryFile, String extension) {
        return projectRoot.toAbsolutePath().normalize().resolve("build")
                .resolve(FileNameUtils.replaceExtension(entryFile.getFileName(), "." + extension));
    }

    /** Run on a worker thread. Both callbacks execute on that same thread. */
    public int compile(Path projectRoot, Path entryFile, String target,
                       Consumer<String> output, Consumer<Diagnostic> problems) throws IOException, InterruptedException {
        return build(projectRoot, entryFile, target, false, output, problems).exitCode();
    }

    public record BuildResult(int exitCode, String upstart) {}

    public BuildResult build(Path projectRoot, Path entryFile, String target, boolean overrideTarget,
                             Consumer<String> output, Consumer<Diagnostic> problems) throws IOException, InterruptedException {
        if (sdk == null) throw new IOException("Cannot locate KickC. Keep kc/ and fragment/ beside KickC-IQ.jar.");
        Path root = projectRoot.toAbsolutePath().normalize();
        Path entry = root.resolve(entryFile).normalize();
        if (!Files.isRegularFile(entry) || !entry.getFileName().toString().endsWith(".c")) {
            throw new IOException("Select a KickC .c file to build.");
        }
        Path build = Files.createDirectories(root.resolve("build"));
        var command = new ArrayList<>(List.of(
                Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-Dstdout.encoding=UTF-8", "-Dstderr.encoding=UTF-8", "-cp", classPath(), KickC.class.getName(),
                "-g", "-p", target, "-odir", build.toString()));
        if (overrideTarget) command.add("-override-target");
        for (String path : includePaths(root, entry)) {
            command.add("-I");
            command.add(path);
        }
        command.addAll(List.of(
                "-L", "lib", "-L", "src", "-L", ".", "-L", sdk.resolve("lib").toString(),
                "-P", "target", "-P", targetDirectory().toString(),
                "-F", sdk.resolveSibling("fragment").toString(), entry.toString()));

        Process process;
        synchronized (this) {
            if (running != null) throw new IllegalStateException("A build is already running.");
            if (Thread.interrupted()) throw new InterruptedException();
            process = new ProcessBuilder(command).directory(root.toFile()).redirectErrorStream(true).start();
            running = process;
        }
        try (var lines = process.inputReader(StandardCharsets.UTF_8)) {
            for (String line; (line = lines.readLine()) != null; ) {
                output.accept(line);
                Diagnostic.parse(root, line).ifPresent(problems);
            }
            int result = process.waitFor();
            String upstart = "";
            if (result == 0) {
                // Verify the actual machine even when both targets produce .prg.
                Path object = build.resolve(FileNameUtils.replaceExtension(entry.getFileName(), ".o"));
                try (var json = Json.createReader(Files.newBufferedReader(object))) {
                    var metadata = json.readObject();
                    String actual = metadata.getJsonObject("target_platform").getString("platform");
                    if (!target.equals(actual)) {
                        throw new IOException("KickC built for " + actual + " instead of project target " + target
                                + ". Match the target selector to #pragma target before running.");
                    }
                    upstart = metadata.getString("asm_upstart", "");
                }
            }
            return new BuildResult(result, upstart);
        } finally {
            synchronized (this) {
                if (process.isAlive()) process.destroyForcibly();
                running = null;
            }
        }
    }

    public synchronized void cancel() {
        if (running != null) running.destroyForcibly();
    }

    private static String classPath() {
        // The child's working directory is the project, even when launched via a relative JAR path.
        return Arrays.stream(System.getProperty("java.class.path").split(File.pathSeparator))
                .map(item -> Path.of(item).toAbsolutePath().toString())
                .collect(Collectors.joining(File.pathSeparator));
    }
}
