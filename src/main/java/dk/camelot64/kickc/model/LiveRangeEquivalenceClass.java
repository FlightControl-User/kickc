package dk.camelot64.kickc.model;

import dk.camelot64.kickc.model.symbols.Variable;
import dk.camelot64.kickc.model.values.VariableRef;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

/**
 * A live range equivalence class contains a set of variables with non-overlapping live ranges.
 **/
public class LiveRangeEquivalenceClass {

   private Program program;

   /** The containing set. */
   private LiveRangeEquivalenceClassSet set;

   /** The variables of the equivalence class. */
   private List<VariableRef> variables;

   /** The combined live range of the variables. */
   private LiveRange liveRange;

   /** A register allocated to hold all variables of the equivalence class. (null if no register is currently allocated) */
   private Registers.Register register;

   /* --- META-DATA established for performance improvements, to speed up nested CPU eating queries */

   /** Indicates the single variable base name, if any */
   private ArrayList<String> baseNameVariables;

   /** Indicates the equivalence class holds volatile variables */
   private HashSet<VariableRef> volatileVariables;

   /** Indicating the equivalence class holds imported variables */
   private HashSet<VariableRef> asmImportLibraryVariables;

   /** Indicating the equivalence class holds exported variables */
   private HashSet<VariableRef> asmExportLibraryVariables;

   /* -- END META DATA */

   public LiveRangeEquivalenceClass(LiveRangeEquivalenceClassSet set, Program program) {
      this.program = program;
      this.set = set;
      this.variables = new ArrayList<>();
      this.liveRange = new LiveRange();
      this.register = null;
      this.volatileVariables = new HashSet<>();
      this.asmExportLibraryVariables = new HashSet<>();
      this.asmImportLibraryVariables = new HashSet<>();
      this.baseNameVariables = new ArrayList<>();
   }

   public Registers.Register getRegister() {
      return register;
   }

   public void setRegister(Registers.Register register) {
      this.register = register;
   }

   /**
    * Add a variable reference to the equivalence class
    *
    * @param varRef The variable reference to add
    */
   public void addVariable(VariableRef varRef) {
      if(variables.contains(varRef)) {
         return;
      }
      LiveRangeVariables liveRanges = set.getProgram().getLiveRangeVariables();
      LiveRange varLiveRange = liveRanges.getLiveRange(varRef);
      if(varLiveRange!=null) {
         if(liveRange.overlaps(varLiveRange)) {
            throw new RuntimeException("Compilation error! Variable live range overlaps live range equivalence class live range. " + varRef);
         }
         liveRange.add(varLiveRange);
      }
      variables.add(varRef);

      // Performance optimization. Keep sets of volatile, imported and exported variables contained in the EC.
      baseNameVariables.add(varRef.getFullNameUnversioned());
      Variable variable = program.getScope().getVariable(varRef);
      if(variable.isVolatile())
         volatileVariables.add(varRef);
      if(variable.isAsmLibraryImport())
         asmImportLibraryVariables.add(varRef);
      if(variable.isAsmLibraryExport())
         asmExportLibraryVariables.add(varRef);

      set.setVarClass(varRef, this);
   }

   public List<VariableRef> getVariables() {
      return variables;
   }

   /**
    * Determines if the phi equivalence class contains a variable
    *
    * @param variable The variable to look for
    * @return true if the equivalence class contains the variable
    */
   public boolean contains(VariableRef variable) {
      return variables.contains(variable);
   }

   public LiveRange getLiveRange() {
      return liveRange;
   }

   /**
    * This is used for LiveRangeEquivalenceClass consolidation.
    * It ensures that the meta-data is also merged when consolidating.
    * The other LREC is removed once consolidated.
    * */
   public void addAll(LiveRangeEquivalenceClass other) {
      liveRange.add(other.liveRange);
      variables.addAll(other.variables);
      for(VariableRef varRef : other.variables) {
         baseNameVariables.add(varRef.getFullNameUnversioned());
         Variable variable = program.getScope().getVariable(varRef);
         if(variable.isVolatile())
            volatileVariables.add(varRef);
         if(variable.isAsmLibraryImport())
            asmImportLibraryVariables.add(varRef);
         if(variable.isAsmLibraryExport())
            asmExportLibraryVariables.add(varRef);
         set.setVarClass(varRef, this);
      }
   }

   @Override
   public boolean equals(Object o) {
      if(this == o) return true;
      if(o == null || getClass() != o.getClass()) return false;
      LiveRangeEquivalenceClass that = (LiveRangeEquivalenceClass) o;
      return variables.equals(that.variables);
   }

   @Override
   public int hashCode() {
      return variables.hashCode();
   }

   @Override
   public String toString() {
      return toString(true);
   }

   public String toString(boolean includeRegister) {
      StringBuilder s = new StringBuilder();
      if(includeRegister && register != null) {
         s.append(register.toString()).append(" ");
      }
      s.append("[ ");
      for(VariableRef variable : variables) {
         s.append(variable.toString());
         s.append(" ");
      }
      s.append("]");

      return s.toString();
   }

   /**
    * If all the variables in the equivalence class is versions of the same variable this method returns it.
    */
   public Variable getSingleVariableBase(Program program) {
      if(baseNameVariables.size() == 1)
         // All variables (versions) have the same base name
         return program.getScope().getVariable(new VariableRef(baseNameVariables.get(0)));
      else
         return null;
   }

   /**
    * Returns whether any variable in the equivalence class is declared as volatile
    * @return true if there is a volatile variable
    */
   public boolean hasVolatile(Program program) {
      return !volatileVariables.isEmpty();
   }

   /**
    * Returns whether any variable in the equivalence class is declared as imported.
    * @return true if there is an imported variable
    */
   public boolean hasImport(Program program) {
      return !asmImportLibraryVariables.isEmpty();
   }

   /**
    * Returns whether any variable in the equivalence class is declared as exported.
    * Exported variables are variables that are parameters or return values of exported procedures in an .asm library.
    * @return the procedure name, if there is an exported variable
    */
   public String hasExport(Program program) {
      for (VariableRef varRef : asmExportLibraryVariables) {
         return varRef.getScopeNames();
      }
      return null;
   }
}
