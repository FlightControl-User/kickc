package dk.camelot64.kickc.asm;

import dk.camelot64.kickc.model.Program;
import dk.camelot64.kickc.model.symbols.Procedure;
import dk.camelot64.kickc.model.symbols.Symbol;
import dk.camelot64.kickc.model.symbols.Variable;

import java.nio.file.Path;
import java.util.Collection;

public class AsmImportLibrary extends AsmLibrary {

    Program program;
    public AsmImportLibrary(String name, Program program) {
        super(name);
        this.program = program;
    }

    @Override
    public String getAsm() {
        StringBuilder asm = new StringBuilder();
        Collection<Procedure> allProcedures = program.getScope().getAllProcedures(false);
        Collection<Symbol> symbols = program.getScope().getAllSymbols(false);

        // Create a dummy assembler section to be able to compile the temporary code.
        asm.append(" // Asm import library ").append(getAsmLibraryName()).append(":").append(System.lineSeparator());
        asm.append(".namespace ").append(getAsmLibraryIdentifier()).append(" {").append(System.lineSeparator());

        // Loop each global and when imported from an asm library, create a dummy global label.
        for(Symbol symbol: symbols) {
            if(symbol instanceof Variable variable) {
                if(((Variable) symbol).isAsmLibraryImport()) {
                    asm.append(".label " + variable.getLocalName() + " = 0" + System.lineSeparator());
                }
            }
        }

        // Loop each procedure and when imported from an asm library, create a dummy procedure.
        for(Procedure procedure : allProcedures) {
            if(procedure.isAsmImportLibrary()) {
                if(procedure.getAsmLibrary().equals(getAsmLibraryName())) {
                    asm.append(procedure.getLocalName()).append(": {").append(System.lineSeparator());
                    for (Variable parameter : procedure.getParameters()) {
                        asm.append("  .label " + parameter.getAsmName()).append(" = 0").append(System.lineSeparator());
                    }
                    asm.append("  .label return = 0").append(System.lineSeparator());
                    asm.append("}").append(System.lineSeparator());
                }
            }
        }
        asm.append("} // namespace").append(getAsmLibraryIdentifier()).append(System.lineSeparator());
        return asm.toString();
    }
}
