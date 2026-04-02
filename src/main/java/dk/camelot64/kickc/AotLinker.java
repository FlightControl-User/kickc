package dk.camelot64.kickc;

import dk.camelot64.kickc.linker.AotAbiRegistry;
import dk.camelot64.kickc.model.Program;

import java.nio.file.Path;
import java.util.Collections;
import java.util.List;

/**
 * AOT Linker - loads, allocates, and stitches AOT .o files into a final program.
 * AOT4: delegates to Linker (ABI ZP remap + unresolved-extern validation).
 */
public class AotLinker {
    private final Program program;
    public AotLinker(Program program) {
        this.program = program;
    }
    /** Executes the complete AOT link phase. Delegates to Linker.link(). */
    public void linkFiles(List<Path> objectFiles) {
        Linker linker = new Linker(program);
        linker.link(objectFiles, Collections.emptyList());
    }
    /** ZP allocation is inside linkFiles(). */
    public void allocateProceduresZeroPages() {
        throw new UnsupportedOperationException(
            "ZP allocation is part of linkFiles(). Call AotLinker.linkFiles() instead.");
    }
    /** Extern validation is inside linkFiles(). */
    public void validateUnresolvedExterns() {
        throw new UnsupportedOperationException(
            "Extern validation is part of linkFiles(). Call AotLinker.linkFiles() instead.");
    }
    /** Loads exported ABIs from .o files. Delegates to linker-package AotLinker (AOT2). */
    public static AotAbiRegistry loadAotLibAbis(List<Path> processFiles, Program program) {
        return dk.camelot64.kickc.linker.AotLinker.loadAotLibAbis(processFiles, program);
    }
}
