package dk.camelot64.kickc.runtime;

import dk.camelot64.kickc.asm.AsmChunk;
import dk.camelot64.kickc.asm.AsmComment;
import dk.camelot64.kickc.asm.AsmFormat;
import dk.camelot64.kickc.asm.AsmInlineKickAsm;
import dk.camelot64.kickc.asm.AsmInstruction;
import dk.camelot64.kickc.model.Program;
import dk.camelot64.kickc.model.Registers;
import dk.camelot64.kickc.model.VariableReferenceInfos;
import dk.camelot64.kickc.model.statements.Statement;
import dk.camelot64.kickc.model.statements.StatementCall;
import dk.camelot64.kickc.model.statements.StatementPhiBlock;
import dk.camelot64.kickc.model.statements.StatementSource;
import dk.camelot64.kickc.model.symbols.Variable;
import dk.camelot64.kickc.model.values.ConstantInteger;
import dk.camelot64.kickc.model.values.ScopeRef;
import dk.camelot64.kickc.model.values.VariableRef;

import javax.json.Json;
import javax.json.JsonObjectBuilder;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Preserve C statement boundaries and allocations in the object file before linking discards the IR. */
public final class DebugInfoEmitter {
   private DebugInfoEmitter() {}

   public static void annotate(Program program) {
      var alive = program.getLiveRangeVariables().getLiveRangeVariablesByStatement();
      var references = program.getVariableReferenceInfos();
      var callSites = callSites(program);
      Set<Integer> started = new HashSet<>();
      for(AsmChunk chunk : program.getAsm().getChunks()) {
         Locations locations = new Locations();
         if("variables".equals(chunk.getSource()) && chunk.getScopeLabel().isEmpty()) {
            for(Variable var : program.getScope().getAllVars(false)) {
               if(var.isKindLoadStore() || var.isArray())
                  locations.add(program, var, null, true);
            }
         } else {
            if(chunk.getLines().stream().noneMatch(line -> line instanceof AsmInstruction || line instanceof AsmInlineKickAsm))
               continue;
            Integer index = chunk.getStatementIdx();
            Statement statement = index == null ? null : program.getGraph().getStatementByIndex(index);
            if(statement != null) {
               // Argument moves and the JSR are attributed to the callee's entry PHI.
               // At these instructions the active C frame is still the caller.
               if(statement instanceof StatementPhiBlock && callSites.containsKey(chunk.getSubStatementId()))
                  statement = callSites.get(chunk.getSubStatementId());
               StatementSource source = statement.getSource();
               if(source != null && source.getFileName() != null && source.getLineNumber() != null)
                  chunk.getLines().add(0, new AsmComment(" " + source.getFileName() + ":" + source.getLineNumber(), false));

               // The compiler's live set is for statement EXIT. A breakpoint observes the inputs.
               boolean phi = statement instanceof StatementPhiBlock;
               boolean call = statement instanceof StatementCall;
               if(phi || call || started.add(index)) {
                  var live = alive.getAlive(statement.getIndex());
                  Set<VariableRef> inputs = new LinkedHashSet<>(live);
                  inputs.removeAll(references.getDefinedVars(statement));
                  if(phi)
                     addPhiInputs(program, chunk, live, inputs);
                  else if(!call || started.add(statement.getIndex()))
                     inputs.addAll(references.getUsedVars(statement));
                  for(VariableRef ref : inputs) {
                     Variable var = program.getSymbolInfos().getVariable(ref);
                     if(var == null || var.isKindLoadStore() && var.getScope() == program.getScope()) continue;
                     var owner = var.getContainingProcedure();
                     if(owner == null || owner.getFullName().equals(chunk.getScopeLabel()))
                        locations.add(program, var, source, false);
                  }
               }
            }
         }
         // Empty records are boundaries too. They stop the previous statement's locations leaking.
         chunk.getLines().add(0, new AsmComment(" @kickc " + locations.json.build(), false));
      }
   }

   // A loop edge can have several parallel assignments. Until a move executes, the
   // source is valid. Afterwards only a live destination is safe to show. Shared
   // edges can have different source variables in the same machine location.
   private static void addPhiInputs(Program program, AsmChunk chunk, List<VariableRef> live,
                                    Set<VariableRef> inputs) {
      if(chunk.getSubStatementId() == null || chunk.getSubStatementIdx() == null) return;
      var block = program.getStatementInfos().getBlock(chunk.getStatementIdx());
      var transitions = program.getPhiTransitions().get(block.getLabel());
      if(transitions == null) return;
      var edge = transitions.getTransition(chunk.getSubStatementId());
      if(edge == null) return;
      boolean pending = false;
      for(var assignment : edge.getAssignments()) {
         if(assignment.getAssignmentIdx() == chunk.getSubStatementIdx()) pending = true;
         if(!pending) {
            if(live.contains(assignment.getVariable())) inputs.add(assignment.getVariable());
         } else if(edge.getFromBlocks().size() == 1) {
            inputs.addAll(VariableReferenceInfos.getReferencedVars(assignment.getrValue()));
         }
      }
   }

   // PHI calls emit argument moves and the JSR in the callee's entry PHI chunks.
   // Their transition ID identifies the caller even when many sites share a callee.
   private static Map<String, StatementCall> callSites(Program program) {
      Map<String, StatementCall> sites = new HashMap<>();
      var transitions = program.getPhiTransitions();
      for(var block : program.getGraph().getAllBlocks()) {
         var callee = block.getCallSuccessor();
         if(callee == null) continue;
         var entries = transitions.get(callee);
         if(entries == null) continue;
         var edge = entries.getTransition(block);
         if(edge == null) continue;
         for(Statement statement : block.getStatements()) {
            if(statement instanceof StatementCall call && call.getProcedure() != null
                  && callee.equals(call.getProcedure().getLabelRef())) {
               sites.put(edge.getTransitionId(), call);
               break;
            }
         }
      }
      return sites;
   }

   private static final class Locations {
      final JsonObjectBuilder json = Json.createObjectBuilder();
      final Map<String, Integer> depths = new HashMap<>();

      void add(Program program, Variable var, StatementSource source, boolean fixed) {
         var type = RuntimeMetaEmitter.inferWatchType(var);
         if(type == null) return;
         Registers.Register reg = var.getAllocation();
         String place;
         if(reg instanceof Registers.RegisterCpuByte) {
            place = reg.getType().name().substring("REG_".length());
         } else if(reg instanceof Registers.RegisterZpMem zp && zp.isAddressHardcoded()) {
            place = "$" + Integer.toHexString(zp.getZp());
         } else if(reg instanceof Registers.RegisterMainMem mem && mem.getAddress() != null && mem.isAddressHardcoded()) {
            place = "$" + Long.toHexString(mem.getAddress());
         } else if((reg != null && reg.isMem()) || var.isArray()) {
            // The linker can relocate zero page. Resolve the final assembler label after linking.
            place = "@" + AsmFormat.getAsmSymbolName(program, var, ScopeRef.ROOT).replaceFirst("^@", "");
         } else if(reg instanceof Registers.RegisterConstant constant && constant.getConstantValue() instanceof ConstantInteger n) {
            place = "=" + n.getInteger();
         } else return;

         // C lookup follows the declaration, while relocation always follows the
         // allocated variable. A single allocation can also back an inline parameter.
         for(var origin : var.getDebugNames(source)) {
            String name = origin.owner().isEmpty() ? origin.name() : origin.owner() + "." + origin.name();
            if(name.contains("$") || name.contains("__") || origin.name().equals("return")) continue;
            if(depths.getOrDefault(name, -1) > origin.depth()) continue;
            depths.put(name, origin.depth());
            var binding = Json.createArrayBuilder().add((fixed ? "!" : "") + place)
                  .add(type.keyword()).add(var.getType().toCDecl(origin.name()));
            if(!origin.owner().isEmpty()) {
               binding.add(origin.parameter() ? "parameter" : "local").add(origin.owner());
               if(origin.inlined()) binding.add("inline");
            }
            json.add(name, binding);
         }
      }
   }
}
