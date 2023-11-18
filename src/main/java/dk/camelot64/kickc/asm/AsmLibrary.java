package dk.camelot64.kickc.asm;

import dk.camelot64.kickc.model.symbols.Procedure;

import java.nio.file.Path;
import java.util.*;

/** Define a KickAss library that is exported. */
public class AsmLibrary extends AsmLine {

   public String getFullName() {
      return name;
   }
   private final String name;

   public Path getPath() {
      return resource;
   }
   private final Path resource;


   private final HashMap<String, Procedure.CallingConvention> procedures;

   public AsmLibrary(String name, Path resource, HashMap<String, Procedure.CallingConvention> procedures) {
      this.name = name;
      this.resource = resource;
      this.procedures = procedures;
   }

   public AsmLibrary(String name, Path resource) {
      this(name, resource, new LinkedHashMap<>());
   }

   public Set<String> getProcedures() {
      return this.procedures.keySet();
   }
   public AsmLibrary addProcedure(String procedureName, Procedure.CallingConvention callingConvention) {
      procedures.put(procedureName, callingConvention);
      return this;
   }

   public Procedure.CallingConvention getProcedureCallingConvention(String procedureName) {
      return procedures.get(procedureName);
   }

   public boolean hasProcedure(String procedureName) {
      return procedures.containsKey(procedureName);
   }

   @Override
   public int getLineBytes() {
      return 0;
   }

   @Override
   public double getLineCycles() {
      return 0;
   }

   @Override
   public String getAsm() {
      StringBuilder asm = new StringBuilder();
      asm.append(".export ").append(" [ ");
      asm.append("name=\"").append(name).append("\"");
      for(String procedureName : procedures.keySet()) {
         asm.append(",");
         asm.append(procedureName);
      }
      asm.append(" ]");
      return asm.toString();
   }

}
