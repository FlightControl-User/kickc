package dk.camelot64.kickc.linker;

import dk.camelot64.kickc.model.CompileError;
import dk.camelot64.kickc.model.Program;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * AOT linker utilities.
 *
 * <p>Provides static helpers used at compile time (before the compile loop) to pre-populate
 * the {@link AotAbiRegistry} from library {@code .o} files listed in the process-file list.
 *
 * <p>Part of the {@code Aot*} naming scope (see [AOT-NAMING-01]).
 */
public class AotLinker {

    private AotLinker() { /* static utility class */ }

    /**
     * Scans {@code processFiles} for {@code .o} entries, parses their exported-ABI sections,
     * and returns a populated {@link AotAbiRegistry}.
     *
     * <p>Missing or unreadable {@code .o} files are silently skipped so that a fresh build
     * (where no {@code .o} exists yet) does not fail during the discovery phase.
     * A duplicate export name across two different {@code .o} files throws
     * {@link CompileError} (ambiguous export — see [AOT-KNOWN-ISSUES]).
     *
     * <p>See [AOT-DISCOVERY-01].
     *
     * @param processFiles the ordered list of source / object files from the KickC process list
     * @param program      the program object (used for library-path lookup inside
     *                     {@link AotLinkObjectFile})
     * @return a newly constructed registry; never {@code null}
     */
    public static AotAbiRegistry loadAotLibAbis(List<Path> processFiles, Program program) {
        AotAbiRegistry registry = new AotAbiRegistry();
        if (processFiles == null) return registry;

        for (Path processFile : processFiles) {
            String fileName = processFile.toString();
            if (!fileName.endsWith(".o")) continue;
            try {
                AotLinkObjectFile aotObjectFile = new AotLinkObjectFile(program, processFile);
                Map<String, AotProcedureAbi> abis = aotObjectFile.parseExportedAbis();
                for (Map.Entry<String, AotProcedureAbi> entry : abis.entrySet()) {
                    registry.register(entry.getKey(), entry.getValue());
                }
            } catch (CompileError ce) {
                // Rethrow CompileErrors (e.g. ambiguous export) — these are real errors.
                throw ce;
            } catch (Exception e) {
                // Silently skip unreadable or missing .o files (fresh build scenario).
            }
        }
        return registry;
    }
}

