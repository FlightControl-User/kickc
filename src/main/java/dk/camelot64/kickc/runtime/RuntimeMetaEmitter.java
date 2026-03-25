package dk.camelot64.kickc.runtime;

import dk.camelot64.kickc.asm.AsmFormat;
import dk.camelot64.kickc.model.Program;
import dk.camelot64.kickc.model.symbols.Variable;
import dk.camelot64.kickc.model.types.SymbolType;
import dk.camelot64.kickc.model.types.SymbolTypePointer;
import dk.camelot64.kickc.model.values.ConstantInteger;
import dk.camelot64.kickc.model.values.ConstantString;
import dk.camelot64.kickc.model.values.ScopeRef;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Shared emitter for .runtime.meta files used by both CLI and tests. */
public final class RuntimeMetaEmitter {

   private RuntimeMetaEmitter() {
   }

   /** Emit runtime.meta for program data fields (global and local, excluding compiler internals). */
   public static void emit(Program program, Path vsPath, Path metaPath) throws IOException {
      VsSymbolTable symbolTable = VsSymbolTable.parse(vsPath);
      boolean filterByVs = vsPath != null && java.nio.file.Files.exists(vsPath);
      List<RuntimeMetaFile.Entry> entries = new ArrayList<>();

      for(Variable var : program.getScope().getAllVars(true)) {
         String localName = var.getLocalName();
         if(localName == null || localName.isBlank()) continue;
         if(localName.startsWith("__") || localName.contains("__") || localName.contains("#")) continue;

         String name = AsmFormat.getAsmSymbolName(program, var, ScopeRef.ROOT);
         if(name == null || name.isBlank()) continue;


         // When .vs exists, keep only symbols that made it into assembler output.
         if(filterByVs && symbolTable.addressRelaxed(name) < 0) continue;

         RuntimeWatchFile.WatchType watchType = inferWatchType(var);
         if(watchType == null) continue;

         String cdecl = var.getType() != null ? var.getType().toCDecl(localName) : "";
         entries.add(new RuntimeMetaFile.Entry(name, watchType, var.getKind().name(), cdecl));
      }

      entries.sort(Comparator.comparing(RuntimeMetaFile.Entry::name));
      RuntimeMetaFile.write(metaPath, entries);
   }

   /** Map KickC symbol type to runtime watch type. */
   private static RuntimeWatchFile.WatchType inferWatchType(Variable var) {
      SymbolType type = var.getType();
      if(type == null) return null;

      if(type instanceof SymbolTypePointer) {
         if(var.isArray()) {
            int size = inferArraySize(var);
            if(size <= 0) return null;
            if(var.getInitValue() instanceof ConstantString)
               return new RuntimeWatchFile.WatchType.StringType(Math.min(255, size));
            return new RuntimeWatchFile.WatchType.MemType(Math.min(255, size));
         }
         // Pointer scalar (eg byte* SCREEN) should be represented as a pointer value.
         return RuntimeWatchFile.WatchType.PTR;
      }

      if(type.equals(SymbolType.BYTE) || type.equals(SymbolType.BOOLEAN))
         return RuntimeWatchFile.WatchType.UCHAR;
      if(type.equals(SymbolType.SBYTE))
         return new RuntimeWatchFile.WatchType.Numeric(true, 1, "schar");
      if(type.equals(SymbolType.WORD))
         return new RuntimeWatchFile.WatchType.Numeric(false, 2, "uint");
      if(type.equals(SymbolType.SWORD))
         return new RuntimeWatchFile.WatchType.Numeric(true, 2, "sint");
      if(type.equals(SymbolType.DWORD))
         return new RuntimeWatchFile.WatchType.Numeric(false, 4, "ulong");
      if(type.equals(SymbolType.SDWORD))
         return new RuntimeWatchFile.WatchType.Numeric(true, 4, "slong");

      int size = type.getSizeBytes();
      if(size == 1) return RuntimeWatchFile.WatchType.UCHAR;
      if(size >= 1 && size <= 8)
         return new RuntimeWatchFile.WatchType.Numeric(false, size, "unsigned," + size);

      return null;
   }

   private static int inferArraySize(Variable var) {
      if(var.getInitValue() instanceof ConstantString cs) {
         return cs.getStringLength();
      }
      if(var.getArraySize() instanceof ConstantInteger ci) {
         long v = ci.getInteger();
         if(v > 0 && v <= Integer.MAX_VALUE) return (int) v;
      }
      return -1;
   }
}

