package dk.camelot64.kickc.passes.calcs;

import dk.camelot64.kickc.model.*;
import dk.camelot64.kickc.model.symbols.Scope;
import dk.camelot64.kickc.model.values.ScopeRef;
import dk.camelot64.kickc.model.values.VariableRef;

import java.util.*;

/*** Find the variable equivalence classes to attempt to uplift in each scope */
public class PassNCalcRegisterUpliftProgram extends PassNCalcBase<RegisterUpliftProgram> {

   public PassNCalcRegisterUpliftProgram(Program program) {
      super(program);
   }


   /*** Find the variable equivalence classes to attempt to uplift in each scope */
   @Override
   public RegisterUpliftProgram calculate() {
      LiveRangeEquivalenceClassSet equivalenceClassSet = getProgram().getLiveRangeEquivalenceClassSet();
      final VariableRegisterWeights registerWeights = getProgram().getVariableRegisterWeights();

      RegisterUpliftProgram registerUpliftProgram = new RegisterUpliftProgram();
      Collection<Scope> allScopes = getProgram().getScope().getAllScopes(true);
      allScopes.add(getScope());
      for(Scope scope : allScopes) {
         ScopeRef scopeRef = scope.getRef();
         RegisterUpliftScope registerUpliftScope = registerUpliftProgram.addRegisterUpliftScope(scopeRef);
         // Find live range equivalence classes for the scope
         List<LiveRangeEquivalenceClass> equivalenceClasses = new ArrayList<>();
         for(LiveRangeEquivalenceClass equivalenceClass : equivalenceClassSet.getEquivalenceClasses()) {
            VariableRef variableRef = equivalenceClass.getVariables().get(0);
            if(variableRef.getScopeNames().equals(scopeRef.getFullName())) {
               equivalenceClasses.add(equivalenceClass);
            }
         }
         Collections.sort(equivalenceClasses, (o1, o2) -> Double.compare(registerWeights.getTotalWeight(o2), registerWeights.getTotalWeight(o1)));
         registerUpliftScope.setEquivalenceClasses(equivalenceClasses);
      }

      // OPT-U1: sort scopes in topological order (callees before callers) with weight as tie-breaker,
      // so that when scope S is uplifted all its callees have already been committed.
      List<RegisterUpliftScope> upliftScopes = registerUpliftProgram.getRegisterUpliftScopes();
      List<RegisterUpliftScope> sortedScopes = topologicalWeightSort(upliftScopes, getProgram().getCallGraph(), registerWeights);
      registerUpliftProgram.setRegisterUpliftScopes(sortedScopes);

      return registerUpliftProgram;
   }

   /**
    * Sort uplift scopes so that callees come before their callers (reverse topological order of the call graph).
    * Within the same topological level, scopes are ordered by total register weight descending (heaviest first).
    * This ensures that when a scope is uplifted, all procedures it calls have already been committed,
    * giving the clobber and overlap checks the most accurate view of the program state.
    * Cycles in the call graph (recursive procedures) are appended at the end, sorted by weight.
    * OPT-U1
    *
    * @param upliftScopes All uplift scopes to sort
    * @param callGraph    The program call graph
    * @param weights      Variable register weights used for tie-breaking
    * @return Sorted list — callees before callers, heaviest first within each topological level
    */
   private static List<RegisterUpliftScope> topologicalWeightSort(
         List<RegisterUpliftScope> upliftScopes,
         CallGraph callGraph,
         VariableRegisterWeights weights) {

      // Build fast-lookup structures
      Set<ScopeRef> upliftRefs = new LinkedHashSet<>();
      Map<ScopeRef, RegisterUpliftScope> scopeByRef = new LinkedHashMap<>();
      for(RegisterUpliftScope s : upliftScopes) {
         upliftRefs.add(s.getScopeRef());
         scopeByRef.put(s.getScopeRef(), s);
      }

      // For each scope S: pendingCallees[S] = number of distinct callees of S (within the uplift list)
      // that have not yet been output.  A scope is "ready" when pendingCallees == 0.
      // waitingCallers[callee] = set of caller scopes that are blocked waiting for callee to be processed.
      Map<ScopeRef, Integer> pendingCallees = new LinkedHashMap<>();
      Map<ScopeRef, Set<ScopeRef>> waitingCallers = new LinkedHashMap<>();
      for(ScopeRef ref : upliftRefs) {
         pendingCallees.put(ref, 0);
         waitingCallers.put(ref, new LinkedHashSet<>());
      }
      // Populate: for each callee in the uplift list, add its callers (also in the uplift list)
      for(ScopeRef callee : upliftRefs) {
         for(ScopeRef caller : callGraph.getCallerProcs(callee)) {
            if(upliftRefs.contains(caller) && !caller.equals(callee)) {
               if(waitingCallers.get(callee).add(caller)) {
                  // First time we see this callee→caller edge: increment caller's pending count
                  pendingCallees.merge(caller, 1, Integer::sum);
               }
            }
         }
      }

      // Kahn's algorithm: use a max-weight priority queue so heaviest ready scope is output first
      PriorityQueue<RegisterUpliftScope> ready = new PriorityQueue<>((a, b) ->
            Double.compare(weights.getTotalWeights(b), weights.getTotalWeights(a)));
      for(ScopeRef ref : upliftRefs) {
         if(pendingCallees.get(ref) == 0) {
            ready.add(scopeByRef.get(ref));
         }
      }

      List<RegisterUpliftScope> sorted = new ArrayList<>(upliftScopes.size());
      Set<ScopeRef> processed = new LinkedHashSet<>();
      while(!ready.isEmpty()) {
         RegisterUpliftScope next = ready.poll();
         sorted.add(next);
         processed.add(next.getScopeRef());
         // Unblock callers of the scope we just output
         for(ScopeRef callerRef : waitingCallers.get(next.getScopeRef())) {
            int remaining = pendingCallees.merge(callerRef, -1, Integer::sum);
            if(remaining == 0) {
               ready.add(scopeByRef.get(callerRef));
            }
         }
      }

      // Append any remaining scopes (from call-graph cycles / mutual recursion), sorted by weight
      if(sorted.size() < upliftScopes.size()) {
         List<RegisterUpliftScope> cyclic = new ArrayList<>();
         for(RegisterUpliftScope s : upliftScopes) {
            if(!processed.contains(s.getScopeRef())) {
               cyclic.add(s);
            }
         }
         cyclic.sort((a, b) -> Double.compare(weights.getTotalWeights(b), weights.getTotalWeights(a)));
         sorted.addAll(cyclic);
      }

      return sorted;
   }

}
