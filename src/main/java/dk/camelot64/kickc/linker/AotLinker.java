package dk.camelot64.kickc.linker;

import dk.camelot64.kickc.model.Program;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * AOT linker utilities: loads ABI descriptors from pre-built {@code .o} object files
 * and accumulates them into the program's {@link AotAbiRegistry}.
 *
 * <p>Called by {@link dk.camelot64.kickc.Build} during the build pipeline:
 * <ol>
 *   <li>{@link #loadAotLibAbis} — initial load from all pre-existing {@code .o} files</li>
 *   <li>{@link #accumulateAotAbisFromObjectFile} — called after each new {@code .o} is written</li>
 * </ol>
 */
public class AotLinker {

    private AotLinker() {
        // Utility class — no instances
    }

    /**
     * Loads exported ABI descriptors from all pre-built {@code .o} files in {@code sourceFiles}
     * and returns an {@link AotAbiRegistry} pre-populated with the results.
     *
     * <p>Non-{@code .o} files are silently skipped.
     *
     * @param sourceFiles the source/object file list for the build
     * @param program     the program context (used by {@link LinkObjectFile})
     * @return the populated registry; never {@code null}
     */
    public static AotAbiRegistry loadAotLibAbis(List<Path> sourceFiles, Program program) {
        AotAbiRegistry registry = new AotAbiRegistry();
        for (Path sourceFile : sourceFiles) {
            if (!sourceFile.getFileName().toString().endsWith(".o")) continue;
            LinkObjectFile lof = new LinkObjectFile(program, sourceFile);
            Map<String, LinkProcedure.ProcedureAbi> abis = lof.parseExportedAbis();
            if (!abis.isEmpty()) {
                registry.merge(abis);
            }
        }
        return registry;
    }

    /**
     * Accumulates exported ABI descriptors from a freshly compiled {@code .o} file into
     * the program's existing registry.
     *
     * <p>This is called after each source file is compiled so that subsequent compilations
     * in the same build can see the newly exported ABIs [AOT-EXTERN-01].
     *
     * @param program        the program (supplies the registry via {@code getAotAbiRegistry()})
     * @param objectFilePath the path to the freshly written {@code .o} file
     */
    public static void accumulateAotAbisFromObjectFile(Program program, Path objectFilePath) {
        AotAbiRegistry registry = program.getAotAbiRegistry();
        if (registry == null) return;
        LinkObjectFile lof = new LinkObjectFile(program, objectFilePath);
        Map<String, LinkProcedure.ProcedureAbi> abis = lof.parseExportedAbis();
        if (!abis.isEmpty()) {
            registry.merge(abis);
        }
    }
}

