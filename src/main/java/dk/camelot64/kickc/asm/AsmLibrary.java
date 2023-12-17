package dk.camelot64.kickc.asm;

import dk.camelot64.kickc.model.Program;
import dk.camelot64.kickc.model.Registers;
import dk.camelot64.kickc.model.symbols.Procedure;
import dk.camelot64.kickc.model.symbols.Scope;
import dk.camelot64.kickc.model.symbols.Symbol;
import dk.camelot64.kickc.model.symbols.Variable;
import dk.camelot64.kickc.model.values.ProcedureRef;

import java.nio.file.Path;
import java.util.*;

/** Define a KickAss library that is exported. */
public class AsmLibrary extends AsmLine {

   public String getName() {
      return name;
   }
   public String getLabelName() { return name.replace("-", "_"); }
   private final String name;

   public Path getPath() {
      return resource;
   }
   private final Path resource;


   private final HashMap<String, Procedure.CallingConvention> procedures;

   private boolean exportAll;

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


   /**
    * Generate the zeropages used
    *
    * @param param     The variable to investigate
    * @param scope     The scope (procedure)
    * @param zp        The zero pages to append
    */
   void generateZPVar(Variable param, Scope scope, StringBuilder zp) {
      if (param == null) return;
      if (param.isKindPhiMaster()) {
         List<Variable> versions = new ArrayList<>(scope.getVersions(param));
         if (versions.size() > 0) if (param.getLocalName().equals("return")) {
            // Choose the last version for return values
            param = versions.get(versions.size() - 1);
         } else {
            // Choose the first version for parameters
            param = versions.get(0);
         }
         else
            // Parameter optimized away to a constant or unused
            return;
      }

      Registers.Register allocation = param.getAllocation();
      if (allocation instanceof Registers.RegisterZpMem registerZp) {
         if(!zp.isEmpty()) zp.append(", ");
         zp.append(AsmFormat.getAsmNumber(registerZp.getZp()));
      }

      return;
   }

   /**
    * Generate part of a comment that describes a returnvalue/parameter
    *
    * @param param     The variable to describe
    * @param scope     The scope (procedure)
    * @param signature The signature to append to
    * @param isStackCall true if the signature is for stack call.
    * @return The version of the variable chosen
    */
   Variable generateSignatureVar(Variable param, Scope scope, StringBuilder signature, boolean isStackCall) {
      if (param == null) return param;
      if (param.isKindPhiMaster()) {
         List<Variable> versions = new ArrayList<>(scope.getVersions(param));
         if (versions.size() > 0) if (param.getLocalName().equals("return")) {
            // Choose the last version for return values
            param = versions.get(versions.size() - 1);
         } else {
            // Choose the first version for parameters
            param = versions.get(0);
         }
         else
            // Parameter optimized away to a constant or unused
            return param;
      }

      if(!isStackCall) {
         Registers.Register allocation = param.getAllocation();
         if (allocation instanceof Registers.RegisterZpMem) {
            Registers.RegisterZpMem registerZp = (Registers.RegisterZpMem) allocation;
            signature.append("__zp(").append(AsmFormat.getAsmNumber(registerZp.getZp())).append(") ");
         } else if (allocation instanceof Registers.RegisterMainMem) {
            Registers.RegisterMainMem registerMainMem = (Registers.RegisterMainMem) allocation;
            signature.append("__mem(").append(registerMainMem.getAddress() == null ? "" : AsmFormat.getAsmNumber(registerMainMem.getAddress())).append(") ");
         } else if (allocation instanceof Registers.RegisterAByte) {
            signature.append("__register(A) ");
         } else if (allocation instanceof Registers.RegisterXByte) {
            signature.append("__register(X) ");
         } else if (allocation instanceof Registers.RegisterYByte) {
            signature.append("__register(Y) ");
         } else if (allocation instanceof Registers.RegisterZByte) {
            signature.append("__register(Z) ");
         }
      }
      return param;
   }

   /**
    * Generate a header for a C function prototype for .asm library import.
    * It defines the signature of each procedure in terms of the registers used,
    * which can be __mem, __zp, __register for the procedure parameters and return value.
    * Local variables, when allocated to __zp within the pre-compiled .asm library,
    * are reserved using __zp_reserve directive.
    * __stackcall procedures don't produce __mem, __zp, __register directives.
    * @param procedure The procedure to generate the header for.
    * @return A String with the generated function prototype.
    */
   private String generateHeader(Procedure procedure) {
      StringBuilder signature = new StringBuilder();
      Procedure.CallingConvention callingConvention = procedure.getCallingConvention();
      boolean isStackCall = callingConvention == Procedure.CallingConvention.STACK_CALL;
      signature.append("extern ");
      signature.append(callingConvention.getName()).append(" ");
      signature.append("__asm_import(\"").append(this.getName()).append("\") ");

      // reserve used zero pages if any.
      StringBuilder zp = new StringBuilder();
      for(Symbol symbol : procedure.getSymbols().values()) {
         if(symbol instanceof Variable variable) {
            generateZPVar(variable, procedure, zp);
         }
      }
      if(!zp.isEmpty()) {
         zp.insert(0, "__zp_reserve(");
         zp.append(") ");
      }
      signature.append(zp);

      generateSignatureVar(procedure.getLocalVar("return"), procedure, signature, isStackCall);
      signature.append(procedure.getReturnType().toCDecl());
      signature.append(" ").append(procedure.getLocalName()).append("(");
      int i = 0;
      for (Variable parameter : procedure.getParameters()) {
         if (i++ > 0) signature.append(", ");
         Variable param = generateSignatureVar(parameter, procedure, signature, isStackCall);
         signature.append(param.getType().toCDecl(parameter.getLocalName()));
      }
      signature.append(");");
      signature.append("\n");
      // Always add the signature comments...
      return signature.toString();
   }

   /**
    * Generate a header file for an .asm library import.
    * This is to be used by the main program to import an .asm library.
    * It defines the signature of each procedure in terms of the registers used,
    * which can be __mem, __zp, __register for the procedure parameters and return value.
    * Local variables, when allocated to __zp within the pre-compiled .asm library,
    * are reserved using __zp_reserve directive.
    * @param program The program
    * @return A string with the generated function prototypes for import.
    */
   public String generateHeaders(Program program) {
      StringBuilder headers = new StringBuilder();
      for(String procedureName: this.getProcedures()) {
         Procedure procedure = program.getScope().getProcedure(new ProcedureRef(procedureName));
         if(procedure != null) {
            if(procedure.isAsmExportLibrary())
               headers.append(generateHeader(procedure));
         }
      }
      return headers.toString();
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
