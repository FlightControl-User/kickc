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

    /**
     * Write the AOT plain prototype header file ({@code .i}) containing plain C function prototypes
     * without binding annotations. This is the ABI-first bridge header for consumers.
     *
     * <p>The generated content contains only plain C function prototypes — no {@code __lib_import},
     * no {@code __register}, no {@code __zp}, no calling-convention directives. See [AOT-I-FILE-01].
     *
     * <p>{@code .p} generation via {@link #writePrototypes} is kept active in parallel during the
     * AOT5 migration window (see [AOT-MIGRATION-01] Phase 1).
     *
     * @param program          The program after pass 5.
     * @param outputHeaderPath The path to the {@code .i} file to write.
     */
    public void writePlainPrototypes(Program program, Path outputHeaderPath) {
        try {
            String headers = generateExternHeaders(program);
            System.out.println("Writing     " + FileNameUtils.adjustPath(outputHeaderPath.toString()) + " - (AOT plain prototype header .i)");
            FileOutputStream os = new FileOutputStream(outputHeaderPath.toFile());
            OutputStreamWriter writer = new OutputStreamWriter(os);
            writer.write(headers);
            writer.close();
            os.close();
        } catch (IOException e) {
            throw new CompileError("output error");
        }
    }
}
