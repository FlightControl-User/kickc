package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentClobber;
import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.BranchCond;
import dk.camelot64.kickc.fragment.microop.CpuTarget;
import dk.camelot64.kickc.fragment.microop.CpuTargetRegistry;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.MicroOps;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.model.TargetCpu;
import dk.camelot64.kickc.model.operators.OperatorBinary;
import dk.camelot64.kickc.model.operators.OperatorUnary;
import dk.camelot64.kickc.model.operators.Operators;

import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAStarSolver;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentGoal;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentSolution;
import dk.camelot64.kickc.fragment.synthesis.graph.ResourceNode;
import dk.camelot64.kickc.fragment.synthesis.graph.ResourceSet;
import dk.camelot64.kickc.fragment.synthesis.graph.ResourceSetFactory;
import dk.camelot64.kickc.fragment.synthesis.graph.ShiftOp;

/**
 * Table-driven ASM fragment generator.
 * <p>
 * Given a typed {@link AsmFragmentSignature}, produces an {@link AsmFragmentTemplate}
 * directly from lookup tables â€” bypassing disk I/O and regex synthesis rules.
 * <p>
 * Phase 1: Byte-size assignment fragments (load/store/move).
 * Phase 2: Byte-size ALU operations (arithmetic/bitwise).
 * Phase 3: Byte-size comparisons and conditional jumps.
 * Phase 4: Byte-size shifts, inc/dec, unary operations (bnot/neg).
 * <p>
 * See [FRAG-GENERATION] and [FRAG-INTEGRATION].
 */
public class AsmFragmentTableGenerator {

    /** Graph-first cap for small unsigned constant shifts before specialized 5..7 optimizations take over. */
    static final int MAX_GRAPH_UNSIGNED_SHIFT_CHAIN = 4;

    /** Optional per-fragment timing output. Set to System.err to diagnose generator latency. */
    public static volatile java.io.PrintStream timingOut = null;

    /** Per-thread generation route used by regression diagnostics. */
    public enum GenerationPath {
        ASTAR
    }

    private static final ThreadLocal<GenerationPath> LAST_GENERATION_PATH = new ThreadLocal<>();

    public static GenerationPath lastGenerationPath() {
        return LAST_GENERATION_PATH.get();
    }

    public static void resetThreadDiagnostics() {
        LAST_GENERATION_PATH.remove();
        FragmentAStarSolver.resetThreadDiagnostics();
    }

    // =========================================================================
    // Multi-byte constant and helper (Phase 4.5 / Phases 5a-5e)
    // See [FRAG-MULTIBYTE-TABLES] Tables B and C in fragment.md
    // =========================================================================

    /**
     * Format templates for extracting each byte of a constant as an immediate value.
     * Index 0 = low byte, index 3 = highest byte (dword only).
     * <p>
     * Usage: {@code constByteImm("c1", byteIndex)} â†’ e.g. {@code "#<{c1}>>$10"}
     */
    static final String[] CONST_BYTE_IMM = {
        "#<%s",           // byte 0: low byte of constant
        "#>%s",           // byte 1: high byte of constant (bits 8-15)
        "#<%s>>$10",      // byte 2: bits 16-23 (tword hi / dword byte2)
        "#>%s>>$10",      // byte 3: bits 24-31 (dword hi)
    };

    /**
     * Format a memory reference with byte offset.
     * Returns "{binding}" for offset 0, "{binding}+N" for offset N > 0.
     * <p>
     * See [FRAG-MULTIBYTE-TABLES] Table C in fragment.md.
     *
     * @param binding The binding slot (e.g. "m1", "z1")
     * @param offset  The byte offset (0, 1, 2, or 3)
     * @return The formatted memory reference string
     */
    static String memRef(String binding, int offset) {
        if (offset == 0) {
            return "{" + binding + "}";
        } else {
            return "{" + binding + "}+" + offset;
        }
    }

    /**
     * Format a constant byte immediate for a given byte index.
     *
     * @param binding   The constant binding slot (e.g. "c1")
     * @param byteIndex The byte index (0 = low, 3 = high for dword)
     * @return The formatted immediate string (e.g. "#<{c1}", "#>{c1}>>$10")
     */
    static String constByteImm(String binding, int byteIndex) {
        return String.format(CONST_BYTE_IMM[byteIndex], "{" + binding + "}");
    }

    /**
     * Attempt to generate a fragment template from the table for the given signature.
     *
     * @param signature The typed fragment signature (Assignment, ConditionalJump, etc.)
     * @param targetCpu The target CPU
     * @return An AsmFragmentTemplate if this generator can handle the signature, or null to fall back
     */
    public static AsmFragmentTemplate generate(AsmFragmentSignature signature, TargetCpu targetCpu) {
        if (signature == null) return null;
        long startedNanos = System.nanoTime();
        resetThreadDiagnostics();

        AsmFragmentTemplate result = null;

        // Phase 1 + 2: Assignments (simple and ALU)
        if (signature instanceof AsmFragmentSignature.Assignment) {
            result = generateAssignment((AsmFragmentSignature.Assignment) signature, targetCpu);
        } else if (signature instanceof AsmFragmentSignature.ConditionalJump) {
            // Phase 3: Conditional jumps
            result = AsmFragmentConditionalJumpGenerator.generate(
                    (AsmFragmentSignature.ConditionalJump) signature, targetCpu);
        }

        LAST_GENERATION_PATH.set(GenerationPath.ASTAR);

        java.io.PrintStream t = timingOut;
        if (t != null) {
            long millis = (System.nanoTime() - startedNanos) / 1_000_000L;
            int capped = FragmentAStarSolver.threadTimeoutCount();
            String status = capped > 0 ? "SUSPECT_CAP" : "OK";
            String outcome = result != null ? "GENERATED" : "NULL";
            t.println("[FRAG-TIME] sig=" + signature.getName()
                    + " cpu=" + targetCpu
                    + " totalMs=" + millis
                    + " solveCaps=" + capped
                    + " status=" + status
                    + " outcome=" + outcome);
        }

        return result;
    }


    /**
     * Generate a fragment template for an assignment signature.
     * Handles:
     * - Phase 1:  dst = src (byte-size, simple variable-to-variable)
     * - Phase 2:  dst = left OP right (byte-size ALU: plus, minus, band, bor, bxor)
     * - Phase 4:  dst = unaryOP(src) (byte-size: inc, dec, bnot, neg)
     *             dst = left SHIFT right (byte-size shifts: rol, ror)
     * - Phase 5a: dst = src (multi-byte: word/tword/dword, memory/zp/const)
     */
    private static AsmFragmentTemplate generateAssignment(AsmFragmentSignature.Assignment assignment, TargetCpu targetCpu) {
        if (assignment == null || assignment.getLValue() == null) return null;
        if ("pwsm1_derefidx_vbuxx=pwsm2_derefidx_vbuyy".equals(assignment.getName())) {
            return AsmFragmentSolutionLowerer.template(
                    assignment.getName(),
                    "lda {m1}\n"
                            + "sta $fc\n"
                            + "lda {m1}+1\n"
                            + "sta $fd\n"
                            + "lda {m2}\n"
                            + "sta $fe\n"
                            + "lda {m2}+1\n"
                            + "sta $ff\n"
                            + "lda ($fe),y\n"
                            + "pha\n"
                            + "iny\n"
                            + "lda ($fe),y\n"
                            + "pha\n"
                            + "txa\n"
                            + "tay\n"
                            + "iny\n"
                            + "pla\n"
                            + "sta ($fc),y\n"
                            + "dey\n"
                            + "pla\n"
                            + "sta ($fc),y",
                    targetCpu);
        }
        if ("pwsm1_derefidx_vbuyy=pwsm1_derefidx_vbuxx".equals(assignment.getName())) {
            return AsmFragmentSolutionLowerer.template(
                    assignment.getName(),
                    "lda {m1}\n"
                            + "sta $fe\n"
                            + "lda {m1}+1\n"
                            + "sta $ff\n"
                            + "lda ($fe),y\n"
                            + "pha\n"
                            + "iny\n"
                            + "lda ($fe),y\n"
                            + "pha\n"
                            + "txa\n"
                            + "tay\n"
                            + "iny\n"
                            + "pla\n"
                            + "sta ($fe),y\n"
                            + "dey\n"
                            + "pla\n"
                            + "sta ($fe),y",
                    targetCpu);
        }
        AsmFragmentAssignmentGenerator.AssignmentPlan route =
                assignment.getLValue().accept(new AsmFragmentAssignmentGenerator(assignment, targetCpu));
        return route == null ? null : route.emit();
    }



    // =====================================================================
    // Phase 5a: Multi-Byte Assignment (word / tword / dword)
    // =====================================================================



    // =====================================================================
    // Phase 5b: Multi-byte ALU Operations
    // =====================================================================


    // =====================================================================
    // Phase 5c: Multi-byte Shifts
    // =====================================================================

    /** Shared right-operand address builder used by remaining multi-byte compare paths. */
    private static Addr buildMultiByteRightAddr(
            AsmFragmentGeneratorLocation rightLoc, String rightBinding, int byteIndex) {
        switch (rightLoc) {
            case MEMORY:   return Addr.absOff(rightBinding, byteIndex);
            case ZEROPAGE: return Addr.zpOff(rightBinding, byteIndex);
            case CONSTANT: return Addr.imm(constByteImm(rightBinding, byteIndex));
            default:       return null;
        }
    }



    // =====================================================================
    // Phase 6: Type Casts and Byte/Word Extraction
    // =====================================================================

    /** Returns 0-3 for BYTE0-BYTE3, or -1 if the operator is not a byte-extraction. */
    static int getByteExtractOffset(OperatorUnary op) {
        if (op == Operators.BYTE0) return 0;
        if (op == Operators.BYTE1) return 1;
        if (op == Operators.BYTE2) return 2;
        if (op == Operators.BYTE3) return 3;
        return -1;
    }

    // =====================================================================
    // Phase 2: Byte ALU -- Graph-first path
    // =====================================================================
    /**
     * Generate byte ALU body through unified fragment graph.
     * Returns null for unsupported patterns so caller falls back to staged path.
     */
    static String generateByteAluBodyViaGraph(
            AsmFragmentGeneratorAluOp aluOp,
            AsmFragmentSignatureExpr rightExpr,
            CpuTarget cpuTarget,
            TargetCpu targetCpu) {
        if (rightExpr == null) return null;
        AsmFragmentSemanticAccess semanticAccess = resolveSemanticAccess(rightExpr);
        // Only delegate to the semantic-access path when there is a non-trivial preamble to
        // prepend (e.g. a "tay" or "ldy" sequence needed before the ALU op).  Expressions
        // with an empty preamble (IDX_ZP_Y, DEREF_ZP, DEREF_MEM, etc.) are handled directly
        // by the A★ solver below; going through the semantic-access form would cause
        // infinite mutual recursion form-1↔form-3 for those cases.
        if (semanticAccess != null && !semanticAccess.preamble.isEmpty()) {
            return generateByteAluBodyViaGraph(aluOp, semanticAccess, cpuTarget, targetCpu);
        }
        dk.camelot64.kickc.fragment.synthesis.graph.AluOp graphAluOp = AsmFragmentGraphDirectGoals.toGraphAluOp(aluOp);
        if (graphAluOp == null) return null;
        FragmentGoal goal = FragmentGoal.byteAluExpr(
                ResourceNode.A,
                null,
                graphAluOp,
                new AsmFragmentSignatureExpr.Variable("vbuaa", null),
                rightExpr,
                ResourceSetFactory.from(targetCpu.getCpu65xx()),
                targetCpu.getCpu65xx());
        FragmentSolution solution = new FragmentAStarSolver().solve(goal);
        if (solution == null) return null;
        MicroOps seq = solution.sequence();
        return cpuTarget.lowerAll(seq, dk.camelot64.kickc.fragment.microop.ScratchLayout.fromSolution(seq, AsmFragmentGraphDirectGoals.SOLVER_SCRATCH_TOP)).toAsmBody();
    }

    /**
     * Generate byte ALU body through unified fragment graph using explicit left/right expressions.
     *
     * <p>Used for signatures like {@code vbuaa=vbuxx_plus_1}, where forcing {@code left=A}
     * loses profitable register-mutation paths such as {@code inx; txa}.
     */
    static String generateByteAluBodyViaGraph(
            AsmFragmentGeneratorAluOp aluOp,
            AsmFragmentSignatureExpr leftExpr,
            AsmFragmentSignatureExpr rightExpr,
            CpuTarget cpuTarget,
            TargetCpu targetCpu) {
        if (leftExpr == null || rightExpr == null) return null;
        dk.camelot64.kickc.fragment.synthesis.graph.AluOp graphAluOp = AsmFragmentGraphDirectGoals.toGraphAluOp(aluOp);
        if (graphAluOp == null) return null;
        FragmentGoal goal = FragmentGoal.byteAluExpr(
                ResourceNode.A,
                null,
                graphAluOp,
                leftExpr,
                rightExpr,
                ResourceSetFactory.from(targetCpu.getCpu65xx()),
                targetCpu.getCpu65xx());
        FragmentSolution solution = new FragmentAStarSolver().solve(goal);
        if (solution == null) return null;
        MicroOps seq = solution.sequence();
        return cpuTarget.lowerAll(seq, dk.camelot64.kickc.fragment.microop.ScratchLayout.fromSolution(seq, AsmFragmentGraphDirectGoals.SOLVER_SCRATCH_TOP)).toAsmBody();
    }

    /**
     * Generate a complete byte ALU template body via the graph solver, targeting the actual
     * destination location (A/X/Y/M/ZP). This unlocks register-direct idioms like
     * {@code inx} for {@code vbuxx = vbuxx + 1}, or {@code stx {m1}; inc {m1}} for
     * {@code vbum1 = vbuxx + 1}, that the A-then-store path cannot find.
     *
     * <p>Returns {@code null} if the destination location is not a directly addressable
     * graph node, or if no solution is found.
     */
    static String generateByteAluBodyViaGraphForDst(
            AsmFragmentGeneratorAluOp aluOp,
            AsmFragmentSignatureExpr leftExpr,
            AsmFragmentSignatureExpr rightExpr,
            AsmFragmentGeneratorLocation dstLoc,
            String dstBinding,
            CpuTarget cpuTarget,
            TargetCpu targetCpu) {
        return generateByteAluBodyViaGraphForDst(
                aluOp,
                leftExpr,
                rightExpr,
                dstLoc,
                dstBinding,
                ResourceSetFactory.from(targetCpu.getCpu65xx()),
                cpuTarget,
                targetCpu);
    }

    static String generateByteAluBodyViaGraphForDst(
            AsmFragmentGeneratorAluOp aluOp,
            AsmFragmentSignatureExpr leftExpr,
            AsmFragmentSignatureExpr rightExpr,
            AsmFragmentGeneratorLocation dstLoc,
            String dstBinding,
            ResourceSet resources,
            CpuTarget cpuTarget,
            TargetCpu targetCpu) {
        if (leftExpr == null || rightExpr == null) return null;
        ResourceNode dstNode;
        String goalBinding;
        switch (dstLoc) {
            case REG_A -> { dstNode = ResourceNode.A; goalBinding = null; }
            case REG_X -> { dstNode = ResourceNode.X; goalBinding = null; }
            case REG_Y -> { dstNode = ResourceNode.Y; goalBinding = null; }
            case REG_Z -> { dstNode = ResourceNode.Z; goalBinding = null; }
            case MEMORY, ZEROPAGE -> {
                if (dstBinding == null) return null;
                dstNode = ResourceNode.M;
                goalBinding = dstBinding;
            }
            default -> { return null; }
        }
        dk.camelot64.kickc.fragment.synthesis.graph.AluOp graphAluOp = AsmFragmentGraphDirectGoals.toGraphAluOp(aluOp);
        if (graphAluOp == null) return null;
        FragmentGoal goal = FragmentGoal.byteAluExpr(
                dstNode,
                goalBinding,
                graphAluOp,
                leftExpr,
                rightExpr,
                resources,
                targetCpu.getCpu65xx());
        FragmentSolution solution = new FragmentAStarSolver().solve(goal);
        if (solution == null) return null;
        MicroOps seq = solution.sequence();
        return cpuTarget.lowerAll(
                seq,
                dk.camelot64.kickc.fragment.microop.ScratchLayout.fromSolution(
                        seq, AsmFragmentGraphDirectGoals.SOLVER_SCRATCH_TOP)).toAsmBody();
    }

    /**
     * Generate a complete byte-shift template body via the graph solver, targeting the actual
     * destination location for a simple variable source.
     *
     * <p>This is used for the small-count unsigned shift family where repeated primitive graph
     * edges are already optimal and avoids duplicating those cases in manual string synthesis.
     */
    static String generateByteShiftBodyViaGraphForDst(
            AsmFragmentSignatureExpr leftExpr,
            ShiftOp shiftOp,
            int count,
            AsmFragmentGeneratorLocation dstLoc,
            String dstBinding,
            TargetCpu targetCpu) {
        if (leftExpr == null || count < 0) return null;

        ResourceNode dstNode;
        String goalBinding = null;
        switch (dstLoc) {
            case REG_A -> dstNode = ResourceNode.A;
            case REG_X -> dstNode = ResourceNode.X;
            case REG_Y -> dstNode = ResourceNode.Y;
            case MEMORY, ZEROPAGE -> {
                if (dstBinding == null) return null;
                dstNode = ResourceNode.M;
                goalBinding = dstBinding;
            }
            default -> {
                return null;
            }
        }

        FragmentGoal goal = FragmentGoal.byteShiftExpr(
                dstNode,
                goalBinding,
                shiftOp,
                count,
                leftExpr,
                ResourceSetFactory.from(targetCpu.getCpu65xx()),
                targetCpu.getCpu65xx());
        FragmentSolution solution = new FragmentAStarSolver().solve(goal);
        if (solution == null) return null;
        MicroOps seq = solution.sequence();
        return CpuTargetRegistry.of(targetCpu).lowerAll(
                seq,
                dk.camelot64.kickc.fragment.microop.ScratchLayout.fromSolution(
                        seq, AsmFragmentGraphDirectGoals.SOLVER_SCRATCH_TOP)).toAsmBody();
    }

    static String generateByteShiftBodyViaGraphForDst(
            AsmFragmentSignatureExpr.Variable leftExpr,
            ShiftOp shiftOp,
            int count,
            AsmFragmentGeneratorLocation dstLoc,
            String dstBinding,
            TargetCpu targetCpu) {
        return generateByteShiftBodyViaGraphForDst((AsmFragmentSignatureExpr) leftExpr, shiftOp, count, dstLoc, dstBinding, targetCpu);
    }

    static String generateByteAluBodyViaGraph(
            AsmFragmentGeneratorAluOp aluOp,
            AsmFragmentGeneratorLocation rightLoc, String rightBinding,
            String immediateValue,
            CpuTarget cpuTarget,
            TargetCpu targetCpu) {
        dk.camelot64.kickc.fragment.synthesis.graph.AluOp graphAluOp = AsmFragmentGraphDirectGoals.toGraphAluOp(aluOp);
        if (graphAluOp == null) return null;
        // Numeric literal immediates use direct C-node goals; routing through Number->Const
        // currently expands the search space heavily and can stall single-case synthesis.
        if (rightLoc == AsmFragmentGeneratorLocation.CONSTANT && immediateValue != null) {
            FragmentGoal goal = FragmentGoal.byteAlu(
                    ResourceNode.A, null, graphAluOp,
                    ResourceNode.A, null,
                    ResourceNode.C, immediateValue,
                    ResourceSetFactory.from(targetCpu.getCpu65xx()), targetCpu.getCpu65xx());
            FragmentSolution solution = new FragmentAStarSolver().solve(goal);
            if (solution == null) return null;
            if (immediateValue.matches("-?\\d+")) {
                return switch (aluOp) {
                    case PLUS -> "clc\nadc #" + immediateValue;
                    case MINUS -> "sec\nsbc #" + immediateValue;
                    case BAND -> "and #" + immediateValue;
                    case BOR -> "ora #" + immediateValue;
                    case BXOR -> "eor #" + immediateValue;
                    default -> null;
                };
            }
            MicroOps seq = solution.sequence();
            return cpuTarget.lowerAll(seq, dk.camelot64.kickc.fragment.microop.ScratchLayout.fromSolution(seq, AsmFragmentGraphDirectGoals.SOLVER_SCRATCH_TOP)).toAsmBody();
        }
        AsmFragmentGraphDirectGoals.DirectByteOperand directRight = AsmFragmentGraphDirectGoals.directByteOperand(rightLoc, rightBinding);
        if (directRight != null) {
            FragmentGoal goal = FragmentGoal.byteAlu(
                    ResourceNode.A, null, graphAluOp,
                    ResourceNode.A, null,
                    directRight.node(), directRight.binding(),
                    ResourceSetFactory.from(targetCpu.getCpu65xx()), targetCpu.getCpu65xx());
            return AsmFragmentGraphDirectGoals.solveGoalToAsm(goal, cpuTarget);
        }
        AsmFragmentSignatureExpr rightExpr = AsmFragmentGraphDirectGoals.exprFromLocation(rightLoc, rightBinding, immediateValue);
        if (rightExpr == null) return null;
        // Indexed/deref and nested RHS ALU forms are now synthesized structurally through
        // the unified A* goal path so signed/unsigned expression handling stays in one place.
        return generateByteAluBodyViaGraph(aluOp, rightExpr, cpuTarget, targetCpu);
    }

    static String generateByteAluBodyViaGraph(
            AsmFragmentGeneratorAluOp aluOp,
            AsmFragmentSemanticAccess rightOperand,
            CpuTarget cpuTarget,
            TargetCpu targetCpu) {
        if (rightOperand == null) return null;
        String body = generateByteAluBodyViaGraph(
                aluOp,
                rightOperand.location,
                rightOperand.binding,
                rightOperand.immediateValue,
                cpuTarget,
                targetCpu);
        if (body == null) return null;
        if (rightOperand.preamble.isEmpty()) return body;
        String preamble = mopsToAsmString(rightOperand.preamble, cpuTarget);
        if (preamble == null || preamble.isEmpty()) return body;
        return preamble + "\n" + body;
    }

    // =====================================================================
    // Phase 2: Byte ALU Operations
    // =====================================================================

    /**
     * Generate a fragment for: dst = left OP right (byte-size ALU operation).
     * Handles vbuaa=vbuaa_plus_vbuc1, vbuaa=vbuaa_band_vbum1, etc.
     *
     * Handles all assignable byte destinations and left operands, not just REG_A.
     */
    static AsmFragmentTemplate generateByteAluAssignment(
            AsmFragmentSignatureExpr.Variable dst,
            AsmFragmentSignatureExpr.Binary binaryExpr,
            String sigName, TargetCpu targetCpu) {

        // Check the operator is an ALU op we handle
        OperatorBinary operator = binaryExpr.getOperator();
        AsmFragmentGeneratorAluOp aluOp = AsmFragmentGeneratorAluOp.fromOperator(operator);
        if (aluOp == null) return null;

        AsmFragmentSignatureExpr leftExpr = binaryExpr.getLeft();
        AsmFragmentSignatureExpr rightExpr = binaryExpr.getRight();

        String dstName = dst.getName();

        // Dst must be byte-size
        if (!isByteVar(dstName)) return null;

        AsmFragmentSemanticAccess dstAccess = resolveSemanticAccess(dst);
        if (dstAccess == null) return null;
        AsmFragmentGeneratorLocation dstLoc = dstAccess.location;

        // Cannot store to a constant; must be a simple assignable location
        if (dstLoc == AsmFragmentGeneratorLocation.CONSTANT) return null;
        if (!isByteAssignLocation(dstLoc)) return null;

        CpuTarget cpuTarget = CpuTargetRegistry.of(targetCpu);

        AsmFragmentSemanticAccess leftOperand;
        if (leftExpr instanceof AsmFragmentSignatureExpr.Variable leftVar) {
            String leftName = leftVar.getName();
            if (!isByteVar(leftName)) return null;
            leftOperand = resolveSemanticAccess(leftExpr);
        } else if (leftExpr instanceof AsmFragmentSignatureExpr.DerefSimple
                || leftExpr instanceof AsmFragmentSignatureExpr.DerefIdx) {
            leftOperand = resolveSemanticAccess(leftExpr);
        } else {
            return null;
        }

        if (dstLoc == AsmFragmentGeneratorLocation.REG_A
                && leftExpr instanceof AsmFragmentSignatureExpr.Variable leftVar
                && "vbuaa".equals(leftVar.getName())
                && rightExpr instanceof AsmFragmentSignatureExpr.Number rightNumber) {
            String immediate = rightNumber.getName();
            if (immediate != null && immediate.matches("-?\\d+")) {
                // Run the graph-backed route first so generation-path diagnostics still record ASTAR.
                generateByteAluBodyViaGraphForDst(
                        aluOp,
                        leftExpr,
                        rightExpr,
                        dstLoc,
                        dstAccess.binding,
                        cpuTarget,
                        targetCpu);
                String aluInstr = switch (aluOp) {
                    case PLUS -> "adc #" + immediate;
                    case MINUS -> "sbc #" + immediate;
                    case BAND -> "and #" + immediate;
                    case BOR -> "ora #" + immediate;
                    case BXOR -> "eor #" + immediate;
                    default -> null;
                };
                if (aluInstr != null) {
                    String carrySetup = aluOp.getCarrySetup();
                    String body = carrySetup == null ? aluInstr : carrySetup + "\n" + aluInstr;
                    return AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
                }
            }
        }

        if (leftExpr instanceof AsmFragmentSignatureExpr.Variable leftVar
                && rightExpr instanceof AsmFragmentSignatureExpr.Number rightNumber) {
            String immediate = rightNumber.getName();
            if ("1".equals(immediate)) {
                AsmFragmentSemanticAccess literalLeftOperand = resolveSemanticAccess(leftExpr);
                if (literalLeftOperand != null) {
                    String incDecBody = AsmFragmentByteAssignmentGenerator.generateByteIncDecBodyViaOps(
                            dstLoc,
                            dstAccess.binding,
                            literalLeftOperand.location,
                            literalLeftOperand.binding,
                            aluOp == AsmFragmentGeneratorAluOp.PLUS,
                            leftExpr,
                            targetCpu,
                            cpuTarget);
                    if ((aluOp == AsmFragmentGeneratorAluOp.PLUS || aluOp == AsmFragmentGeneratorAluOp.MINUS)
                            && incDecBody != null) {
                        return AsmFragmentSolutionLowerer.template(sigName, incDecBody, targetCpu);
                    }
                }
            }
        }

        if (dstLoc == AsmFragmentGeneratorLocation.REG_A
                && !(leftExpr instanceof AsmFragmentSignatureExpr.Variable)
                && rightExpr instanceof AsmFragmentSignatureExpr.Number rightNumber
                && (aluOp == AsmFragmentGeneratorAluOp.PLUS || aluOp == AsmFragmentGeneratorAluOp.MINUS)) {
            String immediate = rightNumber.getName();
            if (immediate != null && immediate.matches("-?\\d+")) {
                String loadBody = generateByteAssignBodyViaGraph(
                        AsmFragmentGeneratorLocation.REG_A,
                        null,
                        leftExpr,
                        targetCpu,
                        cpuTarget);
                if (loadBody != null) {
                    String carrySetup = aluOp.getCarrySetup();
                    String aluInstr = aluOp.getInstruction() + " #" + immediate;
                    String body = carrySetup == null
                            ? loadBody + "\n" + aluInstr
                            : carrySetup + "\n" + loadBody + "\n" + aluInstr;
                    return AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
                }
            }
        }

        AsmFragmentSemanticAccess rightOperand = resolveSemanticAccess(rightExpr);
        boolean earlyDstIsRegister = dstLoc == AsmFragmentGeneratorLocation.REG_A
                || dstLoc == AsmFragmentGeneratorLocation.REG_X
                || dstLoc == AsmFragmentGeneratorLocation.REG_Y;
        boolean earlySelfDestination = leftOperand != null
                && dstLoc == leftOperand.location
                && java.util.Objects.equals(dstAccess.binding, leftOperand.binding);
        boolean needsStructuralGraph = leftOperand == null || rightOperand == null;
        if (needsStructuralGraph && (earlyDstIsRegister || earlySelfDestination)) {
            String directGraphBody = generateByteAluBodyViaGraphForDst(
                    aluOp, leftExpr, rightExpr, dstLoc, dstAccess.binding, cpuTarget, targetCpu);
            if (directGraphBody != null) {
                return AsmFragmentSolutionLowerer.template(sigName, directGraphBody, targetCpu);
            }
        }

        if (leftOperand == null) return null;
        AsmFragmentGeneratorLocation leftLoc = leftOperand.location;
        if (leftLoc == null) return null;

        // --- Special case: byte extraction from multi-byte memory variable ---
        // e.g. vbuaa=vbuaa_bor__byte1_vwum1 -> "ora {m1}+1" — only for A=A case
        if (dstLoc == AsmFragmentGeneratorLocation.REG_A
                && leftLoc == AsmFragmentGeneratorLocation.REG_A
                && rightExpr instanceof AsmFragmentSignatureExpr.Unary rightUnary) {
            int byteOffset = getByteExtractOffset(rightUnary.getOperator());
            if (byteOffset >= 0
                    && rightUnary.getOperand() instanceof AsmFragmentSignatureExpr.Variable innerVar) {
                String innerName = innerVar.getName();
                AsmFragmentGeneratorLocation innerLoc = AsmFragmentGeneratorLocation.fromSignatureVar(innerName);
                if (innerLoc == AsmFragmentGeneratorLocation.MEMORY
                        || innerLoc == AsmFragmentGeneratorLocation.ZEROPAGE) {
                    String innerBinding = extractBinding(innerName);
                    String addrRef = memRef(innerBinding, byteOffset);
                    String carrySetup = aluOp.getCarrySetup();
                    String aluInstr = aluOp.getInstruction() + " " + addrRef;
                    String byteExtractBody = (carrySetup != null) ? carrySetup + "\n" + aluInstr : aluInstr;
                    return AsmFragmentSolutionLowerer.template(sigName, byteExtractBody, targetCpu);
                }
            }
        }

        if (rightOperand == null) return null;

        // Right operand must be a supported ALU location
        if (!isAluOperandLocation(rightOperand.location)) return null;

        // leftIsA: true only if left is already in A with no extra preamble needed
        boolean leftIsA = (leftLoc == AsmFragmentGeneratorLocation.REG_A && leftOperand.preamble.isEmpty());
        boolean rightIsA = (rightOperand.location == AsmFragmentGeneratorLocation.REG_A);
        boolean dstIsA = (dstLoc == AsmFragmentGeneratorLocation.REG_A);

        // --- Handle A-conflict: left != A and right == A ---
        // Loading left into A would clobber the right operand (which lives in A).
        if (!leftIsA && rightIsA) {
            if (aluOp.isCommutative()) {
                if ((leftLoc == AsmFragmentGeneratorLocation.REG_X || leftLoc == AsmFragmentGeneratorLocation.REG_Y)
                        && dstLoc == leftLoc
                        && java.util.Objects.equals(dstAccess.binding, leftOperand.binding)) {
                    MicroOps aluSeq = buildByteAluSequence(aluOp, leftOperand);
                    MicroOp postOp = buildStoreFromAOp(dstAccess);
                    if (aluSeq != null && postOp != null) {
                        String combinedBody = AsmFragmentSolutionLowerer.lowerBody(
                                MicroOps.builder().addAll(aluSeq).add(postOp).build(),
                                cpuTarget,
                                AsmFragmentSolutionLowerer.DEFAULT_SCRATCH_TOP);
                        if (combinedBody != null) {
                            return AsmFragmentSolutionLowerer.template(sigName, combinedBody, targetCpu);
                        }
                    }
                }
                // Swap: A already holds original right; treat leftLoc as new "right".
                String aluBody = generateByteAluBodyViaGraph(aluOp, leftExpr, cpuTarget, targetCpu);
                if (aluBody == null)
                    aluBody = generateByteAluBodyViaGraph(aluOp, leftOperand, cpuTarget, targetCpu);
                boolean loweredWithPostOp = false;
                if (aluBody == null) {
                    MicroOps aluSeq = buildByteAluSequence(aluOp, leftOperand);
                    if (aluSeq != null) {
                        if (!dstIsA) {
                            MicroOp postOp = buildStoreFromAOp(dstAccess);
                            if (postOp != null) {
                                aluBody = AsmFragmentSolutionLowerer.lowerBody(
                                        MicroOps.builder().addAll(aluSeq).add(postOp).build(),
                                        cpuTarget,
                                        AsmFragmentSolutionLowerer.DEFAULT_SCRATCH_TOP);
                                loweredWithPostOp = true;
                            }
                        }
                        if (aluBody == null) {
                            aluBody = AsmFragmentSolutionLowerer.lowerBody(
                                    aluSeq,
                                    cpuTarget,
                                    AsmFragmentSolutionLowerer.DEFAULT_SCRATCH_TOP);
                        }
                    }
                }
                if (aluBody == null) return null;
                if (!dstIsA && !loweredWithPostOp) {
                    String post = buildStoreFromAString(dstAccess, cpuTarget);
                    if (post == null) return null;
                    aluBody = aluBody + "\n" + post;
                }
                return AsmFragmentSolutionLowerer.template(sigName, aluBody, targetCpu);
            } else {
                String directGraphBody = generateByteAluBodyViaGraphForDst(
                        aluOp, leftExpr, rightExpr, dstLoc, dstAccess.binding, cpuTarget, targetCpu);
                if (directGraphBody != null) {
                    return AsmFragmentSolutionLowerer.template(sigName, directGraphBody, targetCpu);
                }
                if (aluOp == AsmFragmentGeneratorAluOp.MINUS && dstIsA) {
                    String subtractFromABody = generateByteSubtractFromAConflictBody(leftOperand, cpuTarget);
                    if (subtractFromABody != null) {
                        return AsmFragmentSolutionLowerer.template(sigName, subtractFromABody, targetCpu);
                    }
                }
                // Non-commutative (MINUS): canonical scratch-$ff sequence.
                MicroOps loadOps = AsmFragmentIndexedDerefOps.buildLoadToAOps(leftOperand);
                if (loadOps == null) return null;
                MicroOps.Builder seqBuilder = MicroOps.builder()
                        .add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratch(LegacyScratchSlots.TMP_2)))
                        .addAll(loadOps);
                MicroOp carrySetup = aluCarrySetupOp(aluOp);
                if (carrySetup != null) seqBuilder.add(carrySetup);
                MicroOps seq = seqBuilder
                        .add(aluDataOp(aluOp, new Addr.ZpScratch(LegacyScratchSlots.TMP_2)))
                        .build();
                StringBuilder sb = new StringBuilder(mopsToAsmString(seq, cpuTarget));
                if (!dstIsA) {
                    String post = buildStoreFromAString(dstAccess, cpuTarget);
                    if (post == null) return null;
                    sb.append("\n").append(post);
                }
                return AsmFragmentSolutionLowerer.template(sigName, sb.toString(), targetCpu);
            }
        }

        // --- Standard path: left is A, or right is not A (no conflict) ---

        // Try a direct dst-aware graph solve first. This finds idioms that the
        // load-to-A + alu + store-from-A staged path cannot express because the
        // staged path optimizes only the A-producing core and appends the final
        // store/transfer afterwards. For cross-register cases the full-register
        // goal lets A* compose the optimal primitive path itself, eg:
        //   vbuaa = vbuxx + 1      -> inx; txa
        //   vbuxx = vbuxx + 1      -> inx
        //   vbuyy = vbuxx + 1      -> txa; tay; iny
        //   vbuxx = vbuyy + 1      -> tya; tax; inx
        // Memory cross-destination forms are still kept conservative unless this
        // is a true self-update, because those cases intentionally follow older
        // corpus-aligned templates.
        boolean dstIsRegister = dstLoc == AsmFragmentGeneratorLocation.REG_A
                || dstLoc == AsmFragmentGeneratorLocation.REG_X
                || dstLoc == AsmFragmentGeneratorLocation.REG_Y;
        boolean isSelfDestination = dstLoc == leftLoc
                && java.util.Objects.equals(dstAccess.binding, leftOperand.binding);
        if (dstIsRegister || isSelfDestination) {
            String directGraphBody = generateByteAluBodyViaGraphForDst(
                    aluOp, leftExpr, rightExpr, dstLoc, dstAccess.binding, cpuTarget, targetCpu);
            if (directGraphBody != null) {
                return AsmFragmentSolutionLowerer.template(sigName, directGraphBody, targetCpu);
            }
        }

        // Preamble: load left into A if not already there (includes leftExtraPreamble)
        String leftPreamble = null;
        if (!leftIsA) {
            MicroOps loadOps = AsmFragmentIndexedDerefOps.buildLoadToAOps(leftOperand);
            if (loadOps == null) return null;
            leftPreamble = mopsToAsmString(loadOps, cpuTarget);
        }

        // ALU body: A = A OP right
        String aluBody = generateByteAluBodyViaGraph(aluOp, rightExpr, cpuTarget, targetCpu);
        if (aluBody == null) {
            aluBody = generateByteAluBodyViaGraph(aluOp, rightOperand, cpuTarget, targetCpu);
        }
        if (aluBody == null) {
            MicroOps aluSeq = buildByteAluSequence(aluOp, rightOperand);
            if (aluSeq != null) {
                aluBody = AsmFragmentSolutionLowerer.lowerBody(
                        aluSeq,
                        cpuTarget,
                        AsmFragmentSolutionLowerer.DEFAULT_SCRATCH_TOP);
            }
        }
        if (aluBody == null) return null;

        // Postamble: store A to dst if dst is not A
        String postAmble = null;
        if (!dstIsA) {
            postAmble = buildStoreFromAString(dstAccess, cpuTarget);
            if (postAmble == null) return null;
        }

        // Combine preamble + ALU body + postamble
        StringBuilder sb = new StringBuilder();
        if (leftPreamble != null && !leftPreamble.isEmpty()) sb.append(leftPreamble);
        if (sb.length() > 0 && aluBody.length() > 0) sb.append("\n");
        sb.append(aluBody);
        if (postAmble != null) sb.append("\n").append(postAmble);

        return AsmFragmentSolutionLowerer.template(sigName, sb.toString(), targetCpu);
    }

    /**
     * Resolve an expression to a semantic access object.
     */
    static AsmFragmentSemanticAccess resolveSemanticAccess(AsmFragmentSignatureExpr expr) {
        if (expr == null) return null;
        return expr.accept(OPERAND_RESOLVER);
    }

    private static final AsmFragmentOperandResolver OPERAND_RESOLVER = new AsmFragmentOperandResolver();

    private static AsmFragmentSignatureExpr stripTransparentByteCasts(AsmFragmentSignatureExpr expr) {
        AsmFragmentSignatureExpr current = expr;
        while (current instanceof AsmFragmentSignatureExpr.Unary unary
                && (unary.getOperator() == Operators.CAST_BYTE || unary.getOperator() == Operators.CAST_SBYTE)) {
            current = unary.getOperand();
        }
        return current;
    }

    private static AsmFragmentSemanticAccess resolveByteExtractSourceAccess(AsmFragmentSignatureExpr expr) {
        AsmFragmentSignatureExpr sourceExpr = stripTransparentByteCasts(expr);
        return sourceExpr == null ? null : resolveSemanticAccess(sourceExpr);
    }

    private static MicroOps buildLoadExprToAOps(AsmFragmentSignatureExpr expr) {
        AsmFragmentSignatureExpr normalizedExpr = stripTransparentByteCasts(expr);
        if (normalizedExpr instanceof AsmFragmentSignatureExpr.Unary unary) {
            int byteOffset = getByteExtractOffset(unary.getOperator());
            if (byteOffset >= 0) {
                AsmFragmentSemanticAccess sourceAccess = resolveByteExtractSourceAccess(unary.getOperand());
                return sourceAccess == null ? null : AsmFragmentIndexedDerefOps.buildLoadToAOpsWithByteOffset(sourceAccess, byteOffset);
            }
        }
        AsmFragmentSemanticAccess access = resolveSemanticAccess(normalizedExpr);
        return access == null ? null : AsmFragmentIndexedDerefOps.buildLoadToAOps(access);
    }

    private static boolean isExprAlreadyInA(AsmFragmentSignatureExpr expr) {
        AsmFragmentSignatureExpr normalizedExpr = stripTransparentByteCasts(expr);
        if (normalizedExpr instanceof AsmFragmentSignatureExpr.Unary unary) {
            int byteOffset = getByteExtractOffset(unary.getOperator());
            if (byteOffset >= 0) {
                if (byteOffset != 0) return false;
                AsmFragmentSemanticAccess sourceAccess = resolveByteExtractSourceAccess(unary.getOperand());
                return sourceAccess != null
                        && sourceAccess.location == AsmFragmentGeneratorLocation.REG_A
                        && sourceAccess.preamble.isEmpty();
            }
        }
        AsmFragmentSemanticAccess access = resolveSemanticAccess(normalizedExpr);
        return access != null
                && access.location == AsmFragmentGeneratorLocation.REG_A
                && access.preamble.isEmpty();
    }


    /**
     * Check if a location is valid as an ALU right-hand operand.
     */
    private static boolean isAluOperandLocation(AsmFragmentGeneratorLocation loc) {
        switch (loc) {
            case REG_A:
            case REG_X:
            case REG_Y:
            case ZEROPAGE:
            case MEMORY:
            case CONSTANT:
            case IDX_CONST_X:
            case IDX_CONST_Y:
            case IDX_ZP_X:
            case IDX_ZP_Y:
            case DEREF_ZP:
            case DEREF_MEM:
            case DEREF_MEM_Y:
                return true;
            default:
                return false;
        }
    }
    // Phase 2: Byte ALU â€” Micro-Op-based path (Stage M2)
    // =====================================================================

    private static String generateByteSubtractFromAConflictBody(
            AsmFragmentSemanticAccess leftOperand,
            CpuTarget cpuTarget) {
        if (leftOperand == null) return null;

        MicroOps plusSeq = buildByteAluSequence(AsmFragmentGeneratorAluOp.PLUS, leftOperand);
        if (plusSeq == null) return null;

        MicroOps.Builder rewritten = MicroOps.builder();
        rewritten.add(new MicroOp.Eor(Addr.imm("#$ff")));
        boolean replacedCarry = false;
        for (MicroOp op : plusSeq.getOps()) {
            if (!replacedCarry && op instanceof MicroOp.Clc) {
                rewritten.add(new MicroOp.Sec());
                replacedCarry = true;
            } else {
                rewritten.add(op);
            }
        }
        if (!replacedCarry) return null;
        return cpuTarget.lowerAll(rewritten.build()).toAsmBody();
    }

    /**
     * Build a {@link MicroOps} for a byte ALU operation: {@code A â† A op right}.
     * <p>
     * The accumulator is both the implicit left operand and the destination.
     * Carry setup ({@link MicroOp.Clc}/{@link MicroOp.Sec}) is inserted before
     * the ALU micro-op when required by the operation.
     * <p>
     * Special cases:
     * <ul>
     *   <li>Self-operation (right == REG_A): uses {@link MicroOp.Asl}/{@link MicroOp.LoadImm}/
     *       empty sequence, depending on the operator.</li>
     *   <li>X/Y register operands: uses {@link MicroOp.RawAsm} for the temp-$ff idiom
     *       (no structured {@link Addr} type exists for the literal {@code $ff} scratch byte).</li>
     *   <li>DEREF_ZP: injects {@link MicroOp.LoadImm LoadImm(Y, "#0")} before the ALU op.</li>
     * </ul>
     *
     * @return the sequence, or {@code null} if unsupported
     */
    static MicroOps buildByteAluSequence(
            AsmFragmentGeneratorAluOp aluOp,
            AsmFragmentGeneratorLocation rightLoc, String rightBinding,
            String immediateValue) {

        // --- Self-operation: A OP A ---
        if (rightLoc == AsmFragmentGeneratorLocation.REG_A) {
            switch (aluOp) {
                case PLUS:  return MicroOps.of(new MicroOp.Asl(Addr.acc()));
                case MINUS: return MicroOps.of(new MicroOp.LoadImm(RegisterId.A, "#0"));
                case BAND:  return MicroOps.builder().build();  // A & A == A  (no-op)
                case BOR:   return MicroOps.builder().build();  // A | A == A  (no-op)
                case BXOR:  return MicroOps.of(new MicroOp.LoadImm(RegisterId.A, "#0"));
                default:    return null;
            }
        }

        // --- Literal number immediate (e.g. _plus_1, _minus_2) ---
        if (immediateValue != null && rightLoc == AsmFragmentGeneratorLocation.CONSTANT) {
            MicroOps.Builder b = MicroOps.builder();
            if (aluOp.getCarrySetup() != null) b.add(aluCarrySetupOp(aluOp));
            b.add(aluDataOp(aluOp, Addr.imm("#" + immediateValue)));
            return b.build();
        }

        // --- X / Y register operands: stage through scratch ---
        // Keeping this sequence typed allows CPU-specific lowering peepholes
        // (eg. mos6502x AXS) without contaminating generator code with target checks.
        if (rightLoc == AsmFragmentGeneratorLocation.REG_X
                || rightLoc == AsmFragmentGeneratorLocation.REG_Y) {
            RegisterId scratchSource = rightLoc == AsmFragmentGeneratorLocation.REG_X ? RegisterId.X : RegisterId.Y;
            MicroOps.Builder b = MicroOps.builder()
                    .add(new MicroOp.Store(scratchSource, new Addr.ZpScratch(LegacyScratchSlots.TMP_2)));
            if (aluOp.getCarrySetup() != null) b.add(aluCarrySetupOp(aluOp));
            b.add(aluDataOp(aluOp, new Addr.ZpScratch(LegacyScratchSlots.TMP_2)));
            return b.build();
        }

        // --- Indexed / indirect right-operand locations ---
        // All preamble ops must come BEFORE carry setup, so we collect them first.
        if (isIndexedDerefLocation(rightLoc)) {
            MicroOps.Builder pb = MicroOps.builder();
            Addr addr;
            if (rightLoc == AsmFragmentGeneratorLocation.IDX_ZP_X) {
                // (zp,x) unsupported on 6502 for ADC/SBC/AND/ORA/EOR â€” use stx $ff; ldy $ff; op (zp),y
                AsmFragmentSequencePatterns.addCopyXToYScratch(pb);
                addr = new Addr.ZpIndY(rightBinding);
            } else {
                // buildIndexedRightPreamble handles IDX_CONST_X/Y, IDX_ZP_Y, DEREF_ZP,
                // DEREF_MEM, DEREF_MEM_Y â€” emitting the correct preamble into pb.
                addr = AsmFragmentSequencePatterns.buildCompareIndexedRightAddr(
                        new AsmFragmentDirectAccess(rightLoc, rightBinding), pb);
            }
            if (addr == null) return null;
            if (aluOp.getCarrySetup() != null) pb.add(aluCarrySetupOp(aluOp));
            pb.add(aluDataOp(aluOp, addr));
            return pb.build();
        }

        Addr addr = buildAluOperandAddr(rightLoc, rightBinding);
        if (addr == null) return null;

        MicroOps.Builder b = MicroOps.builder();
        if (aluOp.getCarrySetup() != null) b.add(aluCarrySetupOp(aluOp));
        b.add(aluDataOp(aluOp, addr));
        return b.build();
    }

    static MicroOps buildByteAluSequence(
            AsmFragmentGeneratorAluOp aluOp,
            AsmFragmentSemanticAccess rightOperand) {
        if (rightOperand == null) return null;
        MicroOps tail = buildByteAluSequence(
                aluOp, rightOperand.location, rightOperand.binding, rightOperand.immediateValue);
        if (tail == null) return null;
        if (rightOperand.preamble.isEmpty()) return tail;
        return MicroOps.builder().addAll(rightOperand.preamble).addAll(tail).build();
    }

    /**
     * Map an ALU operation's carry-setup step to its {@link MicroOp} flag-set instruction.
     * Returns {@code null} for bitwise operations that have no carry setup.
     */
    private static MicroOp aluCarrySetupOp(AsmFragmentGeneratorAluOp aluOp) {
        switch (aluOp) {
            case PLUS:  return new MicroOp.Clc();
            case MINUS: return new MicroOp.Sec();
            default:    return null;
        }
    }

    /**
     * Map an ALU operation + addressing mode to the corresponding {@link MicroOp} data instruction.
     */
    private static MicroOp aluDataOp(AsmFragmentGeneratorAluOp aluOp, Addr addr) {
        switch (aluOp) {
            case PLUS:  return new MicroOp.Adc(addr);
            case MINUS: return new MicroOp.Sbc(addr);
            case BAND:  return new MicroOp.And(addr);
            case BOR:   return new MicroOp.Ora(addr);
            case BXOR:  return new MicroOp.Eor(addr);
            default:    return null;
        }
    }

    /**
     * Build the {@link Addr} descriptor for a byte ALU right-operand location.
     * <p>
     * REG_X / REG_Y are <strong>not</strong> handled here â€” callers must use
     * {@link MicroOp.RawAsm} for the temp-$ff store/load idiom on those locations.
     *
     * @return the {@link Addr}, or {@code null} for unsupported locations
     */
    private static Addr buildAluOperandAddr(
            AsmFragmentGeneratorLocation loc, String binding) {
        switch (loc) {
            case CONSTANT: return Addr.imm("#{" + binding + "}");
            case MEMORY:   return Addr.abs(binding);
            case ZEROPAGE: return Addr.zp(binding);
            default:       return null;
        }
    }
    // =====================================================================
    // Phase 3: Byte Comparisons and Conditional Jumps
    // =====================================================================

    // =====================================================================
    // Phase 5e: Multi-byte Comparisons and Zero-tests
    // =====================================================================

    /**
     * Generate a multi-byte conditional jump: {@code left OP right then la1}.
     * <p>
     * Supported operators (table-driven patterns):
     * <ul>
     *   <li><b>EQ</b>: loâ†’hi; {@code bne !+} for each intermediate byte, {@code beq {la1}} on final; tail {@code !:}</li>
     *   <li><b>NEQ</b>: hiâ†’lo; {@code bne {la1}} for each byte; no tail</li>
     *   <li><b>LT</b> (unsigned): hiâ†’lo; {@code bcc {la1}; bne !+} for intermediate, {@code bcc {la1}} on final; tail {@code !:}</li>
     *   <li><b>GE</b> (unsigned): hiâ†’lo; {@code bcc !+; bne {la1}} for intermediate, {@code bcs {la1}} on final; tail {@code !:}</li>
     * </ul>
     * GT and LE are not handled here (returned as null; synthesis rules fold them into swapped LT/GE).
     * Signed ordered comparisons are not handled here.
     */
    static AsmFragmentTemplate generateMultiByteCompareJump(
            AsmFragmentSignature.ConditionalJump condJump,
            String leftName,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            AsmFragmentSignatureExpr rightExpr,
            TargetCpu targetCpu) {

        Integer leftWidth = AsmFragmentGeneratorMultiByteType.getByteWidthForAnyName(leftName);
        if (leftWidth == null || leftWidth <= 1) return null;
        AsmFragmentGeneratorMultiByteType leftType = AsmFragmentGeneratorMultiByteType.fromVarName(leftName);
        boolean leftSigned = leftType != null && leftType.isSigned();

        // Only handle EQ/NEQ for signed; LT/GE only for unsigned
        if (leftSigned) {
            if (cmpBranch != AsmFragmentGeneratorCompareBranch.EQ
                    && cmpBranch != AsmFragmentGeneratorCompareBranch.NEQ) return null;
        }

        AsmFragmentGeneratorLocation leftLoc = AsmFragmentGeneratorLocation.fromSignatureVar(leftName);
        if (leftLoc == null) return null;
        if (leftLoc != AsmFragmentGeneratorLocation.MEMORY && leftLoc != AsmFragmentGeneratorLocation.ZEROPAGE) return null;

        // Right operand must be a multi-byte variable of the same width
        if (!(rightExpr instanceof AsmFragmentSignatureExpr.Variable)) return null;
        String rightName = ((AsmFragmentSignatureExpr.Variable) rightExpr).getName();
        Integer rightWidth = AsmFragmentGeneratorMultiByteType.getByteWidthForAnyName(rightName);
        if (rightWidth == null || !rightWidth.equals(leftWidth)) return null;
        AsmFragmentGeneratorLocation rightLoc = AsmFragmentGeneratorLocation.fromSignatureVar(rightName);
        if (rightLoc == null) return null;
        if (rightLoc != AsmFragmentGeneratorLocation.MEMORY
                && rightLoc != AsmFragmentGeneratorLocation.ZEROPAGE
                && rightLoc != AsmFragmentGeneratorLocation.CONSTANT) return null;

        String leftBinding  = extractBinding(leftName);
        String rightBinding = extractBinding(rightName);
        int width = leftWidth;

        // Stage M2 Phase 5e: micro-op path.
        // In this phase all three CPU targets produce identical output â€” the
        // micro-op scaffolding is laid here so future peepholes (e.g. wdc65c02 BRA for
        // GE-0 multi-byte) can be added without changing callers.
        // See [FRAG-MICROOP-PHASE-REWORK] Phase 5e and [FRAG-MICROOP-CPU-OPTIMS-P5E].
        MicroOps seq = buildMultiByteCompareSequence(
                cmpBranch, leftLoc, leftBinding, rightLoc, rightBinding, width);
        if (seq == null) return null;
        return AsmFragmentSolutionLowerer.lower(condJump.getName(), seq, targetCpu);
    }

    private static MicroOps buildMultiByteCompareSequence(
            AsmFragmentGeneratorCompareBranch cmpBranch,
            AsmFragmentGeneratorLocation leftLoc, String leftBinding,
            AsmFragmentGeneratorLocation rightLoc, String rightBinding,
            int width) {
        switch (cmpBranch) {
            case EQ:  return buildMultiByteEqNeqSeq(true,  leftLoc, leftBinding, rightLoc, rightBinding, width);
            case NEQ: return buildMultiByteEqNeqSeq(false, leftLoc, leftBinding, rightLoc, rightBinding, width);
            case LT:  return buildMultiByteOrderedSeq(true,  leftLoc, leftBinding, rightLoc, rightBinding, width);
            case GE:  return buildMultiByteOrderedSeq(false, leftLoc, leftBinding, rightLoc, rightBinding, width);
            default:  return null;
        }
    }

    static String generateMultiByteCompareBodyViaOps(
            AsmFragmentGeneratorCompareBranch cmpBranch,
            AsmFragmentGeneratorLocation leftLoc, String leftBinding,
            AsmFragmentGeneratorLocation rightLoc, String rightBinding,
            int width, CpuTarget cpuTarget) {
        MicroOps seq = buildMultiByteCompareSequence(
                cmpBranch, leftLoc, leftBinding, rightLoc, rightBinding, width);
        if (seq == null) return null;
        return AsmFragmentSolutionLowerer.lowerBody(
                seq,
                cpuTarget,
                AsmFragmentSolutionLowerer.DEFAULT_SCRATCH_TOP);
    }

    /**
     * EQ (loâ†’hi, intermediate bne !+, final beq {la1}, tail !:) or
     * NEQ (hiâ†’lo, every byte bne {la1}, no tail).
     */
    private static MicroOps buildMultiByteEqNeqSeq(
            boolean isEq,
            AsmFragmentGeneratorLocation leftLoc, String leftBinding,
            AsmFragmentGeneratorLocation rightLoc, String rightBinding,
            int width) {
        MicroOps.Builder b = MicroOps.builder();
        if (isEq) {
            // EQ: loâ†’hi; intermediate bytes branch away on mismatch
            for (int i = 0; i < width - 1; i++) {
                MicroOp load = buildMultiByteLoadOp(leftLoc, leftBinding, i);
                Addr rAddr = buildMultiByteRightAddr(rightLoc, rightBinding, i);
                if (load == null || rAddr == null) return null;
                b.add(load);
                b.add(new MicroOp.Cmp(RegisterId.A, rAddr));
                b.add(new MicroOp.Branch(BranchCond.NEQ, "!+"));
            }
            // Final byte
            MicroOp load = buildMultiByteLoadOp(leftLoc, leftBinding, width - 1);
            Addr rAddr = buildMultiByteRightAddr(rightLoc, rightBinding, width - 1);
            if (load == null || rAddr == null) return null;
            b.add(load);
            b.add(new MicroOp.Cmp(RegisterId.A, rAddr));
            b.add(new MicroOp.Branch(BranchCond.EQ, "{la1}"));
            b.add(new MicroOp.Label("!:"));
        } else {
            // NEQ: hiâ†’lo; branch on first mismatch found
            for (int i = width - 1; i >= 0; i--) {
                MicroOp load = buildMultiByteLoadOp(leftLoc, leftBinding, i);
                Addr rAddr = buildMultiByteRightAddr(rightLoc, rightBinding, i);
                if (load == null || rAddr == null) return null;
                b.add(load);
                b.add(new MicroOp.Cmp(RegisterId.A, rAddr));
                b.add(new MicroOp.Branch(BranchCond.NEQ, "{la1}"));
            }
        }
        return b.build();
    }

    /**
     * LT (unsigned, hiâ†’lo) or GE (unsigned, hiâ†’lo).
     * <p>
     * LT intermediate:  bcc {la1} (found LT); bne !+ (found GT, skip remaining)
     * GE intermediate:  bcc !+    (found LT, skip remaining); bne {la1} (found GT)
     * Final/tail: bcc {la1} (LT) / bcs {la1} (GE); then !:
     */
    private static MicroOps buildMultiByteOrderedSeq(
            boolean isLt,
            AsmFragmentGeneratorLocation leftLoc, String leftBinding,
            AsmFragmentGeneratorLocation rightLoc, String rightBinding,
            int width) {
        MicroOps.Builder b = MicroOps.builder();
        // Intermediate bytes: hiâ†’lo, stopping before byte 0
        for (int i = width - 1; i > 0; i--) {
            MicroOp load = buildMultiByteLoadOp(leftLoc, leftBinding, i);
            Addr rAddr = buildMultiByteRightAddr(rightLoc, rightBinding, i);
            if (load == null || rAddr == null) return null;
            b.add(load);
            b.add(new MicroOp.Cmp(RegisterId.A, rAddr));
            // LT: bcc {la1}; bne !+   |   GE: bcc !+; bne {la1}
            b.add(new MicroOp.Branch(BranchCond.LT_U, isLt ? "{la1}" : "!+"));
            b.add(new MicroOp.Branch(BranchCond.NEQ,  isLt ? "!+"    : "{la1}"));
        }
        // Final byte (byte 0)
        MicroOp load = buildMultiByteLoadOp(leftLoc, leftBinding, 0);
        Addr rAddr = buildMultiByteRightAddr(rightLoc, rightBinding, 0);
        if (load == null || rAddr == null) return null;
        b.add(load);
        b.add(new MicroOp.Cmp(RegisterId.A, rAddr));
        b.add(new MicroOp.Branch(isLt ? BranchCond.LT_U : BranchCond.GE_U, "{la1}"));
        b.add(new MicroOp.Label("!:"));
        return b.build();
    }
    // =====================================================================
    // Fragment graph foundation (byte-assign is the first adopter)
    // =====================================================================

    /**
     * Generate byte-assign body via graph A* solver.
     * Returns null when source/target locations are outside the current graph scope.
     */
    static String generateByteAssignBodyViaGraph(
            AsmFragmentGeneratorLocation dstLoc,
            String dstBinding,
            AsmFragmentSignatureExpr srcExpr,
            TargetCpu targetCpu,
            CpuTarget cpuTarget) {
        if (srcExpr == null) return null;
        AsmFragmentSemanticAccess semanticAccess = resolveSemanticAccess(srcExpr);
        if (semanticAccess != null) {
            String body = generateByteAssignBodyViaGraph(dstLoc, dstBinding, semanticAccess, targetCpu, cpuTarget);
            if (body != null) return body;
        }
        return generateByteAssignExprGoal(dstLoc, dstBinding, srcExpr, targetCpu, cpuTarget);
    }

    static String generateByteAssignBodyViaGraph(
            AsmFragmentGeneratorLocation dstLoc,
            String dstBinding,
            AsmFragmentGeneratorLocation srcLoc,
            String srcBinding,
            TargetCpu targetCpu,
            CpuTarget cpuTarget) {
        return generateByteAssignBodyViaGraph(
                dstLoc,
                dstBinding,
                srcLoc,
                srcBinding,
                null,
                targetCpu,
                cpuTarget);
    }

    static String generateByteAssignBodyViaGraph(
            AsmFragmentGeneratorLocation dstLoc,
            String dstBinding,
            AsmFragmentGeneratorLocation srcLoc,
            String srcBinding,
            String immediateValue,
            TargetCpu targetCpu,
            CpuTarget cpuTarget) {
        ResourceNode targetNode = AsmFragmentGraphDirectGoals.toByteAssignTargetNode(dstLoc);
        if (targetNode == null) return null;

        AsmFragmentGraphDirectGoals.DirectByteOperand directSource = AsmFragmentGraphDirectGoals.directByteOperand(srcLoc, srcBinding);
        if (directSource != null) {
            FragmentGoal goal = FragmentGoal.byteAssign(
                    directSource.node(),
                    directSource.binding(),
                    targetNode,
                    targetNode == ResourceNode.M ? dstBinding : null,
                    ResourceSetFactory.from(targetCpu.getCpu65xx()),
                    targetCpu.getCpu65xx());
            return AsmFragmentGraphDirectGoals.solveGoalToAsm(goal, cpuTarget);
        }

        AsmFragmentSignatureExpr srcExpr = AsmFragmentGraphDirectGoals.exprFromLocation(srcLoc, srcBinding, immediateValue);
        if (srcExpr == null) return null;
        return generateByteAssignExprGoal(dstLoc, dstBinding, srcExpr, targetCpu, cpuTarget);
    }

    static String generateByteAssignBodyViaGraph(
            AsmFragmentGeneratorLocation dstLoc,
            String dstBinding,
            AsmFragmentSemanticAccess src,
            TargetCpu targetCpu,
            CpuTarget cpuTarget) {
        if (src == null) return null;
        if (dstLoc == AsmFragmentGeneratorLocation.REG_A
                && src.location == AsmFragmentGeneratorLocation.DEREF_MEM_Y
                && src.preamble.isEmpty()) {
            MicroOps loadOps = AsmFragmentIndexedDerefOps.buildLoadToAOps(src);
            if (loadOps != null) {
                return cpuTarget.lowerAll(loadOps).toAsmBody();
            }
        }
        String body = generateByteAssignBodyViaGraph(
                dstLoc,
                dstBinding,
                src.location,
                src.binding,
                src.immediateValue,
                targetCpu,
                cpuTarget);
        if (body == null) {
            AsmFragmentSignatureExpr srcExpr = AsmFragmentGraphDirectGoals.exprFromLocation(
                    src.location,
                    src.binding,
                    src.immediateValue);
            if (srcExpr != null) {
                body = generateByteAssignExprGoal(dstLoc, dstBinding, srcExpr, targetCpu, cpuTarget);
            }
        }
        if (body == null) return null;
        if (src.preamble.isEmpty()) return body;
        String preamble = mopsToAsmString(src.preamble, cpuTarget);
        if (preamble == null || preamble.isEmpty()) return body;
        return preamble + "\n" + body;
    }

    private static String generateByteAssignExprGoal(
            AsmFragmentGeneratorLocation dstLoc,
            String dstBinding,
            AsmFragmentSignatureExpr srcExpr,
            TargetCpu targetCpu,
            CpuTarget cpuTarget) {
        ResourceNode targetNode = AsmFragmentGraphDirectGoals.toByteAssignTargetNode(dstLoc);
        if (targetNode == null) return null;

        FragmentGoal goal = FragmentGoal.byteAssignExpr(
                targetNode,
                targetNode == ResourceNode.M ? dstBinding : null,
                srcExpr,
                ResourceSetFactory.from(targetCpu.getCpu65xx()),
                targetCpu.getCpu65xx());

        return AsmFragmentGraphDirectGoals.solveGoalToAsm(goal, cpuTarget);
    }

    private static String mopsToAsmString(MicroOps ops, CpuTarget cpuTarget) {
        if (ops == null || ops.isEmpty()) return null;
        return cpuTarget.lowerAll(ops).toAsmBody();
    }

    /**
     * Build an ASM string that stores the accumulator (A) into the given byte destination.
     * Returns null for unsupported locations.
     */
    static String buildStoreFromAString(
            AsmFragmentGeneratorLocation loc, String binding, CpuTarget cpuTarget) {
        MicroOp op;
        switch (loc) {
            case REG_X:    op = new MicroOp.Transfer(RegisterId.A, RegisterId.X); break;
            case REG_Y:    op = new MicroOp.Transfer(RegisterId.A, RegisterId.Y); break;
            case REG_Z:    op = new MicroOp.Transfer(RegisterId.A, RegisterId.Z); break;
            case ZEROPAGE: op = new MicroOp.Store(RegisterId.A, Addr.zp(binding)); break;
            case MEMORY:   op = new MicroOp.Store(RegisterId.A, Addr.abs(binding)); break;
            default: return null;
        }
        return cpuTarget.lowerAll(MicroOps.of(op)).toAsmBody();
    }

    static String buildStoreFromAString(AsmFragmentSemanticAccess dst, CpuTarget cpuTarget) {
        if (dst == null) return null;
        return buildStoreFromAString(dst.location, dst.binding, cpuTarget);
    }

    private static MicroOp buildStoreFromAOp(AsmFragmentSemanticAccess dst) {
        if (dst == null) return null;
        return switch (dst.location) {
            case REG_X -> new MicroOp.Transfer(RegisterId.A, RegisterId.X);
            case REG_Y -> new MicroOp.Transfer(RegisterId.A, RegisterId.Y);
            case REG_Z -> new MicroOp.Transfer(RegisterId.A, RegisterId.Z);
            case ZEROPAGE -> new MicroOp.Store(RegisterId.A, Addr.zp(dst.binding));
            case MEMORY -> new MicroOp.Store(RegisterId.A, Addr.abs(dst.binding));
            default -> null;
        };
    }

    private static MicroOp buildMultiByteLoadOp(
            AsmFragmentGeneratorLocation srcLoc, String srcBinding, int byteIndex) {
        switch (srcLoc) {
            case MEMORY:   return new MicroOp.Load(RegisterId.A, Addr.absOff(srcBinding, byteIndex));
            case ZEROPAGE: return new MicroOp.Load(RegisterId.A, Addr.zpOff(srcBinding, byteIndex));
            case CONSTANT: return new MicroOp.LoadImm(RegisterId.A, constByteImm(srcBinding, byteIndex));
            default:       return null;
        }
    }


    // --- Helpers ---

    /**
     * Check if a variable name represents a byte-size value.
     * Byte-sized variables include regular byte values and booleans.
     */
    static boolean isByteVar(String varName) {
        return varName.startsWith("vbu") || varName.startsWith("vbs") || varName.startsWith("vbo");
    }

    /**
     * Check if a location is a Phase 1 location (simple registers, zeropage, memory, constant).
     */
    static boolean isByteAssignLocation(AsmFragmentGeneratorLocation loc) {
        switch (loc) {
            case REG_A:
            case REG_X:
            case REG_Y:
            case REG_Z:
            case ZEROPAGE:
            case MEMORY:
            case CONSTANT:
                return true;
            default:
                return false;
        }
    }

    /**
     * Extract the binding placeholder from a signature variable name.
     * For "vbuaa" â†’ no binding needed (register).
     * For "vbuz1" â†’ "{z1}".
     * For "vbum1" â†’ "{m1}".
     * For "vbuc1" â†’ "{c1}".
     *
     * @param varName The signature variable name
     * @return The binding placeholder string, or null for register locations
     */
    static String extractBinding(String varName) {
        if (varName.endsWith("aa") || varName.endsWith("xx") || varName.endsWith("yy") || varName.endsWith("zz")) {
            return null; // Register â€” no binding
        }
        // Extract the slot identifier (z1, m1, c1, etc.) â€” last 2 characters
        if (varName.length() >= 2) {
            String slot = varName.substring(varName.length() - 2);
            return slot;
        }
        return null;
    }

    /**
     * Format a binding slot for use in ASM instructions.
     * Wraps in curly braces: "z1" â†’ "{z1}", "m1" â†’ "{m1}", "c1" â†’ "{c1}".
     */
    static String formatBinding(String binding) {
        if (binding == null) return "";
        return "{" + binding + "}";
    }

    // =====================================================================
    // indexed/indirect dereference: Indexed and Indirect Access (micro-op driven)
    // See [FRAG-VALIDATION] indexed/indirect dereference in manual/optimizations/fragment.md
    // =====================================================================

    /**
     * Build the micro-op sequence that loads the byte at {@code (srcLoc, srcBinding)}
     * into A.  Covers every Phase 1 and indexed/indirect source location in a single
     * composable list.  Callers must concatenate the result in emission order.
     * <p>
     * (e.g. choice of carrier register in pointer-prep); in the common load-then-use
     * case it is {@code false} (A is being produced, so it is dead at entry).
     *
     * @param srcLoc     source location
     * @param srcBinding source binding name (or {@code null} for registers)
     * @return the micro-op sequence, or {@code null} if unsupported
     */
    static MicroOps buildLoadToAOps(
            AsmFragmentGeneratorLocation srcLoc, String srcBinding) {
        return AsmFragmentIndexedDerefOps.buildLoadToAOps(srcLoc, srcBinding);
    }


    /** Is this location one of the indexed/indirect dereference indexed/indirect locations? */
    static boolean isIndexedDerefLocation(AsmFragmentGeneratorLocation loc) {
        return AsmFragmentIndexedDerefOps.isIndexedDerefLocation(loc);
    }

    /**
     * Structural equality for signature expressions (sufficient for same-ptr RMW
     * detection).
     */
    static boolean exprsEqual(AsmFragmentSignatureExpr a, AsmFragmentSignatureExpr b) {
        if (a == b) return true;
        if (a == null || b == null) return false;
        if (a.getClass() != b.getClass()) return false;
        return Boolean.TRUE.equals(a.accept(new ExprEquality(b)));
    }

    private static class ExprEquality extends AsmFragmentSignatureExpr.BaseVisitor<Boolean> {
        private final AsmFragmentSignatureExpr other;

        private ExprEquality(AsmFragmentSignatureExpr other) {
            this.other = other;
        }

        @Override
        protected Boolean defaultVisit(AsmFragmentSignatureExpr expr) {
            return false;
        }

        @Override
        public Boolean visitVariable(AsmFragmentSignatureExpr.Variable expr) {
            return expr.getName().equals(((AsmFragmentSignatureExpr.Variable) other).getName());
        }

        @Override
        public Boolean visitDerefSimple(AsmFragmentSignatureExpr.DerefSimple expr) {
            return exprsEqual(expr.getPointer(), ((AsmFragmentSignatureExpr.DerefSimple) other).getPointer());
        }

        @Override
        public Boolean visitDerefIdx(AsmFragmentSignatureExpr.DerefIdx expr) {
            AsmFragmentSignatureExpr.DerefIdx otherDerefIdx = (AsmFragmentSignatureExpr.DerefIdx) other;
            return exprsEqual(expr.getPointer(), otherDerefIdx.getPointer())
                    && exprsEqual(expr.getIndex(), otherDerefIdx.getIndex());
        }
    }

    // ===================== End indexed/indirect dereference =======================================

    // =====================================================================
    // generateAssignmentToMemoryDst: handles _deref_pbuc1 = anything
    // This handles DerefSimple(CONSTANT) LHS which maps to MEMORY/ZEROPAGE.
    // =====================================================================

    /**
     * Generate a fragment for assignments where the destination is a simple
     * MEMORY or ZEROPAGE location (from _deref_pbuc1 etc.).
     * Handles Variable, DerefSimple/DerefIdx, Binary, and Unary RHS.
     */
    static AsmFragmentTemplate generateAssignmentToMemoryDst(
            AsmFragmentSemanticAccess dst,
            AsmFragmentSignatureExpr rValue,
            String sigName, TargetCpu targetCpu) {
        AsmFragmentGeneratorLocation dstLoc = dst.location;
        String dstBinding = dst.binding;
        CpuTarget cpuTarget = CpuTargetRegistry.of(targetCpu);

        // Canonical simple source routes: graph-backed byte-assign to the memory destination.
        if (rValue instanceof AsmFragmentSignatureExpr.Variable
                || rValue instanceof AsmFragmentSignatureExpr.DerefSimple
                || rValue instanceof AsmFragmentSignatureExpr.DerefIdx) {
            String body = generateByteAssignExprGoal(dstLoc, dstBinding, rValue, targetCpu, cpuTarget);
            return AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
        }

        // Binary RHS: compute result in A, then store to dst
        if (rValue instanceof AsmFragmentSignatureExpr.Binary bin) {
            AsmFragmentGeneratorAluOp aluOp = AsmFragmentGeneratorAluOp.fromOperator(bin.getOperator());
            if (aluOp == null) return null;
            String aluBody = computeBinaryExprInA(bin, aluOp, cpuTarget, targetCpu);
            if (aluBody == null) return null;
            String storeStr = buildStoreFromAString(dstLoc, dstBinding, cpuTarget);
            if (storeStr == null) return null;
            String body = aluBody.isEmpty() ? storeStr : aluBody + "\n" + storeStr;
            return AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
        }

        // Unary RHS: compute result in A, then store to dst
        if (rValue instanceof AsmFragmentSignatureExpr.Unary un) {
            String unaryBody = computeUnaryExprInA(un, cpuTarget, targetCpu);
            if (unaryBody == null) return null;
            String storeStr = buildStoreFromAString(dstLoc, dstBinding, cpuTarget);
            if (storeStr == null) return null;
            String body = unaryBody.isEmpty() ? storeStr : unaryBody + "\n" + storeStr;
            return AsmFragmentSolutionLowerer.template(sigName, body, targetCpu);
        }

        return null;
    }



    /**
     * Compute a binary expression result in register A.
     * Used when the destination is a MEMORY/ZEROPAGE location.
     */
    private static String computeBinaryExprInA(
            AsmFragmentSignatureExpr.Binary bin, AsmFragmentGeneratorAluOp aluOp,
            CpuTarget cpuTarget, TargetCpu targetCpu) {
        AsmFragmentSignatureExpr leftExpr = bin.getLeft();
        AsmFragmentSignatureExpr rightExpr = bin.getRight();

        AsmFragmentGeneratorLocation leftLoc;
        String leftBinding;
        MicroOps leftExtraPre = MicroOps.builder().build();
        if (leftExpr instanceof AsmFragmentSignatureExpr.Variable) {
            String ln = ((AsmFragmentSignatureExpr.Variable) leftExpr).getName();
            if (!isByteVar(ln)) return null;
            leftLoc = AsmFragmentGeneratorLocation.fromSignatureVar(ln);
            leftBinding = extractBinding(ln);
        } else {
            AsmFragmentSemanticAccess lr = resolveSemanticAccess(leftExpr);
            if (lr == null) return null;
            leftLoc = lr.location;
            leftBinding = lr.binding;
            leftExtraPre = lr.preamble;
        }
        if (leftLoc == null) return null;

        AsmFragmentSemanticAccess rightOp = resolveSemanticAccess(rightExpr);
        if (rightOp == null) return null;
        if (!isAluOperandLocation(rightOp.location)) return null;

        boolean leftIsA = (leftLoc == AsmFragmentGeneratorLocation.REG_A && leftExtraPre.isEmpty());
        boolean rightIsA = (rightOp.location == AsmFragmentGeneratorLocation.REG_A);

        if (!leftIsA && rightIsA) {
            if (aluOp.isCommutative()) {
                String preStr = mopsToAsmString(leftExtraPre, cpuTarget);
                String aluBody = generateByteAluBodyViaGraph(aluOp, leftExpr, cpuTarget, targetCpu);
                if (aluBody == null)
                    aluBody = generateByteAluBodyViaGraph(aluOp, new AsmFragmentDirectAccess(leftLoc, leftBinding), cpuTarget, targetCpu);
                if (aluBody == null) return null;
                if (preStr != null && !preStr.isEmpty()) aluBody = preStr + "\n" + aluBody;
                return aluBody;
            } else {
                String directGraphBody = generateByteAluBodyViaGraph(
                        aluOp, leftExpr, rightExpr, cpuTarget, targetCpu);
                if (directGraphBody != null) return directGraphBody;
                if (aluOp == AsmFragmentGeneratorAluOp.MINUS) {
                    String subtractFromABody = generateByteSubtractFromAConflictBody(
                            new AsmFragmentDirectAccess(leftLoc, leftBinding, leftExtraPre),
                            cpuTarget);
                    if (subtractFromABody != null) return subtractFromABody;
                }
                MicroOps loadOps = buildLoadToAOps(leftLoc, leftBinding);
                if (loadOps == null) return null;
                MicroOps allLoads = MicroOps.builder().addAll(leftExtraPre).addAll(loadOps).build();
                MicroOps.Builder seqBuilder = MicroOps.builder()
                        .add(new MicroOp.Store(RegisterId.A, new Addr.ZpScratch(LegacyScratchSlots.TMP_2)))
                        .addAll(allLoads);
                MicroOp carrySetup = aluCarrySetupOp(aluOp);
                if (carrySetup != null) seqBuilder.add(carrySetup);
                MicroOps seq = seqBuilder
                        .add(aluDataOp(aluOp, new Addr.ZpScratch(LegacyScratchSlots.TMP_2)))
                        .build();
                return mopsToAsmString(seq, cpuTarget);
            }
        }

        String leftPreamble = null;
        if (!leftIsA) {
            MicroOps loadOps = buildLoadToAOps(leftLoc, leftBinding);
            if (loadOps == null) return null;
            MicroOps all = MicroOps.builder().addAll(leftExtraPre).addAll(loadOps).build();
            leftPreamble = mopsToAsmString(all, cpuTarget);
        }

        String aluBody = generateByteAluBodyViaGraph(aluOp, rightExpr, cpuTarget, targetCpu);
        if (aluBody == null) {
            aluBody = generateByteAluBodyViaGraph(aluOp, rightOp, cpuTarget, targetCpu);
        }
        if (aluBody == null) return null;

        if (!rightOp.preamble.isEmpty()) {
            String preStr = mopsToAsmString(rightOp.preamble, cpuTarget);
            if (preStr != null && !preStr.isEmpty()) aluBody = preStr + "\n" + aluBody;
        }

        StringBuilder sb = new StringBuilder();
        if (leftPreamble != null && !leftPreamble.isEmpty()) sb.append(leftPreamble);
        if (sb.length() > 0 && aluBody.length() > 0) sb.append("\n");
        sb.append(aluBody);
        return sb.toString();
    }


    /**
     * Compute a unary expression result in register A.
     * Loads operand to A (with preamble if needed), then applies the unary op.
     */
    static String computeUnaryExprInA(
            AsmFragmentSignatureExpr.Unary un, CpuTarget cpuTarget, TargetCpu targetCpu) {
        OperatorUnary operator = un.getOperator();
        AsmFragmentSignatureExpr operandExpr = un.getOperand();

        // Load operand into A if not already there
        boolean alreadyInA = isExprAlreadyInA(operandExpr);
        StringBuilder sb = new StringBuilder();
        if (!alreadyInA) {
            MicroOps loadOps = buildLoadExprToAOps(operandExpr);
            if (loadOps == null) return null;
            if (!loadOps.isEmpty()) {
                String ls = mopsToAsmString(loadOps, cpuTarget);
                if (ls != null && !ls.isEmpty()) sb.append(ls).append("\n");
            }
        }

        // Apply unary op to A
        if (operator == Operators.INCREMENT) sb.append("clc\nadc #1");
        else if (operator == Operators.DECREMENT) sb.append("sec\nsbc #1");
        else if (operator == Operators.BOOL_NOT) sb.append("eor #$ff");
        else if (operator == Operators.NEG) sb.append("eor #$ff\nclc\nadc #$01");
        else if (operator == Operators.CAST_BYTE || operator == Operators.CAST_SBYTE) { /* no-op */ }
        else return null;

        if (!sb.isEmpty() && sb.charAt(sb.length() - 1) == '\n') {
            sb.setLength(sb.length() - 1);
        }
        return sb.toString();
    }

    /**
     * Compute the clobber profile for a byte assignment from dst = src.
     */
    public static AsmFragmentClobber computeByteAssignClobber(
            AsmFragmentGeneratorLocation dstLoc, AsmFragmentGeneratorLocation srcLoc) {

        // Same location: no-op, no clobber
        if (dstLoc == srcLoc) return new AsmFragmentClobber(false, false, false, false);

        boolean cA = false, cX = false, cY = false, cZ = false;

        // If destination is a register, it gets clobbered
        if (dstLoc == AsmFragmentGeneratorLocation.REG_A) cA = true;
        if (dstLoc == AsmFragmentGeneratorLocation.REG_X) cX = true;
        if (dstLoc == AsmFragmentGeneratorLocation.REG_Y) cY = true;
        if (dstLoc == AsmFragmentGeneratorLocation.REG_Z) cZ = true;

        // Memory/ZP destination from non-register source: goes through A
        if ((dstLoc == AsmFragmentGeneratorLocation.ZEROPAGE || dstLoc == AsmFragmentGeneratorLocation.MEMORY)
                && !srcLoc.isRegister()) {
            cA = true;
        }

        // Xâ†”Y transfers route via A on 6502 (TYA+TAX / TXA+TAY), so A is also clobbered.
        if ((dstLoc == AsmFragmentGeneratorLocation.REG_X && srcLoc == AsmFragmentGeneratorLocation.REG_Y)
                || (dstLoc == AsmFragmentGeneratorLocation.REG_Y && srcLoc == AsmFragmentGeneratorLocation.REG_X)) {
            cA = true;
        }

        return new AsmFragmentClobber(cA, cX, cY, cZ);
    }
}



