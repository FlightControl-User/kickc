package dk.camelot64.kickc.asm;

import java.nio.file.Path;
import java.util.*;

/** Define a KickAss library that is imported. */
public class AsmImport extends AsmLine {

   public String getFullName() {
      return name;
   }
   private final String name;

   public Path getPath() {
      return resource;
   }
   private final Path resource;


   private final Set<String> procedures;

   public AsmImport(String name, Path resource, Set<String> procedures) {
      this.name = name;
      this.resource = resource;
      this.procedures = procedures;
   }

   public AsmImport(String name, Path resource) {
      this(name, resource, new HashSet<>());
   }

   public AsmImport addProcedure(String procedureName) {
      procedures.add(procedureName);
      return this;
   }

   public boolean hasProcedure(String procedureName) {
      return procedures.contains(procedureName);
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
      asm.append(".library ").append(" [ ");
      asm.append("name=\"").append(name).append("\"");
      for(String procedureName : procedures) {
         asm.append(",");
         asm.append(procedureName);
      }
      asm.append(" ]");
      return asm.toString();
   }

}
