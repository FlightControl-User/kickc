package dk.camelot64.kickc.model.linker;

import dk.camelot64.kickc.CompileLog;
import dk.camelot64.kickc.model.Program;

/**
 * The base class for link operations in the KickC linker.
 * This class provides common functionality and holds a reference to the Program.
 */
public class LinkBase {

    /** The program being linked. */
    protected Program program;

    /**
     * Constructs a LinkBase instance with the specified program.
     *
     * @param program the program being linked
     */
    public LinkBase(Program program) {
        this.program = program;
    }

    /**
     * Gets the compile log associated with the program.
     *
     * @return the compile log
     */
    public CompileLog getLog() {
        return program.getLog();
    }
}
