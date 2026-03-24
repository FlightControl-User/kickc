package dk.camelot64.kickc.passes;

import dk.camelot64.kickc.fragment.synthesis.AsmFragmentTemplateSynthesizer;
import dk.camelot64.kickc.model.*;
import dk.camelot64.kickc.model.symbols.Procedure;
import dk.camelot64.kickc.model.symbols.Variable;
import dk.camelot64.kickc.model.values.ProcedureRef;
import dk.camelot64.kickc.model.values.ScopeRef;
import dk.camelot64.kickc.model.values.SymbolRef;
import dk.camelot64.kickc.model.values.VariableRef;
import dk.camelot64.kickc.passes.utils.ProcedureUtils;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Coalesces memory registers where their live ranges do not overlap.
 * A final step done after all other register optimizations and before ASM generation.
 */
public abstract class Pass4MemoryCoalesce extends Pass2Base {

    public Pass4MemoryCoalesce(Program program) {
        super(program);
    }

    /**
     * Get all functions that represents a separate thread in the program.
     * Each interrupt function and the main() function are threads.
     *
     * @return The threads.
     */
    public static Collection<ScopeRef> getThreadHeads(Program program) {
        ArrayList<ScopeRef> threadHeads = new ArrayList<>();
        Collection<Procedure> procedures = program.getScope().getAllProcedures(true);
        for (Procedure procedure : procedures)
            if (ProcedureUtils.isEntrypoint(procedure.getRef(), program))
                threadHeads.add(procedure.getRef());
        return threadHeads;
    }


    /**
     * Determines if two live range equivalence classes can be coalesced.
     *
     * @param ec1              One equivalence class
     * @param ec2              Another equivalence class
     * @param unknownFragments Receives information about any unknown fragments encountered during ASM generation
     * @param program          The program
     * @return True if the two equivalence classes can be coalesced into one without problems.
     */
    static boolean canCoalesce(LiveRangeEquivalenceClass ec1, LiveRangeEquivalenceClass ec2, Collection<ScopeRef> threadHeads, Set<String> unknownFragments, Program program) {
        if(!canCoalesceNotEqual(ec1, ec2))
            return false;

        if(!canCoalesceCompatible(ec1, ec2, program))
            return false;

        if(!canCoalesceSegments(ec1, ec2, program))
            return false;

        // OPT-1: move cheap O(1) import/export guards before the more expensive
        // O(V) volatile check and O(V·callgraph_depth) threads check so that
        // import/export-blocked pairs are rejected immediately.
        if(!canCoalesceImport(ec1, ec2, program))
            return false;

        if(!canCoalesceExport(ec1, ec2, program))
            return false;

        if(!canCoalesceVolatile(ec1, ec2, program))
            return false;

        if(!canCoalesceThreads(ec1, ec2, threadHeads, program))
            return false;

        if(!canCoalesceClobber(ec1, ec2, unknownFragments, program))
            return false;

        return true;
    }

    /**
     * Determines if two live range equivalence classes are candidates for coalescing by checking that they are not the same
     *
     * @param ec1 One equivalence class
     * @param ec2 Another equivalence class
     * @return True if the two equivalence classes can be coalesced into one without problems.
     */
    private static boolean canCoalesceNotEqual(LiveRangeEquivalenceClass ec1, LiveRangeEquivalenceClass ec2) {
        return !ec1.equals(ec2);
    }

    /**
     * Determines if two live range equivalence classes are candidates for coalescing by ensuring they are not from different data segments.
     *
     * @param ec1     One equivalence class
     * @param ec2     Another equivalence class
     * @param program The program
     * @return True if the two equivalence classes can be coalesced into one without problems.
     */
    static boolean canCoalesceSegments(LiveRangeEquivalenceClass ec1, LiveRangeEquivalenceClass ec2, Program program) {
        final VariableRef variableRef1 = ec1.getVariables().get(0);
        final String dataSegment1 = program.getScope().getVar(variableRef1).getDataSegment();
        final VariableRef variableRef2 = ec2.getVariables().get(0);
        final String dataSegment2 = program.getScope().getVar(variableRef2).getDataSegment();
        return dataSegment1.equals(dataSegment2);
    }


    /**
     * Determines if two live range equivalence classes can be coalesced without cross-thread clobber.
     * This is possible if they are both only called from the same thread head.
     * <p>
     * Added #820/27 - Ensure that export libraries are coalesced together, even if their threads differ.
     * Variables are coalesced if both first functions of the equivalent classes are an export library procedure.
     *
     * @param ec1         One equivalence class
     * @param ec2         Another equivalence class
     * @param threadHeads The heads (in the call graph) from each thread in the program
     * @param program     The program
     * @return True if the two equivalence classes can be coalesced into one without problems.
     */
    private static boolean canCoalesceThreads(LiveRangeEquivalenceClass ec1, LiveRangeEquivalenceClass ec2, Collection<ScopeRef> threadHeads, Program program) {
        if (threadHeads.size() <= 1) {
            return true;
        }
        CallGraph callGraph = program.getCallGraph();
        Collection<ScopeRef> threads1 = getEquivalenceClassThreads(ec1, program, threadHeads, callGraph);
        Collection<ScopeRef> threads2 = getEquivalenceClassThreads(ec2, program, threadHeads, callGraph);
        if (threads1.isEmpty() || threads2.isEmpty()) {
            // Global variables in libraries are not linked to main because it is not there!
            // Therefore, the threads can be empty if the equivalence class concerns a global variable.
            // In this case, never coalesce with a global variable (those zero-pages should stay persistent)!
            return false;
        }


      /* #820/27 - We allow the coalesce if the thread heads are both an export library
         for the equivalence class1 and class2. We want to coalesce the parameters of all exported procedures in the same
         zero-page allocations as much as possible.
      */
        Procedure proc1 = program.getScope().getProcedure((ProcedureRef) threads1.toArray()[0]);
        Procedure proc2 = program.getScope().getProcedure((ProcedureRef) threads2.toArray()[0]);
        if (proc1.isAsmExportLibraryProcedure() && proc2.isAsmExportLibraryProcedure()) {
            return true;
        } else {
            // #820/27 - Otherwise it is a normal equivalence test.
            return threads1.equals(threads2);
        }
    }

    /**
     * Find the threads for the variables in an equivalence class.
     *
     * @param equivalenceClass The equivalence class
     * @param program          The program
     * @param threadHeads      The threads (heads)
     * @param callGraph        The call graph
     * @return All threads containing variables in the equivalence class.
     */
    private static Collection<ScopeRef> getEquivalenceClassThreads(LiveRangeEquivalenceClass equivalenceClass, Program program, Collection<ScopeRef> threadHeads, CallGraph callGraph) {
        Collection<ScopeRef> threads = new ArrayList<>();
        for (VariableRef varRef : equivalenceClass.getVariables()) {
            Variable variable = program.getScope().getVariable(varRef);
            ScopeRef scopeRef = variable.getScope().getRef();
            if (scopeRef.equals(ScopeRef.ROOT)) {
                Procedure localProcedure = program.getScope().getLocalProcedure(SymbolRef.MAIN_PROC_NAME);
                // Global variables in libraries are not linked to main because it is not there!
                if (localProcedure != null && program.getAsmExportLibraryName() != null) {
                    ProcedureRef mainThreadHead = localProcedure.getRef();
                    if (!threads.contains(mainThreadHead)) {
                        threads.add(mainThreadHead);
                    }
                }
            } else {
                Collection<ScopeRef> recursiveCallers = callGraph.getRecursiveCallerProcs(scopeRef);
                for (ScopeRef threadHead : threadHeads) {
                    if (recursiveCallers.contains(threadHead)) {
                        if (!threads.contains(threadHead)) {
                            threads.add(threadHead);
                        }
                    }
                }
            }
        }
        return threads;
    }

    /**
     * Determines if two live range equivalence classes have compatible registers.
     * The registers are compatible if they are in memory and have the same type and size.
     *
     * @param ec1     One equivalence class
     * @param ec2     Another equivalence class
     * @param program The program
     * @return True if the two equivalence classes can be coalesced into one without problems.
     */
    static boolean canCoalesceCompatible(LiveRangeEquivalenceClass ec1, LiveRangeEquivalenceClass ec2, Program program) {
        Registers.Register register1 = ec1.getRegister();
        Registers.Register register2 = ec2.getRegister();

        // Check the both registers are in memory
        if (!register1.isMem() || !register2.isMem())
            return false;

        // Check the both registers have the same type
        if (!register1.getType().equals(register2.getType()))
            return false;
        // Check the both registers have the same size
        if (register1.getBytes() != register2.getBytes())
            return false;

        // check if either are in the reserved zp registers
        if (register1 instanceof Registers.RegisterZpMem) {
            Integer zp = ((Registers.RegisterZpMem) register1).getZp();
            if (program.getReservedZps().contains(zp))
                return false;
            if (register1.isAddressHardcoded())
                return false;
        }
        if (register2 instanceof Registers.RegisterZpMem) {
            Integer zp = ((Registers.RegisterZpMem) register2).getZp();
            if (program.getReservedZps().contains(zp))
                return false;
            if (register2.isAddressHardcoded())
                return false;
        }

        // #820/27 - Check for imported libraries if the register memory areas are hardcoded.
        // And coalesce only when these hardcoded memory areas are equal.
        if (register1 instanceof Registers.RegisterZpMem && register2 instanceof Registers.RegisterZpMem) {
            int zp1 = ((Registers.RegisterZpMem) register1).getZp();
            int zp2 = ((Registers.RegisterZpMem) register2).getZp();

            if (register1.isAddressHardcoded() && register2.isAddressHardcoded())
                if (zp1 != zp2)
                    return false;
        }
        return true;
    }

    /**
     * Determines if two live range equivalence classes can be coalesced without overlap or missing fragments.
     * <p>
     * OPT-6A: Unlike the former implementation this method does <em>not</em> call
     * {@link Pass4AssertNoCpuClobber#hasClobberProblem} because that check is a structural
     * no-op for memory coalescing: every alive variable hits the {@code isMem()} early-continue
     * inside {@code hasClobberProblem()}, so the method always returns {@code false} for
     * memory-only register combinations.  Removing the call eliminates one full traversal of
     * the generated ASM for every candidate pair.
     * <p>
     * OPT-6B: The live-range overlap check and the code generation are scoped to only the
     * procedures that contain variables from {@code ec1} or {@code ec2} (plus their direct
     * callers for call-site overlap correctness).  For programs with many procedures this
     * avoids regenerating the entire program for each candidate pair.
     *
     * @param ec1              One equivalence class
     * @param ec2              Another equivalence class
     * @param unknownFragments Receives information about any unknown fragments encountered during ASM generation
     * @param program          The program
     * @return True if the two equivalence classes can be coalesced into one without problems.
     */
    private static boolean canCoalesceClobber(LiveRangeEquivalenceClass ec1, LiveRangeEquivalenceClass ec2, Set<String> unknownFragments, Program program) {
        Registers.Register register1 = ec1.getRegister();
        // Build the test combination: ec2 acquires ec1's register.
        RegisterCombination combination = new RegisterCombination();
        combination.setRegister(ec2, register1);

        // Reset register allocation to the original zero-page allocation.
        new Pass4RegistersFinalize(program).allocate(false, false);
        // Apply the test combination (ec2 variables now share ec1's ZP address).
        combination.allocate(program);

        // OPT-6B: Determine which procedure scopes have changed allocation so we
        // can scope both the overlap check and the code-generation fragment check.
        Set<ScopeRef> changedScopes = getChangedScopes(ec1, ec2, program);

        // OPT-6B: Use a scope-limited overlap check when possible; fall back to
        // the full-program check when variables are in the ROOT scope (globals).
        boolean overlapping = changedScopes.isEmpty()
                ? Pass4RegisterUpliftCombinations.isAllocationOverlapping(program)
                : Pass4RegisterUpliftCombinations.isAllocationOverlapping(program, changedScopes);
        if (overlapping) return false;

        // OPT-6A + OPT-6B: Fragment-availability check.
        // hasClobberProblem() is intentionally omitted — it is always false for
        // memory-allocated variables (every variable hits the isMem() early-continue
        // in Pass4AssertNoCpuClobber).  See COALESCE_ANALYSIS.md §3 OPT-6A.
        // OPT-6B: when changedScopes is non-empty a scope filter is set on the code
        // generator so that only the affected procedures are (re-)generated.
        try {
            program.clearPhiTransitions();
            Pass4CodeGeneration codeGen = new Pass4CodeGeneration(program, false, program.isWarnFragmentMissing());
            if (!changedScopes.isEmpty()) {
                // OPT-6B: only regenerate ASM for the affected scopes.
                codeGen.setScopeFilter(changedScopes);
            }
            codeGen.generate(program.getAsmExportLibraryName());
        } catch (AsmFragmentTemplateSynthesizer.UnknownFragmentException e) {
            unknownFragments.add(e.getFragmentSignature());
            return false;
        }
        return true;
    }

    /**
     * OPT-6B: Collect the set of procedure scopes that contain variables from either
     * equivalence class, plus their direct callers.
     * <p>
     * The direct callers are included so that the scope-limited live-range overlap check
     * covers call-site statements where variables from one class may be alive while the
     * other class's variables are being invoked.
     * <p>
     * When the result is empty (all variables are ROOT-scoped globals) the caller falls
     * back to a full-program check.
     *
     * @param ec1     First equivalence class
     * @param ec2     Second equivalence class
     * @param program The program
     * @return Mutable set of affected {@link ScopeRef}s; empty when variables are not
     *         procedure-scoped.
     */
    private static Set<ScopeRef> getChangedScopes(LiveRangeEquivalenceClass ec1, LiveRangeEquivalenceClass ec2, Program program) {
        Set<ScopeRef> scopes = new LinkedHashSet<>();
        for (VariableRef varRef : ec1.getVariables()) {
            ScopeRef scopeRef = program.getScope().getVariable(varRef).getScope().getRef();
            if (!ScopeRef.ROOT.equals(scopeRef)) scopes.add(scopeRef);
        }
        for (VariableRef varRef : ec2.getVariables()) {
            ScopeRef scopeRef = program.getScope().getVariable(varRef).getScope().getRef();
            if (!ScopeRef.ROOT.equals(scopeRef)) scopes.add(scopeRef);
        }
        if (scopes.isEmpty()) return scopes;
        // Add direct callers so the overlap check catches call-site live ranges.
        CallGraph callGraph = program.getCallGraph();
        Set<ScopeRef> callerScopes = new LinkedHashSet<>();
        for (ScopeRef scopeRef : scopes) {
            callerScopes.addAll(callGraph.getCallerProcs(scopeRef));
        }
        scopes.addAll(callerScopes);
        return scopes;
    }

    /**
     * Determines if any volatile variables prevents coalescing two equivalence classes
     *
     * @param ec1     One equivalence class
     * @param ec2     Another equivalence class
     * @param program The program
     * @return True if the two equivalence classes can be coalesced into one without problems with volatility.
     */
    private static boolean canCoalesceVolatile(LiveRangeEquivalenceClass ec1, LiveRangeEquivalenceClass ec2, Program program) {
        // If any variable inside is volatile only allow coalesceing with itself
        if (ec1.hasVolatile(program) || ec2.hasVolatile(program)) {
            Variable baseVar1 = ec1.getSingleVariableBase(program);
            Variable baseVar2 = ec2.getSingleVariableBase(program);
            if (baseVar1 == null || baseVar2 == null) {
                // One of the equivalence classes have different base variables inside
                return false;
            }
            if (!baseVar1.equals(baseVar2)) {
                // The two equivalence classes have different base variables
                return false;
            }
        }
        return true;
    }

    /**
     * Determines if any library imported variables prevents coalescing two equivalence classes.
     * #820/46 - Don't coalesce if one of the registers represents a return value or a parameter from an imported library.
     *
     * @param ec1     One equivalence class
     * @param ec2     Another equivalence class
     * @param program The program
     * @return True if the two equivalence classes can be coalesced into one without problems with imports.
     */
    static boolean canCoalesceImport(LiveRangeEquivalenceClass ec1, LiveRangeEquivalenceClass ec2, Program program) {
        // If any variable inside is imported, reject to coalesce.
        return !ec1.hasImport(program) && !ec2.hasImport(program);
    }

    /**
     * Determines if any library exported procedure variables prevents coalescing two equivalence classes.
     * #820/46 - Variables with main memory registers should not coalesce when exported cross exported procedures!
     * Variables with zero-page registers SHOULD coalesce when exported cross exported procedures!
     * @param ec1     One equivalence class
     * @param ec2     Another equivalence class
     * @param program The program
     * @return True if the two equivalence classes can be coalesced into one without problems with exports.
     */
    private static boolean canCoalesceExport(LiveRangeEquivalenceClass ec1, LiveRangeEquivalenceClass ec2, Program program) {
        // If any of the registers are not in main memory, coalesce is possible.
        if (!(ec1.getRegister() instanceof Registers.RegisterMainMem) || !(ec2.getRegister() instanceof Registers.RegisterMainMem)) {
            return true;
        }

        Procedure proc1 = ec1.hasExport(program);
        Procedure proc2 = ec2.hasExport(program);

        // Otherwise, if there aren't any exports, coalesce can also happen.
        if(proc1 == null && proc2 == null)
            return true;

        if (proc1 != null && proc2 != null) {
            // We can only coalesce exported with exported procedures, there is no mix possible.
            // And the name of the procedure must be the same!
            return proc1.equals(proc2);
        }

        return false;
    }

    /**
     * Try to coalesce two live range equivalence classes
     *
     * @param candidate        The candidate for coalescing
     * @param threadHeads      The thread heads (get using {@link #getThreadHeads(Program)})
     * @param unknownFragments Receives information about ASM fragments that can't be created during the coalescence).
     * @param program          The program.
     * @return true if the coalescence succeeds and the program was updated. false otherwise.
     */
    public static boolean attemptCoalesce(LiveRangeEquivalenceClassCoalesceCandidate candidate, Collection<ScopeRef> threadHeads, Set<String> unknownFragments, Program program) {
        LiveRangeEquivalenceClassSet liveRangeEquivalenceClassSet = program.getLiveRangeEquivalenceClassSet();
        List<LiveRangeEquivalenceClass> equivalenceClasses = liveRangeEquivalenceClassSet.getEquivalenceClasses();
        if (equivalenceClasses.contains(candidate.getEc1()) && equivalenceClasses.contains(candidate.getEc2())) {
            // Both equivalence classes still exist
            if (Pass4MemoryCoalesce.canCoalesce(candidate.getEc1(), candidate.getEc2(), threadHeads, unknownFragments, program)) {
                String scoreString = (candidate.getScore() == null) ? "" : (" - score: " + candidate.getScore());
                program.getLog().append("Coalescing zero page register [ " + candidate.getEc1() + " ] with [ " + candidate.getEc2() + " ]" + scoreString);
                liveRangeEquivalenceClassSet.consolidate(candidate.getEc1(), candidate.getEc2());
                // Reset the program register allocation
                program.getLiveRangeEquivalenceClassSet().storeRegisterAllocation();
                return true;
            }
        }
        return false;
    }


    /**
     * A pair of live range equivalence classes that are candidates for coalescing.
     * The pair is unordered - meaning it is equal to the pair with the same classes in opposite order.
     */
    static class LiveRangeEquivalenceClassCoalesceCandidate {
        private LiveRangeEquivalenceClass ec1;
        private LiveRangeEquivalenceClass ec2;
        private Integer score;

        public LiveRangeEquivalenceClassCoalesceCandidate(LiveRangeEquivalenceClass ec1, LiveRangeEquivalenceClass ec2, Integer score) {
            this.ec1 = ec1;
            this.ec2 = ec2;
            this.score = score;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            LiveRangeEquivalenceClassCoalesceCandidate that = (LiveRangeEquivalenceClassCoalesceCandidate) o;
            if (ec1.equals(that.ec1) && ec2.equals(that.ec2)) return true;
            if (ec1.equals(that.ec2) && ec2.equals(that.ec1)) return true;
            return false;
        }

        @Override
        public int hashCode() {
            return ec1.hashCode() + ec2.hashCode();
        }

        public Integer getScore() {
            return score;
        }

        public LiveRangeEquivalenceClass getEc1() {
            return ec1;
        }

        public LiveRangeEquivalenceClass getEc2() {
            return ec2;
        }
    }
}
