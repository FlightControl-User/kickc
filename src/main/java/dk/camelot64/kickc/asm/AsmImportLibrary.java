package dk.camelot64.kickc.asm;

import dk.camelot64.kickc.model.symbols.Procedure;

import java.nio.file.Path;
import java.util.HashMap;

public class AsmImportLibrary extends AsmLibrary {

    public AsmImportLibrary(String name, Path resource, HashMap<String, Procedure.CallingConvention> procedures) {
        super(name, resource, procedures);
    }

    public AsmImportLibrary(String name, Path resource) {
        super(name, resource);
    }

    @Override
    public String getAsm() {
        StringBuilder asm = new StringBuilder();
        asm.append(" // Asm import library ").append(getAsmLibraryName()).append(":").append("\n");
        asm.append("#define __asm_import__").append(getLabelName()).append("__").append("\n");
        asm.append("#import \"").append(getAsmLibraryName()).append(".asm\"").append("\n");
        return asm.toString();
    }
}
