package dk.camelot64.kickc.asm;

import dk.camelot64.kickc.FileNameUtils;
import dk.camelot64.kickc.model.CompileError;
import dk.camelot64.kickc.model.Program;
import dk.camelot64.kickc.model.symbols.Procedure;

import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.file.Path;
import java.util.HashMap;

public class AsmExportLibrary extends AsmLibrary {

    private boolean exportAll;

    public AsmExportLibrary(String name, boolean exportAll) {
        super(name);
        this.exportAll = exportAll;
    }

    public boolean isExportAll() {
        return exportAll;
    }

    public void setExportAll(boolean exportAll) {
        this.exportAll = exportAll;
    }

    public boolean isExportAll(Procedure procedure) {
        Path path = Path.of(procedure.getDefinitionSource().getFileName());
        String base = FileNameUtils.removeExtension(path.getFileName().getName(0).toString());
        return exportAll && base.equals(getAsmLibraryName());
    }

    public void writePrototypes(Program program, Path outputHeaderPath) {
        try {
            String headers = program.getAsmExportLibrary().generateHeaders(program);
            System.out.println("Writing     " + FileNameUtils.adjustPath(outputHeaderPath.toString()) + " - (object library header file)");
            FileOutputStream asmExportOutputStream = new FileOutputStream(outputHeaderPath.toFile());
            OutputStreamWriter asmExportWriter = new OutputStreamWriter(asmExportOutputStream);
            asmExportWriter.write(headers);
            asmExportWriter.close();
            asmExportOutputStream.close();
        } catch(IOException e) {
            throw new CompileError("output error");
        }
    }
}
