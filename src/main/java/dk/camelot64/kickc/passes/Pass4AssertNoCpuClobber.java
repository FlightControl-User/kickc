package dk.camelot64.kickc.passes;

import dk.camelot64.kickc.asm.AsmChunk;
import dk.camelot64.cpufamily6502.CpuClobber;
import dk.camelot64.kickc.asm.AsmProgram;
import dk.camelot64.kickc.model.*;
import dk.camelot64.kickc.model.statements.*;
import dk.camelot64.kickc.model.symbols.Variable;
import dk.camelot64.kickc.model.values.LabelRef;
import dk.camelot64.kickc.model.values.RValue;
import dk.camelot64.kickc.model.values.ScopeRef;
import dk.camelot64.kickc.model.values.ValueList;
import dk.camelot64.kickc.model.values.VariableRef;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/*** Ensures that no statement clobbers a CPU register used by an alive variable - and that assigning statements clobber the CPU registers they assign to */
public class Pass4AssertNoCpuClobber extends Pass2Base {

   public Pass4AssertNoCpuClobber(Program program) {
      super(program);
   }

   /**
    * Get all CPU registers clobbered by the ASM generated from a specific statement in the program
    *
    * @param clobber The clobber
    * @return The clobbered CPU registers
    */
   public static Collection<Registers.Register> getClobberRegisters(CpuClobber clobber) {
      List<Registers.Register> clobberRegisters = new ArrayList<>();
      if(clobber.isRegisterA()) {
         clobberRegisters.add(Registers.getRegisterA());
      }
      if(clobber.isRegisterX()) {
         clobberRegisters.add(Registers.getRegisterX());
      }
      if(clobber.isRegisterY()) {
         clobberRegisters.add(Registers.getRegisterY());
      }
      if(clobber.isRegisterZ()) {
         clobberRegisters.add(Registers.getRegisterZ());
      }
      return clobberRegisters;
   }

   /**
    * Check that no statement clobbers a CPU register used by an alive variable
    */
   public void check() {
      if(hasClobberProblem(true)) {
         throw new CompileError("CLOBBER ERROR! See log for more info.");
      }
   }

   /**
    * Determines whether any statement in the ASM program that clobbers a CPU register used by an alive variable
    *
    * @return true if there is a clobber problem in the program
    */
   public boolean hasClobberProblem(boolean verbose) {
      AsmProgram asm = getProgram().getAsm();
      boolean clobberProblem = false;
      for(AsmChunk asmChunk : asm.getChunks()) {
         if(asmChunk.getStatementIdx() != null && hasClobberProblemInChunk(asmChunk, verbose)) {
            clobberProblem = true;
            if(!verbose) {
               return true;
            }
         }
      }
      return clobberProblem;
   }

   /**
    * Scope-limited clobber checking used by uplift delta attempts.
    * Falls back to full-program checking when crossing phi transitions to untouched scopes.
    */
   public boolean hasClobberProblemInScopes(Set<ScopeRef> affectedScopes, boolean fail) {
      if(affectedScopes == null || affectedScopes.isEmpty()) {
         return hasClobberProblem(fail);
      }
      AsmProgram asm = getProgram().getAsm();
      boolean clobberProblem = false;
      for(AsmChunk asmChunk : asm.getChunks()) {
         if(asmChunk.getStatementIdx() == null) {
            continue;
         }
         int statementIdx = asmChunk.getStatementIdx();
         Graph.Block block = getProgram().getStatementInfos().getBlock(statementIdx);
         if(block == null) {
            continue;
         }
         if(!affectedScopes.contains(block.getScope()) && !isBoundaryPhiTransitionChunk(asmChunk, affectedScopes)) {
            continue;
         }
         if(hasClobberProblemInChunk(asmChunk, fail)) {
            clobberProblem = true;
            if(!fail) {
               return true;
            }
         }
      }
      if(hasClobberProblemInPhiTransitions(affectedScopes, fail)) {
         return true;
      }
      return clobberProblem;
   }

   private boolean isBoundaryPhiTransitionChunk(AsmChunk asmChunk, Set<ScopeRef> affectedScopes) {
      Integer statementIdx = asmChunk.getStatementIdx();
      if(statementIdx == null) {
         return false;
      }
      Statement statement = getProgram().getStatementInfos().getStatement(statementIdx);
      if(!(statement instanceof StatementPhiBlock) || asmChunk.getSubStatementId() == null) {
         return false;
      }
      Graph.Block toBlock = getProgram().getStatementInfos().getBlock(statementIdx);
      if(toBlock == null) {
         return false;
      }
      PhiTransitions phiTransitions = getProgram().getPhiTransitions().get(toBlock.getLabel());
      if(phiTransitions == null) {
         return false;
      }
      PhiTransitions.PhiTransition phiTransition = phiTransitions.getTransition(asmChunk.getSubStatementId());
      if(phiTransition == null) {
         return false;
      }
      for(Graph.Block fromBlock : phiTransition.getFromBlocks()) {
         if(affectedScopes.contains(fromBlock.getScope())) {
            return true;
         }
      }
      return false;
   }

   private boolean hasClobberProblemInPhiTransitions(Set<ScopeRef> affectedScopes, boolean fail) {
      Set<Graph.Block> boundaryBlocks = new LinkedHashSet<>();
      Map<ScopeRef, List<Graph.Block>> blocksByScope = getProgram().getBlocksByScopeCache();
      for(ScopeRef affectedScope : affectedScopes) {
         List<Graph.Block> blocks = blocksByScope.get(affectedScope);
         if(blocks == null) {
            continue;
         }
         for(Graph.Block block : blocks) {
            for(LabelRef successorRef : block.getSuccessors()) {
               Graph.Block successor = getProgram().getGraph().getBlock(successorRef);
               if(successor != null && successor.hasPhiBlock() && !affectedScopes.contains(successor.getScope())) {
                  boundaryBlocks.add(block);
               }
            }
         }
      }
      if(boundaryBlocks.isEmpty()) {
         return false;
      }
      // Conservative safety net: if the changed scopes cross into untouched phi scopes,
      // defer to the full-program clobber checker to avoid silent boundary bugs.
      return hasClobberProblem(fail);
   }

   private boolean hasClobberProblemInChunk(AsmChunk asmChunk, boolean fail) {
      int statementIdx = asmChunk.getStatementIdx();
      Statement statement = getProgram().getStatementInfos().getStatement(statementIdx);
      CpuClobber asmChunkClobber = asmChunk.getClobber();
      Collection<Registers.Register> clobberRegisters = getClobberRegisters(asmChunkClobber);
      Collection<VariableRef> assignedVars = Pass4RegisterUpliftPotentialRegisterAnalysis.getAssignedVars(statement);

      List<VariableRef> aliveVars = new ArrayList<>(getProgram().getLiveRangeVariablesEffective().getAliveEffective(statement));

      if(statement instanceof StatementPhiBlock && asmChunk.getSubStatementId() != null && asmChunk.getSubStatementIdx() != null) {
         String phiTransitionId = asmChunk.getSubStatementId();
         int transitionAssignmentIdx = asmChunk.getSubStatementIdx();
         Graph.Block statementBlock = getProgram().getStatementInfos().getBlock(statementIdx);
         Map<LabelRef, PhiTransitions> programPhiTransitions = getProgram().getPhiTransitions();
         PhiTransitions phiTransitions = programPhiTransitions.get(statementBlock.getLabel());
         if(phiTransitions != null) {
            PhiTransitions.PhiTransition phiTransition = phiTransitions.getTransition(phiTransitionId);
            if(phiTransition != null) {
               for(PhiTransitions.PhiTransition.PhiAssignment phiAssignment : phiTransition.getAssignments()) {
                  if(phiAssignment.getAssignmentIdx() != transitionAssignmentIdx) {
                     VariableRef assignedVar = phiAssignment.getVariable();
                     assignedVars.remove(assignedVar);
                  }
                  if(phiAssignment.getAssignmentIdx() > transitionAssignmentIdx) {
                     RValue rValue = phiAssignment.getrValue();
                     Collection<VariableRef> alive = VariableReferenceInfos.getReferencedVars(rValue);
                     aliveVars.addAll(alive);
                  }
               }
            }
         }
      }

      if(statement instanceof StatementCallPrepare && asmChunk.getSubStatementId() != null && asmChunk.getSubStatementIdx() != null) {
         int parameterIdx = asmChunk.getSubStatementIdx();
         final StatementCallPrepare callPrepare = (StatementCallPrepare) statement;
         final int numParameters = callPrepare.getNumParameters();
         for(int idx = parameterIdx + 1; idx < numParameters; idx++) {
            final RValue parameter = callPrepare.getParameter(idx);
            Collection<VariableRef> alive = VariableReferenceInfos.getReferencedVars(parameter);
            aliveVars.addAll(alive);
         }
      }

      if(statement instanceof StatementCallFinalize && asmChunk.getSubStatementId() != null && asmChunk.getSubStatementIdx() != null) {
         int memberIdx = asmChunk.getSubStatementIdx();
         final StatementCallFinalize stmtCallFinalize = (StatementCallFinalize) statement;
         final List<RValue> lValues = ((ValueList) stmtCallFinalize.getlValue()).getList();
         final int numLValues = lValues.size();
         for(int idx = 0; idx < numLValues; idx++) {
            if(idx != memberIdx) {
               final VariableRef assignedVar = (VariableRef) lValues.get(idx);
               assignedVars.remove(assignedVar);
            }
         }
      }

      if(statement instanceof StatementReturn && asmChunk.getSubStatementId() != null && asmChunk.getSubStatementIdx() != null) {
         int memberIdx = asmChunk.getSubStatementIdx();
         final StatementReturn stmtReturn = (StatementReturn) statement;
         final List<RValue> returnValues = ((ValueList) stmtReturn.getValue()).getList();
         final int numReturnValues = returnValues.size();
         for(int idx = memberIdx + 1; idx < numReturnValues; idx++) {
            final RValue returnValue = returnValues.get(idx);
            Collection<VariableRef> alive = VariableReferenceInfos.getReferencedVars(returnValue);
            aliveVars.addAll(alive);
         }
      }

      for(VariableRef aliveVarRef : aliveVars) {
         Variable variable = getProgram().getSymbolInfos().getVariable(aliveVarRef);
         Registers.Register aliveVarRegister = variable.getAllocation();
         if(aliveVarRegister == null || aliveVarRegister.isMem()) {
            continue;
         }
         if(assignedVars.contains(aliveVarRef)) {
            continue;
         }

         Variable aliveVar = getProgram().getSymbolInfos().getVariable(aliveVarRef);
         if(aliveVar.isAsmLibraryProcedureParameter()) {
            continue;
         }
         if(clobberRegisters.contains(aliveVarRegister)) {
            if(fail) {
               throw new CompileError(
                     "Error! Generated ASM has register clobber problem. " +
                           "Alive variable " + aliveVarRef + " register " + aliveVarRegister + " clobbered by the ASM generated by statement " + statement.toString(getProgram(), true),
                     statement.getSource()
               );
            }
            return true;
         }
      }
      return false;
   }

}
