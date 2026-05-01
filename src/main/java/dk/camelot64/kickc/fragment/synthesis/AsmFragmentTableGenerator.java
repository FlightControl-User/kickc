package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentClobber;
import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.BranchCond;
import dk.camelot64.kickc.fragment.microop.CpuTarget;
import dk.camelot64.kickc.fragment.microop.CpuTargetRegistry;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.MicroOpSequence;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.model.TargetCpu;
import dk.camelot64.kickc.model.operators.OperatorBinary;
import dk.camelot64.kickc.model.operators.OperatorUnary;
import dk.camelot64.kickc.model.operators.Operators;

import dk.camelot64.kickc.fragment.synthesis.graph.ByteAssignGraphEdgeProvider;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAStarSolver;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentGoal;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentSolution;
import dk.camelot64.kickc.fragment.synthesis.graph.ResourceNode;
import dk.camelot64.kickc.fragment.synthesis.graph.ResourceSetFactory;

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

        // Phase 1 + 2: Assignments (simple and ALU)
        if (signature instanceof AsmFragmentSignature.Assignment) {
            return generateAssignment((AsmFragmentSignature.Assignment) signature, targetCpu);
        }

        // Phase 3: Conditional jumps
        if (signature instanceof AsmFragmentSignature.ConditionalJump) {
            return generateConditionalJump((AsmFragmentSignature.ConditionalJump) signature, targetCpu);
        }

        return null;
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
        AsmFragmentSignatureExpr lValue = assignment.getLValue();
        AsmFragmentSignatureExpr rValue = assignment.getRValue();

        // Phase 7: LHS is a dereference / indexed expression -- dispatch to the
        // micro-op-driven Phase 7 generator (see [FRAG-VALIDATION] Phase 7).
        if (lValue instanceof AsmFragmentSignatureExpr.DerefSimple
                || lValue instanceof AsmFragmentSignatureExpr.DerefIdx) {
            // Pre-check: does lValue resolve to a simple MEMORY/ZEROPAGE?
            // e.g. _deref_pbuc1 -> MEMORY. Route through the simple memory dst path.
            ResolvedOperand dstResolved = resolveOperand(lValue);
            if (dstResolved != null
                    && (dstResolved.location == AsmFragmentGeneratorLocation.MEMORY
                     || dstResolved.location == AsmFragmentGeneratorLocation.ZEROPAGE)) {
                return generateAssignmentToMemoryDst(dstResolved, rValue, assignment.getName(), targetCpu);
            }
            return generateIndexedDerefAssignment(lValue, rValue, assignment.getName(), targetCpu);
        }

        // LHS must be a simple variable for Phase 1+2+4
        if (!(lValue instanceof AsmFragmentSignatureExpr.Variable)) return null;

        // Phase 2 + 4 (shifts) + 5b (multi-byte ALU): RHS is a binary expression
        if (rValue instanceof AsmFragmentSignatureExpr.Binary) {
            AsmFragmentSignatureExpr.Binary binaryExpr = (AsmFragmentSignatureExpr.Binary) rValue;
            OperatorBinary operator = binaryExpr.getOperator();

            // Phase 5b/5c: Multi-byte ALU â€” intercept before byte path
            String lValName = ((AsmFragmentSignatureExpr.Variable) lValue).getName();
            if (AsmFragmentGeneratorMultiByteType.isMultiByteVar(lValName)) {
                // Phase 5c: Multi-byte shift
                if (operator == Operators.SHIFT_LEFT || operator == Operators.SHIFT_RIGHT) {
                    return generateMultiByteShiftAssignment(
                            (AsmFragmentSignatureExpr.Variable) lValue,
                            binaryExpr, assignment.getName(), targetCpu);
                }
                // Phase 5b: Multi-byte ALU
                return generateMultiByteAluAssignment(
                        (AsmFragmentSignatureExpr.Variable) lValue,
                        binaryExpr,
                        assignment.getName(), targetCpu);
            }

            // Phase 4: Shift operations
            if (operator == Operators.SHIFT_LEFT || operator == Operators.SHIFT_RIGHT) {
                return generateByteShiftAssignment(
                        (AsmFragmentSignatureExpr.Variable) lValue,
                        binaryExpr,
                        assignment.getName(), targetCpu);
            }

            // Phase 2: ALU operations
            return generateByteAluAssignment(
                    (AsmFragmentSignatureExpr.Variable) lValue,
                    binaryExpr,
                    assignment.getName(), targetCpu);
        }

        // Phase 4 / 5d: RHS is a unary expression (e.g. _inc_vbuxx, _inc_vwum1)
        if (rValue instanceof AsmFragmentSignatureExpr.Unary) {
            AsmFragmentSignatureExpr.Unary unaryExpr = (AsmFragmentSignatureExpr.Unary) rValue;
            // Phase 7 (Item 3): _byte / _byte0 / _byte1 wrapping a DerefIdx /
            // DerefSimple (byte-extraction from an array/pointer load). Must run
            // before the multi-byte and byte-unary paths because the inner
            // expression is a Phase 7 location those paths cannot resolve.
            if (lValue instanceof AsmFragmentSignatureExpr.Variable) {
                AsmFragmentTemplate byteExtractResult = tryGenerateByteExtractFromIndexedDeref(
                        (AsmFragmentSignatureExpr.Variable) lValue, unaryExpr,
                        assignment.getName(), targetCpu);
                if (byteExtractResult != null) return byteExtractResult;
            }
            String lValName2 = ((AsmFragmentSignatureExpr.Variable) lValue).getName();
            if (AsmFragmentGeneratorMultiByteType.isMultiByteVar(lValName2)) {
                // Phase 5d: Multi-byte inc/dec (try first)
                AsmFragmentTemplate incDecResult = generateMultiByteIncDecAssignment(
                        (AsmFragmentSignatureExpr.Variable) lValue,
                        unaryExpr, assignment.getName(), targetCpu);
                if (incDecResult != null) return incDecResult;
                // Phase 6: Multi-byte widening casts and word-extraction
                return generateMultiByteWidenCast(
                        (AsmFragmentSignatureExpr.Variable) lValue,
                        unaryExpr, assignment.getName(), targetCpu);
            }
            // Phase 6: Multi-byte widening casts and word-extraction
            AsmFragmentTemplate castResult = generateMultiByteWidenCast(
                    (AsmFragmentSignatureExpr.Variable) lValue,
                    unaryExpr, assignment.getName(), targetCpu);
            if (castResult != null) return castResult;
            // Phase 4: Byte unary
            return generateByteUnaryAssignment(
                    (AsmFragmentSignatureExpr.Variable) lValue,
                    unaryExpr,
                    assignment.getName(), targetCpu);
        }

        // Phase 7: RHS is a dereference / indexed expression (assign-load form).
        // dst is a simple variable; route through buildByteAssignSequence extended
        // with Phase 7 src location resolution.
        if (rValue instanceof AsmFragmentSignatureExpr.DerefSimple
                || rValue instanceof AsmFragmentSignatureExpr.DerefIdx) {
            AsmFragmentSignatureExpr.Variable dstVar = (AsmFragmentSignatureExpr.Variable) lValue;
            String dstName = dstVar.getName();
            if (!isByteVar(dstName)) return null;
            AsmFragmentGeneratorLocation dstLoc = AsmFragmentGeneratorLocation.fromSignatureVar(dstName);
            if (dstLoc == null) return null;
            ResolvedOperand src = resolveOperand(rValue);
            if (src == null) return null;
            if (!isIndexedDerefLocation(src.location)
                    && src.location != AsmFragmentGeneratorLocation.MEMORY
                    && src.location != AsmFragmentGeneratorLocation.ZEROPAGE) return null;
            MicroOpSequence seq = buildByteAssignSequence(dstLoc, extractBinding(dstName),
                    src.location, src.binding);
            if (seq == null) return null;
            // Prepend preamble (e.g. TAY, LDY for new indexed patterns)
            if (!src.preamble.isEmpty()) {
                MicroOpSequence.Builder pb = MicroOpSequence.builder();
                pb.addAll(src.preamble);
                pb.addAll(seq);
                seq = pb.build();
            }
            String body = CpuTargetRegistry.of(targetCpu).lowerAll(seq).toAsmBody();
            if (body == null) return null;
            return new AsmFragmentTemplate(assignment.getName(), body, targetCpu);
        }

        // Phase 1: RHS is a simple variable
        if (!(rValue instanceof AsmFragmentSignatureExpr.Variable)) return null;

        AsmFragmentSignatureExpr.Variable dst = (AsmFragmentSignatureExpr.Variable) lValue;
        AsmFragmentSignatureExpr.Variable src = (AsmFragmentSignatureExpr.Variable) rValue;

        String dstName = dst.getName();
        String srcName = src.getName();

        // Phase 5a: Multi-byte assignment â€” route to dedicated handler if either side is not byte-size
        if (!isByteVar(dstName) || !isByteVar(srcName)) {
            return generateMultiByteAssignment(assignment, targetCpu);
        }

        AsmFragmentGeneratorLocation dstLoc = AsmFragmentGeneratorLocation.fromSignatureVar(dstName);
        AsmFragmentGeneratorLocation srcLoc = AsmFragmentGeneratorLocation.fromSignatureVar(srcName);
        if (dstLoc == null || srcLoc == null) return null;

        // Only handle the basic locations for Phase 1
        if (!isByteAssignLocation(dstLoc) || !isByteAssignLocation(srcLoc)) return null;

        // Cannot store into a constant
        if (dstLoc == AsmFragmentGeneratorLocation.CONSTANT) return null;

        String srcBinding = extractBinding(srcName);
        String dstBinding = extractBinding(dstName);

        CpuTarget cpuTarget = CpuTargetRegistry.of(targetCpu);
        String body;
        // Foundation path: graph synthesis for byte-assign (Phase 1).
        body = generateByteAssignBodyViaGraph(
                dstLoc, dstBinding, srcLoc, srcBinding,
                targetCpu,
                cpuTarget);
        if (body == null) return null;

        return new AsmFragmentTemplate(assignment.getName(), body, targetCpu);
    }

    // =====================================================================
    // Phase 5a: Multi-Byte Assignment (word / tword / dword)
    // =====================================================================


    /**
     * Generate a fragment template for a multi-byte simple assignment:
     * e.g. {@code vwum1=vwum2}, {@code vwum1=vwuc1}, {@code vdum1=vduc1},
     * {@code vdum1=vwum2} (zero-extend).
     * <p>
     * Handled locations: MEMORY and ZEROPAGE destinations; MEMORY, ZEROPAGE,
     * and CONSTANT sources. Register sources and destinations are not handled.
     */
    private static AsmFragmentTemplate generateMultiByteAssignment(
            AsmFragmentSignature.Assignment assignment, TargetCpu targetCpu) {

        AsmFragmentSignatureExpr lValue = assignment.getLValue();
        AsmFragmentSignatureExpr rValue = assignment.getRValue();

        // Both LHS and RHS must be simple variables
        if (!(lValue instanceof AsmFragmentSignatureExpr.Variable)) return null;
        if (!(rValue instanceof AsmFragmentSignatureExpr.Variable)) return null;

        String dstName = ((AsmFragmentSignatureExpr.Variable) lValue).getName();
        String srcName = ((AsmFragmentSignatureExpr.Variable) rValue).getName();

        // Both must be recognized multi-byte types (word / tword / dword)
        AsmFragmentGeneratorMultiByteType dstType = AsmFragmentGeneratorMultiByteType.fromVarName(dstName);
        AsmFragmentGeneratorMultiByteType srcType = AsmFragmentGeneratorMultiByteType.fromVarName(srcName);
        if (dstType == null || srcType == null) return null;

        int dstWidth = dstType.getByteWidth();
        int srcWidth = srcType.getByteWidth();

        // Resolve storage locations for both operands (c1-c6, m1-m6, z1-z6)
        AsmFragmentGeneratorLocation dstLoc = AsmFragmentGeneratorLocation.fromSignatureVar(dstName);
        AsmFragmentGeneratorLocation srcLoc  = AsmFragmentGeneratorLocation.fromSignatureVar(srcName);
        if (dstLoc == null || srcLoc == null) return null;

        // Destination must be writable (MEMORY or ZEROPAGE â€” not CONSTANT)
        if (dstLoc != AsmFragmentGeneratorLocation.MEMORY
                && dstLoc != AsmFragmentGeneratorLocation.ZEROPAGE) return null;

        // Source must be readable (MEMORY, ZEROPAGE, or CONSTANT)
        if (srcLoc != AsmFragmentGeneratorLocation.MEMORY
                && srcLoc != AsmFragmentGeneratorLocation.ZEROPAGE
                && srcLoc != AsmFragmentGeneratorLocation.CONSTANT) return null;

        String dstBinding = extractBinding(dstName);
        String srcBinding = extractBinding(srcName);

        String body;
        // Stage M2 Phase 5a: micro-op path â€” wdc65c02 uses STZ for zero-extend tails
        body = generateMultiByteAssignBodyViaOps(
                dstLoc, dstBinding, dstWidth, srcLoc, srcBinding, srcWidth,
                CpuTargetRegistry.of(targetCpu));
        if (body == null) return null;

        return new AsmFragmentTemplate(assignment.getName(), body, targetCpu);
    }

    // =====================================================================
    // Phase 5b: Multi-byte ALU Operations
    // =====================================================================

    /**
     * Generate a multi-byte ALU fragment: {@code dst = left OP right} where all
     * operands are word / tword / dword (2, 3, or 4 bytes).
     * <p>
     * Carry-chain ops (PLUS/MINUS): carry setup is emitted after the first {@code lda},
     * then carry propagates through subsequent {@code adc}/{@code sbc} automatically.
     * Bitwise ops (AND/OR/XOR): no carry setup; each byte is operated independently.
     * <p>
     * Supported right operands: MEMORY, ZEROPAGE, CONSTANT.
     * Left and destination: MEMORY or ZEROPAGE only.
     */
    private static AsmFragmentTemplate generateMultiByteAluAssignment(
            AsmFragmentSignatureExpr.Variable dstVar,
            AsmFragmentSignatureExpr.Binary binaryExpr,
            String sigName, TargetCpu targetCpu) {

        AsmFragmentGeneratorAluOp aluOp = AsmFragmentGeneratorAluOp.fromOperator(binaryExpr.getOperator());
        if (aluOp == null) return null;

        // Left operand must be a simple variable
        if (!(binaryExpr.getLeft() instanceof AsmFragmentSignatureExpr.Variable)) return null;

        String dstName  = dstVar.getName();
        String leftName = ((AsmFragmentSignatureExpr.Variable) binaryExpr.getLeft()).getName();

        AsmFragmentGeneratorMultiByteType dstType  = AsmFragmentGeneratorMultiByteType.fromVarName(dstName);
        AsmFragmentGeneratorMultiByteType leftType = AsmFragmentGeneratorMultiByteType.fromVarName(leftName);
        if (dstType == null || leftType == null) return null;
        if (dstType.getByteWidth() != leftType.getByteWidth()) return null; // widths must match

        AsmFragmentGeneratorLocation dstLoc  = AsmFragmentGeneratorLocation.fromSignatureVar(dstName);
        AsmFragmentGeneratorLocation leftLoc = AsmFragmentGeneratorLocation.fromSignatureVar(leftName);
        if (dstLoc == null || leftLoc == null) return null;
        if (dstLoc  != AsmFragmentGeneratorLocation.MEMORY && dstLoc  != AsmFragmentGeneratorLocation.ZEROPAGE) return null;
        if (leftLoc != AsmFragmentGeneratorLocation.MEMORY && leftLoc != AsmFragmentGeneratorLocation.ZEROPAGE) return null;

        // Right operand
        AsmFragmentSignatureExpr rightExpr = binaryExpr.getRight();
        if (!(rightExpr instanceof AsmFragmentSignatureExpr.Variable)) return null;
        String rightName = ((AsmFragmentSignatureExpr.Variable) rightExpr).getName();
        AsmFragmentGeneratorMultiByteType rightType = AsmFragmentGeneratorMultiByteType.fromVarName(rightName);
        if (rightType == null) return null;
        if (rightType.getByteWidth() != dstType.getByteWidth()) return null;
        AsmFragmentGeneratorLocation rightLoc = AsmFragmentGeneratorLocation.fromSignatureVar(rightName);
        if (rightLoc == null) return null;
        if (rightLoc != AsmFragmentGeneratorLocation.MEMORY
                && rightLoc != AsmFragmentGeneratorLocation.ZEROPAGE
                && rightLoc != AsmFragmentGeneratorLocation.CONSTANT) return null;

        String dstBinding   = extractBinding(dstName);
        String leftBinding  = extractBinding(leftName);
        String rightBinding = extractBinding(rightName);
        int width = dstType.getByteWidth();

        String body;
        // Stage M2 Phase 5b: micro-op path.
        // In this phase all three CPU targets produce identical output â€” the
        // micro-op IR scaffolding is laid here so future peepholes (e.g.
        // mos6502x ISC/DCP composites) can be added without changing callers.
        // See [FRAG-MICROOP-PHASE-REWORK] Phase 5b and [FRAG-MICROOP-CPU-OPTIMS-P5B].
        body = generateMultiByteAluBodyViaOps(aluOp,
                dstLoc, dstBinding, leftLoc, leftBinding, rightLoc, rightBinding,
                width, CpuTargetRegistry.of(targetCpu));
        if (body == null) return null;
        return new AsmFragmentTemplate(sigName, body, targetCpu);
    }

    // =====================================================================
    // Phase 5b: Multi-byte ALU â€” Micro-Op-based path (Stage M2)
    // =====================================================================

    /**
     * Generate the ASM body for a multi-byte ALU operation via the micro-op IR.
     * <p>
     * <b>Stage M2 scope:</b> all three CPU targets produce identical output â€”
     * the micro-op IR scaffolding is laid here so future peepholes (e.g.
     * {@code mos6502x ISC/DCP} composite ops) can be added without changing callers.
     * <p>
     * Pattern per byte {@code i}:
     * <pre>
     *   LOAD(A, left+i)
     *   [CLC | SEC]      â† byte 0 only, carry-chain ops (PLUS / MINUS)
     *   ADC/SBC/AND/ORA/EOR(right+i)
     *   STORE(A, dst+i)
     * </pre>
     * <p>
     * See [FRAG-MICROOP-PHASE-REWORK] Phase 5b and [FRAG-MICROOP-CPU-OPTIMS-P5B].
     *
     * @param aluOp       the ALU operation
     * @param dstLoc      destination location (MEMORY or ZEROPAGE)
     * @param dstBinding  destination binding slot
     * @param leftLoc     left operand location
     * @param leftBinding left operand binding slot
     * @param rightLoc    right operand location (MEMORY, ZEROPAGE, or CONSTANT)
     * @param rightBinding right operand binding slot
     * @param width       byte width (2 for word, 3 for tword, 4 for dword)
     * @param cpuTarget   the CPU target for lowering
     * @return the ASM body string, or {@code null} if unsupported
     */
    static String generateMultiByteAluBodyViaOps(
            AsmFragmentGeneratorAluOp aluOp,
            AsmFragmentGeneratorLocation dstLoc,   String dstBinding,
            AsmFragmentGeneratorLocation leftLoc,  String leftBinding,
            AsmFragmentGeneratorLocation rightLoc, String rightBinding,
            int width, CpuTarget cpuTarget) {

        MicroOpSequence.Builder b = MicroOpSequence.builder();

        for (int i = 0; i < width; i++) {
            // Load left byte i into A
            MicroOp load = buildMultiByteLoadOp(leftLoc, leftBinding, i);
            if (load == null) return null;
            b.add(load);

            // Carry setup before byte 0 for carry-chain operations (PLUS / MINUS)
            if (i == 0 && aluOp.usesCarryChain()) {
                b.add(aluOp == AsmFragmentGeneratorAluOp.PLUS
                        ? new MicroOp.Clc()
                        : new MicroOp.Sec());
            }

            // ALU operation on right byte i
            Addr rightAddr = buildMultiByteRightAddr(rightLoc, rightBinding, i);
            if (rightAddr == null) return null;
            MicroOp aluMicroOp = aluDataOp(aluOp, rightAddr);
            if (aluMicroOp == null) return null;
            b.add(aluMicroOp);

            // Store A to dst byte i
            MicroOp store = buildMultiByteStoreOp(dstLoc, dstBinding, i);
            if (store == null) return null;
            b.add(store);
        }

        return cpuTarget.lowerAll(b.build()).toAsmBody();
    }

    /**
     * Build the right-operand {@link Addr} for byte {@code byteIndex} of a multi-byte ALU op.
     */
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
    // Phase 5c: Multi-byte Shifts
    // =====================================================================

    /**
     * Generate a multi-byte shift fragment: {@code dst = dst_rol_1} or {@code dst = dst_ror_1}.
     * <p>
     * Only shift-by-1 is handled. Direction and signedness are determined from the
     * operator and the destination type via {@link AsmFragmentGeneratorMultiByteShift}.
     * The full sequence is produced by {@link AsmFragmentGeneratorMultiByteShift#generateShiftSequence}.
     * <p>
     * Destination must be MEMORY or ZEROPAGE.  Left operand must use the same slot as dst.
     */
    private static AsmFragmentTemplate generateMultiByteShiftAssignment(
            AsmFragmentSignatureExpr.Variable dstVar,
            AsmFragmentSignatureExpr.Binary binaryExpr,
            String sigName, TargetCpu targetCpu) {

        String dstName = dstVar.getName();
        AsmFragmentGeneratorMultiByteType dstType = AsmFragmentGeneratorMultiByteType.fromVarName(dstName);
        if (dstType == null) return null;

        AsmFragmentGeneratorLocation dstLoc = AsmFragmentGeneratorLocation.fromSignatureVar(dstName);
        if (dstLoc == null) return null;
        if (dstLoc != AsmFragmentGeneratorLocation.MEMORY && dstLoc != AsmFragmentGeneratorLocation.ZEROPAGE) return null;

        // Left must be a variable using the same slot as dst (in-place shift)
        if (!(binaryExpr.getLeft() instanceof AsmFragmentSignatureExpr.Variable)) return null;
        String leftName = ((AsmFragmentSignatureExpr.Variable) binaryExpr.getLeft()).getName();
        String dstBinding = extractBinding(dstName);
        if (!dstBinding.equals(extractBinding(leftName))) return null;

        // Right must be number 1 (only shift-by-1 supported in Phase 5c)
        if (!(binaryExpr.getRight() instanceof AsmFragmentSignatureExpr.Number)) return null;
        String numStr = ((AsmFragmentSignatureExpr.Number) binaryExpr.getRight()).getName();
        if (!"1".equals(numStr)) return null;

        boolean isLeft = binaryExpr.getOperator() == Operators.SHIFT_LEFT;
        AsmFragmentGeneratorMultiByteShift strategy =
                AsmFragmentGeneratorMultiByteShift.fromShiftParams(isLeft, dstType.isSigned());

        String body;
        // Stage M2 Phase 5c: micro-op path.
        // ShlWide/ShrWide produce identical output on all three CPU targets â€”
        // the macro-ops are scaffolding for future native-wide-shift instructions
        // (e.g. 65CE02's ASW/LSR). See [FRAG-MICROOP-PHASE-REWORK] Phase 5c.
        MicroOp op = isLeft
                ? new MicroOp.ShlWide(dstBinding, dstType.getByteWidth())
                : new MicroOp.ShrWide(dstBinding, dstType.getByteWidth(), dstType.isSigned());
        body = CpuTargetRegistry.of(targetCpu).lower(op).toAsmBody();
        return new AsmFragmentTemplate(sigName, body, targetCpu);
    }

    // =====================================================================
    // Phase 5d: Multi-byte Increment and Decrement
    // =====================================================================

    /**
     * Generate a multi-byte inc/dec fragment: {@code dst = _inc_dst} or {@code dst = _dec_dst}.
     * <p>
     * Delegates entirely to {@link AsmFragmentGeneratorMultiByteIncDec#generateSequence}.
     * <ul>
     *   <li>INCREMENT: {@code inc lo; bne !e+; inc mid; bne !e+; ...; inc hi; !e:}</li>
     *   <li>DECREMENT: check phase loâ†’hi with {@code lda/bne !N+}, then dec phase hiâ†’lo
     *       with reverse labels {@code !N:} â€” see the enum javadoc for full pattern.</li>
     * </ul>
     * Destination must be MEMORY or ZEROPAGE.  Operand must use the same slot as dst.
     */
    private static AsmFragmentTemplate generateMultiByteIncDecAssignment(
            AsmFragmentSignatureExpr.Variable dstVar,
            AsmFragmentSignatureExpr.Unary unaryExpr,
            String sigName, TargetCpu targetCpu) {

        OperatorUnary op = unaryExpr.getOperator();
        boolean isIncrement;
        if (op == Operators.INCREMENT) {
            isIncrement = true;
        } else if (op == Operators.DECREMENT) {
            isIncrement = false;
        } else {
            return null; // Only inc/dec handled here
        }

        String dstName = dstVar.getName();
        AsmFragmentGeneratorMultiByteType dstType = AsmFragmentGeneratorMultiByteType.fromVarName(dstName);
        if (dstType == null) return null;

        AsmFragmentGeneratorLocation dstLoc = AsmFragmentGeneratorLocation.fromSignatureVar(dstName);
        if (dstLoc == null) return null;
        if (dstLoc != AsmFragmentGeneratorLocation.MEMORY && dstLoc != AsmFragmentGeneratorLocation.ZEROPAGE) return null;

        // Operand must be a variable using the same slot as dst (in-place)
        if (!(unaryExpr.getOperand() instanceof AsmFragmentSignatureExpr.Variable)) return null;
        String operandName = ((AsmFragmentSignatureExpr.Variable) unaryExpr.getOperand()).getName();
        String dstBinding = extractBinding(dstName);
        if (!dstBinding.equals(extractBinding(operandName))) return null;

        AsmFragmentGeneratorMultiByteIncDec strategy = AsmFragmentGeneratorMultiByteIncDec.fromIsIncrement(isIncrement);
        String body;
        // Stage M2 Phase 5d: micro-op path.
        // IncWide/DecWide produce identical output on all three CPU targets at this phase.
        // See [FRAG-MICROOP-PHASE-REWORK] Phase 5d and [FRAG-MICROOP-CPU-OPTIMS-P5D].
        MicroOp wideOp = isIncrement
                ? new MicroOp.IncWide(dstBinding, dstType.getByteWidth())
                : new MicroOp.DecWide(dstBinding, dstType.getByteWidth());
        body = CpuTargetRegistry.of(targetCpu).lower(wideOp).toAsmBody();
        return new AsmFragmentTemplate(sigName, body, targetCpu);
    }

    // =====================================================================
    // Phase 6: Type Casts and Byte/Word Extraction
    // =====================================================================

    /**
     * Byte extraction from a multi-byte source: {@code vbuaa = _byte0_vwum1}, etc.
     * <p>
     * Operator â†’ byte offset: BYTE0â†’0, BYTE1â†’1, BYTE2â†’2, BYTE3â†’3.
     * Only REG_A destination is supported (the natural output of {@code lda}).
     */
    private static AsmFragmentTemplate generateByteExtractionFromMultiByte(
            AsmFragmentGeneratorLocation dstLoc,
            String dstBinding,
            OperatorUnary op,
            String srcName,
            String sigName,
            TargetCpu targetCpu) {

        int byteOffset = getByteExtractOffset(op);
        if (byteOffset < 0) return null;

        AsmFragmentGeneratorMultiByteType srcType = AsmFragmentGeneratorMultiByteType.fromVarName(srcName);
        if (srcType == null) return null;
        if (byteOffset >= srcType.getByteWidth()) return null; // offset out of range

        AsmFragmentGeneratorLocation srcLoc = AsmFragmentGeneratorLocation.fromSignatureVar(srcName);
        if (srcLoc != AsmFragmentGeneratorLocation.MEMORY && srcLoc != AsmFragmentGeneratorLocation.ZEROPAGE) return null;

        // Destination: REG_A â†’ lda, REG_X â†’ ldx, REG_Y â†’ ldy; memory/zp not handled here
        String ldMnemonic;
        if      (dstLoc == AsmFragmentGeneratorLocation.REG_A) ldMnemonic = "lda";
        else if (dstLoc == AsmFragmentGeneratorLocation.REG_X) ldMnemonic = "ldx";
        else if (dstLoc == AsmFragmentGeneratorLocation.REG_Y) ldMnemonic = "ldy";
        else return null;

        String srcBinding = extractBinding(srcName);
        return new AsmFragmentTemplate(sigName, ldMnemonic + " " + memRef(srcBinding, byteOffset), targetCpu);
    }

    /** Returns 0â€“3 for BYTE0â€“BYTE3, or -1 if the operator is not a byte-extraction. */
    private static int getByteExtractOffset(OperatorUnary op) {
        if (op == Operators.BYTE0) return 0;
        if (op == Operators.BYTE1) return 1;
        if (op == Operators.BYTE2) return 2;
        if (op == Operators.BYTE3) return 3;
        return -1;
    }

    /**
     * Multi-byte widening casts and word-extraction from dword.
     * <p>
     * Handled operators:
     * <ul>
     *   <li>{@code WORD0} / {@code WORD1}: extract the low/high word from a dword source
     *       (2-byte copy from offset 0 or 2). Destination must be word (2 bytes).</li>
     *   <li>{@code CAST_WORD} / {@code CAST_SWORD}: widen a byte or multi-byte source to
     *       a word destination (zero-extend or sign-extend).</li>
     *   <li>{@code CAST_DWORD} / {@code CAST_SDWORD}: widen a byte or multi-byte source
     *       to a dword destination.</li>
     * </ul>
     * Returns {@code null} for unhandled operators so the caller can fall through to the
     * byte-path.
     */
    private static AsmFragmentTemplate generateMultiByteWidenCast(
            AsmFragmentSignatureExpr.Variable dstVar,
            AsmFragmentSignatureExpr.Unary unaryExpr,
            String sigName,
            TargetCpu targetCpu) {

        String dstName = dstVar.getName();
        AsmFragmentGeneratorMultiByteType dstType = AsmFragmentGeneratorMultiByteType.fromVarName(dstName);
        if (dstType == null) return null;

        AsmFragmentGeneratorLocation dstLoc = AsmFragmentGeneratorLocation.fromSignatureVar(dstName);
        if (dstLoc != AsmFragmentGeneratorLocation.MEMORY && dstLoc != AsmFragmentGeneratorLocation.ZEROPAGE) return null;

        OperatorUnary op = unaryExpr.getOperator();
        AsmFragmentSignatureExpr operandExpr = unaryExpr.getOperand();
        if (!(operandExpr instanceof AsmFragmentSignatureExpr.Variable)) return null;
        String srcName = ((AsmFragmentSignatureExpr.Variable) operandExpr).getName();

        String dstBinding = extractBinding(dstName);
        int dstWidth = dstType.getByteWidth();

        // â”€â”€ WORD0 / WORD1: extract 2-byte word from dword â”€â”€
        if (op == Operators.WORD0 || op == Operators.WORD1) {
            if (dstWidth != 2) return null;
            AsmFragmentGeneratorMultiByteType srcType = AsmFragmentGeneratorMultiByteType.fromVarName(srcName);
            if (srcType == null || srcType.getByteWidth() < 4) return null;
            AsmFragmentGeneratorLocation srcLoc = AsmFragmentGeneratorLocation.fromSignatureVar(srcName);
            if (srcLoc != AsmFragmentGeneratorLocation.MEMORY && srcLoc != AsmFragmentGeneratorLocation.ZEROPAGE) return null;
            String srcBinding = extractBinding(srcName);
            int srcOffset = (op == Operators.WORD1) ? 2 : 0;
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < 2; i++) {
                if (i > 0) sb.append("\n");
                sb.append("lda ").append(memRef(srcBinding, srcOffset + i)).append("\n");
                sb.append("sta ").append(memRef(dstBinding, i));
            }
            return new AsmFragmentTemplate(sigName, sb.toString(), targetCpu);
        }

        // â”€â”€ Widening casts: CAST_WORD / CAST_SWORD / CAST_DWORD / CAST_SDWORD â”€â”€
        boolean isSigned = (op == Operators.CAST_SWORD || op == Operators.CAST_SDWORD);
        if (op != Operators.CAST_WORD && op != Operators.CAST_SWORD
                && op != Operators.CAST_DWORD && op != Operators.CAST_SDWORD) {
            return null; // Not a handled widening cast
        }

        StringBuilder sb = new StringBuilder();
        AsmFragmentGeneratorMultiByteType srcMultiType = AsmFragmentGeneratorMultiByteType.fromVarName(srcName);

        if (srcMultiType != null) {
            // â”€â”€ Source is multi-byte â”€â”€
            AsmFragmentGeneratorLocation srcLoc = AsmFragmentGeneratorLocation.fromSignatureVar(srcName);
            if (srcLoc != AsmFragmentGeneratorLocation.MEMORY && srcLoc != AsmFragmentGeneratorLocation.ZEROPAGE) return null;
            String srcBinding = extractBinding(srcName);
            int srcWidth = srcMultiType.getByteWidth();
            int copyWidth = Math.min(srcWidth, dstWidth);

            // Copy bytes
            for (int i = 0; i < copyWidth; i++) {
                if (i > 0) sb.append("\n");
                sb.append("lda ").append(memRef(srcBinding, i)).append("\n");
                sb.append("sta ").append(memRef(dstBinding, i));
            }
            // Extend remaining bytes
            if (dstWidth > srcWidth) {
                if (isSigned || srcMultiType.isSigned()) {
                    // A holds high byte of src; sign-extend
                    sb.append("\nora #$7f\nbmi !+\nlda #0\n!:");
                } else {
                    sb.append("\nlda #0");
                }
                for (int i = srcWidth; i < dstWidth; i++) {
                    sb.append("\nsta ").append(memRef(dstBinding, i));
                }
            }
        } else {
            // â”€â”€ Source is byte â”€â”€
            AsmFragmentGeneratorLocation srcLoc = AsmFragmentGeneratorLocation.fromSignatureVar(srcName);
            if (srcLoc == null) return null;
            if (srcLoc == AsmFragmentGeneratorLocation.REG_A) {
                sb.append("sta ").append(memRef(dstBinding, 0));
            } else if (srcLoc == AsmFragmentGeneratorLocation.MEMORY
                    || srcLoc == AsmFragmentGeneratorLocation.ZEROPAGE) {
                String srcBinding = extractBinding(srcName);
                sb.append("lda {").append(srcBinding).append("}\n");
                sb.append("sta ").append(memRef(dstBinding, 0));
            } else {
                return null;
            }
            // Sign or zero extend bytes 1..N-1
            if (isSigned) {
                sb.append("\nora #$7f\nbmi !+\nlda #0\n!:");
            } else {
                sb.append("\nlda #0");
            }
            for (int i = 1; i < dstWidth; i++) {
                sb.append("\nsta ").append(memRef(dstBinding, i));
            }
        }
        return new AsmFragmentTemplate(sigName, sb.toString(), targetCpu);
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
            AsmFragmentGeneratorLocation rightLoc, String rightBinding,
            String immediateValue,
            CpuTarget cpuTarget,
            TargetCpu targetCpu) {
        // For literal immediates and indexed/indirect locations the graph solver has no
        // corresponding ResourceNode â€” delegate directly to the micro-op sequence builder.
        if (immediateValue != null
                || rightLoc == AsmFragmentGeneratorLocation.IDX_CONST_X
                || rightLoc == AsmFragmentGeneratorLocation.IDX_CONST_Y
                || rightLoc == AsmFragmentGeneratorLocation.IDX_ZP_X
                || rightLoc == AsmFragmentGeneratorLocation.IDX_ZP_Y
                || rightLoc == AsmFragmentGeneratorLocation.DEREF_ZP
                || rightLoc == AsmFragmentGeneratorLocation.DEREF_MEM
                || rightLoc == AsmFragmentGeneratorLocation.DEREF_MEM_Y) {
            return generateByteAluBodyViaOps(aluOp, rightLoc, rightBinding, immediateValue, cpuTarget);
        }
        dk.camelot64.kickc.fragment.synthesis.graph.ResourceNode rightNode;
        switch (rightLoc) {
            case REG_A:    rightNode = dk.camelot64.kickc.fragment.synthesis.graph.ResourceNode.A; break;
            case REG_X:    rightNode = dk.camelot64.kickc.fragment.synthesis.graph.ResourceNode.X; break;
            case REG_Y:    rightNode = dk.camelot64.kickc.fragment.synthesis.graph.ResourceNode.Y; break;
            case MEMORY:
            case ZEROPAGE: rightNode = dk.camelot64.kickc.fragment.synthesis.graph.ResourceNode.M; break;
            case CONSTANT: rightNode = dk.camelot64.kickc.fragment.synthesis.graph.ResourceNode.C; break;
            default:       return null;
        }
        if ((rightNode == dk.camelot64.kickc.fragment.synthesis.graph.ResourceNode.M
                || rightNode == dk.camelot64.kickc.fragment.synthesis.graph.ResourceNode.C)
                && (rightBinding == null || rightBinding.isEmpty())) return null;
        dk.camelot64.kickc.fragment.synthesis.graph.AluOp graphAluOp;
        switch (aluOp) {
            case PLUS:  graphAluOp = dk.camelot64.kickc.fragment.synthesis.graph.AluOp.PLUS;  break;
            case MINUS: graphAluOp = dk.camelot64.kickc.fragment.synthesis.graph.AluOp.MINUS; break;
            case BAND:  graphAluOp = dk.camelot64.kickc.fragment.synthesis.graph.AluOp.AND;   break;
            case BOR:   graphAluOp = dk.camelot64.kickc.fragment.synthesis.graph.AluOp.OR;    break;
            case BXOR:  graphAluOp = dk.camelot64.kickc.fragment.synthesis.graph.AluOp.XOR;   break;
            default:    return null;
        }
        String rBinding = (rightNode == dk.camelot64.kickc.fragment.synthesis.graph.ResourceNode.M
                        || rightNode == dk.camelot64.kickc.fragment.synthesis.graph.ResourceNode.C)
                ? rightBinding : null;
        FragmentGoal goal = FragmentGoal.byteAlu(
                ResourceNode.A, null, graphAluOp,
                ResourceNode.A, null,
                rightNode, rBinding,
                ResourceSetFactory.from(targetCpu.getCpu65xx()), targetCpu.getCpu65xx());
        FragmentSolution solution = new FragmentAStarSolver().solve(goal);
        if (solution == null) return null;
        return cpuTarget.lowerAll(solution.sequence()).toAsmBody();
    }    // =====================================================================
    // Phase 2: Byte ALU Operations
    // =====================================================================

    /**
     * Generate a fragment for: dst = left OP right (byte-size ALU operation).
     * Handles vbuaa=vbuaa_plus_vbuc1, vbuaa=vbuaa_band_vbum1, etc.
     *
     * Handles all assignable byte destinations and left operands, not just REG_A.
     */
    private static AsmFragmentTemplate generateByteAluAssignment(
            AsmFragmentSignatureExpr.Variable dst,
            AsmFragmentSignatureExpr.Binary binaryExpr,
            String sigName, TargetCpu targetCpu) {

        // Check the operator is an ALU op we handle
        OperatorBinary operator = binaryExpr.getOperator();
        AsmFragmentGeneratorAluOp aluOp = AsmFragmentGeneratorAluOp.fromOperator(operator);
        if (aluOp == null) return null;

        AsmFragmentSignatureExpr leftExpr = binaryExpr.getLeft();
        AsmFragmentSignatureExpr rightExpr = binaryExpr.getRight();

        // Left operand: Variable, DerefSimple, or DerefIdx
        AsmFragmentGeneratorLocation leftLoc;
        String leftBinding;
        java.util.List<MicroOp> leftExtraPreamble = java.util.Collections.emptyList();
        if (leftExpr instanceof AsmFragmentSignatureExpr.Variable) {
            String leftName = ((AsmFragmentSignatureExpr.Variable) leftExpr).getName();
            if (!isByteVar(leftName)) return null;
            leftLoc = AsmFragmentGeneratorLocation.fromSignatureVar(leftName);
            leftBinding = extractBinding(leftName);
        } else if (leftExpr instanceof AsmFragmentSignatureExpr.DerefSimple
                || leftExpr instanceof AsmFragmentSignatureExpr.DerefIdx) {
            ResolvedOperand leftResolved = resolveOperand(leftExpr);
            if (leftResolved == null) return null;
            leftLoc = leftResolved.location;
            leftBinding = leftResolved.binding;
            leftExtraPreamble = leftResolved.preamble;
        } else {
            return null;
        }

        String dstName = dst.getName();

        // Dst must be byte-size
        if (!isByteVar(dstName)) return null;

        AsmFragmentGeneratorLocation dstLoc = AsmFragmentGeneratorLocation.fromSignatureVar(dstName);

        if (dstLoc == null || leftLoc == null) return null;

        // Cannot store to a constant; must be a simple assignable location
        if (dstLoc == AsmFragmentGeneratorLocation.CONSTANT) return null;
        if (!isByteAssignLocation(dstLoc)) return null;

        String dstBinding = extractBinding(dstName);
        CpuTarget cpuTarget = CpuTargetRegistry.of(targetCpu);

        // --- Special case: byte extraction from multi-byte memory variable ---
        // e.g. vbuaa=vbuaa_bor__byte1_vwum1 -> "ora {m1}+1" — only for A=A case
        if (dstLoc == AsmFragmentGeneratorLocation.REG_A
                && leftLoc == AsmFragmentGeneratorLocation.REG_A
                && rightExpr instanceof AsmFragmentSignatureExpr.Unary) {
            AsmFragmentSignatureExpr.Unary rightUnary = (AsmFragmentSignatureExpr.Unary) rightExpr;
            int byteOffset = getByteExtractOffset(rightUnary.getOperator());
            if (byteOffset >= 0
                    && rightUnary.getOperand() instanceof AsmFragmentSignatureExpr.Variable) {
                String innerName = ((AsmFragmentSignatureExpr.Variable) rightUnary.getOperand()).getName();
                AsmFragmentGeneratorLocation innerLoc = AsmFragmentGeneratorLocation.fromSignatureVar(innerName);
                if (innerLoc == AsmFragmentGeneratorLocation.MEMORY
                        || innerLoc == AsmFragmentGeneratorLocation.ZEROPAGE) {
                    String innerBinding = extractBinding(innerName);
                    String addrRef = memRef(innerBinding, byteOffset);
                    String carrySetup = aluOp.getCarrySetup();
                    String aluInstr = aluOp.getInstruction() + " " + addrRef;
                    String byteExtractBody = (carrySetup != null) ? carrySetup + "\n" + aluInstr : aluInstr;
                    return new AsmFragmentTemplate(sigName, byteExtractBody, targetCpu);
                }
            }
        }

        // Resolve the right operand to a location and binding
        ResolvedOperand rightOperand = resolveOperand(rightExpr);
        if (rightOperand == null) return null;

        // Right operand must be a supported ALU location
        if (!isAluOperandLocation(rightOperand.location)) return null;

        // leftIsA: true only if left is already in A with no extra preamble needed
        boolean leftIsA = (leftLoc == AsmFragmentGeneratorLocation.REG_A && leftExtraPreamble.isEmpty());
        boolean rightIsA = (rightOperand.location == AsmFragmentGeneratorLocation.REG_A);
        boolean dstIsA = (dstLoc == AsmFragmentGeneratorLocation.REG_A);

        // --- Handle A-conflict: left != A and right == A ---
        // Loading left into A would clobber the right operand (which lives in A).
        if (!leftIsA && rightIsA) {
            if (aluOp.isCommutative()) {
                // Swap: A already holds original right; treat leftLoc as new "right".
                String aluBody = generateByteAluBodyViaGraph(aluOp, leftLoc, leftBinding, null, cpuTarget, targetCpu);
                if (aluBody == null)
                    aluBody = generateByteAluBodyViaOps(aluOp, leftLoc, leftBinding, null, cpuTarget);
                if (aluBody == null) return null;
                // Prepend leftExtraPreamble before the ALU body
                if (!leftExtraPreamble.isEmpty()) {
                    String preStr = mopsToAsmString(new java.util.ArrayList<>(leftExtraPreamble), cpuTarget);
                    if (preStr != null && !preStr.isEmpty()) aluBody = preStr + "\n" + aluBody;
                }
                if (!dstIsA) {
                    String post = buildStoreFromAString(dstLoc, dstBinding, cpuTarget);
                    if (post == null) return null;
                    aluBody = aluBody + "\n" + post;
                }
                return new AsmFragmentTemplate(sigName, aluBody, targetCpu);
            } else {
                // Non-commutative (MINUS): sta $ff; [leftExtraPreamble]; load left; carry; alu $ff; [store dst]
                java.util.List<MicroOp> loadOps = buildLoadToAOps(leftLoc, leftBinding);
                if (loadOps == null) return null;
                StringBuilder sb = new StringBuilder("sta $ff");
                if (!leftExtraPreamble.isEmpty()) {
                    String pre = mopsToAsmString(new java.util.ArrayList<>(leftExtraPreamble), cpuTarget);
                    if (pre != null && !pre.isEmpty()) sb.append("\n").append(pre);
                }
                String loadStr = mopsToAsmString(loadOps, cpuTarget);
                if (loadStr != null && !loadStr.isEmpty()) sb.append("\n").append(loadStr);
                if (aluOp.getCarrySetup() != null) sb.append("\n").append(aluOp.getCarrySetup());
                sb.append("\n").append(aluOp.getInstruction()).append(" $ff");
                if (!dstIsA) {
                    String post = buildStoreFromAString(dstLoc, dstBinding, cpuTarget);
                    if (post == null) return null;
                    sb.append("\n").append(post);
                }
                return new AsmFragmentTemplate(sigName, sb.toString(), targetCpu);
            }
        }

        // --- Standard path: left is A, or right is not A (no conflict) ---

        // Preamble: load left into A if not already there (includes leftExtraPreamble)
        String leftPreamble = null;
        if (!leftIsA) {
            java.util.List<MicroOp> loadOps = buildLoadToAOps(leftLoc, leftBinding);
            if (loadOps == null) return null;
            java.util.List<MicroOp> allPreOps = new java.util.ArrayList<>(leftExtraPreamble);
            allPreOps.addAll(loadOps);
            leftPreamble = mopsToAsmString(allPreOps, cpuTarget);
        }

        // ALU body: A = A OP right
        String aluBody = generateByteAluBodyViaGraph(aluOp, rightOperand.location, rightOperand.binding,
                rightOperand.immediateValue, cpuTarget, targetCpu);
        if (aluBody == null) {
            aluBody = generateByteAluBodyViaOps(aluOp, rightOperand.location, rightOperand.binding,
                    rightOperand.immediateValue, cpuTarget);
        }
        if (aluBody == null) return null;

        // Prepend right-operand preamble if any (e.g. LDY {z} for pbuz1_derefidx_vbuz2 as right)
        if (!rightOperand.preamble.isEmpty()) {
            String preStr = mopsToAsmString(new java.util.ArrayList<>(rightOperand.preamble), cpuTarget);
            if (preStr != null && !preStr.isEmpty()) aluBody = preStr + "\n" + aluBody;
        }

        // Postamble: store A to dst if dst is not A
        String postAmble = null;
        if (!dstIsA) {
            postAmble = buildStoreFromAString(dstLoc, dstBinding, cpuTarget);
            if (postAmble == null) return null;
        }

        // Combine preamble + ALU body + postamble
        StringBuilder sb = new StringBuilder();
        if (leftPreamble != null && !leftPreamble.isEmpty()) sb.append(leftPreamble);
        if (sb.length() > 0 && aluBody.length() > 0) sb.append("\n");
        sb.append(aluBody);
        if (postAmble != null) sb.append("\n").append(postAmble);

        return new AsmFragmentTemplate(sigName, sb.toString(), targetCpu);
    }

    /**
     * A resolved operand: its location and binding placeholder.
     * <p>
     * {@link #preamble} holds a list of micro-ops that the caller must emit
     * <em>before</em> using the resolved {@code Addr} â€” empty for simple operands,
      * populated by Phase 20's recursive nested-pattern resolver (e.g. loading a
     * computed index into X before using an {@code AbsIdxX} addressing mode).
     */
    private static class ResolvedOperand {
        final AsmFragmentGeneratorLocation location;
        final String binding; // null for registers, e.g. "c1", "m1", "z1" for memory/const
        final String immediateValue; // non-null for literal numbers (e.g. "1", "2")
        final java.util.List<MicroOp> preamble; // Phase 20 hook; empty in Phase 7
        ResolvedOperand(AsmFragmentGeneratorLocation location, String binding) {
            this(location, binding, null, java.util.Collections.emptyList());
        }
        ResolvedOperand(AsmFragmentGeneratorLocation location, String binding, String immediateValue) {
            this(location, binding, immediateValue, java.util.Collections.emptyList());
        }
        ResolvedOperand(AsmFragmentGeneratorLocation location, String binding,
                        String immediateValue, java.util.List<MicroOp> preamble) {
            this.location = location;
            this.binding = binding;
            this.immediateValue = immediateValue;
            this.preamble = preamble;
        }
    }

    /**
     * Resolve an expression to a location + binding.
     * Handles Variable, DerefIdx, DerefSimple, and Number expressions.
     */
    private static ResolvedOperand resolveOperand(AsmFragmentSignatureExpr expr) {
        if (expr instanceof AsmFragmentSignatureExpr.Variable) {
            AsmFragmentSignatureExpr.Variable var = (AsmFragmentSignatureExpr.Variable) expr;
            AsmFragmentGeneratorLocation loc = AsmFragmentGeneratorLocation.fromSignatureVar(var.getName());
            if (loc == null) return null;
            String binding = extractBinding(var.getName());
            return new ResolvedOperand(loc, binding);
        }

        if (expr instanceof AsmFragmentSignatureExpr.DerefIdx) {
            // e.g. pbuc1_derefidx_vbuxx â†’ indexed access
            AsmFragmentSignatureExpr.DerefIdx derefIdx = (AsmFragmentSignatureExpr.DerefIdx) expr;
            AsmFragmentSignatureExpr pointer = derefIdx.getPointer();
            AsmFragmentSignatureExpr index = derefIdx.getIndex();
            // pointer must be a variable, index must be a variable
            if (!(pointer instanceof AsmFragmentSignatureExpr.Variable)) return null;
            if (!(index instanceof AsmFragmentSignatureExpr.Variable)) return null;
            String ptrName = ((AsmFragmentSignatureExpr.Variable) pointer).getName();
            String idxName = ((AsmFragmentSignatureExpr.Variable) index).getName();
            String ptrBinding = extractBinding(ptrName);
            AsmFragmentGeneratorLocation ptrLoc = AsmFragmentGeneratorLocation.fromSignatureVar(ptrName);
            AsmFragmentGeneratorLocation idxLoc = AsmFragmentGeneratorLocation.fromSignatureVar(idxName);
            if (ptrLoc == null || idxLoc == null) return null;
            // Determine the indexed location type
            if (ptrLoc == AsmFragmentGeneratorLocation.CONSTANT && idxLoc == AsmFragmentGeneratorLocation.REG_X) {
                return new ResolvedOperand(AsmFragmentGeneratorLocation.IDX_CONST_X, ptrBinding);
            }
            if (ptrLoc == AsmFragmentGeneratorLocation.CONSTANT && idxLoc == AsmFragmentGeneratorLocation.REG_Y) {
                return new ResolvedOperand(AsmFragmentGeneratorLocation.IDX_CONST_Y, ptrBinding);
            }
            if (ptrLoc == AsmFragmentGeneratorLocation.ZEROPAGE && idxLoc == AsmFragmentGeneratorLocation.REG_Y) {
                return new ResolvedOperand(AsmFragmentGeneratorLocation.IDX_ZP_Y, ptrBinding);
            }
            if (ptrLoc == AsmFragmentGeneratorLocation.ZEROPAGE && idxLoc == AsmFragmentGeneratorLocation.REG_X) {
                return new ResolvedOperand(AsmFragmentGeneratorLocation.IDX_ZP_X, ptrBinding);
            }
            if (ptrLoc == AsmFragmentGeneratorLocation.MEMORY && idxLoc == AsmFragmentGeneratorLocation.REG_Y) {
                return new ResolvedOperand(AsmFragmentGeneratorLocation.DEREF_MEM_Y, ptrBinding);
            }
            // Index by A: needs TAY preamble, then use IDX_CONST_Y / IDX_ZP_Y
            if (ptrLoc == AsmFragmentGeneratorLocation.CONSTANT && idxLoc == AsmFragmentGeneratorLocation.REG_A) {
                return new ResolvedOperand(AsmFragmentGeneratorLocation.IDX_CONST_Y, ptrBinding, null,
                        java.util.Arrays.asList(new MicroOp.Transfer(RegisterId.A, RegisterId.Y)));
            }
            if (ptrLoc == AsmFragmentGeneratorLocation.ZEROPAGE && idxLoc == AsmFragmentGeneratorLocation.REG_A) {
                return new ResolvedOperand(AsmFragmentGeneratorLocation.IDX_ZP_Y, ptrBinding, null,
                        java.util.Arrays.asList(new MicroOp.Transfer(RegisterId.A, RegisterId.Y)));
            }
            // Index by ZP/MEM/CONST: needs LDY preamble
            if (ptrLoc == AsmFragmentGeneratorLocation.CONSTANT
                    && (idxLoc == AsmFragmentGeneratorLocation.ZEROPAGE
                     || idxLoc == AsmFragmentGeneratorLocation.MEMORY
                     || idxLoc == AsmFragmentGeneratorLocation.CONSTANT)) {
                String idxBinding = extractBinding(idxName);
                MicroOp preOp = buildLoadYFromLoc(idxLoc, idxBinding);
                if (preOp == null) return null;
                return new ResolvedOperand(AsmFragmentGeneratorLocation.IDX_CONST_Y, ptrBinding, null,
                        java.util.Arrays.asList(preOp));
            }
            if (ptrLoc == AsmFragmentGeneratorLocation.ZEROPAGE
                    && (idxLoc == AsmFragmentGeneratorLocation.ZEROPAGE
                     || idxLoc == AsmFragmentGeneratorLocation.MEMORY
                     || idxLoc == AsmFragmentGeneratorLocation.CONSTANT)) {
                String idxBinding = extractBinding(idxName);
                MicroOp preOp = buildLoadYFromLoc(idxLoc, idxBinding);
                if (preOp == null) return null;
                return new ResolvedOperand(AsmFragmentGeneratorLocation.IDX_ZP_Y, ptrBinding, null,
                        java.util.Arrays.asList(preOp));
            }
            return null;
        }

        if (expr instanceof AsmFragmentSignatureExpr.DerefSimple) {
            // e.g. _deref_pbuz1 â†’ indirect via ZP pointer
            AsmFragmentSignatureExpr.DerefSimple deref = (AsmFragmentSignatureExpr.DerefSimple) expr;
            AsmFragmentSignatureExpr pointer = deref.getPointer();
            if (!(pointer instanceof AsmFragmentSignatureExpr.Variable)) return null;
            String ptrName = ((AsmFragmentSignatureExpr.Variable) pointer).getName();
            String ptrBinding = extractBinding(ptrName);
            AsmFragmentGeneratorLocation ptrLoc = AsmFragmentGeneratorLocation.fromSignatureVar(ptrName);
            if (ptrLoc == null) return null;
            if (ptrLoc == AsmFragmentGeneratorLocation.ZEROPAGE) {
                return new ResolvedOperand(AsmFragmentGeneratorLocation.DEREF_ZP, ptrBinding);
            }
            if (ptrLoc == AsmFragmentGeneratorLocation.MEMORY) {
                return new ResolvedOperand(AsmFragmentGeneratorLocation.DEREF_MEM, ptrBinding);
            }
            if (ptrLoc == AsmFragmentGeneratorLocation.CONSTANT) {
                // _deref_pbuc1 → absolute load/store: lda {c1} / sta {c1}
                return new ResolvedOperand(AsmFragmentGeneratorLocation.MEMORY, ptrBinding);
            }
            return null;
        }

        if (expr instanceof AsmFragmentSignatureExpr.Number) {
            // Small constant number (0, 1, 2, ...)
            AsmFragmentSignatureExpr.Number num = (AsmFragmentSignatureExpr.Number) expr;
            return new ResolvedOperand(AsmFragmentGeneratorLocation.CONSTANT, null, num.getName());
        }

        return null;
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

    /**
     * Generate the ASM body for a byte ALU operation via the micro-op IR.
     * <p>
     * All three CPUs ({@code mos6502}, {@code mos6502x}, {@code wdc65c02}) produce
     * identical output for byte ALU in Stage M2 â€” no CPU-specific peepholes are
     * applied at this phase.  The method exists so the byte ALU path is wired through
     * the micro-op IR scaffold, enabling future peepholes without changing callers.
     *
     * @param aluOp          the ALU operation
     * @param rightLoc       right-operand location
     * @param rightBinding   right-operand binding name (e.g. {@code "c1"}, {@code "m1"}),
     *                       {@code null} for registers
     * @param immediateValue for literal-number right operands (e.g. {@code "1"}, {@code "2"}),
     *                       the raw decimal string; {@code null} otherwise
     * @param cpuTarget      CPU target for lowering
     * @return the ASM body string, or {@code null} if unsupported
     */
    static String generateByteAluBodyViaOps(
            AsmFragmentGeneratorAluOp aluOp,
            AsmFragmentGeneratorLocation rightLoc, String rightBinding,
            String immediateValue,
            CpuTarget cpuTarget) {
        MicroOpSequence seq = buildByteAluSequence(aluOp, rightLoc, rightBinding, immediateValue);
        if (seq == null) return null;
        return cpuTarget.lowerAll(seq).toAsmBody();
    }

    /**
     * Build a {@link MicroOpSequence} for a byte ALU operation: {@code A â† A op right}.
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
    static MicroOpSequence buildByteAluSequence(
            AsmFragmentGeneratorAluOp aluOp,
            AsmFragmentGeneratorLocation rightLoc, String rightBinding,
            String immediateValue) {

        // --- Self-operation: A OP A ---
        if (rightLoc == AsmFragmentGeneratorLocation.REG_A) {
            switch (aluOp) {
                case PLUS:  return MicroOpSequence.of(new MicroOp.Asl(Addr.acc()));
                case MINUS: return MicroOpSequence.of(new MicroOp.LoadImm(RegisterId.A, "#0"));
                case BAND:  return MicroOpSequence.builder().build();  // A & A == A  (no-op)
                case BOR:   return MicroOpSequence.builder().build();  // A | A == A  (no-op)
                case BXOR:  return MicroOpSequence.of(new MicroOp.LoadImm(RegisterId.A, "#0"));
                default:    return null;
            }
        }

        // --- Literal number immediate (e.g. _plus_1, _minus_2) ---
        if (immediateValue != null && rightLoc == AsmFragmentGeneratorLocation.CONSTANT) {
            MicroOpSequence.Builder b = MicroOpSequence.builder();
            if (aluOp.getCarrySetup() != null) b.add(aluCarrySetupOp(aluOp));
            b.add(aluDataOp(aluOp, Addr.imm("#" + immediateValue)));
            return b.build();
        }

        // --- X / Y register operands: temp $ff ---
        // There is no Addr type for the literal $ff zero-page scratch address,
        // so we fall back to RawAsm for the entire instruction triplet.
        if (rightLoc == AsmFragmentGeneratorLocation.REG_X
                || rightLoc == AsmFragmentGeneratorLocation.REG_Y) {
            String tempStore  = (rightLoc == AsmFragmentGeneratorLocation.REG_X) ? "stx $ff" : "sty $ff";
            String carryInstr = aluOp.getCarrySetup();
            String aluInstr   = aluOp.getInstruction() + " $ff";
            StringBuilder sb  = new StringBuilder(tempStore);
            if (carryInstr != null) sb.append("\n").append(carryInstr);
            sb.append("\n").append(aluInstr);
            return MicroOpSequence.of(new MicroOp.RawAsm(sb.toString()));
        }

        // --- Indexed / indirect right-operand locations ---
        // All preamble ops must come BEFORE carry setup, so we collect them first.
        if (isIndexedDerefLocation(rightLoc)) {
            MicroOpSequence.Builder pb = MicroOpSequence.builder();
            Addr addr;
            if (rightLoc == AsmFragmentGeneratorLocation.IDX_ZP_X) {
                // (zp,x) unsupported on 6502 for ADC/SBC/AND/ORA/EOR â€” use stx $ff; ldy $ff; op (zp),y
                pb.add(new MicroOp.RawAsm("stx $ff"));
                pb.add(new MicroOp.RawAsm("ldy $ff"));
                addr = new Addr.ZpIndY(rightBinding);
            } else {
                // buildIndexedRightPreamble handles IDX_CONST_X/Y, IDX_ZP_Y, DEREF_ZP,
                // DEREF_MEM, DEREF_MEM_Y â€” emitting the correct preamble into pb.
                addr = buildIndexedRightPreamble(new ResolvedOperand(rightLoc, rightBinding), pb);
            }
            if (addr == null) return null;
            if (aluOp.getCarrySetup() != null) pb.add(aluCarrySetupOp(aluOp));
            pb.add(aluDataOp(aluOp, addr));
            return pb.build();
        }

        Addr addr = buildAluOperandAddr(rightLoc, rightBinding);
        if (addr == null) return null;

        MicroOpSequence.Builder b = MicroOpSequence.builder();
        if (aluOp.getCarrySetup() != null) b.add(aluCarrySetupOp(aluOp));
        b.add(aluDataOp(aluOp, addr));
        return b.build();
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
    // Phase 4: Byte Shifts, Inc/Dec, Unary Operations
    // =====================================================================

    /**
     * Generate a fragment for: dst = unaryOP(src) (byte-size).
     * Handles _inc_, _dec_, _bnot_, _neg_.
     */
    private static AsmFragmentTemplate generateByteUnaryAssignment(
            AsmFragmentSignatureExpr.Variable dst,
            AsmFragmentSignatureExpr.Unary unaryExpr,
            String sigName, TargetCpu targetCpu) {

        OperatorUnary operator = unaryExpr.getOperator();
        AsmFragmentSignatureExpr operandExpr = unaryExpr.getOperand();

        // Strip transparent same-width byte casts from the operand.
        if (operandExpr instanceof AsmFragmentSignatureExpr.Unary) {
            AsmFragmentSignatureExpr.Unary innerUnary = (AsmFragmentSignatureExpr.Unary) operandExpr;
            OperatorUnary innerOp = innerUnary.getOperator();
            if ((innerOp == Operators.CAST_BYTE || innerOp == Operators.CAST_SBYTE)
                    && innerUnary.getOperand() instanceof AsmFragmentSignatureExpr.Variable) {
                String innerName = ((AsmFragmentSignatureExpr.Variable) innerUnary.getOperand()).getName();
                if (isByteVar(innerName)) {
                    operandExpr = innerUnary.getOperand();
                }
            }
        }

        String dstName = dst.getName();
        if (!isByteVar(dstName)) return null;
        AsmFragmentGeneratorLocation dstLoc = AsmFragmentGeneratorLocation.fromSignatureVar(dstName);
        String dstBinding = extractBinding(dstName);
        if (dstLoc == null) return null;
        CpuTarget cpuTarget = CpuTargetRegistry.of(targetCpu);

        // If operand is not a simple variable (Phase-7 DerefIdx/DerefSimple),
        // compute the unary result in A via the general path, then store to dst.
        if (!(operandExpr instanceof AsmFragmentSignatureExpr.Variable)) {
            String unaryBody = computeUnaryExprInA(unaryExpr, cpuTarget, targetCpu);
            if (unaryBody == null) return null;
            String trimmedUnary = unaryBody.trim();
            if (dstLoc == AsmFragmentGeneratorLocation.REG_A) {
                return new AsmFragmentTemplate(sigName, trimmedUnary, targetCpu);
            }
            String storeStr = buildStoreFromAString(dstLoc, dstBinding, cpuTarget);
            if (storeStr == null) return null;
            String body2 = trimmedUnary.isEmpty() ? storeStr : trimmedUnary + "\n" + storeStr;
            return new AsmFragmentTemplate(sigName, body2, targetCpu);
        }

        String operandName = ((AsmFragmentSignatureExpr.Variable) operandExpr).getName();
        AsmFragmentGeneratorLocation operandLoc = AsmFragmentGeneratorLocation.fromSignatureVar(operandName);
        String operandBinding = extractBinding(operandName);

        if (!isByteVar(operandName)) {
            // Phase 6: Byte extraction from multi-byte (BYTE0-BYTE3)
            return generateByteExtractionFromMultiByte(dstLoc, dstBinding, operator, operandName, sigName, targetCpu);
        }

        if (operandLoc == null) return null;

        String body = null;

        if (operator == Operators.INCREMENT) {
            body = generateByteIncDecBodyViaOps(dstLoc, dstBinding, operandLoc, operandBinding,
                    true, cpuTarget);
        } else if (operator == Operators.DECREMENT) {
            body = generateByteIncDecBodyViaOps(dstLoc, dstBinding, operandLoc, operandBinding,
                    false, cpuTarget);
        } else if (operator == Operators.BOOL_NOT) {
            body = generateByteBnot(dstLoc, dstBinding, operandLoc, operandBinding, cpuTarget);
        } else if (operator == Operators.NEG) {
            body = generateByteNeg(dstLoc, dstBinding, operandLoc, operandBinding, cpuTarget);
        } else if (operator == Operators.POS
                || operator == Operators.CAST_BYTE || operator == Operators.CAST_SBYTE) {
            // Identity / transparent cast: copy operand to dst
            body = generateByteAssignBodyViaGraph(dstLoc, dstBinding, operandLoc, operandBinding,
                    targetCpu, cpuTarget);
        }

        if (body == null) return null;
        return new AsmFragmentTemplate(sigName, body, targetCpu);
    }

    // =====================================================================
    // Phase 4: Byte Inc/Dec â€” Micro-Op-based path (Stage M2)
    // =====================================================================

    /**
     * Generate the ASM body for a byte increment or decrement via the micro-op IR.
     * <p>
     * <b>Stage M2 scope:</b> the only CPU-specific transformation at this phase is that
     * {@code wdc65c02} emits {@code inc} / {@code dec} (1 byte each) for the
     * self-inc/dec on the accumulator, instead of {@code clc; adc #1} / {@code sec; sbc #1}
     * (4 bytes each on 6502).
     * All other patterns are generated by the legacy string helper and are identical across
     * all three CPU targets.
     * <p>
     * See [FRAG-MICROOP-PHASE-REWORK] Phase 4 and [FRAG-MICROOP-CPU-OPTIMS-P4].
     *
     * @param dstLoc      destination location
     * @param dstBinding  destination binding slot
     * @param operandLoc  source/operand location
     * @param operandBinding operand binding slot
     * @param isIncrement {@code true} for increment, {@code false} for decrement
     * @param cpuTarget   the CPU target for lowering
     * @return the ASM body string, or {@code null} if unsupported
     */
    static String generateByteIncDecBodyViaOps(
            AsmFragmentGeneratorLocation dstLoc, String dstBinding,
            AsmFragmentGeneratorLocation operandLoc, String operandBinding,
            boolean isIncrement,
            CpuTarget cpuTarget) {

        // Self inc/dec on accumulator: emit via micro-op IR so wdc65c02 can emit "inc"/"dec"
        // instead of the 6502 "clc; adc #1" / "sec; sbc #1".
        if (dstLoc == AsmFragmentGeneratorLocation.REG_A
                && operandLoc == AsmFragmentGeneratorLocation.REG_A) {
            MicroOp op = isIncrement
                    ? new MicroOp.Inc(Addr.acc())
                    : new MicroOp.Dec(Addr.acc());
            return cpuTarget.lower(op).toAsmBody();
        }

        // All other patterns: delegate to the legacy string generator.
        return generateByteIncDec(dstLoc, dstBinding, operandLoc, operandBinding, isIncrement);
    }

    /**
     * Generate byte increment or decrement.
     * <p>
     * Self: vbuxx=_inc_vbuxx â†’ inx, vbuyy=_dec_vbuyy â†’ dey, vbum1=_inc_vbum1 â†’ inc {m1}
     * Cross: vbum1=_inc_vbuxx â†’ stx {m1}; inc {m1}
     */
    private static String generateByteIncDec(
            AsmFragmentGeneratorLocation dstLoc, String dstBinding,
            AsmFragmentGeneratorLocation operandLoc, String operandBinding,
            boolean isIncrement) {

        String incInstr = isIncrement ? "inc" : "dec";

        // Self inc/dec: dst == operand
        if (dstLoc == operandLoc && java.util.Objects.equals(dstBinding, operandBinding)) {
            if (dstLoc == AsmFragmentGeneratorLocation.REG_X) return isIncrement ? "inx" : "dex";
            if (dstLoc == AsmFragmentGeneratorLocation.REG_Y) return isIncrement ? "iny" : "dey";
            if (dstLoc == AsmFragmentGeneratorLocation.MEMORY || dstLoc == AsmFragmentGeneratorLocation.ZEROPAGE) {
                return incInstr + " {" + dstBinding + "}";
            }
            if (dstLoc == AsmFragmentGeneratorLocation.REG_A) {
                if (isIncrement) return "clc\nadc #1";
                else return "sec\nsbc #1";
            }
        }

        // Cross-location: vbum1=_inc_vbuxx â†’ store operand to dst, then inc/dec in place
        if (dstLoc == AsmFragmentGeneratorLocation.MEMORY || dstLoc == AsmFragmentGeneratorLocation.ZEROPAGE) {
            String storePrefix = null;
            if (operandLoc == AsmFragmentGeneratorLocation.REG_X) {
                storePrefix = "stx {" + dstBinding + "}";
            } else if (operandLoc == AsmFragmentGeneratorLocation.REG_Y) {
                storePrefix = "sty {" + dstBinding + "}";
            } else if (operandLoc == AsmFragmentGeneratorLocation.REG_A) {
                storePrefix = "sta {" + dstBinding + "}";
            }
            if (storePrefix != null) {
                return storePrefix + "\n" + incInstr + " {" + dstBinding + "}";
            }
        }

        return null;
    }

    /**
     * Format the storeFromA template string for use in string-based generators.
     */
    private static String formatStoreFromA(AsmFragmentGeneratorLocation loc, String binding) {
        String tmpl = loc.getStoreFromA();
        if (tmpl == null) return null;
        return tmpl.replace("{v}", "{" + binding + "}");
    }
    /**
     * Generate byte bitwise NOT: dst = ~operand.
     * General: load operand to A (if needed), eor #$ff, store to dst (if needed).
     */
    private static String generateByteBnot(
            AsmFragmentGeneratorLocation dstLoc, String dstBinding,
            AsmFragmentGeneratorLocation operandLoc, String operandBinding,
            CpuTarget cpuTarget) {
        java.util.List<String> lines = new java.util.ArrayList<>();
        if (operandLoc != AsmFragmentGeneratorLocation.REG_A) {
            String loadStr = operandLoc.formatLoadToA(operandBinding);
            if (loadStr == null) return null;
            lines.add(loadStr);
        }
        lines.add("eor #$ff");
        if (dstLoc != AsmFragmentGeneratorLocation.REG_A) {
            if (dstLoc == AsmFragmentGeneratorLocation.REG_X) { lines.add("tax"); }
            else if (dstLoc == AsmFragmentGeneratorLocation.REG_Y) { lines.add("tay"); }
            else {
                String storeStr = formatStoreFromA(dstLoc, dstBinding);
                if (storeStr == null) return null;
                lines.add(storeStr);
            }
        }
        return String.join("\n", lines);
    }

    /**
     * Generate byte negate (two's complement): dst = -operand.
     * General: load operand to A (if not already), eor #$ff; clc; adc #$01, store to dst.
     */
    private static String generateByteNeg(
            AsmFragmentGeneratorLocation dstLoc, String dstBinding,
            AsmFragmentGeneratorLocation operandLoc, String operandBinding,
            CpuTarget cpuTarget) {
        // Special-case compact forms for A<->X/Y
        if (dstLoc == AsmFragmentGeneratorLocation.REG_X && operandLoc == AsmFragmentGeneratorLocation.REG_A)
            return "eor #$ff\nclc\nadc #$01\ntax";
        if (dstLoc == AsmFragmentGeneratorLocation.REG_Y && operandLoc == AsmFragmentGeneratorLocation.REG_A)
            return "eor #$ff\nclc\nadc #$01\ntay";
        java.util.List<String> lines = new java.util.ArrayList<>();
        if (operandLoc != AsmFragmentGeneratorLocation.REG_A) {
            String loadStr = operandLoc.formatLoadToA(operandBinding);
            if (loadStr == null) return null;
            lines.add(loadStr);
        }
        lines.add("eor #$ff");
        lines.add("clc");
        lines.add("adc #$01");
        if (dstLoc != AsmFragmentGeneratorLocation.REG_A) {
            if (dstLoc == AsmFragmentGeneratorLocation.REG_X) { lines.add("tax"); }
            else if (dstLoc == AsmFragmentGeneratorLocation.REG_Y) { lines.add("tay"); }
            else {
                String storeStr = formatStoreFromA(dstLoc, dstBinding);
                if (storeStr == null) return null;
                lines.add(storeStr);
            }
        }
        return String.join("\n", lines);
    }

    /**
     * Generate a fragment for: dst = left SHIFT right (byte-size shifts).
     */
    private static AsmFragmentTemplate generateByteShiftAssignment(
            AsmFragmentSignatureExpr.Variable dst,
            AsmFragmentSignatureExpr.Binary binaryExpr,
            String sigName, TargetCpu targetCpu) {

        OperatorBinary operator = binaryExpr.getOperator();
        boolean isLeft = (operator == Operators.SHIFT_LEFT);

        AsmFragmentSignatureExpr leftExpr = binaryExpr.getLeft();
        AsmFragmentSignatureExpr rightExpr = binaryExpr.getRight();

        // Phase 4 extension: handle DerefIdx / DerefSimple as the shift source.
        // Pattern: vbuaa = <indexed-byte-source> SHIFT N
        // E.g. vbuaa=pbuz1_derefidx_vbuyy_rol_3 â†’ lda ({z1}),y; asl; asl; asl
        if (!(leftExpr instanceof AsmFragmentSignatureExpr.Variable)) {
            String dstName2 = dst.getName();
            if (!isByteVar(dstName2)) return null;
            AsmFragmentGeneratorLocation dstLoc2 = AsmFragmentGeneratorLocation.fromSignatureVar(dstName2);
            // Only support dst=REG_A (shift always ends in accumulator)
            if (dstLoc2 != AsmFragmentGeneratorLocation.REG_A) return null;
            // Only constant shift count supported here
            if (!(rightExpr instanceof AsmFragmentSignatureExpr.Number)) return null;
            // Only handle DerefIdx with a BYTE pointer (pb prefix). Word pointers (pw) need
            // a 16-bit rotation sequence beyond the scope of this path.
            if (leftExpr instanceof AsmFragmentSignatureExpr.DerefIdx) {
                AsmFragmentSignatureExpr ptrExpr = ((AsmFragmentSignatureExpr.DerefIdx) leftExpr).getPointer();
                if (!(ptrExpr instanceof AsmFragmentSignatureExpr.Variable)) return null;
                String ptrVarName = ((AsmFragmentSignatureExpr.Variable) ptrExpr).getName();
                // Must be a byte pointer (starts with "pb"), not word/tword/etc.
                if (!ptrVarName.startsWith("pb")) return null;
            }
            ResolvedOperand srcOp = resolveOperand(leftExpr);
            if (srcOp == null || srcOp.location.getLoadToA() == null) return null;
            String loadStr = srcOp.location.formatLoadToA(srcOp.binding);
            if (loadStr == null) return null;
            String numStr2 = ((AsmFragmentSignatureExpr.Number) rightExpr).getName();
            int shiftCount2;
            try { shiftCount2 = Integer.parseInt(numStr2); } catch (NumberFormatException e) { return null; }
            boolean isLeftShift2 = (operator == Operators.SHIFT_LEFT);
            if (shiftCount2 == 0) return new AsmFragmentTemplate(sigName, loadStr, targetCpu);
            // Use naive (non-optimized) shifts: after an indexed load, carry state is unknown,
            // so the optimized reverse-rotate-then-mask trick cannot be applied safely.
            String shiftBody2 = generateNaiveAccumulatorShift(isLeftShift2, shiftCount2);
            if (shiftBody2 == null) return null;
            return new AsmFragmentTemplate(sigName, loadStr + "\n" + shiftBody2, targetCpu);
        }

        // Left operand (the value being shifted) must be a variable
        String dstName = dst.getName();
        String leftName = ((AsmFragmentSignatureExpr.Variable) leftExpr).getName();

        if (!isByteVar(dstName) || !isByteVar(leftName)) return null;

        AsmFragmentGeneratorLocation dstLoc = AsmFragmentGeneratorLocation.fromSignatureVar(dstName);
        AsmFragmentGeneratorLocation leftLoc = AsmFragmentGeneratorLocation.fromSignatureVar(leftName);
        if (dstLoc == null || leftLoc == null) return null;

        boolean isSigned = leftName.startsWith("vbs");
        boolean isSignedRightShift = isSigned && !isLeft;

        // Right operand: constant (Number) or variable shift count
        if (rightExpr instanceof AsmFragmentSignatureExpr.Number) {
            String numStr = ((AsmFragmentSignatureExpr.Number) rightExpr).getName();
            int shiftCount;
            try {
                shiftCount = Integer.parseInt(numStr);
            } catch (NumberFormatException e) {
                return null;
            }
            String body = generateByteConstantShift(dstLoc, dstName, leftLoc, leftName, isLeft, isSignedRightShift, shiftCount);
            if (body == null) return null;
            return new AsmFragmentTemplate(sigName, body, targetCpu);
        }

        if (rightExpr instanceof AsmFragmentSignatureExpr.Variable) {
            String rightName = ((AsmFragmentSignatureExpr.Variable) rightExpr).getName();
            AsmFragmentGeneratorLocation rightLoc = AsmFragmentGeneratorLocation.fromSignatureVar(rightName);
            if (rightLoc == null) return null;
            String body = generateByteVariableShift(dstLoc, leftLoc, leftName, rightLoc, isLeft, isSignedRightShift);
            if (body == null) return null;
            return new AsmFragmentTemplate(sigName, body, targetCpu);
        }

        return null;
    }

    /**
     * Generate byte shift by a constant amount.
     */
    private static String generateByteConstantShift(
            AsmFragmentGeneratorLocation dstLoc, String dstBinding,
            AsmFragmentGeneratorLocation leftLoc, String leftName,
            boolean isLeft, boolean isSignedRightShift, int shiftCount) {

        if (shiftCount == 0) {
            if (dstLoc == leftLoc) return "";
            return null;
        }

        // Shift by 8+: always 0 for byte values
        if (shiftCount >= 8) {
            if (dstLoc == AsmFragmentGeneratorLocation.REG_A && leftLoc == dstLoc) {
                return "lda #0";
            }
            if (dstLoc == AsmFragmentGeneratorLocation.MEMORY || dstLoc == AsmFragmentGeneratorLocation.ZEROPAGE) {
                return "lda #0\nsta {" + dstBinding + "}";
            }
            return null;
        }

        // dst == left == A: shift in accumulator
        if (dstLoc == AsmFragmentGeneratorLocation.REG_A && leftLoc == AsmFragmentGeneratorLocation.REG_A) {
            return generateAccumulatorShift(isLeft, isSignedRightShift, shiftCount);
        }

        // dst == left == memory: shift in place (only count 1)
        if ((dstLoc == AsmFragmentGeneratorLocation.MEMORY || dstLoc == AsmFragmentGeneratorLocation.ZEROPAGE)
                && dstLoc == leftLoc && java.util.Objects.equals(dstBinding, extractBinding(leftName))) {
            if (shiftCount == 1 && !isSignedRightShift) {
                return (isLeft ? "asl" : "lsr") + " {" + dstBinding + "}";
            }
            return null;
        }

        return null;
    }

    /**
     * Generate repeated shift instructions for value in A â€” naive version (no carry-trick optimization).
     * Used when the value was just loaded from memory and the carry state is unknown.
     * Produces {@code count} repetitions of {@code asl} (left) or {@code lsr} (right).
     *
     * @param isLeft     true for left shift (asl), false for right shift (lsr)
     * @param count      number of shift steps (1â€“7)
     * @return the ASM body, or {@code null} if count is out of range
     */
    private static String generateNaiveAccumulatorShift(boolean isLeft, int count) {
        if (count <= 0 || count >= 8) return null;
        String instr = isLeft ? "asl" : "lsr";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < count; i++) {
            if (i > 0) sb.append("\n");
            sb.append(instr);
        }
        return sb.toString();
    }

    /**
     * Generate repeated shift instructions for value in A.
     * For count 6: optimized reverse-shift pattern.
     * For signed right: cmp #$80; ror repeated N times.
     */
    private static String generateAccumulatorShift(boolean isLeft, boolean isSignedRightShift, int count) {
        if (isSignedRightShift) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < count; i++) {
                if (i > 0) sb.append("\n");
                sb.append("cmp #$80\nror");
            }
            return sb.toString();
        }

        String instr = isLeft ? "asl" : "lsr";

        // Shift-by-5: optimized reverse pattern (fewer cycles: 8 vs 10, one more byte: 6 vs 5)
        // See [FRAG-FURTHER] item A: shift-by-5 reverse trick
        if (count == 5) {
            String reverseInstr = isLeft ? "ror" : "rol";
            String mask = isLeft ? "#$e0" : "#$07";
            return reverseInstr + "\n" + reverseInstr + "\n" + reverseInstr + "\nand " + mask;
        }

        // Shift-by-6: optimized reverse pattern
        if (count == 6) {
            String reverseInstr = isLeft ? "ror" : "rol";
            String mask = isLeft ? "#$c0" : "#$03";
            return reverseInstr + "\n" + reverseInstr + "\n" + reverseInstr + "\nand " + mask;
        }

        // Shift-by-7: optimized reverse pattern
        // Right-7: rol; rol; and #$01 (5 bytes, 6 cycles vs 7 bytes, 14 cycles)
        // Left-7:  ror; ror; and #$80 (5 bytes, 6 cycles vs 7 bytes, 14 cycles)
        // See [FRAG-FURTHER] item B: shift-left-7 reverse trick
        if (count == 7) {
            String reverseInstr = isLeft ? "ror" : "rol";
            String mask = isLeft ? "#$80" : "#$01";
            return reverseInstr + "\n" + reverseInstr + "\nand " + mask;
        }

        // Default: repeat the shift instruction N times
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < count; i++) {
            if (i > 0) sb.append("\n");
            sb.append(instr);
        }
        return sb.toString();
    }

    /**
     * Generate byte shift by a variable amount in X or Y.
     * <p>
     * Unsigned: cpx #0; beq !e+; !:; asl; dex; bne !-; !e:
     * Signed right: cpx #0; beq !e+; !l:; cmp #$80; ror; dex; bne !l-; !e:
     * Transfer from same register: txa/tya; cpx/cpy #0; beq !e+; loop
     * Const left with count in register: lda #{c1}; loop
     */
    private static String generateByteVariableShift(
            AsmFragmentGeneratorLocation dstLoc,
            AsmFragmentGeneratorLocation leftLoc, String leftName,
            AsmFragmentGeneratorLocation shiftCountLoc,
            boolean isLeft, boolean isSignedRightShift) {

        // Destination must be A for variable shifts
        if (dstLoc != AsmFragmentGeneratorLocation.REG_A) return null;

        // Shift count in A with constant left: vbuaa=vbuc1_rol_vbuaa â†’ tax; lda #{c1}; loop with X
        if (shiftCountLoc == AsmFragmentGeneratorLocation.REG_A && leftLoc == AsmFragmentGeneratorLocation.CONSTANT) {
            String leftBinding = extractBinding(leftName);
            String shiftInstr;
            String loopLabel, loopBackRef;
            if (isSignedRightShift) {
                shiftInstr = "cmp #$80\nror";
                loopLabel = "!l:";
                loopBackRef = "!l-";
            } else {
                shiftInstr = isLeft ? "asl" : "lsr";
                loopLabel = "!:";
                loopBackRef = "!-";
            }
            return "tax\nlda #{" + leftBinding + "}\ncpx #0\nbeq !e+\n" + loopLabel + "\n" + shiftInstr + "\ndex\nbne " + loopBackRef + "\n!e:";
        }

        // Shift count must be in X or Y
        if (shiftCountLoc != AsmFragmentGeneratorLocation.REG_X
                && shiftCountLoc != AsmFragmentGeneratorLocation.REG_Y) return null;

        String countCheck, countDec;
        if (shiftCountLoc == AsmFragmentGeneratorLocation.REG_X) {
            countCheck = "cpx #0\nbeq !e+";
            countDec = "dex";
        } else {
            countCheck = "cpy #0\nbeq !e+";
            countDec = "dey";
        }

        String shiftInstr;
        String loopLabel, loopBackRef;
        if (isSignedRightShift) {
            shiftInstr = "cmp #$80\nror";
            loopLabel = "!l:";
            loopBackRef = "!l-";
        } else {
            shiftInstr = isLeft ? "asl" : "lsr";
            loopLabel = "!:";
            loopBackRef = "!-";
        }

        // Left already in A
        if (leftLoc == AsmFragmentGeneratorLocation.REG_A) {
            return countCheck + "\n" + loopLabel + "\n" + shiftInstr + "\n" + countDec + "\nbne " + loopBackRef + "\n!e:";
        }

        // Left in same register as count: e.g. vbsaa=vbsxx_ror_vbuxx â†’ txa first
        if (leftLoc == AsmFragmentGeneratorLocation.REG_X && shiftCountLoc == AsmFragmentGeneratorLocation.REG_X) {
            return "txa\n" + countCheck + "\n" + loopLabel + "\n" + shiftInstr + "\n" + countDec + "\nbne " + loopBackRef + "\n!e:";
        }
        if (leftLoc == AsmFragmentGeneratorLocation.REG_Y && shiftCountLoc == AsmFragmentGeneratorLocation.REG_Y) {
            return "tya\n" + countCheck + "\n" + loopLabel + "\n" + shiftInstr + "\n" + countDec + "\nbne " + loopBackRef + "\n!e:";
        }

        // Left is a constant with count in X/Y
        if (leftLoc == AsmFragmentGeneratorLocation.CONSTANT) {
            String leftBinding = extractBinding(leftName);
            return "lda #{" + leftBinding + "}\n" + countCheck + "\n" + loopLabel + "\n" + shiftInstr + "\n" + countDec + "\nbne " + loopBackRef + "\n!e:";
        }

        return null;
    }

    // =====================================================================
    // Phase 3: Byte Comparisons and Conditional Jumps
    // =====================================================================

    /**
     * Generate a fragment for a conditional jump: if (left OP right) goto label.
     */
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
    private static AsmFragmentTemplate generateMultiByteCompareJump(
            AsmFragmentSignature.ConditionalJump condJump,
            String leftName,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            AsmFragmentSignatureExpr rightExpr,
            TargetCpu targetCpu) {

        AsmFragmentGeneratorMultiByteType leftType = AsmFragmentGeneratorMultiByteType.fromVarName(leftName);
        if (leftType == null) return null;

        // Only handle EQ/NEQ for signed; LT/GE only for unsigned
        if (leftType.isSigned()) {
            if (cmpBranch != AsmFragmentGeneratorCompareBranch.EQ
                    && cmpBranch != AsmFragmentGeneratorCompareBranch.NEQ) return null;
        }

        AsmFragmentGeneratorLocation leftLoc = AsmFragmentGeneratorLocation.fromSignatureVar(leftName);
        if (leftLoc == null) return null;
        if (leftLoc != AsmFragmentGeneratorLocation.MEMORY && leftLoc != AsmFragmentGeneratorLocation.ZEROPAGE) return null;

        // Right operand must be a multi-byte variable of the same width
        if (!(rightExpr instanceof AsmFragmentSignatureExpr.Variable)) return null;
        String rightName = ((AsmFragmentSignatureExpr.Variable) rightExpr).getName();
        AsmFragmentGeneratorMultiByteType rightType = AsmFragmentGeneratorMultiByteType.fromVarName(rightName);
        if (rightType == null) return null;
        if (rightType.getByteWidth() != leftType.getByteWidth()) return null;
        AsmFragmentGeneratorLocation rightLoc = AsmFragmentGeneratorLocation.fromSignatureVar(rightName);
        if (rightLoc == null) return null;
        if (rightLoc != AsmFragmentGeneratorLocation.MEMORY
                && rightLoc != AsmFragmentGeneratorLocation.ZEROPAGE
                && rightLoc != AsmFragmentGeneratorLocation.CONSTANT) return null;

        String leftBinding  = extractBinding(leftName);
        String rightBinding = extractBinding(rightName);
        int width = leftType.getByteWidth();

        String body;
        // Stage M2 Phase 5e: micro-op path.
        // In this phase all three CPU targets produce identical output â€” the
        // micro-op scaffolding is laid here so future peepholes (e.g. wdc65c02 BRA for
        // GE-0 multi-byte) can be added without changing callers.
        // See [FRAG-MICROOP-PHASE-REWORK] Phase 5e and [FRAG-MICROOP-CPU-OPTIMS-P5E].
        body = generateMultiByteCompareBodyViaOps(cmpBranch,
                leftLoc, leftBinding, rightLoc, rightBinding, width,
                CpuTargetRegistry.of(targetCpu));
        if (body == null) return null;
        return new AsmFragmentTemplate(condJump.getName(), body, targetCpu);
    }

    // =====================================================================
    // Phase 5e: Multi-byte Compare â€” Micro-Op-based path (Stage M2)
    // =====================================================================

    /**
     * Generate the ASM body for a multi-byte conditional jump via the micro-op IR.
     * <p>
     * Patterns (all hiâ†’lo or loâ†’hi as appropriate):
     * <ul>
     *   <li><b>EQ</b>: loâ†’hi; {@code bne !+} for each intermediate byte, {@code beq {la1}} on final; tail {@code !:}</li>
     *   <li><b>NEQ</b>: hiâ†’lo; {@code bne {la1}} for each byte</li>
     *   <li><b>LT</b>: hiâ†’lo; {@code bcc {la1}; bne !+} for intermediate, {@code bcc {la1}} on final; tail {@code !:}</li>
     *   <li><b>GE</b>: hiâ†’lo; {@code bcc !+; bne {la1}} for intermediate, {@code bcs {la1}} on final; tail {@code !:}</li>
     * </ul>
     *
     * @return the ASM body string, or {@code null} if unsupported
     */
    static String generateMultiByteCompareBodyViaOps(
            AsmFragmentGeneratorCompareBranch cmpBranch,
            AsmFragmentGeneratorLocation leftLoc, String leftBinding,
            AsmFragmentGeneratorLocation rightLoc, String rightBinding,
            int width, CpuTarget cpuTarget) {
        MicroOpSequence seq = buildMultiByteCompareSequence(
                cmpBranch, leftLoc, leftBinding, rightLoc, rightBinding, width);
        if (seq == null) return null;
        return cpuTarget.lowerAll(seq).toAsmBody();
    }

    private static MicroOpSequence buildMultiByteCompareSequence(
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

    /**
     * EQ (loâ†’hi, intermediate bne !+, final beq {la1}, tail !:) or
     * NEQ (hiâ†’lo, every byte bne {la1}, no tail).
     */
    private static MicroOpSequence buildMultiByteEqNeqSeq(
            boolean isEq,
            AsmFragmentGeneratorLocation leftLoc, String leftBinding,
            AsmFragmentGeneratorLocation rightLoc, String rightBinding,
            int width) {
        MicroOpSequence.Builder b = MicroOpSequence.builder();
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
    private static MicroOpSequence buildMultiByteOrderedSeq(
            boolean isLt,
            AsmFragmentGeneratorLocation leftLoc, String leftBinding,
            AsmFragmentGeneratorLocation rightLoc, String rightBinding,
            int width) {
        MicroOpSequence.Builder b = MicroOpSequence.builder();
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

    private static AsmFragmentTemplate generateConditionalJump(
            AsmFragmentSignature.ConditionalJump condJump, TargetCpu targetCpu) {

        AsmFragmentSignatureExpr condExpr = condJump.getCondition();

        // Condition must be a binary expression (left OP right)
        if (!(condExpr instanceof AsmFragmentSignatureExpr.Binary)) return null;

        AsmFragmentSignatureExpr.Binary binary = (AsmFragmentSignatureExpr.Binary) condExpr;
        OperatorBinary operator = binary.getOperator();
        AsmFragmentGeneratorCompareBranch cmpBranch = AsmFragmentGeneratorCompareBranch.fromOperator(operator);
        if (cmpBranch == null) return null;

        AsmFragmentSignatureExpr leftExpr = binary.getLeft();
        AsmFragmentSignatureExpr rightExpr = binary.getRight();

        // Item 4: cross-pointer mem-mem conditional jump (DEREF_MEM_Y vs DEREF_MEM_Y).
        // Left is a DerefIdx (not a Variable), so this must run before the Variable check.
        {
            AsmFragmentTemplate t = tryGenerateCrossMemMemYCondJump(
                    leftExpr, rightExpr, cmpBranch, condJump.getName(), targetCpu);
            if (t != null) return t;
        }

        // Left must be a simple variable (the test register/memory)
        if (!(leftExpr instanceof AsmFragmentSignatureExpr.Variable)) return null;
        String leftName = ((AsmFragmentSignatureExpr.Variable) leftExpr).getName();

        // Determine if signed
        boolean isSigned = leftName.startsWith("vbs");
        boolean isUnsigned = leftName.startsWith("vbu");

        // Phase 5e: Multi-byte comparison â€” intercept before byte path
        if (AsmFragmentGeneratorMultiByteType.isMultiByteVar(leftName)) {
            return generateMultiByteCompareJump(condJump, leftName, cmpBranch, rightExpr, targetCpu);
        }

        if (!isSigned && !isUnsigned) return null;

        // Right operand must also be byte-size; multi-byte right (e.g. vwum1) is Phase 5 scope,
        // EXCEPT for byte-vs-word LT/GE patterns which are handled here.
        if (rightExpr instanceof AsmFragmentSignatureExpr.Variable) {
            String rightName = ((AsmFragmentSignatureExpr.Variable) rightExpr).getName();
            if (AsmFragmentGeneratorMultiByteType.isMultiByteVar(rightName)) {
                // Try byte-left vs word-right comparison (LT / GE only, unsigned)
                if (!isSigned) {
                    AsmFragmentGeneratorLocation leftLoc2 = AsmFragmentGeneratorLocation.fromSignatureVar(leftName);
                    AsmFragmentGeneratorLocation rightLoc2 = AsmFragmentGeneratorLocation.fromSignatureVar(rightName);
                    String rightBinding2 = extractBinding(rightName);
                    if (leftLoc2 != null && rightLoc2 != null && rightBinding2 != null) {
                        String byteVsWordBody = generateByteVsWordCompare(leftLoc2, leftName, cmpBranch, rightBinding2, rightLoc2);
                        if (byteVsWordBody != null) {
                            return new AsmFragmentTemplate(condJump.getName(), byteVsWordBody, targetCpu);
                        }
                    }
                }
                return null;
            }
        }

        AsmFragmentGeneratorLocation leftLoc = AsmFragmentGeneratorLocation.fromSignatureVar(leftName);
        if (leftLoc == null) return null;

        // Resolve the right operand
        ResolvedOperand rightOperand = resolveOperand(rightExpr);
        if (rightOperand == null) return null;

        String body;
        // Stage M2 Phase 3: micro-op path.
        // The only CPU-specific delta in this phase is that wdc65c02 emits "bra {la1}"
        // for the unconditional-jump case (GE 0 is always true).
        // See [FRAG-MICROOP-PHASE-REWORK] Phase 3 and [FRAG-MICROOP-CPU-OPTIMS-P3].
        body = generateByteCompareBodyViaOps(isSigned, leftLoc, leftName,
                cmpBranch, rightExpr, CpuTargetRegistry.of(targetCpu));
        if (body == null) return null;

        return new AsmFragmentTemplate(condJump.getName(), body, targetCpu);
    }

    // =====================================================================
    // Phase 3: Byte Compare â€” Micro-Op-based path (Stage M2, fully wired)
    // =====================================================================

    /**
     * Generate the ASM body for a byte conditional-jump via the micro-op IR.
     * <p>
     * All comparison patterns are expressed as {@link MicroOpSequence} objects and
     * lowered per {@link CpuTarget}, enabling CPU-specific substitutions:
     * <ul>
     *   <li>{@code wdc65c02} emits {@code bra {la1}} for the unconditional-jump case
     *       ({@code GE 0} is always true) â€” saves 1 byte vs the 3-byte {@code jmp {la1}}.</li>
     *   <li>{@code mos6502x} produces identical output to {@code mos6502} (no Phase 3 peepholes
     *       defined yet; see [FRAG-MICROOP-CPU-OPTIMS-P3] for future opportunities).</li>
     * </ul>
     *
     * @param isSigned   whether the comparison is signed
     * @param leftLoc    location of the left operand
     * @param leftName   name of the left operand variable
     * @param cmpBranch  the comparison / branch type
     * @param rightExpr  the right-hand-side expression (Variable, Number, etc.)
     * @param cpuTarget  the CPU target for lowering
     * @return the ASM body string, or {@code null} if unsupported
     */
    static String generateByteCompareBodyViaOps(
            boolean isSigned,
            AsmFragmentGeneratorLocation leftLoc, String leftName,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            AsmFragmentSignatureExpr rightExpr,
            CpuTarget cpuTarget) {

        ResolvedOperand rightOperand = resolveOperand(rightExpr);
        if (rightOperand == null) return null;

        // Try building a proper micro-op sequence for this comparison pattern.
        MicroOpSequence seq = buildByteCompareSequence(
                isSigned, leftLoc, leftName, cmpBranch, rightOperand);
        if (seq != null) {
            return cpuTarget.lowerAll(seq).toAsmBody();
        }

        // buildByteCompareSequence covers all supported patterns; return null for anything else.
        return null;
    }

    /**
     * Build a {@link MicroOpSequence} for a byte conditional-jump.
     * <p>
     * Returns {@code null} for patterns not yet handled (caller falls back to legacy).
     * All emitted {@link BranchCond} values that differ between {@code mos6502} and
     * {@code wdc65c02} are exactly {@link BranchCond#JUMP} (lowered to {@code jmp} vs
     * {@code bra}) â€” no other branch condition has a CPU-specific override in Phase 3.
     *
     * @param isSigned     whether the comparison is signed
     * @param leftLoc      location of the left operand
     * @param leftName     name of the left operand variable (for binding extraction)
     * @param cmpBranch    the comparison / branch condition
     * @param rightOperand resolved right-hand operand (location, binding, immediateValue)
     * @return a {@link MicroOpSequence}, or {@code null} if this pattern is not handled
     */
    private static MicroOpSequence buildByteCompareSequence(
            boolean isSigned,
            AsmFragmentGeneratorLocation leftLoc, String leftName,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            ResolvedOperand rightOperand) {

        boolean isZero = isZeroImmediate(rightOperand);

        // â”€â”€ Unsigned special cases â”€â”€
        if (!isSigned) {
            // GE 0: always true â†’ unconditional jump (wdc65c02 uses BRA instead of JMP)
            if (cmpBranch == AsmFragmentGeneratorCompareBranch.GE && isZero) {
                return MicroOpSequence.of(new MicroOp.Branch(BranchCond.JUMP, "{la1}"));
            }
            // GT 0 â‰¡ NEQ 0 (unsigned)
            if (cmpBranch == AsmFragmentGeneratorCompareBranch.GT && isZero) {
                cmpBranch = AsmFragmentGeneratorCompareBranch.NEQ;
            }
            // LE 0 â‰¡ EQ 0 (unsigned)
            if (cmpBranch == AsmFragmentGeneratorCompareBranch.LE && isZero) {
                cmpBranch = AsmFragmentGeneratorCompareBranch.EQ;
            }
            return buildUnsignedCompareSequence(leftLoc, leftName, cmpBranch, rightOperand, isZero);
        }

        // â”€â”€ Signed â”€â”€
        return buildSignedCompareSequence(leftLoc, leftName, cmpBranch, rightOperand, isZero);
    }

    // â”€â”€ Unsigned compare builder â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

    private static MicroOpSequence buildUnsignedCompareSequence(
            AsmFragmentGeneratorLocation leftLoc, String leftName,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            ResolvedOperand rightOperand, boolean isZero) {

        MicroOpSequence.Builder b = MicroOpSequence.builder();
        AsmFragmentGeneratorLocation effectiveLoc = leftLoc;

        // DEREF_MEM_Y right with memory/ZP left: load right via pointer into A, then cmp left.
        // Must be handled BEFORE the generic memory-load block (A is not yet in use here).
        boolean leftFromMemory = (leftLoc == AsmFragmentGeneratorLocation.MEMORY
                || leftLoc == AsmFragmentGeneratorLocation.ZEROPAGE);
        if (leftFromMemory && rightOperand.location == AsmFragmentGeneratorLocation.DEREF_MEM_Y) {
            // Only EQ/NEQ supported (Z flag is symmetric â€” carry direction doesn't matter)
            if (cmpBranch != AsmFragmentGeneratorCompareBranch.EQ
                    && cmpBranch != AsmFragmentGeneratorCompareBranch.NEQ) {
                return null;
            }
            String leftBinding = extractBinding(leftName);
            Addr leftAddr = (leftLoc == AsmFragmentGeneratorLocation.MEMORY)
                    ? Addr.abs(leftBinding) : Addr.zp(leftBinding);
            // BuildZpPtrFromMem via A (A not yet used), then lda ($fe),y, cmp left
            b.add(new MicroOp.BuildZpPtrFromMem(rightOperand.binding, RegisterId.A));
            b.add(new MicroOp.Load(RegisterId.A, new Addr.ZpIndYLit("$fe")));
            b.add(new MicroOp.Cmp(RegisterId.A, leftAddr));
            BranchCond bc = (cmpBranch == AsmFragmentGeneratorCompareBranch.EQ)
                    ? BranchCond.EQ : BranchCond.NEQ;
            b.add(new MicroOp.Branch(bc, "{la1}"));
            return b.build();
        }

        // Memory / ZP left: load into A first
        if (leftLoc == AsmFragmentGeneratorLocation.MEMORY
                || leftLoc == AsmFragmentGeneratorLocation.ZEROPAGE) {
            String leftBinding = extractBinding(leftName);
            Addr memAddr = (leftLoc == AsmFragmentGeneratorLocation.MEMORY)
                    ? Addr.abs(leftBinding) : Addr.zp(leftBinding);
            b.add(new MicroOp.Load(RegisterId.A, memAddr));
            effectiveLoc = AsmFragmentGeneratorLocation.REG_A;

            // Zero-test short-circuit: lda already sets Z flag â€” no CMP needed
            // (GT 0 was already remapped to NEQ above)
            if (isZero && (cmpBranch == AsmFragmentGeneratorCompareBranch.EQ
                    || cmpBranch == AsmFragmentGeneratorCompareBranch.NEQ)) {
                BranchCond bc = (cmpBranch == AsmFragmentGeneratorCompareBranch.EQ)
                        ? BranchCond.EQ : BranchCond.NEQ;
                b.add(new MicroOp.Branch(bc, "{la1}"));
                return b.build();
            }
            // Other memory vs zero cases fall through to generate CMP after the load
        }

        // Cross-register comparisons use a $ff scratch byte (no Addr type for literal $ff)
        if (rightOperand.location == AsmFragmentGeneratorLocation.REG_X
                || rightOperand.location == AsmFragmentGeneratorLocation.REG_Y
                || rightOperand.location == AsmFragmentGeneratorLocation.REG_A) {
            String storeInstr;
            if (rightOperand.location == AsmFragmentGeneratorLocation.REG_X) storeInstr = "stx $ff";
            else if (rightOperand.location == AsmFragmentGeneratorLocation.REG_Y) storeInstr = "sty $ff";
            else storeInstr = "sta $ff";

            String cmpMnem;
            if (effectiveLoc == AsmFragmentGeneratorLocation.REG_A) cmpMnem = "cmp";
            else if (effectiveLoc == AsmFragmentGeneratorLocation.REG_X) cmpMnem = "cpx";
            else if (effectiveLoc == AsmFragmentGeneratorLocation.REG_Y) cmpMnem = "cpy";
            else return null;

            b.add(new MicroOp.RawAsm(storeInstr + "\n" + cmpMnem + " $ff"));
            return addUnsignedBranches(b, cmpBranch);
        }

        // Indexed / indirect right operand (CMP abs,X / abs,Y / (zp),Y are A-only on 6502).
        if (isIndexedDerefLocation(rightOperand.location)) {
            // Transfer X or Y to A first
            if (effectiveLoc == AsmFragmentGeneratorLocation.REG_X) {
                b.add(new MicroOp.Transfer(RegisterId.X, RegisterId.A));
                effectiveLoc = AsmFragmentGeneratorLocation.REG_A;
            } else if (effectiveLoc == AsmFragmentGeneratorLocation.REG_Y) {
                b.add(new MicroOp.Transfer(RegisterId.Y, RegisterId.A));
                effectiveLoc = AsmFragmentGeneratorLocation.REG_A;
            }
            if (effectiveLoc != AsmFragmentGeneratorLocation.REG_A) return null;

            // IDX_ZP_X: copy Xâ†’Y via $ff scratch, then (zp),y
            if (rightOperand.location == AsmFragmentGeneratorLocation.IDX_ZP_X) {
                b.add(new MicroOp.RawAsm("stx $ff\nldy $ff\ncmp ({" + rightOperand.binding + "}),y"));
                return addUnsignedBranches(b, cmpBranch);
            }

            Addr addr = buildIndexedRightPreamble(rightOperand, b);
            if (addr == null) return null;
            b.add(new MicroOp.Cmp(RegisterId.A, addr));
            return addUnsignedBranches(b, cmpBranch);
        }

        // Standard: build CMP with addressable operand and branch
        RegisterId leftReg = toRegisterId(effectiveLoc);
        if (leftReg == null) return null;

        Addr cmpAddr = buildCmpAddr(rightOperand);
        if (cmpAddr == null) return null;

        b.add(new MicroOp.Cmp(leftReg, cmpAddr));
        return addUnsignedBranches(b, cmpBranch);
    }

    /**
     * Append unsigned branch instruction(s) for the given compare condition and return the built sequence.
     * Returns {@code null} if the condition is unrecognised.
     */
    private static MicroOpSequence addUnsignedBranches(
            MicroOpSequence.Builder b, AsmFragmentGeneratorCompareBranch cmpBranch) {
        switch (cmpBranch) {
            case LT:  b.add(new MicroOp.Branch(BranchCond.LT_U, "{la1}")); break;
            case GE:  b.add(new MicroOp.Branch(BranchCond.GE_U, "{la1}")); break;
            case EQ:  b.add(new MicroOp.Branch(BranchCond.EQ,   "{la1}")); break;
            case NEQ: b.add(new MicroOp.Branch(BranchCond.NEQ,  "{la1}")); break;
            case GT:
                // beq !+; bcs {la1}; !:
                b.add(new MicroOp.Branch(BranchCond.EQ,   "!+"));
                b.add(new MicroOp.Branch(BranchCond.GE_U, "{la1}"));
                b.add(new MicroOp.Label("!:"));
                break;
            case LE:
                // bcc {la1}; beq {la1}
                b.add(new MicroOp.Branch(BranchCond.LT_U, "{la1}"));
                b.add(new MicroOp.Branch(BranchCond.EQ,   "{la1}"));
                break;
            default: return null;
        }
        return b.build();
    }

    // â”€â”€ Signed compare builder â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

    private static MicroOpSequence buildSignedCompareSequence(
            AsmFragmentGeneratorLocation leftLoc, String leftName,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            ResolvedOperand rightOperand, boolean isZero) {

        // Signed memory/ZP: only LT 0 â†’ lda {m}; bmi
        if (leftLoc == AsmFragmentGeneratorLocation.MEMORY
                || leftLoc == AsmFragmentGeneratorLocation.ZEROPAGE) {
            if (cmpBranch == AsmFragmentGeneratorCompareBranch.LT && isZero) {
                String binding = extractBinding(leftName);
                return MicroOpSequence.builder()
                        .add(new MicroOp.Load(RegisterId.A, Addr.abs(binding)))
                        .add(new MicroOp.Branch(BranchCond.MINUS, "{la1}"))
                        .build();
            }
            return null; // other signed-memory patterns not handled
        }

        // Signed X / Y registers: only zero comparisons
        if (leftLoc == AsmFragmentGeneratorLocation.REG_X
                || leftLoc == AsmFragmentGeneratorLocation.REG_Y) {
            if (!isZero) return null;
            RegisterId reg = (leftLoc == AsmFragmentGeneratorLocation.REG_X)
                    ? RegisterId.X : RegisterId.Y;
            return buildSignedRegZeroSequence(reg, cmpBranch);
        }

        // REG_A: signed vs zero
        if (leftLoc == AsmFragmentGeneratorLocation.REG_A) {
            if (isZero) {
                return buildSignedAZeroSequence(cmpBranch);
            }
            // REG_A: EQ / NEQ vs non-zero â€” same as unsigned (CMP + branch)
            if (cmpBranch == AsmFragmentGeneratorCompareBranch.EQ
                    || cmpBranch == AsmFragmentGeneratorCompareBranch.NEQ) {
                MicroOpSequence.Builder sb = MicroOpSequence.builder();
                Addr addr = buildIndexedRightPreamble(rightOperand, sb);
                if (addr == null) addr = buildCmpAddr(rightOperand);
                if (addr == null) return null;
                BranchCond bc = (cmpBranch == AsmFragmentGeneratorCompareBranch.EQ)
                        ? BranchCond.EQ : BranchCond.NEQ;
                return sb.add(new MicroOp.Cmp(RegisterId.A, addr))
                         .add(new MicroOp.Branch(bc, "{la1}"))
                         .build();
            }
            // REG_A: LT/GE/GT/LE: overflow-correct signed sequence
            return buildSignedANonZeroSequence(cmpBranch, rightOperand);
        }

        return null;
    }

    /** Signed register vs zero comparison sequences (cpx/cpy #0 or #1 + branch). */
    private static MicroOpSequence buildSignedRegZeroSequence(
            RegisterId reg, AsmFragmentGeneratorCompareBranch cmpBranch) {
        // LE uses cpX #1; bmi â€” different immediate, so handle separately
        if (cmpBranch == AsmFragmentGeneratorCompareBranch.LE) {
            return MicroOpSequence.builder()
                    .add(new MicroOp.Cmp(reg, Addr.imm("#1")))
                    .add(new MicroOp.Branch(BranchCond.MINUS, "{la1}"))
                    .build();
        }
        MicroOpSequence.Builder b = MicroOpSequence.builder();
        b.add(new MicroOp.Cmp(reg, Addr.imm("#0")));
        switch (cmpBranch) {
            case EQ:  b.add(new MicroOp.Branch(BranchCond.EQ,    "{la1}")); break;
            case NEQ: b.add(new MicroOp.Branch(BranchCond.NEQ,   "{la1}")); break;
            case LT:  b.add(new MicroOp.Branch(BranchCond.MINUS, "{la1}")); break;
            case GE:  b.add(new MicroOp.Branch(BranchCond.PLUS,  "{la1}")); break;
            default:  return null;
        }
        return b.build();
    }

    /** Signed A vs zero comparison sequences (cmp #0 / cmp #1 + branch). */
    private static MicroOpSequence buildSignedAZeroSequence(
            AsmFragmentGeneratorCompareBranch cmpBranch) {
        // LE uses cmp #1; bmi
        if (cmpBranch == AsmFragmentGeneratorCompareBranch.LE) {
            return MicroOpSequence.builder()
                    .add(new MicroOp.Cmp(RegisterId.A, Addr.imm("#1")))
                    .add(new MicroOp.Branch(BranchCond.MINUS, "{la1}"))
                    .build();
        }
        MicroOpSequence.Builder b = MicroOpSequence.builder();
        b.add(new MicroOp.Cmp(RegisterId.A, Addr.imm("#0")));
        switch (cmpBranch) {
            case EQ:  b.add(new MicroOp.Branch(BranchCond.EQ,    "{la1}")); break;
            case NEQ: b.add(new MicroOp.Branch(BranchCond.NEQ,   "{la1}")); break;
            case LT:  b.add(new MicroOp.Branch(BranchCond.MINUS, "{la1}")); break;
            case GE:  b.add(new MicroOp.Branch(BranchCond.PLUS,  "{la1}")); break;
            case GT:
                // cmp #0; beq !+; bpl {la1}; !:
                b.add(new MicroOp.Branch(BranchCond.EQ,   "!+"));
                b.add(new MicroOp.Branch(BranchCond.PLUS, "{la1}"));
                b.add(new MicroOp.Label("!:"));
                break;
            default: return null;
        }
        return b.build();
    }

    /**
     * Signed A vs non-zero operand: overflow-correct comparison sequence.
     * <p>
     * Pattern (LT/GE): {@code sec; sbc operand; bvc !+; eor #$80; !:; bmi/bpl {la1}}<br>
     * Pattern (GT): inserts {@code beq !e+} before overflow sequence; ends with {@code !e:}<br>
     * Pattern (LE): inserts {@code beq {la1}} before overflow sequence
     */
    private static MicroOpSequence buildSignedANonZeroSequence(
            AsmFragmentGeneratorCompareBranch cmpBranch,
            ResolvedOperand rightOperand) {
        String signedBranch = cmpBranch.getSignedNonZeroBranch();
        if (signedBranch == null) return null; // GT/LE handled separately

        MicroOpSequence.Builder b = MicroOpSequence.builder();

        // Build preamble for indexed/indirect right; fall back to simple addr
        Addr sbcAddr = buildIndexedRightPreamble(rightOperand, b);
        if (sbcAddr == null) sbcAddr = buildCmpAddr(rightOperand);
        if (sbcAddr == null) return null;

        b.add(new MicroOp.Sec());
        b.add(new MicroOp.Sbc(sbcAddr));

        if (cmpBranch.signedNeedsEqualityCheck()) {
            if (cmpBranch == AsmFragmentGeneratorCompareBranch.GT) {
                // GT: skip on equal
                b.add(new MicroOp.Branch(BranchCond.EQ,    "!e+"));
                b.add(new MicroOp.Branch(BranchCond.V_CLR, "!+"));
                b.add(new MicroOp.Eor(Addr.imm("#$80")));
                b.add(new MicroOp.Label("!:"));
                b.add(new MicroOp.Branch(BranchCond.PLUS, "{la1}"));
                b.add(new MicroOp.Label("!e:"));
            } else {
                // LE: jump on equal
                b.add(new MicroOp.Branch(BranchCond.EQ,    "{la1}"));
                b.add(new MicroOp.Branch(BranchCond.V_CLR, "!+"));
                b.add(new MicroOp.Eor(Addr.imm("#$80")));
                b.add(new MicroOp.Label("!:"));
                b.add(new MicroOp.Branch(BranchCond.MINUS, "{la1}"));
            }
        } else {
            // Simple: GE, LT
            b.add(new MicroOp.Branch(BranchCond.V_CLR, "!+"));
            b.add(new MicroOp.Eor(Addr.imm("#$80")));
            b.add(new MicroOp.Label("!:"));
            if (cmpBranch == AsmFragmentGeneratorCompareBranch.LT)
                b.add(new MicroOp.Branch(BranchCond.MINUS, "{la1}"));
            else if (cmpBranch == AsmFragmentGeneratorCompareBranch.GE)
                b.add(new MicroOp.Branch(BranchCond.PLUS, "{la1}"));
            else return null;
        }
        return b.build();
    }

    // â”€â”€ Helpers for compare-operand addressing â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€

    /**
     * Build a compare-operand {@link Addr} from a resolved right operand.
     * Handles immediate values, constants, memory, and zeropage.
     * Returns {@code null} for register operands (callers must use RawAsm for those).
     */
    private static Addr buildCmpAddr(ResolvedOperand rightOperand) {
        if (rightOperand.immediateValue != null) {
            return Addr.imm("#" + rightOperand.immediateValue);
        }
        switch (rightOperand.location) {
            case CONSTANT:  return Addr.imm("#{" + rightOperand.binding + "}");
            case MEMORY:    return Addr.abs(rightOperand.binding);
            case ZEROPAGE:  return Addr.zp(rightOperand.binding);
            default:        return null;
        }
    }

    /**
     * Build optional preamble ops for an indexed/indirect right operand and return
     * the compare/SBC {@link Addr} to use. Appends required setup ops to {@code b}.
     * <ul>
     *   <li>IDX_CONST_X/Y, IDX_ZP_Y: no preamble; returns the indexed Addr directly.</li>
     *   <li>DEREF_ZP: {@code ldy #0}; returns {@code (zp),y}.</li>
     *   <li>DEREF_MEM: {@code BuildZpPtrFromMem + ldy #0}; returns {@code ($fe),y}.</li>
     *   <li>DEREF_MEM_Y: {@code sty $fd + BuildZpPtrFromMem + ldy $fd}; returns {@code ($fe),y}.</li>
     * </ul>
     * Returns {@code null} for locations not covered here (e.g. IDX_ZP_X, registers).
     */
    private static Addr buildIndexedRightPreamble(
            ResolvedOperand right, MicroOpSequence.Builder b) {
        switch (right.location) {
            case IDX_CONST_X: return new Addr.AbsIdxX(right.binding);
            case IDX_CONST_Y: return new Addr.AbsIdxY(right.binding);
            case IDX_ZP_Y:    return new Addr.ZpIndY(right.binding);
            case DEREF_ZP:
                b.add(new MicroOp.LoadImm(RegisterId.Y, "#0"));
                return new Addr.ZpIndY(right.binding);
            case DEREF_MEM:
                b.add(new MicroOp.BuildZpPtrFromMem(right.binding, RegisterId.Y));
                b.add(new MicroOp.LoadImm(RegisterId.Y, "#0"));
                return new Addr.ZpIndYLit("$fe");
            case DEREF_MEM_Y:
                b.add(new MicroOp.RawAsm("sty $fd"));
                b.add(new MicroOp.BuildZpPtrFromMem(right.binding, RegisterId.Y));
                b.add(new MicroOp.RawAsm("ldy $fd"));
                return new Addr.ZpIndYLit("$fe");
            default: return null;
        }
    }

    /**
     * Map an {@link AsmFragmentGeneratorLocation} register to a {@link RegisterId}.
     * Returns {@code null} for non-register locations.
     */
    private static RegisterId toRegisterId(AsmFragmentGeneratorLocation loc) {
        switch (loc) {
            case REG_A: return RegisterId.A;
            case REG_X: return RegisterId.X;
            case REG_Y: return RegisterId.Y;
            default:    return null;
        }
    }

    /**
     * Returns {@code true} when {@code op} is a literal zero immediate (e.g. integer 0).
     * Used to detect zero comparisons without requiring the original {@link AsmFragmentSignatureExpr}.
     */
    private static boolean isZeroImmediate(ResolvedOperand op) {
        return op.immediateValue != null && "0".equals(op.immediateValue);
    }

    /**
     * Generate unsigned compare: byte left operand vs word (2-byte) right operand.
     * <p>
     * Handles LT and GE where the left side is a byte (at most 255) and the right side
     * is a 16-bit word stored in absolute memory.
     * <ul>
     *   <li><b>LT</b>: {@code byte < word} â€” if word.hi != 0 the word is > 255: always true.
     *       Otherwise compare byte vs word.lo.</li>
     *   <li><b>GE</b>: {@code byte >= word} â€” word.hi must be 0 AND byte >= word.lo.</li>
     * </ul>
     *
     * @param leftLoc      location of the byte left operand
     * @param leftName     name of the byte left operand variable
     * @param cmpBranch    LT or GE
     * @param rightBinding binding slot for the word right operand (e.g. "m1")
     * @param rightLoc     location of the word right operand (must be MEMORY)
     * @return ASM body, or {@code null} if unsupported
     */
    private static String generateByteVsWordCompare(
            AsmFragmentGeneratorLocation leftLoc, String leftName,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            String rightBinding, AsmFragmentGeneratorLocation rightLoc) {
        // Only support MEMORY right operand (16-bit value in absolute memory)
        if (rightLoc != AsmFragmentGeneratorLocation.MEMORY) return null;
        switch (cmpBranch) {
            case LT: {
                // byte < word: if word.hi != 0, word > 255 â†’ always true; else cmp byte vs word.lo
                if (leftLoc == AsmFragmentGeneratorLocation.REG_A) {
                    // ldx {m}+1; bne {la1}; cmp {m}; bcc {la1}
                    return "ldx {" + rightBinding + "}+1\nbne {la1}\ncmp {" + rightBinding + "}\nbcc {la1}";
                }
                if (leftLoc == AsmFragmentGeneratorLocation.MEMORY || leftLoc == AsmFragmentGeneratorLocation.ZEROPAGE) {
                    String leftBinding = extractBinding(leftName);
                    // lda {right}+1; bne {la1}; lda {left}; cmp {right}; bcc {la1}
                    return "lda {" + rightBinding + "}+1\nbne {la1}\nlda {" + leftBinding + "}\ncmp {" + rightBinding + "}\nbcc {la1}";
                }
                return null;
            }
            case GE: {
                // byte >= word: word.hi must be 0 AND byte >= word.lo
                if (leftLoc == AsmFragmentGeneratorLocation.REG_A) {
                    // cmp {m}; bcc !+; lda {m}+1; beq {la1}; !:
                    return "cmp {" + rightBinding + "}\nbcc !+\nlda {" + rightBinding + "}+1\nbeq {la1}\n!:";
                }
                return null;
            }
            default:
                return null;
        }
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
            AsmFragmentGeneratorLocation srcLoc,
            String srcBinding,
            TargetCpu targetCpu,
            CpuTarget cpuTarget) {

        ResourceNode sourceNode = toResourceNode(srcLoc);
        ResourceNode targetNode = toResourceNode(dstLoc);
        if (sourceNode == null || targetNode == null) return null;

        FragmentGoal goal = FragmentGoal.byteAssign(
                sourceNode,
                sourceNode == ResourceNode.M || sourceNode == ResourceNode.C ? srcBinding : null,
                targetNode,
                targetNode == ResourceNode.M ? dstBinding : null,
                ResourceSetFactory.from(targetCpu.getCpu65xx()),
                targetCpu.getCpu65xx());

        FragmentSolution solution = new FragmentAStarSolver().solve(goal);
        if (solution == null) return null;
        return cpuTarget.lowerAll(solution.sequence()).toAsmBody();
    }

    /** Map generator location enum to graph resource node. */
    private static ResourceNode toResourceNode(AsmFragmentGeneratorLocation loc) {
        if (loc == null) return null;
        switch (loc) {
            case REG_A:
                return ResourceNode.A;
            case REG_X:
                return ResourceNode.X;
            case REG_Y:
                return ResourceNode.Y;
            case ZEROPAGE:
            case MEMORY:
                return ResourceNode.M;
            case CONSTANT:
                return ResourceNode.C;
            default:
                return null;
        }
    }

    // =====================================================================
    // Phase 1 / Phase 5a: Micro-Op-based emission (Stage M2)
    // See [FRAG-MICROOP-PHASE-REWORK] Phase 1 and Phase 5a
    // =====================================================================

    /**
     * Generate the ASM body for a byte assignment via the micro-op IR.
     * <p>
     * Produces a {@link MicroOpSequence} from the location/binding info and lowers it
     * through the given {@link CpuTarget}. For {@code mos6502}/{@code mos6502x}/{@code wdc65c02}
     * this remains a deterministic structured lowering path for single-byte assignment.
     *
     * @param dstLoc     destination location
     * @param dstBinding destination binding slot name (e.g. {@code "m1"})
     * @param srcLoc     source location
     * @param srcBinding source binding slot name
     * @param cpuTarget  the target CPU lowering strategy
     * @return the lowered ASM body, or {@code null} if this combination is unsupported
     */
    static String generateByteAssignBodyViaOps(
            AsmFragmentGeneratorLocation dstLoc, String dstBinding,
            AsmFragmentGeneratorLocation srcLoc, String srcBinding,
            CpuTarget cpuTarget) {
        MicroOpSequence seq = buildByteAssignSequence(dstLoc, dstBinding, srcLoc, srcBinding);
        if (seq == null) return null;
        return cpuTarget.lowerAll(seq).toAsmBody();
    }

    /**
     * Build a {@link MicroOpSequence} for a byte assignment: {@code dst â† src}.
     * <p>
     * Uses {@link MicroOp.Transfer}/{@link MicroOp.Load}/{@link MicroOp.Store}/
     * {@link MicroOp.LoadImm} for direct mappings. Xâ†”Y scratch transfers are sourced
     * from the graph edge provider to keep one canonical definition.
     *
     * @return the sequence, or {@code null} if the combination is unsupported
     */
    static MicroOpSequence buildByteAssignSequence(
            AsmFragmentGeneratorLocation dstLoc, String dstBinding,
            AsmFragmentGeneratorLocation srcLoc, String srcBinding) {

        // No-op: same location + same binding
        if (dstLoc == srcLoc && java.util.Objects.equals(dstBinding, srcBinding))
            return MicroOpSequence.builder().build();

        // --- Register to Register ---
        if (dstLoc.isRegister() && srcLoc.isRegister()) {
            if (dstLoc == AsmFragmentGeneratorLocation.REG_A && srcLoc == AsmFragmentGeneratorLocation.REG_X)
                return MicroOpSequence.of(new MicroOp.Transfer(RegisterId.X, RegisterId.A));
            if (dstLoc == AsmFragmentGeneratorLocation.REG_A && srcLoc == AsmFragmentGeneratorLocation.REG_Y)
                return MicroOpSequence.of(new MicroOp.Transfer(RegisterId.Y, RegisterId.A));
            if (dstLoc == AsmFragmentGeneratorLocation.REG_X && srcLoc == AsmFragmentGeneratorLocation.REG_A)
                return MicroOpSequence.of(new MicroOp.Transfer(RegisterId.A, RegisterId.X));
            if (dstLoc == AsmFragmentGeneratorLocation.REG_Y && srcLoc == AsmFragmentGeneratorLocation.REG_A)
                return MicroOpSequence.of(new MicroOp.Transfer(RegisterId.A, RegisterId.Y));
            if (dstLoc == AsmFragmentGeneratorLocation.REG_X && srcLoc == AsmFragmentGeneratorLocation.REG_Y)
                return scratchTransferSequence(ResourceNode.Y, ResourceNode.X);
            if (dstLoc == AsmFragmentGeneratorLocation.REG_Y && srcLoc == AsmFragmentGeneratorLocation.REG_X)
                return scratchTransferSequence(ResourceNode.X, ResourceNode.Y);
            return null;
        }

        // --- DST = A ---
        if (dstLoc == AsmFragmentGeneratorLocation.REG_A) {
            // Phase 7: indexed / indirect source â€" may need multiple micro-ops
            if (isIndexedDerefLocation(srcLoc)) {
                java.util.List<MicroOp> ops = buildLoadToAOps(srcLoc, srcBinding);
                if (ops == null) return null;
                MicroOpSequence.Builder b = MicroOpSequence.builder();
                for (MicroOp o : ops) b.add(o);
                return b.build();
            }
            MicroOp op = buildLoadToAOp(srcLoc, srcBinding);
            if (op == null) return null;
            return MicroOpSequence.of(op);
        }

        // --- DST = X ---
        if (dstLoc == AsmFragmentGeneratorLocation.REG_X) {
            // Phase 7: direct indexed load to X (native ldx {c1},y)
            if (srcLoc == AsmFragmentGeneratorLocation.IDX_CONST_Y)
                return MicroOpSequence.of(new MicroOp.Load(RegisterId.X, new Addr.AbsIdxY(srcBinding)));
            // Phase 7 locations (other than IDX_CONST_Y): load via A, then TAX
            if (isIndexedDerefLocation(srcLoc)) {
                java.util.List<MicroOp> ops = buildLoadToAOps(srcLoc, srcBinding);
                if (ops == null) return null;
                ops.add(new MicroOp.Transfer(RegisterId.A, RegisterId.X));
                MicroOpSequence.Builder b = MicroOpSequence.builder();
                for (MicroOp o : ops) b.add(o);
                return b.build();
            }
            switch (srcLoc) {
                case REG_A:
                    return MicroOpSequence.of(new MicroOp.Transfer(RegisterId.A, RegisterId.X));
                case MEMORY:
                    return MicroOpSequence.of(new MicroOp.Load(RegisterId.X, Addr.abs(srcBinding)));
                case ZEROPAGE:
                    return MicroOpSequence.of(new MicroOp.Load(RegisterId.X, Addr.zp(srcBinding)));
                case CONSTANT:
                    return MicroOpSequence.of(new MicroOp.LoadImm(RegisterId.X, "#" + formatBinding(srcBinding)));
                case REG_Y:
                    return scratchTransferSequence(ResourceNode.Y, ResourceNode.X);
                default:
                    return null;
            }
        }

        // --- DST = Y ---
        if (dstLoc == AsmFragmentGeneratorLocation.REG_Y) {
            // Phase 7: direct indexed load to Y (native ldy {c1},x)
            if (srcLoc == AsmFragmentGeneratorLocation.IDX_CONST_X)
                return MicroOpSequence.of(new MicroOp.Load(RegisterId.Y, new Addr.AbsIdxX(srcBinding)));
            // Phase 7 locations (other than IDX_CONST_X): load via A, then TAY
            if (isIndexedDerefLocation(srcLoc)) {
                java.util.List<MicroOp> ops = buildLoadToAOps(srcLoc, srcBinding);
                if (ops == null) return null;
                ops.add(new MicroOp.Transfer(RegisterId.A, RegisterId.Y));
                MicroOpSequence.Builder b = MicroOpSequence.builder();
                for (MicroOp o : ops) b.add(o);
                return b.build();
            }
            switch (srcLoc) {
                case REG_A:
                    return MicroOpSequence.of(new MicroOp.Transfer(RegisterId.A, RegisterId.Y));
                case MEMORY:
                    return MicroOpSequence.of(new MicroOp.Load(RegisterId.Y, Addr.abs(srcBinding)));
                case ZEROPAGE:
                    return MicroOpSequence.of(new MicroOp.Load(RegisterId.Y, Addr.zp(srcBinding)));
                case CONSTANT:
                    return MicroOpSequence.of(new MicroOp.LoadImm(RegisterId.Y, "#" + formatBinding(srcBinding)));
                case REG_X:
                    return scratchTransferSequence(ResourceNode.X, ResourceNode.Y);
                default:
                    return null;
            }
        }

        // --- MEMORY or ZEROPAGE ---
        if (dstLoc == AsmFragmentGeneratorLocation.MEMORY
                || dstLoc == AsmFragmentGeneratorLocation.ZEROPAGE) {
            Addr dstAddr = dstLoc == AsmFragmentGeneratorLocation.ZEROPAGE
                    ? Addr.zp(dstBinding) : Addr.abs(dstBinding);
            if (srcLoc == AsmFragmentGeneratorLocation.REG_A)
                return MicroOpSequence.of(new MicroOp.Store(RegisterId.A, dstAddr));
            if (srcLoc == AsmFragmentGeneratorLocation.REG_X)
                return MicroOpSequence.of(new MicroOp.Store(RegisterId.X, dstAddr));
            if (srcLoc == AsmFragmentGeneratorLocation.REG_Y)
                return MicroOpSequence.of(new MicroOp.Store(RegisterId.Y, dstAddr));
            // Phase 7 locations: use buildLoadToAOps which handles all preamble+addr combos
            if (isIndexedDerefLocation(srcLoc)) {
                java.util.List<MicroOp> loads = buildLoadToAOps(srcLoc, srcBinding);
                if (loads == null) return null;
                MicroOpSequence.Builder b = MicroOpSequence.builder();
                for (MicroOp o : loads) b.add(o);
                b.add(new MicroOp.Store(RegisterId.A, dstAddr));
                return b.build();
            }
            // MEM/ZP/CONST -> A -> DST
            MicroOp load = buildLoadToAOp(srcLoc, srcBinding);
            if (load == null) return null;
            return MicroOpSequence.builder()
                    .add(load)
                    .add(new MicroOp.Store(RegisterId.A, dstAddr))
                    .build();
        }

        return null;
    }

    private static MicroOpSequence scratchTransferSequence(ResourceNode from, ResourceNode to) {
        java.util.List<MicroOp> ops = ByteAssignGraphEdgeProvider.scratchTransferOps(from, to);
        if (ops == null) return null;
        MicroOpSequence.Builder b = MicroOpSequence.builder();
        for (MicroOp op : ops) b.add(op);
        return b.build();
    }

    /**
     * Convert a list of micro-ops to an ASM string via the given CPU target.
     * Returns null if ops is null or the result is empty.
     */
    private static String mopsToAsmString(java.util.List<MicroOp> ops, CpuTarget cpuTarget) {
        if (ops == null || ops.isEmpty()) return null;
        MicroOpSequence.Builder b = MicroOpSequence.builder();
        for (MicroOp op : ops) b.add(op);
        return cpuTarget.lowerAll(b.build()).toAsmBody();
    }

    /**
     * Build an ASM string that stores the accumulator (A) into the given byte destination.
     * Returns null for unsupported locations.
     */
    private static String buildStoreFromAString(
            AsmFragmentGeneratorLocation loc, String binding, CpuTarget cpuTarget) {
        MicroOp op;
        switch (loc) {
            case REG_X:    op = new MicroOp.Transfer(RegisterId.A, RegisterId.X); break;
            case REG_Y:    op = new MicroOp.Transfer(RegisterId.A, RegisterId.Y); break;
            case ZEROPAGE: op = new MicroOp.Store(RegisterId.A, Addr.zp(binding)); break;
            case MEMORY:   op = new MicroOp.Store(RegisterId.A, Addr.abs(binding)); break;
            default: return null;
        }
        return cpuTarget.lowerAll(MicroOpSequence.of(op)).toAsmBody();
    }

    /**
     * Build a micro-op that loads a value into the Y register from the given location.
     * Used as preamble for DerefIdx patterns where the index must be in Y.
     */
    private static MicroOp buildLoadYFromLoc(AsmFragmentGeneratorLocation loc, String binding) {
        switch (loc) {
            case ZEROPAGE: return new MicroOp.Load(RegisterId.Y, Addr.zp(binding));
            case MEMORY:   return new MicroOp.Load(RegisterId.Y, Addr.abs(binding));
            case CONSTANT: return new MicroOp.LoadImm(RegisterId.Y, "#{" + binding + "}");
            default:       return null;
        }
    }

    /** Build a one-step micro-op that loads src into A for Phase 1/5a byte assignment. */
    private static MicroOp buildLoadToAOp(
            AsmFragmentGeneratorLocation srcLoc, String srcBinding) {
        switch (srcLoc) {
            case REG_X:    return new MicroOp.Transfer(RegisterId.X, RegisterId.A);
            case REG_Y:    return new MicroOp.Transfer(RegisterId.Y, RegisterId.A);
            case MEMORY:   return new MicroOp.Load(RegisterId.A, Addr.abs(srcBinding));
            case ZEROPAGE: return new MicroOp.Load(RegisterId.A, Addr.zp(srcBinding));
            case CONSTANT: return new MicroOp.LoadImm(RegisterId.A, "#" + formatBinding(srcBinding));
            default:       return null;
        }
    }

    /** Multi-byte assignment lowering via micro-op IR (Stage M2 path). */
    static String generateMultiByteAssignBodyViaOps(
            AsmFragmentGeneratorLocation dstLoc, String dstBinding, int dstWidth,
            AsmFragmentGeneratorLocation srcLoc, String srcBinding, int srcWidth,
            CpuTarget cpuTarget) {

        int copyWidth = Math.min(dstWidth, srcWidth);
        MicroOpSequence.Builder b = MicroOpSequence.builder();

        for (int i = 0; i < copyWidth; i++) {
            MicroOp load = buildMultiByteLoadOp(srcLoc, srcBinding, i);
            MicroOp store = buildMultiByteStoreOp(dstLoc, dstBinding, i);
            if (load == null || store == null) return null;
            b.add(load).add(store);
        }

        if (dstWidth > srcWidth) {
            boolean dstIsZp = dstLoc == AsmFragmentGeneratorLocation.ZEROPAGE;
            b.add(new MicroOp.ZeroFillRun(dstBinding, dstIsZp, copyWidth, dstWidth - copyWidth));
        }

        return cpuTarget.lowerAll(b.build()).toAsmBody();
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

    private static MicroOp buildMultiByteStoreOp(
            AsmFragmentGeneratorLocation dstLoc, String dstBinding, int byteIndex) {
        switch (dstLoc) {
            case MEMORY:   return new MicroOp.Store(RegisterId.A, Addr.absOff(dstBinding, byteIndex));
            case ZEROPAGE: return new MicroOp.Store(RegisterId.A, Addr.zpOff(dstBinding, byteIndex));
            default:       return null;
        }
    }


    // --- Helpers ---

    /**
     * Check if a variable name represents a byte-size value.
     * Byte variables have prefixes like "vbu" (value byte unsigned), "vbs" (value byte signed).
     */
    static boolean isByteVar(String varName) {
        return varName.startsWith("vbu") || varName.startsWith("vbs");
    }

    /**
     * Check if a location is a Phase 1 location (simple registers, zeropage, memory, constant).
     */
    private static boolean isByteAssignLocation(AsmFragmentGeneratorLocation loc) {
        switch (loc) {
            case REG_A:
            case REG_X:
            case REG_Y:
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
        if (varName.endsWith("aa") || varName.endsWith("xx") || varName.endsWith("yy")) {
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
    // Phase 7: Indexed and Indirect Access (micro-op driven)
    // See [FRAG-VALIDATION] Phase 7 in manual/optimizations/fragment.md
    // =====================================================================

    /**
     * Decompose a Phase 7 location into a {@code (preamble, addr)} pair that
     * represents the addressing setup needed for any access (load, store, or
     * ALU data op).  The preamble micro-ops set up any scratch (pointer-prep,
     * {@code ldy #0}, {@code stx $ff; ldy $ff}) once; subsequent load/store/ALU
     * ops reuse the same {@code addr} without re-emitting the preamble.
     * <p>
     * Carrier register policy for {@code DEREF_MEM}: uses Y-via prep uniformly
     * (matches the on-disk fragment convention). {@code DEREF_MEM_Y} uses A-via
     * prep to preserve the live Y index.
     *
     * @param loc      Phase 7 location (or a simple location, which returns an empty preamble)
     * @param binding  binding name
     * @return the preamble + addr pair, or {@code null} if unsupported
     */
    private static java.util.Map.Entry<java.util.List<MicroOp>, Addr> buildP7PreambleAndAddr(
            AsmFragmentGeneratorLocation loc, String binding) {
        java.util.List<MicroOp> pre = new java.util.ArrayList<>();
        Addr addr;
        switch (loc) {
            case MEMORY:      addr = Addr.abs(binding); break;
            case ZEROPAGE:    addr = Addr.zp(binding); break;
            case IDX_CONST_X: addr = new Addr.AbsIdxX(binding); break;
            case IDX_CONST_Y: addr = new Addr.AbsIdxY(binding); break;
            case IDX_ZP_Y:    addr = new Addr.ZpIndY(binding); break;
            case IDX_ZP_X:
                pre.add(new MicroOp.RawAsm("stx $ff"));
                pre.add(new MicroOp.RawAsm("ldy $ff"));
                addr = new Addr.ZpIndY(binding); break;
            case DEREF_ZP:
                pre.add(new MicroOp.LoadImm(RegisterId.Y, "#0"));
                addr = new Addr.ZpIndY(binding); break;
            case DEREF_MEM:
                // Y-via prep: matches on-disk convention for every DEREF_MEM fragment.
                pre.add(new MicroOp.BuildZpPtrFromMem(binding, RegisterId.Y));
                pre.add(new MicroOp.LoadImm(RegisterId.Y, "#0"));
                addr = new Addr.ZpIndYLit("$fe"); break;
            case DEREF_MEM_Y:
                // A-via prep: Y is the live index and must be preserved.
                pre.add(new MicroOp.BuildZpPtrFromMem(binding, RegisterId.A));
                addr = new Addr.ZpIndYLit("$fe"); break;
            default:
                return null;
        }
        return new java.util.AbstractMap.SimpleEntry<>(pre, addr);
    }

    /**
     * Build the micro-op sequence that loads the byte at {@code (srcLoc, srcBinding)}
     * into A.  Covers every Phase 1 and Phase 7 source location in a single
     * composable list.  Callers must concatenate the result in emission order.
     * <p>
     * (e.g. choice of carrier register in pointer-prep); in the common load-then-use
     * case it is {@code false} (A is being produced, so it is dead at entry).
     *
     * @param srcLoc     source location
     * @param srcBinding source binding name (or {@code null} for registers)
     * @return the micro-op list, or {@code null} if unsupported
     */
    static java.util.List<MicroOp> buildLoadToAOps(
            AsmFragmentGeneratorLocation srcLoc, String srcBinding) {
        java.util.List<MicroOp> ops = new java.util.ArrayList<>();
        switch (srcLoc) {
            case REG_A:
                return ops; // no-op
            case REG_X:
                ops.add(new MicroOp.Transfer(RegisterId.X, RegisterId.A)); return ops;
            case REG_Y:
                ops.add(new MicroOp.Transfer(RegisterId.Y, RegisterId.A)); return ops;
            case CONSTANT:
                ops.add(new MicroOp.LoadImm(RegisterId.A, "#" + formatBinding(srcBinding))); return ops;
            default:
                // Phase 1 memory + all Phase 7 locations: decompose via preamble+addr
                java.util.Map.Entry<java.util.List<MicroOp>, Addr> pa =
                        buildP7PreambleAndAddr(srcLoc, srcBinding);
                if (pa == null) return null;
                ops.addAll(pa.getKey());
                ops.add(new MicroOp.Load(RegisterId.A, pa.getValue()));
                return ops;
        }
    }

    /**
     * Build the micro-op sequence that stores A into {@code (dstLoc, dstBinding)}.
     * Covers every Phase 7 destination location. A is assumed <em>live</em> at entry.
     * For {@code DEREF_MEM_Y} this saves+restores Y around the pointer-prep.
     *
     * @param dstLoc     destination location
     * @param dstBinding destination binding name (or {@code null} for registers)
     * @return the micro-op list, or {@code null} if unsupported
     */
    static java.util.List<MicroOp> buildStoreFromAOps(
            AsmFragmentGeneratorLocation dstLoc, String dstBinding) {
        java.util.List<MicroOp> ops = new java.util.ArrayList<>();
        // DEREF_MEM_Y-live-A-and-Y needs Y-save/restore around the Y-via prep.
        if (dstLoc == AsmFragmentGeneratorLocation.DEREF_MEM_Y) {
            ops.add(new MicroOp.RawAsm("sty $fd"));
            ops.add(new MicroOp.BuildZpPtrFromMem(dstBinding, RegisterId.Y));
            ops.add(new MicroOp.RawAsm("ldy $fd"));
            ops.add(new MicroOp.Store(RegisterId.A, new Addr.ZpIndYLit("$fe")));
            return ops;
        }
        java.util.Map.Entry<java.util.List<MicroOp>, Addr> pa =
                buildP7PreambleAndAddr(dstLoc, dstBinding);
        if (pa == null) return null;
        ops.addAll(pa.getKey());
        ops.add(new MicroOp.Store(RegisterId.A, pa.getValue()));
        return ops;
    }

    /**
     * Phase 7 dispatcher for assignments where the LHS is a Phase 7 location
     * (DerefIdx / DerefSimple).  Handles:
     * <ol>
     *   <li><b>Assign-store</b>: {@code P7 = (reg | const)} â€” load src to A (if not already A)
     *       + store A to P7.</li>
     *   <li><b>Assign-cross-simple</b>: {@code P7 = P7'} â€” for {@code IDX_CONST_X â†” IDX_CONST_Y}
     *       (swap index register; same {@code {c}} base). Cross-mem and cross-zp-ptr
      *       cases with distinct bindings are deferred (Phase 20).</li>
     *   <li><b>In-place inc/dec</b>: {@code P7 = _inc_P7 / _dec_P7} on the <em>same</em>
     *       expression, or {@code P7 = P7 _plus_1 / _minus_1}.</li>
     *   <li><b>Alu RMW (same-ptr)</b>: {@code P7 = P7 op RHS} where LHS equals left operand.</li>
     *   <li><b>Pbuc1-derefidx-vbuaa</b>: special case where index is A â€” {@code tax; sta {c},x}.</li>
     * </ol>
     *
     * @return the generated fragment template, or {@code null} if unsupported
     */
    private static AsmFragmentTemplate generateIndexedDerefAssignment(
            AsmFragmentSignatureExpr lValue, AsmFragmentSignatureExpr rValue,
            String sigName, TargetCpu targetCpu) {

        // -------- Special: pbuc1_derefidx_vbuaa = vbuaa  --> tax; sta {c1},x --
        // resolveOperand does not currently model ptr=CONSTANT & idx=REG_A.
        if (lValue instanceof AsmFragmentSignatureExpr.DerefIdx
                && rValue instanceof AsmFragmentSignatureExpr.Variable) {
            AsmFragmentSignatureExpr.DerefIdx di = (AsmFragmentSignatureExpr.DerefIdx) lValue;
            if (di.getPointer() instanceof AsmFragmentSignatureExpr.Variable
                    && di.getIndex() instanceof AsmFragmentSignatureExpr.Variable) {
                String ptrName = ((AsmFragmentSignatureExpr.Variable) di.getPointer()).getName();
                String idxName = ((AsmFragmentSignatureExpr.Variable) di.getIndex()).getName();
                String rhsName = ((AsmFragmentSignatureExpr.Variable) rValue).getName();
                AsmFragmentGeneratorLocation pLoc = AsmFragmentGeneratorLocation.fromSignatureVar(ptrName);
                AsmFragmentGeneratorLocation iLoc = AsmFragmentGeneratorLocation.fromSignatureVar(idxName);
                AsmFragmentGeneratorLocation rLoc = AsmFragmentGeneratorLocation.fromSignatureVar(rhsName);
                if (pLoc == AsmFragmentGeneratorLocation.CONSTANT
                        && iLoc == AsmFragmentGeneratorLocation.REG_A
                        && rLoc == AsmFragmentGeneratorLocation.REG_A) {
                    java.util.List<MicroOp> out = new java.util.ArrayList<>();
                    out.add(new MicroOp.Transfer(RegisterId.A, RegisterId.X));
                    out.add(new MicroOp.Store(RegisterId.A, new Addr.AbsIdxX(extractBinding(ptrName))));
                    return emitIndexedDeref(out, sigName, targetCpu);
                }
            }
        }

        // Item 2: pbum1_derefidx_vbuc1 = (vbuaa | pbum1_derefidx_vbuyy)
        // (DEREF_MEM_C LHS â€” not modelled by resolveOperand).
        {
            AsmFragmentTemplate t = tryGenerateMemPtrConstIdxStore(lValue, rValue, sigName, targetCpu);
            if (t != null) return t;
        }

        // Item 1: cross-pointer mem-mem (DEREF_MEM_Y = DEREF_MEM_Y [op c]).
        // Slot policy is per-shape; assign-cross uses dst->$fc/src->$fe;
        // ALU-RMW uses dst->$fe/src->$fc.
        {
            AsmFragmentTemplate t = tryGenerateCrossMemMemY(lValue, rValue, sigName, targetCpu);
            if (t != null) return t;
        }

        // -------- Special: pbuc1_derefidx_(pbuz1_derefidx_vbuc2) = rhs ----
        // Destination outer index is itself a computed dereference.
        // resolveOperand cannot model DerefIdx-inside-DerefIdx for the index,
        // so we handle it here directly.
        if (lValue instanceof AsmFragmentSignatureExpr.DerefIdx) {
            AsmFragmentSignatureExpr.DerefIdx outerDi = (AsmFragmentSignatureExpr.DerefIdx) lValue;
            if (outerDi.getIndex() instanceof AsmFragmentSignatureExpr.DerefIdx) {
                AsmFragmentTemplate t = tryGenerateComputedIdxStore(outerDi, rValue, sigName, targetCpu);
                if (t != null) return t;
            }
        }

        ResolvedOperand dst = resolveOperand(lValue);
        if (dst == null || !isIndexedDerefLocation(dst.location) || dst.binding == null) return null;

        // -------- Assign-store: RHS is a simple variable -------------------
        if (rValue instanceof AsmFragmentSignatureExpr.Variable) {
            String rhsName = ((AsmFragmentSignatureExpr.Variable) rValue).getName();
            AsmFragmentGeneratorLocation rLoc = AsmFragmentGeneratorLocation.fromSignatureVar(rhsName);
            if (rLoc == null || !isByteVar(rhsName)) return null;
            String rBinding = extractBinding(rhsName);
            java.util.List<MicroOp> out = new java.util.ArrayList<>(dst.preamble);
            if (rLoc != AsmFragmentGeneratorLocation.REG_A) {
                java.util.List<MicroOp> loadOps = buildLoadToAOps(rLoc, rBinding);
                if (loadOps == null) return null;
                out.addAll(loadOps);
            }
            java.util.List<MicroOp> storeOps = buildStoreFromAOps(dst.location, dst.binding);
            if (storeOps == null) return null;
            out.addAll(storeOps);
            return emitIndexedDeref(out, sigName, targetCpu);
        }

        // -------- Assign-cross-simple: RHS is another Phase 7 expression ---
        if (rValue instanceof AsmFragmentSignatureExpr.DerefIdx
                || rValue instanceof AsmFragmentSignatureExpr.DerefSimple) {
            ResolvedOperand src = resolveOperand(rValue);
            if (src == null || !isIndexedDerefLocation(src.location)) return null;
            // Only allow pairs whose preambles don't conflict on ZP scratch.
            // IDX_CONST_X/IDX_CONST_Y pair: no preamble â†’ always safe.
            boolean bothIdxConst =
                    (dst.location == AsmFragmentGeneratorLocation.IDX_CONST_X
                            || dst.location == AsmFragmentGeneratorLocation.IDX_CONST_Y)
                    && (src.location == AsmFragmentGeneratorLocation.IDX_CONST_X
                            || src.location == AsmFragmentGeneratorLocation.IDX_CONST_Y);
            if (!bothIdxConst) return null; // cross-mem/cross-zp deferred
            java.util.List<MicroOp> out = new java.util.ArrayList<>();
            java.util.List<MicroOp> loadOps = buildLoadToAOps(src.location, src.binding);
            if (loadOps == null) return null;
            out.addAll(loadOps);
            java.util.List<MicroOp> storeOps = buildStoreFromAOps(dst.location, dst.binding);
            if (storeOps == null) return null;
            out.addAll(storeOps);
            return emitIndexedDeref(out, sigName, targetCpu);
        }

        // -------- In-place inc/dec --------
        if (rValue instanceof AsmFragmentSignatureExpr.Unary) {
            AsmFragmentSignatureExpr.Unary un = (AsmFragmentSignatureExpr.Unary) rValue;
            boolean isInc = un.getOperator() == Operators.INCREMENT;
            boolean isDec = un.getOperator() == Operators.DECREMENT;
            if ((isInc || isDec) && exprsEqual(un.getOperand(), lValue)) {
                return emitIndexedDerefInPlaceIncDec(dst, isInc, sigName, targetCpu);
            }
        }

        // -------- RMW: P7 = P7 op RHS -----
        if (rValue instanceof AsmFragmentSignatureExpr.Binary) {
            AsmFragmentSignatureExpr.Binary bin = (AsmFragmentSignatureExpr.Binary) rValue;
            OperatorBinary op = bin.getOperator();
            AsmFragmentGeneratorAluOp aluOp = AsmFragmentGeneratorAluOp.fromOperator(op);
            if (aluOp != null && exprsEqual(bin.getLeft(), lValue)) {
                // P7 = P7 _plus_1 / _minus_1 â†’ in-place inc/dec
                if (bin.getRight() instanceof AsmFragmentSignatureExpr.Number) {
                    String n = ((AsmFragmentSignatureExpr.Number) bin.getRight()).getName();
                    if ("1".equals(n) && (aluOp == AsmFragmentGeneratorAluOp.PLUS
                            || aluOp == AsmFragmentGeneratorAluOp.MINUS)) {
                        return emitIndexedDerefInPlaceIncDec(dst, aluOp == AsmFragmentGeneratorAluOp.PLUS,
                                sigName, targetCpu);
                    }
                }
                // General RMW
                return emitIndexedDerefRmw(dst, aluOp, bin.getRight(), sigName, targetCpu);
            } else if (aluOp != null) {
                // Non-RMW: P7_dst = left OP right (dst differs from left operand)
                // e.g. pbuc1_derefidx_vbuz1 = pbuz2_derefidx_vbuz1 band pbuz3_derefidx_vbuc2
                AsmFragmentTemplate t = emitIndexedDerefBinaryNonRmw(
                        dst, aluOp, bin.getLeft(), bin.getRight(), sigName, targetCpu);
                if (t != null) return t;
            }
        }

        return null;
    }

    /**
     * Handle: {@code pbuc1_derefidx_(pbuz1_derefidx_vbuc2) = rhsExpr}
     * <p>
     * The destination outer index is a computed byte value (result of an inner
     * ZP-indirect dereference). Strategy:
     * <ol>
     *   <li>Load RHS into A (via RHS preamble + load ops).</li>
     *   <li>Save A to X (TAX) — X is the temporary; RHS must not be REG_X.</li>
     *   <li>Set Y = inner-idx constant (LDY #{c2}).</li>
     *   <li>Load A = inner-ptr[inner-idx] (LDA ({z}),y).</li>
     *   <li>Transfer A to Y (TAY) — outer index now in Y.</li>
     *   <li>Restore A from X (TXA).</li>
     *   <li>Store A to outer-ptr,Y (STA {c1},y).</li>
     * </ol>
     * Assembly for {@code pbuc1_derefidx_(pbuz1_derefidx_vbuc2)=pbuz1_derefidx_vbuc3}:
     * <pre>
     *   ldy #{c3}
     *   lda ({z1}),y
     *   tax
     *   ldy #{c2}
     *   lda ({z1}),y
     *   tay
     *   txa
     *   sta {c1},y
     * </pre>
     */
    private static AsmFragmentTemplate tryGenerateComputedIdxStore(
            AsmFragmentSignatureExpr.DerefIdx outerDI,
            AsmFragmentSignatureExpr rhsExpr,
            String sigName, TargetCpu targetCpu) {
        // Outer pointer must be a CONSTANT (pbuc1)
        if (!(outerDI.getPointer() instanceof AsmFragmentSignatureExpr.Variable)) return null;
        String outerPtrName = ((AsmFragmentSignatureExpr.Variable) outerDI.getPointer()).getName();
        AsmFragmentGeneratorLocation outerPtrLoc = AsmFragmentGeneratorLocation.fromSignatureVar(outerPtrName);
        if (outerPtrLoc != AsmFragmentGeneratorLocation.CONSTANT) return null;
        String outerPtrBinding = extractBinding(outerPtrName);
        // Inner index must be a DerefIdx(ZP ptr, CONSTANT idx) — i.e. pbuz_derefidx_vbuc
        if (!(outerDI.getIndex() instanceof AsmFragmentSignatureExpr.DerefIdx)) return null;
        AsmFragmentSignatureExpr.DerefIdx innerDI = (AsmFragmentSignatureExpr.DerefIdx) outerDI.getIndex();
        if (!(innerDI.getPointer() instanceof AsmFragmentSignatureExpr.Variable)) return null;
        if (!(innerDI.getIndex() instanceof AsmFragmentSignatureExpr.Variable)) return null;
        String innerPtrName = ((AsmFragmentSignatureExpr.Variable) innerDI.getPointer()).getName();
        String innerIdxName = ((AsmFragmentSignatureExpr.Variable) innerDI.getIndex()).getName();
        AsmFragmentGeneratorLocation innerPtrLoc = AsmFragmentGeneratorLocation.fromSignatureVar(innerPtrName);
        AsmFragmentGeneratorLocation innerIdxLoc = AsmFragmentGeneratorLocation.fromSignatureVar(innerIdxName);
        if (innerPtrLoc != AsmFragmentGeneratorLocation.ZEROPAGE) return null;
        if (innerIdxLoc != AsmFragmentGeneratorLocation.CONSTANT) return null;
        String innerPtrBinding = extractBinding(innerPtrName);
        String innerIdxBinding = extractBinding(innerIdxName);
        // Resolve RHS — must be loadable into A without using X (X is our temp)
        ResolvedOperand rhsOp = resolveOperand(rhsExpr);
        if (rhsOp == null) return null;
        if (rhsOp.location == AsmFragmentGeneratorLocation.REG_X) return null;
        java.util.List<MicroOp> rhsLoadOps = buildLoadToAOps(rhsOp.location, rhsOp.binding);
        if (rhsLoadOps == null) return null;
        java.util.List<MicroOp> out = new java.util.ArrayList<>();
        // 1. RHS preamble (e.g. ldy #{c3}) + load RHS into A (e.g. lda ({z1}),y)
        out.addAll(rhsOp.preamble);
        out.addAll(rhsLoadOps);
        // 2. Save A to X: tax
        out.add(new MicroOp.Transfer(RegisterId.A, RegisterId.X));
        // 3. Load inner index constant into Y: ldy #{c2}
        MicroOp ldyInner = buildLoadYFromLoc(innerIdxLoc, innerIdxBinding);
        if (ldyInner == null) return null;
        out.add(ldyInner);
        // 4. Load inner ZP-deref value into A: lda ({z_inner}),y
        out.add(new MicroOp.Load(RegisterId.A, new Addr.ZpIndY(innerPtrBinding)));
        // 5. Transfer A (computed outer index) to Y: tay
        out.add(new MicroOp.Transfer(RegisterId.A, RegisterId.Y));
        // 6. Restore RHS value from X: txa
        out.add(new MicroOp.Transfer(RegisterId.X, RegisterId.A));
        // 7. Store to outer constant array indexed by Y: sta {c1},y
        out.add(new MicroOp.Store(RegisterId.A, new Addr.AbsIdxY(outerPtrBinding)));
        return emitIndexedDeref(out, sigName, targetCpu);
    }

    /**
     * Emit a non-RMW binary operation with a Phase 7 destination:
     * {@code P7_dst = left OP right}, where {@code dst} is NOT the same expression as {@code left}.
     * <p>
     * Sequence emitted:
     * <ol>
     *   <li>Left preamble (e.g. {@code ldy {z1}}) + load left into A.</li>
     *   <li>Right preamble (e.g. {@code ldy #{c2}}) + ALU op (A = A OP right).</li>
     *   <li>Dst preamble (e.g. {@code ldy {z1}}) + store A to dst.</li>
     * </ol>
     * <p>
     * Guard: skipped when the right preamble uses A (Transfer from A), since A
     * is occupied by the left value after loading.
     */
    private static AsmFragmentTemplate emitIndexedDerefBinaryNonRmw(
            ResolvedOperand dst,
            AsmFragmentGeneratorAluOp aluOp,
            AsmFragmentSignatureExpr leftExpr,
            AsmFragmentSignatureExpr rightExpr,
            String sigName,
            TargetCpu targetCpu) {
        ResolvedOperand leftOp = resolveOperand(leftExpr);
        if (leftOp == null) return null;
        ResolvedOperand rightOp = resolveOperand(rightExpr);
        if (rightOp == null) return null;
        // Right must be a valid ALU source
        if (!isAluOperandLocation(rightOp.location)) return null;
        // Right operand must not be REG_A (A is occupied by left's value)
        if (rightOp.location == AsmFragmentGeneratorLocation.REG_A) return null;
        // Right preamble must not use A (Transfer from A clobbers the loaded left value)
        for (MicroOp preOp : rightOp.preamble) {
            if (preOp instanceof MicroOp.Transfer
                    && ((MicroOp.Transfer) preOp).src() == RegisterId.A) return null;
        }
        // Load left into A
        java.util.List<MicroOp> leftLoadOps = buildLoadToAOps(leftOp.location, leftOp.binding);
        if (leftLoadOps == null) return null;
        // Build ALU sequence (A = A OP right) – preamble ops for right come from rightOp.preamble
        MicroOpSequence aluSeq = buildByteAluSequence(aluOp, rightOp.location, rightOp.binding, rightOp.immediateValue);
        if (aluSeq == null) return null;
        // Store A to dst
        java.util.List<MicroOp> storeOps = buildStoreFromAOps(dst.location, dst.binding);
        if (storeOps == null) return null;
        // Assemble the full micro-op sequence
        java.util.List<MicroOp> out = new java.util.ArrayList<>();
        out.addAll(leftOp.preamble);   // e.g. ldy {z1}
        out.addAll(leftLoadOps);       // e.g. lda ({z2}),y
        out.addAll(rightOp.preamble);  // e.g. ldy #{c2}
        out.addAll(aluSeq.getOps());   // e.g. and ({z3}),y
        out.addAll(dst.preamble);      // e.g. ldy {z1}
        out.addAll(storeOps);          // e.g. sta {c1},y
        return emitIndexedDeref(out, sigName, targetCpu);
    }

    /**
     * Emit the in-place inc/dec micro-op sequence for a Phase 7 destination.
     * <ul>
     *   <li>{@code IDX_CONST_X}: native {@code inc {c},x} / {@code dec {c},x}.</li>
     *   <li>All other Phase 7 locations: load A â†’ {@code clc/adc #1} / {@code sec/sbc #1}
     *       â†’ store A, with the addressing preamble emitted once and reused by
     *       both load and store.</li>
     * </ul>
     * Note: {@code inc abs,y} / {@code dec abs,y} are <em>not</em> valid 6502
     * instructions, so {@code IDX_CONST_Y} also goes through the RMW path.
     */
    private static AsmFragmentTemplate emitIndexedDerefInPlaceIncDec(
            ResolvedOperand dst, boolean isInc, String sigName, TargetCpu targetCpu) {
        java.util.List<MicroOp> out = new java.util.ArrayList<>();
        if (dst.location == AsmFragmentGeneratorLocation.IDX_CONST_X) {
            Addr a = new Addr.AbsIdxX(dst.binding);
            out.add(isInc ? new MicroOp.Inc(a) : new MicroOp.Dec(a));
            return emitIndexedDeref(out, sigName, targetCpu);
        }
        // All other locations: load-modify-store, reusing the preamble.
        java.util.Map.Entry<java.util.List<MicroOp>, Addr> pa =
                buildP7PreambleAndAddr(dst.location, dst.binding);
        if (pa == null) return null;
        out.addAll(pa.getKey());
        out.add(new MicroOp.Load(RegisterId.A, pa.getValue()));
        if (isInc) {
            out.add(new MicroOp.Clc());
            out.add(new MicroOp.Adc(Addr.imm("#1")));
        } else {
            out.add(new MicroOp.Sec());
            out.add(new MicroOp.Sbc(Addr.imm("#1")));
        }
        out.add(new MicroOp.Store(RegisterId.A, pa.getValue()));
        return emitIndexedDeref(out, sigName, targetCpu);
    }

    /**
     * Emit a same-pointer RMW: {@code P7 = P7 op RHS}.
     * <ul>
     *   <li>If RHS == REG_A (op commutative): {@code preamble; alu P7addr; sta P7addr}
     *       (A already holds the value â€” no load needed).</li>
     *   <li>If RHS == CONSTANT / MEMORY / ZEROPAGE: {@code preamble; lda P7addr;
     *       carry; alu #RHS; sta P7addr} (load P7 first, then combine with RHS).</li>
     *   <li>Other RHS locations: deferred.</li>
     * </ul>
     */
    private static AsmFragmentTemplate emitIndexedDerefRmw(
            ResolvedOperand dst, AsmFragmentGeneratorAluOp aluOp,
            AsmFragmentSignatureExpr rhsExpr, String sigName, TargetCpu targetCpu) {
        ResolvedOperand rhs = resolveOperand(rhsExpr);
        if (rhs == null) return null;

        java.util.Map.Entry<java.util.List<MicroOp>, Addr> pa =
                buildP7PreambleAndAddr(dst.location, dst.binding);
        if (pa == null) return null;

        java.util.List<MicroOp> out = new java.util.ArrayList<>(pa.getKey());

        if (rhs.location == AsmFragmentGeneratorLocation.REG_A) {
            if (!aluOp.isCommutative()) return null;
            if (aluOp.getCarrySetup() != null) out.add(aluCarrySetupOpP7(aluOp));
            out.add(aluDataOp(aluOp, pa.getValue()));
            out.add(new MicroOp.Store(RegisterId.A, pa.getValue()));
            return emitIndexedDeref(out, sigName, targetCpu);
        }
        if (rhs.location == AsmFragmentGeneratorLocation.CONSTANT
                || rhs.location == AsmFragmentGeneratorLocation.MEMORY
                || rhs.location == AsmFragmentGeneratorLocation.ZEROPAGE) {
            out.add(new MicroOp.Load(RegisterId.A, pa.getValue()));
            if (aluOp.getCarrySetup() != null) out.add(aluCarrySetupOpP7(aluOp));
            Addr rhsAddr;
            if (rhs.immediateValue != null) {
                rhsAddr = Addr.imm("#" + rhs.immediateValue);
            } else if (rhs.location == AsmFragmentGeneratorLocation.CONSTANT) {
                rhsAddr = Addr.imm("#{" + rhs.binding + "}");
            } else if (rhs.location == AsmFragmentGeneratorLocation.MEMORY) {
                rhsAddr = Addr.abs(rhs.binding);
            } else {
                rhsAddr = Addr.zp(rhs.binding);
            }
            out.add(aluDataOp(aluOp, rhsAddr));
            out.add(new MicroOp.Store(RegisterId.A, pa.getValue()));
            return emitIndexedDeref(out, sigName, targetCpu);
        }
        return null;
    }

    /** Lower the Phase 7 micro-op list and wrap it as a fragment template. */
    private static AsmFragmentTemplate emitIndexedDeref(
            java.util.List<MicroOp> ops, String sigName, TargetCpu targetCpu) {
        MicroOpSequence.Builder b = MicroOpSequence.builder();
        for (MicroOp op : ops) b.add(op);
        String body = CpuTargetRegistry.of(targetCpu).lowerAll(b.build()).toAsmBody();
        return new AsmFragmentTemplate(sigName, body, targetCpu);
    }

    private static MicroOp aluCarrySetupOpP7(AsmFragmentGeneratorAluOp aluOp) {
        switch (aluOp) {
            case PLUS:  return new MicroOp.Clc();
            case MINUS: return new MicroOp.Sec();
            default:    return null;
        }
    }


    // =====================================================================
    // Phase 7 â€” Item 3: byte-extraction RHS (`_byte` / `_byte0` / `_byte1`)
    // =====================================================================

    /** Returns 0 for _byte/_byte0, 1 for _byte1, 2/3 for _byte2/_byte3; -1 otherwise. */
    private static int byteExtractOffsetForP7(OperatorUnary op) {
        if (op == Operators.CAST_BYTE || op == Operators.BYTE0) return 0;
        if (op == Operators.BYTE1) return 1;
        if (op == Operators.BYTE2) return 2;
        if (op == Operators.BYTE3) return 3;
        return -1;
    }

    /**
     * Try to generate vbuaa = _byte{N}_<P7> (byte extraction from an indexed/indirect
     * Phase 7 location). Returns null if not applicable so callers fall through.
     */
    private static AsmFragmentTemplate tryGenerateByteExtractFromIndexedDeref(
            AsmFragmentSignatureExpr.Variable dstVar,
            AsmFragmentSignatureExpr.Unary unaryExpr,
            String sigName, TargetCpu targetCpu) {
        int off = byteExtractOffsetForP7(unaryExpr.getOperator());
        if (off < 0) return null;
        AsmFragmentSignatureExpr inner = unaryExpr.getOperand();
        if (!(inner instanceof AsmFragmentSignatureExpr.DerefIdx)
                && !(inner instanceof AsmFragmentSignatureExpr.DerefSimple)) return null;
        AsmFragmentGeneratorLocation dstLoc =
                AsmFragmentGeneratorLocation.fromSignatureVar(dstVar.getName());
        if (dstLoc != AsmFragmentGeneratorLocation.REG_A) return null;

        java.util.List<MicroOp> out = new java.util.ArrayList<>();

        // Special: DerefIdx(ptr=ZEROPAGE, idx=CONSTANT) â€” not in resolveOperand.
        // Pattern: vbuaa=_byte{N}_pwuz1_derefidx_vbuc1 -> ldy #{c}[+N]; lda ({z}),y
        if (inner instanceof AsmFragmentSignatureExpr.DerefIdx) {
            AsmFragmentSignatureExpr.DerefIdx di = (AsmFragmentSignatureExpr.DerefIdx) inner;
            if (di.getPointer() instanceof AsmFragmentSignatureExpr.Variable
                    && di.getIndex() instanceof AsmFragmentSignatureExpr.Variable) {
                String ptrName = ((AsmFragmentSignatureExpr.Variable) di.getPointer()).getName();
                String idxName = ((AsmFragmentSignatureExpr.Variable) di.getIndex()).getName();
                AsmFragmentGeneratorLocation ptrLoc = AsmFragmentGeneratorLocation.fromSignatureVar(ptrName);
                AsmFragmentGeneratorLocation idxLoc = AsmFragmentGeneratorLocation.fromSignatureVar(idxName);
                if (ptrLoc == AsmFragmentGeneratorLocation.ZEROPAGE
                        && idxLoc == AsmFragmentGeneratorLocation.CONSTANT) {
                    String ptrBinding = extractBinding(ptrName);
                    String idxBinding = extractBinding(idxName);
                    String imm = "#{" + idxBinding + "}" + (off > 0 ? "+" + off : "");
                    out.add(new MicroOp.LoadImm(RegisterId.Y, imm));
                    out.add(new MicroOp.Load(RegisterId.A, new Addr.ZpIndY(ptrBinding)));
                    return emitIndexedDeref(out, sigName, targetCpu);
                }
            }
        }

        ResolvedOperand src = resolveOperand(inner);
        if (src == null) return null;
        java.util.List<MicroOp> loadOps = buildLoadToAOpsWithByteOffset(
                src.location, src.binding, off);
        if (loadOps == null) return null;
        out.addAll(loadOps);
        return emitIndexedDeref(out, sigName, targetCpu);
    }

    /** Load (loc, binding) + byteOffset into A. */
    private static java.util.List<MicroOp> buildLoadToAOpsWithByteOffset(
            AsmFragmentGeneratorLocation loc, String binding, int byteOffset) {
        if (byteOffset == 0) return buildLoadToAOps(loc, binding);
        java.util.List<MicroOp> ops = new java.util.ArrayList<>();
        switch (loc) {
            case IDX_CONST_X:
                ops.add(new MicroOp.Load(RegisterId.A, new Addr.AbsIdxXOff(binding, byteOffset)));
                return ops;
            case IDX_CONST_Y:
                ops.add(new MicroOp.Load(RegisterId.A, new Addr.AbsIdxYOff(binding, byteOffset)));
                return ops;
            case IDX_ZP_Y:
                for (int i = 0; i < byteOffset; i++) ops.add(new MicroOp.RawAsm("iny"));
                ops.add(new MicroOp.Load(RegisterId.A, new Addr.ZpIndY(binding)));
                return ops;
            default:
                return null;
        }
    }

    // =====================================================================
    // Phase 7 â€” Item 2: pbum1_derefidx_vbuc1 = (vbuaa | pbum*_derefidx_vbuyy)
    // =====================================================================

    private static AsmFragmentTemplate tryGenerateMemPtrConstIdxStore(
            AsmFragmentSignatureExpr lValue, AsmFragmentSignatureExpr rValue,
            String sigName, TargetCpu targetCpu) {
        if (!(lValue instanceof AsmFragmentSignatureExpr.DerefIdx)) return null;
        AsmFragmentSignatureExpr.DerefIdx lDi = (AsmFragmentSignatureExpr.DerefIdx) lValue;
        if (!(lDi.getPointer() instanceof AsmFragmentSignatureExpr.Variable)) return null;
        if (!(lDi.getIndex() instanceof AsmFragmentSignatureExpr.Variable)) return null;
        String lPtrName = ((AsmFragmentSignatureExpr.Variable) lDi.getPointer()).getName();
        String lIdxName = ((AsmFragmentSignatureExpr.Variable) lDi.getIndex()).getName();
        if (AsmFragmentGeneratorLocation.fromSignatureVar(lPtrName)
                != AsmFragmentGeneratorLocation.MEMORY) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(lIdxName)
                != AsmFragmentGeneratorLocation.CONSTANT) return null;
        String mBinding = extractBinding(lPtrName);
        String cBinding = extractBinding(lIdxName);

        // Shape 1: =vbuaa  (A live, Y carrier)
        if (rValue instanceof AsmFragmentSignatureExpr.Variable) {
            String rhsName = ((AsmFragmentSignatureExpr.Variable) rValue).getName();
            if (AsmFragmentGeneratorLocation.fromSignatureVar(rhsName)
                    != AsmFragmentGeneratorLocation.REG_A) return null;
            java.util.List<MicroOp> out = new java.util.ArrayList<>();
            out.add(new MicroOp.BuildZpPtrFromMem(mBinding, RegisterId.Y));
            out.add(new MicroOp.LoadImm(RegisterId.Y, "#{" + cBinding + "}"));
            out.add(new MicroOp.Store(RegisterId.A, new Addr.ZpIndYLit("$fe")));
            return emitIndexedDeref(out, sigName, targetCpu);
        }

        // Shape 2: =pbum_derefidx_vbuyy (same ptr) â€” Y live, A carrier
        if (rValue instanceof AsmFragmentSignatureExpr.DerefIdx) {
            AsmFragmentSignatureExpr.DerefIdx rDi = (AsmFragmentSignatureExpr.DerefIdx) rValue;
            if (!(rDi.getPointer() instanceof AsmFragmentSignatureExpr.Variable)) return null;
            if (!(rDi.getIndex() instanceof AsmFragmentSignatureExpr.Variable)) return null;
            String rPtrName = ((AsmFragmentSignatureExpr.Variable) rDi.getPointer()).getName();
            String rIdxName = ((AsmFragmentSignatureExpr.Variable) rDi.getIndex()).getName();
            if (AsmFragmentGeneratorLocation.fromSignatureVar(rPtrName)
                    != AsmFragmentGeneratorLocation.MEMORY) return null;
            if (!mBinding.equals(extractBinding(rPtrName))) return null;
            if (AsmFragmentGeneratorLocation.fromSignatureVar(rIdxName)
                    != AsmFragmentGeneratorLocation.REG_Y) return null;
            java.util.List<MicroOp> out = new java.util.ArrayList<>();
            out.add(new MicroOp.BuildZpPtrFromMem(mBinding, RegisterId.A));
            out.add(new MicroOp.Load(RegisterId.A, new Addr.ZpIndYLit("$fe")));
            out.add(new MicroOp.LoadImm(RegisterId.Y, "#{" + cBinding + "}"));
            out.add(new MicroOp.Store(RegisterId.A, new Addr.ZpIndYLit("$fe")));
            return emitIndexedDeref(out, sigName, targetCpu);
        }
        return null;
    }

    // =====================================================================
    // Phase 7 â€” Item 1: cross-pointer mem-mem (DEREF_MEM_Y = DEREF_MEM_Y [op c])
    // =====================================================================

    private static AsmFragmentTemplate tryGenerateCrossMemMemY(
            AsmFragmentSignatureExpr lValue, AsmFragmentSignatureExpr rValue,
            String sigName, TargetCpu targetCpu) {
        String dstBinding = matchMemDerefIdxY(lValue);
        if (dstBinding == null) return null;

        // Shape A: assign-cross â€” RHS=DerefIdx(MEM ptr', REG_Y), distinct binding.
        if (rValue instanceof AsmFragmentSignatureExpr.DerefIdx) {
            String srcBinding = matchMemDerefIdxY(rValue);
            if (srcBinding == null || srcBinding.equals(dstBinding)) return null;
            java.util.List<MicroOp> out = new java.util.ArrayList<>();
            out.add(new MicroOp.BuildZpPtrAt(dstBinding, RegisterId.A, "$fc", "$fd"));
            out.add(new MicroOp.BuildZpPtrAt(srcBinding, RegisterId.A, "$fe", "$ff"));
            out.add(new MicroOp.Load(RegisterId.A, new Addr.ZpIndYLit("$fe")));
            out.add(new MicroOp.Store(RegisterId.A, new Addr.ZpIndYLit("$fc")));
            return emitIndexedDeref(out, sigName, targetCpu);
        }

        // Shape B: ALU-RMW with constant â€” RHS=Binary(left=DerefIdx(MEM, Y), op, right=CONST).
        if (rValue instanceof AsmFragmentSignatureExpr.Binary) {
            AsmFragmentSignatureExpr.Binary bin = (AsmFragmentSignatureExpr.Binary) rValue;
            AsmFragmentGeneratorAluOp aluOp = AsmFragmentGeneratorAluOp.fromOperator(bin.getOperator());
            if (aluOp == null) return null;
            String srcBinding = matchMemDerefIdxY(bin.getLeft());
            if (srcBinding == null || srcBinding.equals(dstBinding)) return null;
            if (!(bin.getRight() instanceof AsmFragmentSignatureExpr.Variable)) return null;
            String rhsName = ((AsmFragmentSignatureExpr.Variable) bin.getRight()).getName();
            if (AsmFragmentGeneratorLocation.fromSignatureVar(rhsName)
                    != AsmFragmentGeneratorLocation.CONSTANT) return null;
            String cBinding = extractBinding(rhsName);
            java.util.List<MicroOp> out = new java.util.ArrayList<>();
            out.add(new MicroOp.BuildZpPtrAt(dstBinding, RegisterId.A, "$fe", "$ff"));
            out.add(new MicroOp.BuildZpPtrAt(srcBinding, RegisterId.A, "$fc", "$fd"));
            out.add(new MicroOp.Load(RegisterId.A, new Addr.ZpIndYLit("$fc")));
            if (aluOp.getCarrySetup() != null) out.add(aluCarrySetupOpP7(aluOp));
            out.add(aluDataOp(aluOp, Addr.imm("#{" + cBinding + "}")));
            out.add(new MicroOp.Store(RegisterId.A, new Addr.ZpIndYLit("$fe")));
            return emitIndexedDeref(out, sigName, targetCpu);
        }
        return null;
    }

    /** Match pbum*_derefidx_vbuyy (DEREF_MEM_Y); return mem-binding or null. */
    private static String matchMemDerefIdxY(AsmFragmentSignatureExpr expr) {
        if (!(expr instanceof AsmFragmentSignatureExpr.DerefIdx)) return null;
        AsmFragmentSignatureExpr.DerefIdx di = (AsmFragmentSignatureExpr.DerefIdx) expr;
        if (!(di.getPointer() instanceof AsmFragmentSignatureExpr.Variable)) return null;
        if (!(di.getIndex() instanceof AsmFragmentSignatureExpr.Variable)) return null;
        String ptrName = ((AsmFragmentSignatureExpr.Variable) di.getPointer()).getName();
        String idxName = ((AsmFragmentSignatureExpr.Variable) di.getIndex()).getName();
        if (AsmFragmentGeneratorLocation.fromSignatureVar(ptrName)
                != AsmFragmentGeneratorLocation.MEMORY) return null;
        if (AsmFragmentGeneratorLocation.fromSignatureVar(idxName)
                != AsmFragmentGeneratorLocation.REG_Y) return null;
        return extractBinding(ptrName);
    }

    /**
     * Item 4: cross-pointer mem-mem conditional jump.
     * Pattern: DEREF_MEM_Y CMP DEREF_MEM_Y then la1 â€” distinct mem bindings.
     * Slot policy: left->$fc/$fd, right->$fe/$ff (matches on-disk fragment).
     * Emits: <build-left>; <build-right>; lda ($fc),y; cmp ($fe),y; <branch> {la1} .
     * Currently only EQ is supported (only on-disk reference fragment).
     */
    private static AsmFragmentTemplate tryGenerateCrossMemMemYCondJump(
            AsmFragmentSignatureExpr leftExpr, AsmFragmentSignatureExpr rightExpr,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            String sigName, TargetCpu targetCpu) {
        String leftBinding = matchMemDerefIdxY(leftExpr);
        if (leftBinding == null) return null;
        String rightBinding = matchMemDerefIdxY(rightExpr);
        if (rightBinding == null || rightBinding.equals(leftBinding)) return null;
        BranchCond bc;
        switch (cmpBranch) {
            case EQ:  bc = BranchCond.EQ;  break;
            case NEQ: bc = BranchCond.NEQ; break;
            default:  return null;
        }
        java.util.List<MicroOp> out = new java.util.ArrayList<>();
        out.add(new MicroOp.BuildZpPtrAt(leftBinding,  RegisterId.A, "$fc", "$fd"));
        out.add(new MicroOp.BuildZpPtrAt(rightBinding, RegisterId.A, "$fe", "$ff"));
        out.add(new MicroOp.Load(RegisterId.A, new Addr.ZpIndYLit("$fc")));
        out.add(new MicroOp.Cmp(RegisterId.A, new Addr.ZpIndYLit("$fe")));
        out.add(new MicroOp.Branch(bc, "{la1}"));
        return emitIndexedDeref(out, sigName, targetCpu);
    }

    /** Is this location one of the Phase 7 indexed/indirect locations? */
    private static boolean isIndexedDerefLocation(AsmFragmentGeneratorLocation loc) {
        switch (loc) {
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

    /**
     * Structural equality for signature expressions (sufficient for same-ptr RMW
     * detection).
     */
    private static boolean exprsEqual(AsmFragmentSignatureExpr a, AsmFragmentSignatureExpr b) {
        if (a == b) return true;
        if (a == null || b == null) return false;
        if (a.getClass() != b.getClass()) return false;
        if (a instanceof AsmFragmentSignatureExpr.Variable) {
            return ((AsmFragmentSignatureExpr.Variable) a).getName()
                    .equals(((AsmFragmentSignatureExpr.Variable) b).getName());
        }
        if (a instanceof AsmFragmentSignatureExpr.DerefSimple) {
            return exprsEqual(((AsmFragmentSignatureExpr.DerefSimple) a).getPointer(),
                              ((AsmFragmentSignatureExpr.DerefSimple) b).getPointer());
        }
        if (a instanceof AsmFragmentSignatureExpr.DerefIdx) {
            AsmFragmentSignatureExpr.DerefIdx da = (AsmFragmentSignatureExpr.DerefIdx) a;
            AsmFragmentSignatureExpr.DerefIdx db = (AsmFragmentSignatureExpr.DerefIdx) b;
            return exprsEqual(da.getPointer(), db.getPointer())
                    && exprsEqual(da.getIndex(), db.getIndex());
        }
        return false;
    }

    // ===================== End Phase 7 =======================================

    // =====================================================================
    // generateAssignmentToMemoryDst: handles _deref_pbuc1 = anything
    // This handles DerefSimple(CONSTANT) LHS which maps to MEMORY/ZEROPAGE.
    // =====================================================================

    /**
     * Generate a fragment for assignments where the destination is a simple
     * MEMORY or ZEROPAGE location (from _deref_pbuc1 etc.).
     * Handles Variable, DerefSimple/DerefIdx, Binary, and Unary RHS.
     */
    private static AsmFragmentTemplate generateAssignmentToMemoryDst(
            ResolvedOperand dst,
            AsmFragmentSignatureExpr rValue,
            String sigName, TargetCpu targetCpu) {
        AsmFragmentGeneratorLocation dstLoc = dst.location;
        String dstBinding = dst.binding;
        CpuTarget cpuTarget = CpuTargetRegistry.of(targetCpu);

        // Variable RHS: load into A, store to dst
        if (rValue instanceof AsmFragmentSignatureExpr.Variable) {
            String rhsName = ((AsmFragmentSignatureExpr.Variable) rValue).getName();
            if (!isByteVar(rhsName)) return null;
            AsmFragmentGeneratorLocation rLoc = AsmFragmentGeneratorLocation.fromSignatureVar(rhsName);
            if (rLoc == null) return null;
            java.util.List<MicroOp> ops = new java.util.ArrayList<>();
            if (rLoc != AsmFragmentGeneratorLocation.REG_A) {
                java.util.List<MicroOp> loadOps = buildLoadToAOps(rLoc, extractBinding(rhsName));
                if (loadOps == null) return null;
                ops.addAll(loadOps);
            }
            Addr dstAddr = (dstLoc == AsmFragmentGeneratorLocation.ZEROPAGE)
                    ? Addr.zp(dstBinding) : Addr.abs(dstBinding);
            ops.add(new MicroOp.Store(RegisterId.A, dstAddr));
            return emitIndexedDeref(ops, sigName, targetCpu);
        }

        // DerefSimple or DerefIdx RHS: load from Phase 7 source, store to dst
        if (rValue instanceof AsmFragmentSignatureExpr.DerefSimple
                || rValue instanceof AsmFragmentSignatureExpr.DerefIdx) {
            ResolvedOperand src = resolveOperand(rValue);
            if (src == null) return null;
            java.util.List<MicroOp> ops = new java.util.ArrayList<>(src.preamble);
            java.util.List<MicroOp> loadOps = buildLoadToAOps(src.location, src.binding);
            if (loadOps == null) return null;
            ops.addAll(loadOps);
            Addr dstAddr = (dstLoc == AsmFragmentGeneratorLocation.ZEROPAGE)
                    ? Addr.zp(dstBinding) : Addr.abs(dstBinding);
            ops.add(new MicroOp.Store(RegisterId.A, dstAddr));
            return emitIndexedDeref(ops, sigName, targetCpu);
        }

        // Binary RHS: compute result in A, then store to dst
        if (rValue instanceof AsmFragmentSignatureExpr.Binary) {
            AsmFragmentSignatureExpr.Binary bin = (AsmFragmentSignatureExpr.Binary) rValue;
            AsmFragmentGeneratorAluOp aluOp = AsmFragmentGeneratorAluOp.fromOperator(bin.getOperator());
            if (aluOp == null) return null;
            String aluBody = computeBinaryExprInA(bin, aluOp, cpuTarget, targetCpu);
            if (aluBody == null) return null;
            String storeStr = buildStoreFromAString(dstLoc, dstBinding, cpuTarget);
            if (storeStr == null) return null;
            String body = aluBody.isEmpty() ? storeStr : aluBody + "\n" + storeStr;
            return new AsmFragmentTemplate(sigName, body, targetCpu);
        }

        // Unary RHS: compute result in A, then store to dst
        if (rValue instanceof AsmFragmentSignatureExpr.Unary) {
            AsmFragmentSignatureExpr.Unary un = (AsmFragmentSignatureExpr.Unary) rValue;
            String unaryBody = computeUnaryExprInA(un, cpuTarget, targetCpu);
            if (unaryBody == null) return null;
            String storeStr = buildStoreFromAString(dstLoc, dstBinding, cpuTarget);
            if (storeStr == null) return null;
            String body = unaryBody.isEmpty() ? storeStr : unaryBody + "\n" + storeStr;
            return new AsmFragmentTemplate(sigName, body, targetCpu);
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

        // Resolve left operand
        AsmFragmentGeneratorLocation leftLoc;
        String leftBinding;
        java.util.List<MicroOp> leftExtraPre = java.util.Collections.emptyList();
        if (leftExpr instanceof AsmFragmentSignatureExpr.Variable) {
            String ln = ((AsmFragmentSignatureExpr.Variable) leftExpr).getName();
            if (!isByteVar(ln)) return null;
            leftLoc = AsmFragmentGeneratorLocation.fromSignatureVar(ln);
            leftBinding = extractBinding(ln);
        } else {
            ResolvedOperand lr = resolveOperand(leftExpr);
            if (lr == null) return null;
            leftLoc = lr.location;
            leftBinding = lr.binding;
            leftExtraPre = lr.preamble;
        }
        if (leftLoc == null) return null;

        // Resolve right operand
        ResolvedOperand rightOp = resolveOperand(rightExpr);
        if (rightOp == null) return null;
        if (!isAluOperandLocation(rightOp.location)) return null;

        boolean leftIsA = (leftLoc == AsmFragmentGeneratorLocation.REG_A && leftExtraPre.isEmpty());
        boolean rightIsA = (rightOp.location == AsmFragmentGeneratorLocation.REG_A);

        // A-conflict: left != A and right == A
        if (!leftIsA && rightIsA) {
            if (aluOp.isCommutative()) {
                // Swap: A holds right; treat leftLoc as new right for ALU
                String preStr = mopsToAsmString(new java.util.ArrayList<>(leftExtraPre), cpuTarget);
                String aluBody = generateByteAluBodyViaGraph(aluOp, leftLoc, leftBinding, null, cpuTarget, targetCpu);
                if (aluBody == null)
                    aluBody = generateByteAluBodyViaOps(aluOp, leftLoc, leftBinding, null, cpuTarget);
                if (aluBody == null) return null;
                if (preStr != null && !preStr.isEmpty()) aluBody = preStr + "\n" + aluBody;
                return aluBody;
            } else {
                // Non-commutative: sta $ff; [preamble]; load left; carry; alu $ff
                java.util.List<MicroOp> loadOps = buildLoadToAOps(leftLoc, leftBinding);
                if (loadOps == null) return null;
                StringBuilder sb = new StringBuilder("sta $ff");
                String pre = mopsToAsmString(new java.util.ArrayList<>(leftExtraPre), cpuTarget);
                if (pre != null && !pre.isEmpty()) sb.append("\n").append(pre);
                String ls = mopsToAsmString(loadOps, cpuTarget);
                if (ls != null && !ls.isEmpty()) sb.append("\n").append(ls);
                if (aluOp.getCarrySetup() != null) sb.append("\n").append(aluOp.getCarrySetup());
                sb.append("\n").append(aluOp.getInstruction()).append(" $ff");
                return sb.toString();
            }
        }

        // Standard path
        String leftPreamble = null;
        if (!leftIsA) {
            java.util.List<MicroOp> loadOps = buildLoadToAOps(leftLoc, leftBinding);
            if (loadOps == null) return null;
            java.util.List<MicroOp> all = new java.util.ArrayList<>(leftExtraPre);
            all.addAll(loadOps);
            leftPreamble = mopsToAsmString(all, cpuTarget);
        }

        String aluBody = generateByteAluBodyViaGraph(aluOp, rightOp.location, rightOp.binding,
                rightOp.immediateValue, cpuTarget, targetCpu);
        if (aluBody == null)
            aluBody = generateByteAluBodyViaOps(aluOp, rightOp.location, rightOp.binding,
                    rightOp.immediateValue, cpuTarget);
        if (aluBody == null) return null;

        if (!rightOp.preamble.isEmpty()) {
            String preStr = mopsToAsmString(new java.util.ArrayList<>(rightOp.preamble), cpuTarget);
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
    private static String computeUnaryExprInA(
            AsmFragmentSignatureExpr.Unary un, CpuTarget cpuTarget, TargetCpu targetCpu) {
        OperatorUnary operator = un.getOperator();
        AsmFragmentSignatureExpr operandExpr = un.getOperand();

        // Strip transparent same-width byte casts
        if (operandExpr instanceof AsmFragmentSignatureExpr.Unary) {
            AsmFragmentSignatureExpr.Unary innerUnary = (AsmFragmentSignatureExpr.Unary) operandExpr;
            OperatorUnary innerOp = innerUnary.getOperator();
            if ((innerOp == Operators.CAST_BYTE || innerOp == Operators.CAST_SBYTE)
                    && innerUnary.getOperand() instanceof AsmFragmentSignatureExpr.Variable) {
                String innerName = ((AsmFragmentSignatureExpr.Variable) innerUnary.getOperand()).getName();
                if (isByteVar(innerName)) operandExpr = innerUnary.getOperand();
            }
        }

        // Resolve operand
        AsmFragmentGeneratorLocation operandLoc;
        String operandBinding;
        java.util.List<MicroOp> operandPre = java.util.Collections.emptyList();

        if (operandExpr instanceof AsmFragmentSignatureExpr.Variable) {
            String oName = ((AsmFragmentSignatureExpr.Variable) operandExpr).getName();
            if (!isByteVar(oName)) return null;
            operandLoc = AsmFragmentGeneratorLocation.fromSignatureVar(oName);
            operandBinding = extractBinding(oName);
        } else {
            ResolvedOperand or = resolveOperand(operandExpr);
            if (or == null) return null;
            operandLoc = or.location;
            operandBinding = or.binding;
            operandPre = or.preamble;
        }
        if (operandLoc == null) return null;

        // Load operand into A if not already there
        boolean alreadyInA = (operandLoc == AsmFragmentGeneratorLocation.REG_A && operandPre.isEmpty());
        StringBuilder sb = new StringBuilder();
        if (!alreadyInA) {
            String pre = mopsToAsmString(new java.util.ArrayList<>(operandPre), cpuTarget);
            if (pre != null && !pre.isEmpty()) sb.append(pre).append("\n");
            java.util.List<MicroOp> loadOps = buildLoadToAOps(operandLoc, operandBinding);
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



