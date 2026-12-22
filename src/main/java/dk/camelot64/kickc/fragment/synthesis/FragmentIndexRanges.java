package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAddresses;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAddresses.IndexRange;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentGoal;
import dk.camelot64.kickc.fragment.synthesis.graph.ValueSlot;
import dk.camelot64.kickc.model.Graph;
import dk.camelot64.kickc.model.Program;
import dk.camelot64.kickc.model.operators.Operators;
import dk.camelot64.kickc.model.statements.Statement;
import dk.camelot64.kickc.model.statements.StatementAssignment;
import dk.camelot64.kickc.model.statements.StatementConditionalJump;
import dk.camelot64.kickc.model.statements.StatementPhiBlock;
import dk.camelot64.kickc.model.symbols.Procedure;
import dk.camelot64.kickc.model.symbols.Variable;
import dk.camelot64.kickc.model.types.SymbolType;
import dk.camelot64.kickc.model.values.ConstantBinary;
import dk.camelot64.kickc.model.values.ConstantInteger;
import dk.camelot64.kickc.model.values.RValue;
import dk.camelot64.kickc.model.values.VariableRef;
import dk.camelot64.kickc.passes.utils.ProcedureUtils;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Prove the unsigned byte offset at the fragment boundary using immutable SSA values.
 * A guard can narrow the input of an assignment, never uses on a different path. */
final class FragmentIndexRanges {
    private static final IndexRange BYTE = new IndexRange(0, 255);
    private final Program program;
    private final Set<VariableRef> visiting = new HashSet<>();
    // A total budget bounds work even for densely connected phi graphs.
    private int remaining = 32;

    private FragmentIndexRanges(Program program) {
        this.program = program;
    }

    /** A byte index must address the entire scalar within 256 bytes. This
     * limits the last starting offset even for an unaligned byte displacement. */
    static FragmentAddresses forSignature(AsmFragmentSignature signature) {
        return forSignature(signature, FragmentAddresses.UNKNOWN);
    }

    static FragmentAddresses forSignature(AsmFragmentSignature signature, FragmentAddresses facts) {
        var offsets = scaledOffsets(signature);
        return offsets.isEmpty() ? facts : new FragmentAddresses(facts.bases(), facts.symbols(), facts.ranges(), offsets);
    }

    static Map<String, IndexRange> scaledOffsets(AsmFragmentSignature signature) {
        if (!(signature instanceof AsmFragmentSignature.Assignment a)) return Map.of();
        var ranges = new HashMap<String, IndexRange>();
        collect(a.getLValue(), ranges);
        collect(a.getRValue(), ranges);
        return ranges;
    }

    private static void collect(AsmFragmentSignatureExpr expr, Map<String, IndexRange> ranges) {
        expr = AsmFragmentSignatureExpr.unwrapPar(expr);
        if (expr instanceof AsmFragmentSignatureExpr.DerefIdx access) {
            String type = FragmentGoalBuilder.dereferencedType(access);
            int width = "ptr".equals(type) || "wu".equals(type) || "ws".equals(type) ? 2
                    : "du".equals(type) || "ds".equals(type) ? 4 : 1;
            if (width > 1 && AsmFragmentSignatureExpr.unwrapPar(access.getIndex()) instanceof AsmFragmentSignatureExpr.Variable v
                    && v.getName().startsWith("vb")
                    && FragmentGoal.valueSlotFromExpr(v) instanceof ValueSlot.Binding slot)
                ranges.merge(slot.name(), new IndexRange(0, 256 - width), (x, y) -> x.max() < y.max() ? x : y);
            collect(access.getPointer(), ranges);
        } else if (expr instanceof AsmFragmentSignatureExpr.DerefSimple d) {
            collect(d.getPointer(), ranges);
        } else if (expr instanceof AsmFragmentSignatureExpr.Unary u) {
            collect(u.getOperand(), ranges);
        } else if (expr instanceof AsmFragmentSignatureExpr.Binary b) {
            collect(b.getLeft(), ranges);
            collect(b.getRight(), ranges);
        }
    }

    static IndexRange infer(Program program, Variable index) {
        if (!stable(index)) return null;
        var range = new FragmentIndexRanges(program).range(index.getVariableRef(), null);
        return BYTE.equals(range) ? null : range;
    }

    private static boolean stable(Variable variable) {
        return variable != null && (variable.isKindIntermediate() || variable.isKindPhiVersion())
                && variable.getType() != null && variable.getType().getSizeBytes() == 1
                && !variable.isVolatile() && !variable.isExport() && !variable.isDeclarationOnly()
                && variable.getMemoryAddress() == null
                && (variable.getAllocation() == null || !variable.getAllocation().isAddressHardcoded());
    }

    private Statement definition(VariableRef ref) {
        Integer id = program.getVariableReferenceInfos().getVarDefineStatement(ref);
        return id == null ? null : program.getStatementInfos().getStatement(id);
    }

    private IndexRange range(RValue value, Statement use) {
        // A clamp limit such as HEIGHT - 1 may still be a constant expression in SSA.
        if (value instanceof ConstantBinary binary
                && (binary.getOperator() == Operators.PLUS || binary.getOperator() == Operators.MINUS)
                && binary.getLeft() instanceof ConstantInteger && binary.getRight() instanceof ConstantInteger
                && binary.calculateLiteral(program.getScope()) instanceof ConstantInteger folded)
            value = folded;
        if (value instanceof ConstantInteger n) {
            int v = n.getInteger().intValue() & 255;
            return new IndexRange(v, v);
        }
        if (!(value instanceof VariableRef ref) || --remaining < 0 || !visiting.add(ref)) return BYTE;
        try {
            var variable = program.getScope().getVariable(ref);
            if (!stable(variable)) return BYTE;
            Statement def = definition(ref);
            if (def instanceof StatementAssignment stmt && ref.equals(stmt.getlValue())) {
                RValue left = stmt.getrValue1(), right = stmt.getrValue2();
                if (stmt.getOperator() == Operators.BOOL_AND) {
                    var mask = left instanceof ConstantInteger ? left : right;
                    if (mask instanceof ConstantInteger n) return new IndexRange(0, n.getInteger().intValue() & 255);
                }
                if (stmt.getOperator() == Operators.SHIFT_LEFT && right instanceof ConstantInteger bits
                        && bits.getInteger() >= 0 && bits.getInteger() < 8) {
                    int shift = bits.getInteger().intValue();
                    IndexRange input = range(left, stmt);
                    if (input.max() << shift <= 255)
                        return new IndexRange(input.min() << shift, input.max() << shift);
                    // Even after wrap the result is still a multiple of 2^shift.
                    return new IndexRange(0, 256 - (1 << shift));
                }
                if (stmt.getOperator() == null) return range(right, stmt);
            }
            if (def instanceof StatementPhiBlock phi && SymbolType.BYTE.equals(variable.getType()))
                return phiRange(ref, phi, use);
            return BYTE;
        } finally {
            visiting.remove(ref);
        }
    }

    private IndexRange phiRange(VariableRef ref, StatementPhiBlock phi, Statement use) {
        Graph.Block header = program.getStatementInfos().getBlock(phi);
        var variable = phi.getPhiVariable(ref);
        if (header == null || variable == null) return BYTE;
        List<StatementPhiBlock.PhiRValue> inputs = variable.getValues();
        if (inputs.isEmpty() || inputs.size() > remaining) return BYTE;
        var predecessors = program.getGraph().getPredecessors(header);
        if (predecessors.size() != inputs.size()) return BYTE;
        var labels = new HashSet<>(predecessors.stream().map(Graph.Block::getLabel).toList());
        for (var input : inputs) if (!labels.remove(input.getPredecessor())) return BYTE;

        if (program.isProcedureEntry(header)) {
            // Only a closed set of direct phi calls can bound a formal parameter.
            var proc = program.getProcedure(header);
            if (proc == null || proc.getCallingConvention() != Procedure.CallingConvention.PHI_CALL
                    || proc.isDeclaredExtern() || proc.isAsmLibraryProcedure()
                    || ProcedureUtils.isEntrypoint(proc.getRef(), program)
                    || predecessors.stream().anyMatch(p -> !header.getLabel().equals(p.getCallSuccessor()))) return BYTE;
        } else {
            // At a top-tested loop's exit the phi also contains the sentinel.
            // Use the tighter range only in the block reached by the tested edge.
            if (use != null && header.getConditionalSuccessor() != null) {
                var body = program.getStatementInfos().getBlock(use);
                if (body != null && !program.isProcedureEntry(body) && program.getGraph().getPredecessors(body).size() == 1) {
                    IndexRange bound = edge(header, body, ref, -1);
                    if (!BYTE.equals(bound)) return bound;
                }
            }
            if (inputs.size() == 2) {
                var initial = inputs.get(0).getrValue() instanceof ConstantInteger ? inputs.get(0) : inputs.get(1);
                var back = initial == inputs.get(0) ? inputs.get(1) : inputs.get(0);
                if (initial.getrValue() instanceof ConstantInteger start && back.getrValue() instanceof VariableRef next
                        && start.getInteger() >= 0 && start.getInteger() <= 255
                        && stable(program.getScope().getVariable(next))
                        && SymbolType.BYTE.equals(program.getScope().getVariable(next).getType())
                        && definition(next) instanceof StatementAssignment step && next.equals(step.getlValue())
                        && step.getOperator() == Operators.INCREMENT && ref.equals(step.getrValue2())) {
                    var latch = program.getStatementInfos().getBlock(step);
                    if (latch != null && latch.getLabel().equals(back.getPredecessor()))
                        return edge(latch, header, next, start.getInteger().intValue());
                }
            }
        }
        // Every incoming definition must have a bound, including every call site.
        int min = 255, max = 0;
        for (var input : inputs) {
            var range = range(input.getrValue(), null);
            if (BYTE.equals(range) && input.getrValue() instanceof VariableRef source)
                range = guardedInput(header, input, source);
            if (BYTE.equals(range)) return BYTE;
            min = Math.min(min, range.min());
            max = Math.max(max, range.max());
        }
        return new IndexRange(min, max);
    }

    /** A clamp can forward the tested value on one edge and a constant on the other.
     * Only the incoming value on that edge gets the bound, never other uses of the same SSA name. */
    private IndexRange guardedInput(Graph.Block header, StatementPhiBlock.PhiRValue input, VariableRef source) {
        var variable = program.getScope().getVariable(source);
        if (!stable(variable) || !SymbolType.BYTE.equals(variable.getType()) || program.isProcedureEntry(header))
            return BYTE;
        var from = program.getGraph().getBlock(input.getPredecessor());
        if (from == null || !from.getScope().equals(header.getScope())) return BYTE;
        if (from.getConditionalSuccessor() != null) return edge(from, header, source, -1);

        // Phi lifting can split the tested edge with an empty forwarding block.
        if (program.isProcedureEntry(from) || from.getCallSuccessor() != null
                || !header.getLabel().equals(from.getDefaultSuccessor())) return BYTE;
        for (var stmt : from.getStatements())
            if (!(stmt instanceof StatementPhiBlock phi) || !phi.getPhiVariables().isEmpty()) return BYTE;
        var predecessors = program.getGraph().getPredecessors(from);
        return predecessors.size() == 1 ? edge(predecessors.get(0), from, source, -1) : BYTE;
    }

    /** Bound a tested unsigned value on a specific control-flow edge. For a seeded
     * unit increment only, != end also proves a bound if end is reached before wrap. */
    private static IndexRange edge(Graph.Block from, Graph.Block to, VariableRef ref, int seed) {
        var statements = from.getStatements();
        boolean taken = to.getLabel().equals(from.getConditionalSuccessor());
        if (taken == to.getLabel().equals(from.getDefaultSuccessor()) || statements.isEmpty()
                || from.getCallSuccessor() != null || !from.getScope().equals(to.getScope())
                || !(statements.get(statements.size() - 1) instanceof StatementConditionalJump test)
                || !test.getDestination().equals(from.getConditionalSuccessor()) || !ref.equals(test.getrValue1())
                || !(test.getrValue2() instanceof ConstantInteger n) || n.getInteger() < 0 || n.getInteger() > 255)
            return BYTE;
        var op = test.getOperator();
        int last = n.getInteger().intValue();
        if (op == (taken ? Operators.LT : Operators.GE)
                || seed >= 0 && op == (taken ? Operators.NEQ : Operators.EQ)) last--;
        else if (op != (taken ? Operators.LE : Operators.GT)) return BYTE;
        int first = Math.max(0, seed);
        return first <= last && last < 255 ? new IndexRange(first, last) : BYTE;
    }
}
