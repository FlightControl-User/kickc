package dk.camelot64.kickc.model.linker;

import dk.camelot64.kickc.CompileLog;
import dk.camelot64.kickc.model.Program;

public class LinkBase {

    protected Program program;

    public LinkBase(Program program) {
        this.program = program;
    }

    public CompileLog getLog() {
        return program.getLog();
    }

}
