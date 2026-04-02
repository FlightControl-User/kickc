package dk.camelot64.kickc.passes;

import dk.camelot64.kickc.model.*;
import dk.camelot64.kickc.model.symbols.Variable;
import dk.camelot64.kickc.model.values.VariableRef;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/*** Initialize potential registers for each equivalence class.
 *
 * */
public class Pass4RegisterUpliftPotentialInitialize extends Pass2Base {

   public Pass4RegisterUpliftPotentialInitialize(Program program) {
      super(program);
   }

   /***
    * Initialize register potentials for each equivalence class with all potential registers
    */
   public void initPotentialRegisters() {
      long startNanos = System.nanoTime();
      LiveRangeEquivalenceClassSet liveRangeEquivalenceClassSet = getProgram().getLiveRangeEquivalenceClassSet();
      RegisterPotentials registerPotentials = new RegisterPotentials();
      for(LiveRangeEquivalenceClass equivalenceClass : liveRangeEquivalenceClassSet.getEquivalenceClasses()) {
         Registers.Register declaredRegister = null;
         int bytes = -1;
         for(VariableRef varRef : equivalenceClass.getVariables()) {
            Variable variable = getProgram().getScope().getVariable(varRef);
            if(variable.getRegister() != null) {
               if(declaredRegister != null && !declaredRegister.equals(variable.getRegister())) {
                  throw new CompileError("Equivalence class has variables with different declared registers \n" +
                        " - equivalence class: " + equivalenceClass.toString(true) + "\n" +
                        " - one register: " + declaredRegister.toString() + "\n" +
                        " - other register: " + variable.getRegister().toString()
                  );
               }
               declaredRegister = variable.getRegister();
               bytes = variable.getType().getSizeBytes();
            }
         }
         if(declaredRegister != null) {
            if(declaredRegister instanceof Registers.RegisterZpMem) {
               int zp = ((Registers.RegisterZpMem) declaredRegister).getZp();
               Registers.RegisterZpMem zpRegister = new Registers.RegisterZpMem(zp, bytes, true);
               registerPotentials.setPotentialRegisters(equivalenceClass, Arrays.asList(zpRegister));
            } else if(declaredRegister instanceof Registers.RegisterMainMem) {
               VariableRef varRef = ((Registers.RegisterMainMem) declaredRegister).getVariableRef();
               Variable var = getProgram().getScope().getVar(varRef);
               Long address = ((Registers.RegisterMainMem) declaredRegister).getAddress();
               Registers.RegisterMainMem memRegister = new Registers.RegisterMainMem(varRef, bytes, address, true);
               registerPotentials.setPotentialRegisters(equivalenceClass, Arrays.asList(memRegister));
            } else {
               registerPotentials.setPotentialRegisters(equivalenceClass, Arrays.asList(declaredRegister));
            }
         } else {
            Registers.Register defaultRegister = equivalenceClass.getRegister();
            List<Registers.Register> potentials = new ArrayList<>();
            potentials.add(defaultRegister);
            boolean isByte2 = defaultRegister.isMem() && defaultRegister.getBytes() == 1;
            if(isByte2  && !varVolatile(equivalenceClass)) {
               potentials.add(Registers.getRegisterA());
               potentials.add(Registers.getRegisterX());
               potentials.add(Registers.getRegisterY());
               if(getProgram().getTargetCpu().getCpu65xx().hasRegisterZ())
                  potentials.add(Registers.getRegisterZ());
            }
            registerPotentials.setPotentialRegisters(equivalenceClass, potentials);
         }
      }
      getProgram().setRegisterPotentials(registerPotentials);
      getProgram().getRegisterUpliftInstrumentation().addPotentialRegisterInitializeTime(System.nanoTime() - startNanos);
   }

   /**
    * Determine if any variable is declared as volatile
    *
    * @param equivalenceClass The variable equivalence class
    * @return true if any variable is volatile
    */
   private boolean varVolatile(LiveRangeEquivalenceClass equivalenceClass) {
      for(VariableRef variableRef : equivalenceClass.getVariables()) {
         Variable variable = getSymbols().getVariable(variableRef);
         if(variable.isVolatile() || variable.isKindLoadStore()) {
            return true;
         }
      }
      return false;
   }

   /**
    * AOT3: Returns the ABI-preferred CPU register for a variable that belongs to an
    * AOT-resolved imported procedure, or {@code null} if the variable has no ABI-declared
    * register or if the declared register is not a CPU register (A/X/Y/Z).
    *
    * <p>In the ABI-first AOT path (see [AOT-COMPILER-COMPAT-01]),
    * {@link dk.camelot64.kickc.passes.Pass1AotExternResolution} sets
    * {@link Variable#setRegister} on each parameter and return variable of an
    * extern-resolved procedure directly from the library {@code .o} ABI descriptor.
    * {@link #initPotentialRegisters()} already honours this via the
    * {@code declaredRegister != null} branch — calling this method from that branch
    * is therefore <em>not</em> necessary. This utility exists as an explicit named
    * entry-point for AOT3 intent documentation, testing, and potential future use.
    *
    * <p>ZP-based ABI bindings ({@code register=ZP}) are intentionally excluded from the
    * return value: they are already pinned as hardcoded addresses by
    * {@link Pass1AotExternResolution} and are remapped at link time by
    * {@code AotLinker} — the compiler must not treat them as "free" uplift candidates.
    *
    * @param variable the variable to inspect
    * @return the ABI-preferred CPU register (A, X, Y, or Z), or {@code null}
    * @see #mapAbiStringToRegister(String)
    * @see Pass1AotExternResolution
    */
   public static Registers.Register findAotAbiRegister(Variable variable) {
      Registers.Register declared = variable.getRegister();
      if (declared == null) return null;
      // Only return CPU registers; ZP/MEM bindings are not uplift candidates.
      if (declared instanceof Registers.RegisterAByte
            || declared instanceof Registers.RegisterXByte
            || declared instanceof Registers.RegisterYByte
            || declared instanceof Registers.RegisterZByte) {
         return declared;
      }
      return null;
   }

   /**
    * AOT3: Maps the ABI {@code register} string from a library {@code .o} ABI descriptor
    * to the concrete {@link Registers.Register} instance used by the compiler.
    *
    * <p>This is the canonical AOT3 string→register mapping helper.  The same mapping
    * is also present in
    * {@link dk.camelot64.kickc.passes.Pass1AotExternResolution} (the {@code toCompilerRegister}
    * helper) for CPU registers; this utility exposes the CPU-register subset as a public
    * string-keyed lookup for testing and documentation purposes.
    *
    * @param abiRegister the {@code register} field value from the ABI descriptor
    *                    (e.g. {@code "A"}, {@code "X"}, {@code "Y"}, {@code "Z"});
    *                    {@code "ZP"} and {@code "MEM"} return {@code null} — they are
    *                    handled by the linker and by the declared-register mechanism
    * @return the corresponding compiler register, or {@code null} for ZP/MEM/unknown
    */
   public static Registers.Register mapAbiStringToRegister(String abiRegister) {
      if (abiRegister == null) return null;
      return switch (abiRegister.toUpperCase(Locale.ROOT)) {
         case "A"   -> Registers.getRegisterA();
         case "X"   -> Registers.getRegisterX();
         case "Y"   -> Registers.getRegisterY();
         case "Z"   -> Registers.getRegisterZ();
         default    -> null; // ZP and MEM are not CPU-register uplifts
      };
   }

}
