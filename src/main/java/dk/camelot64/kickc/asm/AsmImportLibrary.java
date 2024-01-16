package dk.camelot64.kickc.asm;

import java.nio.file.Path;

public class AsmImportLibrary extends AsmLibrary {

    public AsmImportLibrary(String name, Path resource) {
        super(name, resource);
    }

    @Override
    public String getAsm() {
        StringBuilder asm = new StringBuilder();
        asm.append(" // Asm import library ").append(getAsmLibraryName()).append(":").append("\n");
        asm.append("#define __asm_import__").append(getAsmLibraryIdentifier()).append("__").append("\n");
        asm.append("#import \"").append(getAsmLibraryName()).append(".asm\"").append("\n");
        return asm.toString();
    }
}
