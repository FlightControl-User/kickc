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
 * directly from lookup tables — bypassing disk I/O and regex synthesis rules.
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
     * Usage: {@code String.format(CONST_BYTE_IMM[byteIndex], "{c1}")} → e.g. {@code "#<{c1}>>$10"}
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

        // Phase 7: LHS is a dereference / indexed expression — dispatch to the
        // micro-op-driven Phase 7 generator (see [FRAG-VALIDATION] Phase 7).
        if (lValue instanceof AsmFragmentSignatureExpr.DerefSimple
                || lValue instanceof AsmFragmentSignatureExpr.DerefIdx) {
            return generateIndexedDerefAssignment(lValue, rValue, assignment.getName(), targetCpu);
        }

        // LHS must be a simple variable for Phase 1+2+4
        if (!(lValue instanceof AsmFragmentSignatureExpr.Variable)) return null;

        // Phase 2 + 4 (shifts) + 5b (multi-byte ALU): RHS is a binary expression
        if (rValue instanceof AsmFragmentSignatureExpr.Binary) {
            AsmFragmentSignatureExpr.Binary binaryExpr = (AsmFragmentSignatureExpr.Binary) rValue;
            OperatorBinary operator = binaryExpr.getOperator();

            // Phase 5b/5c: Multi-byte ALU — intercept before byte path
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
            if (src == null || !isIndexedDerefLocation(src.location)) return null;
            MicroOpSequence seq = buildByteAssignSequence(dstLoc, extractBinding(dstName),
                    src.location, src.binding);
            if (seq == null) return null;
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

        // Phase 5a: Multi-byte assignment — route to dedicated handler if either side is not byte-size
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
     * Table: load instruction for one byte of a multi-byte MEM/ZP value.
     * %s is the binding placeholder including offset (e.g. "{m2}+1").
     * <p>
     * See [FRAG-MULTIBYTE-TABLES] Table B in fragment.md.
     */
    private static final String MULTI_BYTE_LOAD_FMT = "lda %s";

    /**
     * Table: store instruction for one byte of a multi-byte MEM/ZP destination.
     * %s is the binding placeholder including offset (e.g. "{m1}+2").
     */
    private static final String MULTI_BYTE_STORE_FMT = "sta %s";

    /**
     * Build the load instruction that reads byte {@code byteIndex} of a multi-byte
     * source value from {@code srcLoc} into the accumulator.
     * <ul>
     *   <li>MEMORY / ZEROPAGE → {@code lda {binding}+offset} (uses {@link #MULTI_BYTE_LOAD_FMT})</li>
     *   <li>CONSTANT → uses {@link #CONST_BYTE_IMM} immediate-extraction table</li>
     * </ul>
     */
    private static String multiByteLoadInstr(
            AsmFragmentGeneratorLocation srcLoc, String srcBinding, int byteIndex) {
        switch (srcLoc) {
            case MEMORY:
            case ZEROPAGE:
                return String.format(MULTI_BYTE_LOAD_FMT, memRef(srcBinding, byteIndex));
            case CONSTANT:
                return "lda " + constByteImm(srcBinding, byteIndex);
            default:
                return null;
        }
    }

    /**
     * Build the store instruction that writes the accumulator into byte {@code byteIndex}
     * of a multi-byte destination at {@code dstLoc}.
     * Only MEMORY and ZEROPAGE are valid stores (uses {@link #MULTI_BYTE_STORE_FMT}).
     */
    private static String multiByteStoreInstr(
            AsmFragmentGeneratorLocation dstLoc, String dstBinding, int byteIndex) {
        switch (dstLoc) {
            case MEMORY:
            case ZEROPAGE:
                return String.format(MULTI_BYTE_STORE_FMT, memRef(dstBinding, byteIndex));
            default:
                return null;
        }
    }

    /**
     * Generate the ASM body for a multi-byte simple assignment: {@code dst = src}.
     * <p>
     * Three sub-cases:
     * <ol>
     *   <li><b>Same width</b>: copy all {@code srcWidth} bytes with lda/sta pairs.</li>
     *   <li><b>Zero-extend</b>: copy {@code srcWidth} bytes, then store zero to the
     *       remaining {@code dstWidth - srcWidth} bytes with a single {@code lda #0}
     *       followed by multiple {@code sta} instructions.</li>
     *   <li><b>Truncate</b>: when {@code srcWidth > dstWidth}, copy only the
     *       {@code dstWidth} low bytes from the source.</li>
     * </ol>
     */
    static String generateMultiByteAssignBody(
            AsmFragmentGeneratorLocation dstLoc, String dstBinding, int dstWidth,
            AsmFragmentGeneratorLocation srcLoc, String srcBinding, int srcWidth) {

        int copyWidth = Math.min(dstWidth, srcWidth); // truncate: only copy low bytes

        StringBuilder sb = new StringBuilder();

        // Copy copyWidth bytes from source to destination byte-by-byte
        for (int i = 0; i < copyWidth; i++) {
            if (sb.length() > 0) sb.append("\n");
            String load = multiByteLoadInstr(srcLoc, srcBinding, i);
            String store = multiByteStoreInstr(dstLoc, dstBinding, i);
            if (load == null || store == null) return null;
            sb.append(load).append("\n").append(store);
        }

        // Zero-extend: fill remaining destination bytes with 0
        if (dstWidth > srcWidth) {
            sb.append("\nlda #0");
            for (int i = copyWidth; i < dstWidth; i++) {
                String store = multiByteStoreInstr(dstLoc, dstBinding, i);
                if (store == null) return null;
                sb.append("\n").append(store);
            }
        }

        return sb.toString();
    }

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

        // Destination must be writable (MEMORY or ZEROPAGE — not CONSTANT)
        if (dstLoc != AsmFragmentGeneratorLocation.MEMORY
                && dstLoc != AsmFragmentGeneratorLocation.ZEROPAGE) return null;

        // Source must be readable (MEMORY, ZEROPAGE, or CONSTANT)
        if (srcLoc != AsmFragmentGeneratorLocation.MEMORY
                && srcLoc != AsmFragmentGeneratorLocation.ZEROPAGE
                && srcLoc != AsmFragmentGeneratorLocation.CONSTANT) return null;

        String dstBinding = extractBinding(dstName);
        String srcBinding = extractBinding(srcName);

        String body;
        // Stage M2 Phase 5a: micro-op path — wdc65c02 uses STZ for zero-extend tails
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
        // In this phase all three CPU targets produce identical output — the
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
    // Phase 5b: Multi-byte ALU — Micro-Op-based path (Stage M2)
    // =====================================================================

    /**
     * Generate the ASM body for a multi-byte ALU operation via the micro-op IR.
     * <p>
     * <b>Stage M2 scope:</b> all three CPU targets produce identical output —
     * the micro-op IR scaffolding is laid here so future peepholes (e.g.
     * {@code mos6502x ISC/DCP} composite ops) can be added without changing callers.
     * <p>
     * Pattern per byte {@code i}:
     * <pre>
     *   LOAD(A, left+i)
     *   [CLC | SEC]      ← byte 0 only, carry-chain ops (PLUS / MINUS)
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
            MicroOp aluMicroOp = buildByteAluMicroOp(aluOp, rightAddr);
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

    /**
     * Build the micro-op for one byte of a multi-byte ALU operation.
     */
    private static MicroOp buildByteAluMicroOp(AsmFragmentGeneratorAluOp aluOp, Addr rightAddr) {
        switch (aluOp) {
            case PLUS:  return new MicroOp.Adc(rightAddr);
            case MINUS: return new MicroOp.Sbc(rightAddr);
            case BAND:  return new MicroOp.And(rightAddr);
            case BOR:   return new MicroOp.Ora(rightAddr);
            case BXOR:  return new MicroOp.Eor(rightAddr);
            default:    return null;
        }
    }

    /**
     * Build the ASM body for: {@code dst[0..W-1] = left[0..W-1] OP right[0..W-1]}.
     * <p>
     * Pattern per byte {@code i} (table-driven via {@link AsmFragmentGeneratorAluOp}):
     * <pre>
     *   lda {left+i}
     *   [carrySetup]       ← only byte 0, only if aluOp.usesCarryChain()
     *   {op} {right+i}     ← memRef or constByteImm depending on rightLoc
     *   sta {dst+i}
     * </pre>
     */
    static String generateMultiByteAluBody(
            AsmFragmentGeneratorAluOp aluOp,
            AsmFragmentGeneratorLocation dstLoc,  String dstBinding,
            AsmFragmentGeneratorLocation leftLoc, String leftBinding,
            AsmFragmentGeneratorLocation rightLoc, String rightBinding,
            int width) {

        boolean useCarry   = aluOp.usesCarryChain();
        String  opMnemonic = aluOp.getInstruction();

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < width; i++) {
            if (sb.length() > 0) sb.append("\n");
            // Load from left operand
            sb.append("lda ").append(memRef(leftBinding, i));
            // Carry setup after first load (byte 0 only)
            if (i == 0 && useCarry) {
                sb.append("\n").append(aluOp.getCarrySetup());
            }
            // ALU operation on right operand byte i
            String rightRef = multiByteAluOperandRef(rightLoc, rightBinding, opMnemonic, i);
            if (rightRef == null) return null;
            sb.append("\n").append(rightRef);
            // Store to destination
            sb.append("\n").append("sta ").append(memRef(dstBinding, i));
        }
        return sb.toString();
    }

    /**
     * Format the ALU instruction for one byte of a multi-byte operand.
     * <ul>
     *   <li>MEMORY / ZEROPAGE: {@code op {binding}+i} (using {@link #memRef})</li>
     *   <li>CONSTANT:          {@code op #imm} (using {@link #constByteImm})</li>
     * </ul>
     */
    private static String multiByteAluOperandRef(
            AsmFragmentGeneratorLocation loc, String binding, String opMnemonic, int byteIndex) {
        switch (loc) {
            case MEMORY:
            case ZEROPAGE:
                return opMnemonic + " " + memRef(binding, byteIndex);
            case CONSTANT:
                return opMnemonic + " " + constByteImm(binding, byteIndex);
            default:
                return null;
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
        // ShlWide/ShrWide produce identical output on all three CPU targets —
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
     *   <li>DECREMENT: check phase lo→hi with {@code lda/bne !N+}, then dec phase hi→lo
     *       with reverse labels {@code !N:} — see the enum javadoc for full pattern.</li>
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
     * Operator → byte offset: BYTE0→0, BYTE1→1, BYTE2→2, BYTE3→3.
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

        // Destination: REG_A → lda, REG_X → ldx, REG_Y → ldy; memory/zp not handled here
        String ldMnemonic;
        if      (dstLoc == AsmFragmentGeneratorLocation.REG_A) ldMnemonic = "lda";
        else if (dstLoc == AsmFragmentGeneratorLocation.REG_X) ldMnemonic = "ldx";
        else if (dstLoc == AsmFragmentGeneratorLocation.REG_Y) ldMnemonic = "ldy";
        else return null;

        String srcBinding = extractBinding(srcName);
        return new AsmFragmentTemplate(sigName, ldMnemonic + " " + memRef(srcBinding, byteOffset), targetCpu);
    }

    /** Returns 0–3 for BYTE0–BYTE3, or -1 if the operator is not a byte-extraction. */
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

        // ── WORD0 / WORD1: extract 2-byte word from dword ──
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

        // ── Widening casts: CAST_WORD / CAST_SWORD / CAST_DWORD / CAST_SDWORD ──
        boolean isSigned = (op == Operators.CAST_SWORD || op == Operators.CAST_SDWORD);
        if (op != Operators.CAST_WORD && op != Operators.CAST_SWORD
                && op != Operators.CAST_DWORD && op != Operators.CAST_SDWORD) {
            return null; // Not a handled widening cast
        }

        StringBuilder sb = new StringBuilder();
        AsmFragmentGeneratorMultiByteType srcMultiType = AsmFragmentGeneratorMultiByteType.fromVarName(srcName);

        if (srcMultiType != null) {
            // ── Source is multi-byte ──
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
            // ── Source is byte ──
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
    // Phase 2: Byte ALU Operations
    // =====================================================================

    /**
     * Generate a fragment for: dst = left OP right (byte-size ALU operation).
     * Handles vbuaa=vbuaa_plus_vbuc1, vbuaa=vbuaa_band_vbum1, etc.
     *
     * Currently requires dst == REG_A and left == REG_A (the 6502 ALU operates through A).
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

        // Left operand must be a simple variable
        if (!(leftExpr instanceof AsmFragmentSignatureExpr.Variable)) return null;

        String dstName = dst.getName();
        String leftName = ((AsmFragmentSignatureExpr.Variable) leftExpr).getName();

        // Dst and left must be byte-size
        if (!isByteVar(dstName) || !isByteVar(leftName)) return null;

        AsmFragmentGeneratorLocation dstLoc = AsmFragmentGeneratorLocation.fromSignatureVar(dstName);
        AsmFragmentGeneratorLocation leftLoc = AsmFragmentGeneratorLocation.fromSignatureVar(leftName);
        if (dstLoc == null || leftLoc == null) return null;

        // Phase 2: destination must be REG_A
        if (dstLoc != AsmFragmentGeneratorLocation.REG_A) return null;
        // Phase 2: left operand must be REG_A
        if (leftLoc != AsmFragmentGeneratorLocation.REG_A) return null;

        // --- Special case: byte extraction from multi-byte memory variable ---
        // e.g. vbuaa=vbuaa_bor__byte1_vwum1 → "ora {m1}+1"
        //      vbuaa=vbuaa_plus__byte1_vwum1 → "clc\nadc {m1}+1"
        //      vbuaa=vbuaa_bor__byte0_pvom1  → "ora {m1}"
        if (rightExpr instanceof AsmFragmentSignatureExpr.Unary) {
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

        String rightName = (rightExpr instanceof AsmFragmentSignatureExpr.Variable)
                ? ((AsmFragmentSignatureExpr.Variable) rightExpr).getName() : "";

        String body;
        // Stage M2 Phase 2: micro-op path — identical output for all three targets in this phase.
        // CPU-specific peepholes (ANC/ALR for mos6502x, BIT#imm/TRB/TSB for wdc65c02) are deferred.
        // See [FRAG-MICROOP-PHASE-REWORK] Phase 2 and [FRAG-MICROOP-CPU-OPTIMS-P2].
        body = generateByteAluBodyViaOps(aluOp, rightOperand.location, rightOperand.binding,
                rightOperand.immediateValue, CpuTargetRegistry.of(targetCpu));
        if (body == null) return null;

        return new AsmFragmentTemplate(sigName, body, targetCpu);
    }

    /**
     * A resolved operand: its location and binding placeholder.
     * <p>
     * {@link #preamble} holds a list of micro-ops that the caller must emit
     * <em>before</em> using the resolved {@code Addr} — empty for simple operands,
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
            // e.g. pbuc1_derefidx_vbuxx → indexed access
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
            return null;
        }

        if (expr instanceof AsmFragmentSignatureExpr.DerefSimple) {
            // e.g. _deref_pbuz1 → indirect via ZP pointer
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
     * Generate the ASM body for: A = A OP src.
     *
     * @param aluOp        The ALU operation
     * @param srcLoc       The right operand location
     * @param srcBinding   The right operand binding (e.g. "c1", "m1"), null for registers
     * @param immediateValue For literal numbers (e.g. "1", "2"), the raw value; null otherwise
     * @param leftName       The left operand name (for self-op detection)
     * @param rightName      The right operand name (for self-op detection)
     * @return The ASM body string, or null if unsupported
     */
    /**
     * Generate the ASM body for: A = A OP src.
     *
     * @param aluOp          The ALU operation
     * @param srcLoc         The right operand location
     * @param srcBinding     The right operand binding (e.g. "c1", "m1"), null for registers
     * @param immediateValue For literal numbers (e.g. "1", "2"), the raw value; null otherwise
     * @param leftName       The left operand name (for self-op detection)
     * @param rightName      The right operand name (for self-op detection)
     * @return The ASM body string, or null if unsupported
     */
    static String generateByteAluBody(
            AsmFragmentGeneratorAluOp aluOp,
            AsmFragmentGeneratorLocation srcLoc, String srcBinding,
            String immediateValue,
            String leftName, String rightName) {

        // --- Special case: A OP A (self-operations) ---
        if (srcLoc == AsmFragmentGeneratorLocation.REG_A) {
            return generateSelfAluBody(aluOp);
        }

        // --- Handle literal number operand (e.g. _plus_1, _minus_2) ---
        if (immediateValue != null && srcLoc == AsmFragmentGeneratorLocation.CONSTANT) {
            String aluInstr = aluOp.getInstruction() + " #" + immediateValue;
            String carrySetup = aluOp.getCarrySetup();
            if (carrySetup != null) {
                return carrySetup + "\n" + aluInstr;
            } else {
                return aluInstr;
            }
        }

        // --- Normal case: build instruction sequence ---
        // 1. Register temp store (stx $ff / sty $ff) if needed
        String regTempStore = AsmFragmentGeneratorAluOp.getRegTempStore(srcLoc);
        // 2. Carry setup (clc / sec) if needed
        String carrySetup = aluOp.getCarrySetup();
        // 3. ALU instruction
        String aluInstr = aluOp.formatInstruction(srcLoc, srcBinding);
        if (aluInstr == null) return null;

        StringBuilder sb = new StringBuilder();
        if (regTempStore != null) {
            sb.append(regTempStore).append("\n");
        }
        if (carrySetup != null) {
            sb.append(carrySetup).append("\n");
        }
        sb.append(aluInstr);
        return sb.toString();
    }

    /**
     * Handle special self-operations: A OP A.
     * <ul>
     *   <li>A + A → asl (shift left = multiply by 2)</li>
     *   <li>A - A → lda #0 (subtract self = zero)</li>
     *   <li>A & A → no-op (AND with self = identity)</li>
     *   <li>A | A → no-op (OR with self = identity)</li>
     *   <li>A ^ A → lda #0 (XOR with self = zero)</li>
     * </ul>
     */
    private static String generateSelfAluBody(AsmFragmentGeneratorAluOp aluOp) {
        switch (aluOp) {
            case PLUS: return "asl";
            case MINUS: return "lda #0";
            case BAND: return "";
            case BOR: return "";
            case BXOR: return "lda #0";
            default: return null;
        }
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

    // =====================================================================
    // Phase 2: Byte ALU — Micro-Op-based path (Stage M2)
    // =====================================================================

    /**
     * Generate the ASM body for a byte ALU operation via the micro-op IR.
     * <p>
     * All three CPUs ({@code mos6502}, {@code mos6502x}, {@code wdc65c02}) produce
     * identical output for byte ALU in Stage M2 — no CPU-specific peepholes are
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
     * Build a {@link MicroOpSequence} for a byte ALU operation: {@code A ← A op right}.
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

        // --- All other right-operand locations ---
        // Phase 7 extension: locations that need preamble micro-ops (IDX_ZP_X, DEREF_MEM, DEREF_MEM_Y)
        if (rightLoc == AsmFragmentGeneratorLocation.IDX_ZP_X
                || rightLoc == AsmFragmentGeneratorLocation.DEREF_MEM
                || rightLoc == AsmFragmentGeneratorLocation.DEREF_MEM_Y) {
            java.util.Map.Entry<java.util.List<MicroOp>, Addr> pa =
                    buildAluOperandAddrWithPreamble(rightLoc, rightBinding);
            if (pa == null) return null;
            MicroOpSequence.Builder pb = MicroOpSequence.builder();
            for (MicroOp p : pa.getKey()) pb.add(p);
            if (aluOp.getCarrySetup() != null) pb.add(aluCarrySetupOp(aluOp));
            pb.add(aluDataOp(aluOp, pa.getValue()));
            return pb.build();
        }

        Addr addr = buildAluOperandAddr(rightLoc, rightBinding);
        if (addr == null) return null;

        MicroOpSequence.Builder b = MicroOpSequence.builder();
        if (aluOp.getCarrySetup() != null) b.add(aluCarrySetupOp(aluOp));
        // DEREF_ZP needs ldy #0 before the ALU instruction
        if (rightLoc == AsmFragmentGeneratorLocation.DEREF_ZP) {
            b.add(new MicroOp.LoadImm(RegisterId.Y, "#0"));
        }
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
     * REG_X / REG_Y are <strong>not</strong> handled here — callers must use
     * {@link MicroOp.RawAsm} for the temp-$ff store/load idiom on those locations.
     *
     * @return the {@link Addr}, or {@code null} for unsupported locations
     */
    private static Addr buildAluOperandAddr(
            AsmFragmentGeneratorLocation loc, String binding) {
        switch (loc) {
            case CONSTANT:    return Addr.imm("#{" + binding + "}");
            case MEMORY:      return Addr.abs(binding);
            case ZEROPAGE:    return Addr.zp(binding);
            case IDX_CONST_X: return new Addr.AbsIdxX(binding);
            case IDX_CONST_Y: return new Addr.AbsIdxY(binding);
            case IDX_ZP_Y:    return new Addr.ZpIndY(binding);
            case DEREF_ZP:    return new Addr.ZpIndY(binding);  // caller injects ldy #0
            default:          return null;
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
        // E.g. _neg__sbyte_vbuaa: operand is Unary(CAST_SBYTE, Variable("vbuaa")).
        // CAST_BYTE and CAST_SBYTE are no-ops at the bit level for byte-size variables.
        if (operandExpr instanceof AsmFragmentSignatureExpr.Unary) {
            AsmFragmentSignatureExpr.Unary innerUnary = (AsmFragmentSignatureExpr.Unary) operandExpr;
            OperatorUnary innerOp = innerUnary.getOperator();
            if ((innerOp == Operators.CAST_BYTE || innerOp == Operators.CAST_SBYTE)
                    && innerUnary.getOperand() instanceof AsmFragmentSignatureExpr.Variable) {
                String innerName = ((AsmFragmentSignatureExpr.Variable) innerUnary.getOperand()).getName();
                if (isByteVar(innerName)) {
                    // Transparent cast — strip it and proceed with the inner variable
                    operandExpr = innerUnary.getOperand();
                }
            }
        }

        // Operand must be a simple variable
        if (!(operandExpr instanceof AsmFragmentSignatureExpr.Variable)) return null;

        String dstName = dst.getName();
        String operandName = ((AsmFragmentSignatureExpr.Variable) operandExpr).getName();

        AsmFragmentGeneratorLocation dstLoc = AsmFragmentGeneratorLocation.fromSignatureVar(dstName);
        AsmFragmentGeneratorLocation operandLoc = AsmFragmentGeneratorLocation.fromSignatureVar(operandName);
        String dstBinding = extractBinding(dstName);
        String operandBinding = extractBinding(operandName);

        // Must be byte-size
        if (!isByteVar(dstName)) return null;
        if (!isByteVar(operandName)) {
            // Phase 6: Byte extraction from multi-byte (BYTE0–BYTE3)
            return generateByteExtractionFromMultiByte(dstLoc, dstBinding, operator, operandName, sigName, targetCpu);
        }

        if (dstLoc == null || operandLoc == null) return null;

        String body = null;

        if (operator == Operators.INCREMENT) {
            body = generateByteIncDecBodyViaOps(dstLoc, dstBinding, operandLoc, operandBinding,
                    true, CpuTargetRegistry.of(targetCpu));
        } else if (operator == Operators.DECREMENT) {
            body = generateByteIncDecBodyViaOps(dstLoc, dstBinding, operandLoc, operandBinding,
                    false, CpuTargetRegistry.of(targetCpu));
        } else if (operator == Operators.BOOL_NOT) {
            body = generateByteBnot(dstLoc, operandLoc);
        } else if (operator == Operators.NEG) {
            body = generateByteNeg(dstLoc, operandLoc);
        }

        if (body == null) return null;
        return new AsmFragmentTemplate(sigName, body, targetCpu);
    }

    // =====================================================================
    // Phase 4: Byte Inc/Dec — Micro-Op-based path (Stage M2)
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
     * Self: vbuxx=_inc_vbuxx → inx, vbuyy=_dec_vbuyy → dey, vbum1=_inc_vbum1 → inc {m1}
     * Cross: vbum1=_inc_vbuxx → stx {m1}; inc {m1}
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

        // Cross-location: vbum1=_inc_vbuxx → store operand to dst, then inc/dec in place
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
     * Generate byte bitwise NOT: dst = ~operand.
     * vbuaa=_bnot_vbuaa → eor #$ff
     */
    private static String generateByteBnot(
            AsmFragmentGeneratorLocation dstLoc,
            AsmFragmentGeneratorLocation operandLoc) {
        if (dstLoc != AsmFragmentGeneratorLocation.REG_A) return null;
        if (operandLoc != AsmFragmentGeneratorLocation.REG_A) return null;
        return "eor #$ff";
    }

    /**
     * Generate byte negate: dst = -operand.
     * <p>
     * vbuaa=_neg_vbuaa → eor #$ff; clc; adc #$01
     * vbuaa=_neg_vbuxx → dex; txa; eor #$ff
     * vbuaa=_neg_vbuyy → dey; tya; eor #$ff
     * vbuxx=_neg_vbuaa → eor #$ff; tax; inx
     * vbuyy=_neg_vbuaa → eor #$ff; tay; iny
     * vbsaa=_neg_vbsaa → eor #$ff; clc; adc #$01
     */
    private static String generateByteNeg(
            AsmFragmentGeneratorLocation dstLoc,
            AsmFragmentGeneratorLocation operandLoc) {

        if (dstLoc == AsmFragmentGeneratorLocation.REG_A && operandLoc == AsmFragmentGeneratorLocation.REG_A) {
            return "eor #$ff\nclc\nadc #$01";
        }
        if (dstLoc == AsmFragmentGeneratorLocation.REG_A && operandLoc == AsmFragmentGeneratorLocation.REG_X) {
            return "dex\ntxa\neor #$ff";
        }
        if (dstLoc == AsmFragmentGeneratorLocation.REG_A && operandLoc == AsmFragmentGeneratorLocation.REG_Y) {
            return "dey\ntya\neor #$ff";
        }
        if (dstLoc == AsmFragmentGeneratorLocation.REG_X && operandLoc == AsmFragmentGeneratorLocation.REG_A) {
            return "eor #$ff\ntax\ninx";
        }
        if (dstLoc == AsmFragmentGeneratorLocation.REG_Y && operandLoc == AsmFragmentGeneratorLocation.REG_A) {
            return "eor #$ff\ntay\niny";
        }
        return null;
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
        // E.g. vbuaa=pbuz1_derefidx_vbuyy_rol_3 → lda ({z1}),y; asl; asl; asl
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
     * Generate repeated shift instructions for value in A — naive version (no carry-trick optimization).
     * Used when the value was just loaded from memory and the carry state is unknown.
     * Produces {@code count} repetitions of {@code asl} (left) or {@code lsr} (right).
     *
     * @param isLeft     true for left shift (asl), false for right shift (lsr)
     * @param count      number of shift steps (1–7)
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

        // Shift count in A with constant left: vbuaa=vbuc1_rol_vbuaa → tax; lda #{c1}; loop with X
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

        // Left in same register as count: e.g. vbsaa=vbsxx_ror_vbuxx → txa first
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
     *   <li><b>EQ</b>: lo→hi; {@code bne !+} for each intermediate byte, {@code beq {la1}} on final; tail {@code !:}</li>
     *   <li><b>NEQ</b>: hi→lo; {@code bne {la1}} for each byte; no tail</li>
     *   <li><b>LT</b> (unsigned): hi→lo; {@code bcc {la1}; bne !+} for intermediate, {@code bcc {la1}} on final; tail {@code !:}</li>
     *   <li><b>GE</b> (unsigned): hi→lo; {@code bcc !+; bne {la1}} for intermediate, {@code bcs {la1}} on final; tail {@code !:}</li>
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
        // In this phase all three CPU targets produce identical output — the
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
    // Phase 5e: Multi-byte Compare — Micro-Op-based path (Stage M2)
    // =====================================================================

    /**
     * Generate the ASM body for a multi-byte conditional jump via the micro-op IR.
     * <p>
     * <b>Stage M2 scope:</b> all three CPU targets produce identical output —
     * the micro-op scaffolding is laid here so future peepholes (e.g. {@code wdc65c02}
     * BRA for multi-byte GE-zero) can be added without changing callers.
     * <p>
     * See [FRAG-MICROOP-PHASE-REWORK] Phase 5e and [FRAG-MICROOP-CPU-OPTIMS-P5E].
     *
     * @return the ASM body string, or {@code null} if unsupported
     */
    static String generateMultiByteCompareBodyViaOps(
            AsmFragmentGeneratorCompareBranch cmpBranch,
            AsmFragmentGeneratorLocation leftLoc, String leftBinding,
            AsmFragmentGeneratorLocation rightLoc, String rightBinding,
            int width, CpuTarget cpuTarget) {

        // All patterns currently delegate to the legacy string generators.
        // CPU output is identical across mos6502 / mos6502x / wdc65c02 at this stage.
        return generateMultiByteCompareBody(cmpBranch, leftLoc, leftBinding, rightLoc, rightBinding, width);
    }

    /**
     * Build the ASM body for a multi-byte comparison conditional jump.
     * Returns null for unhandled operators (GT, LE, signed ordered).
     */
    static String generateMultiByteCompareBody(
            AsmFragmentGeneratorCompareBranch cmpBranch,
            AsmFragmentGeneratorLocation leftLoc, String leftBinding,
            AsmFragmentGeneratorLocation rightLoc, String rightBinding,
            int width) {

        switch (cmpBranch) {
            case EQ:  return generateMultiByteEqNeqBody(true,  leftLoc, leftBinding, rightLoc, rightBinding, width);
            case NEQ: return generateMultiByteEqNeqBody(false, leftLoc, leftBinding, rightLoc, rightBinding, width);
            case LT:  return generateMultiByteOrderedBody(true,  leftLoc, leftBinding, rightLoc, rightBinding, width);
            case GE:  return generateMultiByteOrderedBody(false, leftLoc, leftBinding, rightLoc, rightBinding, width);
            default:  return null;
        }
    }

    /**
     * EQ (lo→hi, intermediate {@code bne !+}, final {@code beq {la1}}, tail {@code !:}) or
     * NEQ (hi→lo, every byte {@code bne {la1}}, no tail).
     */
    private static String generateMultiByteEqNeqBody(
            boolean isEq,
            AsmFragmentGeneratorLocation leftLoc, String leftBinding,
            AsmFragmentGeneratorLocation rightLoc, String rightBinding,
            int width) {

        StringBuilder sb = new StringBuilder();
        if (isEq) {
            // EQ: lo→hi
            for (int i = 0; i < width - 1; i++) {
                if (i > 0) sb.append("\n");
                sb.append("lda ").append(memRef(leftBinding, i)).append("\n");
                sb.append("cmp ").append(multiByteCmpRightRef(rightLoc, rightBinding, i)).append("\n");
                sb.append("bne !+");
            }
            // Final byte
            sb.append("\nlda ").append(memRef(leftBinding, width - 1)).append("\n");
            sb.append("cmp ").append(multiByteCmpRightRef(rightLoc, rightBinding, width - 1)).append("\n");
            sb.append("beq {la1}\n!:");
        } else {
            // NEQ: hi→lo
            for (int i = width - 1; i >= 0; i--) {
                if (i < width - 1) sb.append("\n");
                sb.append("lda ").append(memRef(leftBinding, i)).append("\n");
                sb.append("cmp ").append(multiByteCmpRightRef(rightLoc, rightBinding, i)).append("\n");
                sb.append("bne {la1}");
            }
        }
        return sb.toString();
    }

    /**
     * LT (unsigned less-than, hi→lo, intermediate {@code bcc {la1}; bne !+}, final {@code bcc {la1}}, tail {@code !:}) or
     * GE (unsigned ≥, hi→lo, intermediate {@code bcc !+; bne {la1}}, final {@code bcs {la1}}, tail {@code !:}).
     */
    private static String generateMultiByteOrderedBody(
            boolean isLt,
            AsmFragmentGeneratorLocation leftLoc, String leftBinding,
            AsmFragmentGeneratorLocation rightLoc, String rightBinding,
            int width) {

        // LT: earlyTrueBranch="bcc {la1}", skipBranch="bne !+", finalBranch="bcc {la1}"
        // GE: earlyFalseBranch="bcc !+", earlyTrueBranch="bne {la1}", finalBranch="bcs {la1}"
        String intermBranchA = isLt ? "bcc {la1}" : "bcc !+";
        String intermBranchB = isLt ? "bne !+"    : "bne {la1}";
        String finalBranch   = isLt ? "bcc {la1}" : "bcs {la1}";

        StringBuilder sb = new StringBuilder();
        // Intermediate bytes: hi→lo, stopping before byte 0
        for (int i = width - 1; i > 0; i--) {
            if (i < width - 1) sb.append("\n");
            sb.append("lda ").append(memRef(leftBinding, i)).append("\n");
            sb.append("cmp ").append(multiByteCmpRightRef(rightLoc, rightBinding, i)).append("\n");
            sb.append(intermBranchA).append("\n");
            sb.append(intermBranchB);
        }
        // Final byte (lowest, byte 0)
        sb.append("\nlda ").append(memRef(leftBinding, 0)).append("\n");
        sb.append("cmp ").append(multiByteCmpRightRef(rightLoc, rightBinding, 0)).append("\n");
        sb.append(finalBranch).append("\n!:");
        return sb.toString();
    }

    /**
     * Format the right-hand side of a {@code cmp} instruction for byte {@code byteIndex}.
     * MEMORY/ZEROPAGE → {@code {binding}+i}; CONSTANT → {@code #<{c1}} etc.
     */
    private static String multiByteCmpRightRef(
            AsmFragmentGeneratorLocation rightLoc, String rightBinding, int byteIndex) {
        switch (rightLoc) {
            case MEMORY:
            case ZEROPAGE:
                return memRef(rightBinding, byteIndex);
            case CONSTANT:
                return constByteImm(rightBinding, byteIndex);
            default:
                return null;
        }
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

        // Phase 5e: Multi-byte comparison — intercept before byte path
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
    // Phase 3: Byte Compare — Micro-Op-based path (Stage M2, fully wired)
    // =====================================================================

    /**
     * Generate the ASM body for a byte conditional-jump via the micro-op IR.
     * <p>
     * All comparison patterns are expressed as {@link MicroOpSequence} objects and
     * lowered per {@link CpuTarget}, enabling CPU-specific substitutions:
     * <ul>
     *   <li>{@code wdc65c02} emits {@code bra {la1}} for the unconditional-jump case
     *       ({@code GE 0} is always true) — saves 1 byte vs the 3-byte {@code jmp {la1}}.</li>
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

        // Fall back to legacy string generators for unsupported patterns.
        if (isSigned) {
            return generateSignedByteCompare(leftLoc, leftName, cmpBranch, rightOperand, rightExpr);
        } else {
            return generateUnsignedByteCompare(leftLoc, leftName, cmpBranch, rightOperand, rightExpr);
        }
    }

    /**
     * Legacy path for byte comparison — returns the ASM body using the pre-micro-op string
     * generators. Used by TestMicroOpByteCompare to verify that the micro-op
     * path produces identical output to the legacy path for {@code mos6502}.
     *
     * @see #generateByteCompareBodyViaOps
     */
    static String generateByteCompareLegacyBody(
            boolean isSigned,
            AsmFragmentGeneratorLocation leftLoc, String leftName,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            AsmFragmentSignatureExpr rightExpr) {
        ResolvedOperand rightOperand = resolveOperand(rightExpr);
        if (rightOperand == null) return null;
        if (isSigned) {
            return generateSignedByteCompare(leftLoc, leftName, cmpBranch, rightOperand, rightExpr);
        } else {
            return generateUnsignedByteCompare(leftLoc, leftName, cmpBranch, rightOperand, rightExpr);
        }
    }

    /**
     * Build a {@link MicroOpSequence} for a byte conditional-jump.
     * <p>
     * Returns {@code null} for patterns not yet handled (caller falls back to legacy).
     * All emitted {@link BranchCond} values that differ between {@code mos6502} and
     * {@code wdc65c02} are exactly {@link BranchCond#JUMP} (lowered to {@code jmp} vs
     * {@code bra}) — no other branch condition has a CPU-specific override in Phase 3.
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

        // ── Unsigned special cases ──
        if (!isSigned) {
            // GE 0: always true → unconditional jump (wdc65c02 uses BRA instead of JMP)
            if (cmpBranch == AsmFragmentGeneratorCompareBranch.GE && isZero) {
                return MicroOpSequence.of(new MicroOp.Branch(BranchCond.JUMP, "{la1}"));
            }
            // GT 0 ≡ NEQ 0 (unsigned)
            if (cmpBranch == AsmFragmentGeneratorCompareBranch.GT && isZero) {
                cmpBranch = AsmFragmentGeneratorCompareBranch.NEQ;
            }
            // LE 0 ≡ EQ 0 (unsigned)
            if (cmpBranch == AsmFragmentGeneratorCompareBranch.LE && isZero) {
                cmpBranch = AsmFragmentGeneratorCompareBranch.EQ;
            }
            return buildUnsignedCompareSequence(leftLoc, leftName, cmpBranch, rightOperand, isZero);
        }

        // ── Signed ──
        return buildSignedCompareSequence(leftLoc, leftName, cmpBranch, rightOperand, isZero);
    }

    // ── Unsigned compare builder ──────────────────────────────────────────────

    private static MicroOpSequence buildUnsignedCompareSequence(
            AsmFragmentGeneratorLocation leftLoc, String leftName,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            ResolvedOperand rightOperand, boolean isZero) {

        MicroOpSequence.Builder b = MicroOpSequence.builder();
        AsmFragmentGeneratorLocation effectiveLoc = leftLoc;

        // Memory / ZP left: load into A first
        if (leftLoc == AsmFragmentGeneratorLocation.MEMORY
                || leftLoc == AsmFragmentGeneratorLocation.ZEROPAGE) {
            String leftBinding = extractBinding(leftName);
            Addr memAddr = (leftLoc == AsmFragmentGeneratorLocation.MEMORY)
                    ? Addr.abs(leftBinding) : Addr.zp(leftBinding);
            b.add(new MicroOp.Load(RegisterId.A, memAddr));
            effectiveLoc = AsmFragmentGeneratorLocation.REG_A;

            // Zero-test short-circuit: lda already sets Z flag — no CMP needed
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

    // ── Signed compare builder ────────────────────────────────────────────────

    private static MicroOpSequence buildSignedCompareSequence(
            AsmFragmentGeneratorLocation leftLoc, String leftName,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            ResolvedOperand rightOperand, boolean isZero) {

        // Signed memory/ZP: only LT 0 → lda {m}; bmi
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
            // REG_A: EQ / NEQ vs non-zero — same as unsigned
            if (cmpBranch == AsmFragmentGeneratorCompareBranch.EQ
                    || cmpBranch == AsmFragmentGeneratorCompareBranch.NEQ) {
                Addr addr = buildCmpAddr(rightOperand);
                if (addr == null) return null;
                BranchCond bc = (cmpBranch == AsmFragmentGeneratorCompareBranch.EQ)
                        ? BranchCond.EQ : BranchCond.NEQ;
                return MicroOpSequence.builder()
                        .add(new MicroOp.Cmp(RegisterId.A, addr))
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
        // LE uses cpX #1; bmi — different immediate, so handle separately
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
        Addr sbcAddr = buildCmpAddr(rightOperand);
        if (sbcAddr == null) return null;

        String signedBranch = cmpBranch.getSignedNonZeroBranch();
        if (signedBranch == null) return null; // GT/LE handled separately

        MicroOpSequence.Builder b = MicroOpSequence.builder();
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

    // ── Helpers for compare-operand addressing ────────────────────────────────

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
     * Generate unsigned byte comparison: left CMP right; branch.
     */
    private static String generateUnsignedByteCompare(
            AsmFragmentGeneratorLocation leftLoc, String leftName,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            ResolvedOperand rightOperand,
            AsmFragmentSignatureExpr rightExpr) {

        // Special case: GE 0 is always true → unconditional jump
        if (cmpBranch == AsmFragmentGeneratorCompareBranch.GE && isZeroOperand(rightExpr)) {
            return "jmp {la1}";
        }
        // Special case: GT 0 same as NEQ 0
        if (cmpBranch == AsmFragmentGeneratorCompareBranch.GT && isZeroOperand(rightExpr)) {
            cmpBranch = AsmFragmentGeneratorCompareBranch.NEQ;
        }
        // Special case: LE 0 same as EQ 0
        if (cmpBranch == AsmFragmentGeneratorCompareBranch.LE && isZeroOperand(rightExpr)) {
            cmpBranch = AsmFragmentGeneratorCompareBranch.EQ;
        }

        // For memory left operand: load into A first, then compare, then branch
        if (leftLoc == AsmFragmentGeneratorLocation.MEMORY || leftLoc == AsmFragmentGeneratorLocation.ZEROPAGE) {
            return generateMemoryLeftCompare(leftLoc, leftName, cmpBranch, rightOperand, rightExpr);
        }

        // DEREF_MEM_Y right (pointer in abs memory, indexed by current Y) with register left:
        // Only EQ/NEQ supported (Z flag is symmetric — direction doesn't matter).
        if (rightOperand.location == AsmFragmentGeneratorLocation.DEREF_MEM_Y) {
            if (cmpBranch == AsmFragmentGeneratorCompareBranch.EQ || cmpBranch == AsmFragmentGeneratorCompareBranch.NEQ) {
                String branch = (cmpBranch == AsmFragmentGeneratorCompareBranch.EQ) ? "beq {la1}" : "bne {la1}";
                if (leftLoc == AsmFragmentGeneratorLocation.REG_X) {
                    // Save X first (it will be clobbered by lda), then load via pointer, compare with temp
                    return "stx $fd\n"
                            + "lda {" + rightOperand.binding + "}\n"
                            + "sta $fe\n"
                            + "lda {" + rightOperand.binding + "}+1\n"
                            + "sta $ff\n"
                            + "lda ($fe),y\n"
                            + "cmp $fd\n"
                            + branch;
                }
                if (leftLoc == AsmFragmentGeneratorLocation.REG_A) {
                    // Store A to temp, load right, compare with temp
                    return "sta $fd\n"
                            + "lda {" + rightOperand.binding + "}\n"
                            + "sta $fe\n"
                            + "lda {" + rightOperand.binding + "}+1\n"
                            + "sta $ff\n"
                            + "lda ($fe),y\n"
                            + "cmp $fd\n"
                            + branch;
                }
            }
            return null;
        }

        // Generate compare instruction
        String cmpInstr = generateCompareInstruction(leftLoc, rightOperand, rightExpr);
        if (cmpInstr == null) return null;

        // Generate branch
        String branch = cmpBranch.getUnsignedBranchSequence();
        if (branch == null) return null;

        return cmpInstr + "\n" + branch;
    }

    /**
     * Generate comparison with memory-based left operand (load into A first).
     */
    private static String generateMemoryLeftCompare(
            AsmFragmentGeneratorLocation leftLoc, String leftName,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            ResolvedOperand rightOperand,
            AsmFragmentSignatureExpr rightExpr) {

        String leftBinding = extractBinding(leftName);

        // Special case: mem eq/neq 0 → lda {m1}; beq/bne
        if (isZeroOperand(rightExpr) &&
                (cmpBranch == AsmFragmentGeneratorCompareBranch.EQ ||
                 cmpBranch == AsmFragmentGeneratorCompareBranch.NEQ ||
                 cmpBranch == AsmFragmentGeneratorCompareBranch.GT)) {
            String branch;
            if (cmpBranch == AsmFragmentGeneratorCompareBranch.EQ) branch = "beq {la1}";
            else branch = "bne {la1}"; // NEQ 0 and GT 0 both → bne
            return "lda {" + leftBinding + "}\n" + branch;
        }

        // DEREF_MEM_Y right (pointer in abs memory, indexed by current Y):
        // Load right value into A (via ZP $fe/$ff copy), then cmp left.
        // Only EQ/NEQ are supported (Z flag is symmetric — direction doesn't matter).
        if (rightOperand.location == AsmFragmentGeneratorLocation.DEREF_MEM_Y) {
            if (cmpBranch == AsmFragmentGeneratorCompareBranch.EQ || cmpBranch == AsmFragmentGeneratorCompareBranch.NEQ) {
                String branch = (cmpBranch == AsmFragmentGeneratorCompareBranch.EQ) ? "beq {la1}" : "bne {la1}";
                return "lda {" + rightOperand.binding + "}\n"
                        + "sta $fe\n"
                        + "lda {" + rightOperand.binding + "}+1\n"
                        + "sta $ff\n"
                        + "lda ($fe),y\n"
                        + "cmp {" + leftBinding + "}\n"
                        + branch;
            }
        }

        // General case not handled for memory yet — fall back
        return null;
    }

    /**
     * Generate unsigned compare: byte left operand vs word (2-byte) right operand.
     * <p>
     * Handles LT and GE where the left side is a byte (at most 255) and the right side
     * is a 16-bit word stored in absolute memory.
     * <ul>
     *   <li><b>LT</b>: {@code byte < word} — if word.hi != 0 the word is > 255: always true.
     *       Otherwise compare byte vs word.lo.</li>
     *   <li><b>GE</b>: {@code byte >= word} — word.hi must be 0 AND byte >= word.lo.</li>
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
                // byte < word: if word.hi != 0, word > 255 → always true; else cmp byte vs word.lo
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

    /**
     * Generate signed byte comparison: specialized sequences.
     */
    private static String generateSignedByteCompare(
            AsmFragmentGeneratorLocation leftLoc, String leftName,
            AsmFragmentGeneratorCompareBranch cmpBranch,
            ResolvedOperand rightOperand,
            AsmFragmentSignatureExpr rightExpr) {

        // Only handle register A, X, Y for signed
        if (!leftLoc.isRegister() && leftLoc != AsmFragmentGeneratorLocation.MEMORY) return null;

        // Signed memory: only LT 0 (bmi test)
        if (leftLoc == AsmFragmentGeneratorLocation.MEMORY) {
            if (cmpBranch == AsmFragmentGeneratorCompareBranch.LT && isZeroOperand(rightExpr)) {
                String binding = extractBinding(leftName);
                return "lda {" + binding + "}\nbmi {la1}";
            }
            return null;
        }

        // For X and Y registers: only zero comparisons with eq, neq, lt, ge, le
        if (leftLoc == AsmFragmentGeneratorLocation.REG_X || leftLoc == AsmFragmentGeneratorLocation.REG_Y) {
            if (!isZeroOperand(rightExpr)) return null;
            String cmpMnemonic = (leftLoc == AsmFragmentGeneratorLocation.REG_X) ? "cpx" : "cpy";
            return generateSignedRegZeroCompare(cmpMnemonic, cmpBranch);
        }

        // REG_A: signed comparisons
        if (leftLoc != AsmFragmentGeneratorLocation.REG_A) return null;

        // Signed A vs 0
        if (isZeroOperand(rightExpr)) {
            return generateSignedAZeroCompare(cmpBranch);
        }

        // Signed A vs non-zero operand
        if (rightOperand.location == AsmFragmentGeneratorLocation.CONSTANT ||
                rightOperand.location == AsmFragmentGeneratorLocation.MEMORY ||
                rightOperand.location == AsmFragmentGeneratorLocation.ZEROPAGE) {

            // EQ and NEQ use unsigned path (same result for signed)
            if (cmpBranch == AsmFragmentGeneratorCompareBranch.EQ || cmpBranch == AsmFragmentGeneratorCompareBranch.NEQ) {
                return generateUnsignedByteCompare(leftLoc, leftName, cmpBranch, rightOperand, rightExpr);
            }

            return generateSignedANonZeroCompare(cmpBranch, rightOperand);
        }

        return null;
    }

    /**
     * Signed A vs zero: cmp #0; branch
     */
    private static String generateSignedAZeroCompare(AsmFragmentGeneratorCompareBranch cmpBranch) {
        switch (cmpBranch) {
            case EQ:  return "cmp #0\nbeq {la1}";
            case NEQ: return "cmp #0\nbne {la1}";
            case LT:  return "cmp #0\nbmi {la1}";
            case GE:  return "cmp #0\nbpl {la1}";
            case GT:  return "cmp #0\nbeq !+\nbpl {la1}\n!:";
            case LE:  return "cmp #1\nbmi {la1}";
            default: return null;
        }
    }

    /**
     * Signed X/Y vs zero comparisons.
     */
    private static String generateSignedRegZeroCompare(String cmpMnemonic, AsmFragmentGeneratorCompareBranch cmpBranch) {
        switch (cmpBranch) {
            case EQ:  return cmpMnemonic + " #0\nbeq {la1}";
            case NEQ: return cmpMnemonic + " #0\nbne {la1}";
            case LT:  return cmpMnemonic + " #0\nbmi {la1}";
            case GE:  return cmpMnemonic + " #0\nbpl {la1}";
            case LE:  return cmpMnemonic + " #1\nbmi {la1}";
            default: return null;
        }
    }

    /**
     * Signed A vs non-zero operand: sec; sbc operand; [beq skip;] bvc !+; eor #$80; !:; branch
     */
    private static String generateSignedANonZeroCompare(
            AsmFragmentGeneratorCompareBranch cmpBranch,
            ResolvedOperand rightOperand) {

        String signedBranch = cmpBranch.getSignedNonZeroBranch();
        if (signedBranch == null) return null;

        // Format the SBC operand
        String sbcOperand;
        if (rightOperand.immediateValue != null) {
            sbcOperand = "#" + rightOperand.immediateValue;
        } else if (rightOperand.location == AsmFragmentGeneratorLocation.CONSTANT) {
            sbcOperand = "#{" + rightOperand.binding + "}";
        } else if (rightOperand.location == AsmFragmentGeneratorLocation.ZEROPAGE) {
            sbcOperand = "{" + rightOperand.binding + "}";
        } else if (rightOperand.location == AsmFragmentGeneratorLocation.MEMORY) {
            sbcOperand = "{" + rightOperand.binding + "}";
        } else {
            return null;
        }

        StringBuilder sb = new StringBuilder();
        sb.append("sec\n");
        sb.append("sbc ").append(sbcOperand).append("\n");

        if (cmpBranch.signedNeedsEqualityCheck()) {
            if (cmpBranch == AsmFragmentGeneratorCompareBranch.GT) {
                // GT: skip on equal
                sb.append("beq !e+");
                sb.append("\n");
                sb.append("bvc !+");
                sb.append("\neor #$80\n!:\n");
                sb.append(signedBranch).append("\n");
                sb.append("!e:");
            } else {
                // LE: jump on equal
                sb.append("beq {la1}\n");
                sb.append("bvc !+\neor #$80\n!:\n");
                sb.append(signedBranch);
            }
        } else {
            // Simple: GE, LT
            sb.append("bvc !+\neor #$80\n!:\n");
            sb.append(signedBranch);
        }

        return sb.toString();
    }

    /**
     * Generate the compare instruction for a given left register and right operand.
     * Uses CMP for A, CPX for X, CPY for Y.
     */
    private static String generateCompareInstruction(
            AsmFragmentGeneratorLocation leftLoc,
            ResolvedOperand rightOperand,
            AsmFragmentSignatureExpr rightExpr) {

        String cmpMnemonic;
        switch (leftLoc) {
            case REG_A: cmpMnemonic = "cmp"; break;
            case REG_X: cmpMnemonic = "cpx"; break;
            case REG_Y: cmpMnemonic = "cpy"; break;
            default: return null;
        }

        // For Number operand (literal)
        if (rightOperand.immediateValue != null) {
            return cmpMnemonic + " #" + rightOperand.immediateValue;
        }

        // For register operands: store RIGHT to $ff, compare LEFT with its native CPx
        if (rightOperand.location == AsmFragmentGeneratorLocation.REG_X) {
            if (leftLoc == AsmFragmentGeneratorLocation.REG_A) {
                return "stx $ff\ncmp $ff";
            }
            if (leftLoc == AsmFragmentGeneratorLocation.REG_Y) {
                return "stx $ff\ncpy $ff";
            }
            return null;
        }
        if (rightOperand.location == AsmFragmentGeneratorLocation.REG_Y) {
            if (leftLoc == AsmFragmentGeneratorLocation.REG_A) {
                return "sty $ff\ncmp $ff";
            }
            if (leftLoc == AsmFragmentGeneratorLocation.REG_X) {
                return "sty $ff\ncpx $ff";
            }
            return null;
        }
        if (rightOperand.location == AsmFragmentGeneratorLocation.REG_A) {
            if (leftLoc == AsmFragmentGeneratorLocation.REG_X || leftLoc == AsmFragmentGeneratorLocation.REG_Y) {
                return "sta $ff\n" + cmpMnemonic + " $ff";
            }
            return null;
        }

        // For constant operand
        if (rightOperand.location == AsmFragmentGeneratorLocation.CONSTANT) {
            return cmpMnemonic + " #{" + rightOperand.binding + "}";
        }

        // For memory/zeropage operand
        if (rightOperand.location == AsmFragmentGeneratorLocation.MEMORY ||
                rightOperand.location == AsmFragmentGeneratorLocation.ZEROPAGE) {
            return cmpMnemonic + " {" + rightOperand.binding + "}";
        }

        // For indexed operands (only CMP supports these addressing modes)
        if (cmpMnemonic.equals("cmp")) {
            switch (rightOperand.location) {
                case IDX_CONST_Y:
                    return "cmp {" + rightOperand.binding + "},y";
                case IDX_ZP_Y:
                    return "cmp ({" + rightOperand.binding + "}),y";
                case DEREF_ZP:
                    return "ldy #0\ncmp ({" + rightOperand.binding + "}),y";
                default:
                    break;
            }
        }

        return null;
    }

    /**
     * Check if the rightExpr is the number zero.
     */
    private static boolean isZeroOperand(AsmFragmentSignatureExpr expr) {
        if (expr instanceof AsmFragmentSignatureExpr.Number) {
            return "0".equals(((AsmFragmentSignatureExpr.Number) expr).getName());
        }
        return false;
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
     * Build a {@link MicroOpSequence} for a byte assignment: {@code dst ← src}.
     * <p>
     * Uses {@link MicroOp.Transfer}/{@link MicroOp.Load}/{@link MicroOp.Store}/
     * {@link MicroOp.LoadImm} for direct mappings. X↔Y scratch transfers are sourced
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
            // Phase 7: indexed / indirect source — may need multiple micro-ops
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
            // MEM/ZP/CONST → A → DST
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
     * For "vbuaa" → no binding needed (register).
     * For "vbuz1" → "{z1}".
     * For "vbum1" → "{m1}".
     * For "vbuc1" → "{c1}".
     *
     * @param varName The signature variable name
     * @return The binding placeholder string, or null for register locations
     */
    static String extractBinding(String varName) {
        if (varName.endsWith("aa") || varName.endsWith("xx") || varName.endsWith("yy")) {
            return null; // Register — no binding
        }
        // Extract the slot identifier (z1, m1, c1, etc.) — last 2 characters
        if (varName.length() >= 2) {
            String slot = varName.substring(varName.length() - 2);
            return slot;
        }
        return null;
    }

    /**
     * Format a binding slot for use in ASM instructions.
     * Wraps in curly braces: "z1" → "{z1}", "m1" → "{m1}", "c1" → "{c1}".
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
     * Resolve an ALU right-operand location to a {@code (preamble, Addr)} pair.
     * Delegates to {@link #buildP7PreambleAndAddr} with a fallthrough for
     * {@code CONSTANT}.
     */
    static java.util.Map.Entry<java.util.List<MicroOp>, Addr> buildAluOperandAddrWithPreamble(
            AsmFragmentGeneratorLocation loc, String binding) {
        if (loc == AsmFragmentGeneratorLocation.CONSTANT) {
            return new java.util.AbstractMap.SimpleEntry<>(
                    java.util.Collections.emptyList(),
                    Addr.imm("#{" + binding + "}"));
        }
        return buildP7PreambleAndAddr(loc, binding);
    }

    /**
     * Phase 7 dispatcher for assignments where the LHS is a Phase 7 location
     * (DerefIdx / DerefSimple).  Handles:
     * <ol>
     *   <li><b>Assign-store</b>: {@code P7 = (reg | const)} — load src to A (if not already A)
     *       + store A to P7.</li>
     *   <li><b>Assign-cross-simple</b>: {@code P7 = P7'} — for {@code IDX_CONST_X ↔ IDX_CONST_Y}
     *       (swap index register; same {@code {c}} base). Cross-mem and cross-zp-ptr
      *       cases with distinct bindings are deferred (Phase 20).</li>
     *   <li><b>In-place inc/dec</b>: {@code P7 = _inc_P7 / _dec_P7} on the <em>same</em>
     *       expression, or {@code P7 = P7 _plus_1 / _minus_1}.</li>
     *   <li><b>Alu RMW (same-ptr)</b>: {@code P7 = P7 op RHS} where LHS equals left operand.</li>
     *   <li><b>Pbuc1-derefidx-vbuaa</b>: special case where index is A — {@code tax; sta {c},x}.</li>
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
        // (DEREF_MEM_C LHS — not modelled by resolveOperand).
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
            // IDX_CONST_X/IDX_CONST_Y pair: no preamble → always safe.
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
                // P7 = P7 _plus_1 / _minus_1 → in-place inc/dec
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
            }
        }

        return null;
    }

    /**
     * Emit the in-place inc/dec micro-op sequence for a Phase 7 destination.
     * <ul>
     *   <li>{@code IDX_CONST_X}: native {@code inc {c},x} / {@code dec {c},x}.</li>
     *   <li>All other Phase 7 locations: load A → {@code clc/adc #1} / {@code sec/sbc #1}
     *       → store A, with the addressing preamble emitted once and reused by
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
     *       (A already holds the value — no load needed).</li>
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
            out.add(aluDataOpP7(aluOp, pa.getValue()));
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
            out.add(aluDataOpP7(aluOp, rhsAddr));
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

    private static MicroOp aluDataOpP7(AsmFragmentGeneratorAluOp aluOp, Addr addr) {
        switch (aluOp) {
            case PLUS:  return new MicroOp.Adc(addr);
            case MINUS: return new MicroOp.Sbc(addr);
            case BAND:  return new MicroOp.And(addr);
            case BOR:   return new MicroOp.Ora(addr);
            case BXOR:  return new MicroOp.Eor(addr);
            default:    return null;
        }
    }


    // =====================================================================
    // Phase 7 — Item 3: byte-extraction RHS (`_byte` / `_byte0` / `_byte1`)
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

        // Special: DerefIdx(ptr=ZEROPAGE, idx=CONSTANT) — not in resolveOperand.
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
    // Phase 7 — Item 2: pbum1_derefidx_vbuc1 = (vbuaa | pbum*_derefidx_vbuyy)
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

        // Shape 2: =pbum_derefidx_vbuyy (same ptr) — Y live, A carrier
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
    // Phase 7 — Item 1: cross-pointer mem-mem (DEREF_MEM_Y = DEREF_MEM_Y [op c])
    // =====================================================================

    private static AsmFragmentTemplate tryGenerateCrossMemMemY(
            AsmFragmentSignatureExpr lValue, AsmFragmentSignatureExpr rValue,
            String sigName, TargetCpu targetCpu) {
        String dstBinding = matchMemDerefIdxY(lValue);
        if (dstBinding == null) return null;

        // Shape A: assign-cross — RHS=DerefIdx(MEM ptr', REG_Y), distinct binding.
        if (rValue instanceof AsmFragmentSignatureExpr.DerefIdx) {
            String srcBinding = matchMemDerefIdxY(rValue);
            if (srcBinding == null || srcBinding.equals(dstBinding)) return null;
            java.util.List<MicroOp> out = new java.util.ArrayList<>();
            appendBuildPtrAt(out, dstBinding, RegisterId.A, "$fc", "$fd");
            appendBuildPtrAt(out, srcBinding, RegisterId.A, "$fe", "$ff");
            out.add(new MicroOp.Load(RegisterId.A, new Addr.ZpIndYLit("$fe")));
            out.add(new MicroOp.Store(RegisterId.A, new Addr.ZpIndYLit("$fc")));
            return emitIndexedDeref(out, sigName, targetCpu);
        }

        // Shape B: ALU-RMW with constant — RHS=Binary(left=DerefIdx(MEM, Y), op, right=CONST).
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
            appendBuildPtrAt(out, dstBinding, RegisterId.A, "$fe", "$ff");
            appendBuildPtrAt(out, srcBinding, RegisterId.A, "$fc", "$fd");
            out.add(new MicroOp.Load(RegisterId.A, new Addr.ZpIndYLit("$fc")));
            if (aluOp.getCarrySetup() != null) out.add(aluCarrySetupOpP7(aluOp));
            out.add(aluDataOpP7(aluOp, Addr.imm("#{" + cBinding + "}")));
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

    /** Append 4-line ptr-build {ld {m}; st lo; ld {m}+1; st hi}. */
    private static void appendBuildPtrAt(java.util.List<MicroOp> out, String memBinding,
            RegisterId via, String slotLow, String slotHigh) {
        String ld = (via == RegisterId.Y) ? "ldy" : (via == RegisterId.X) ? "ldx" : "lda";
        String st = (via == RegisterId.Y) ? "sty" : (via == RegisterId.X) ? "stx" : "sta";
        out.add(new MicroOp.RawAsm(ld + " {" + memBinding + "}"));
        out.add(new MicroOp.RawAsm(st + " " + slotLow));
        out.add(new MicroOp.RawAsm(ld + " {" + memBinding + "}+1"));
        out.add(new MicroOp.RawAsm(st + " " + slotHigh));
    }

    /**
     * Item 4: cross-pointer mem-mem conditional jump.
     * Pattern: DEREF_MEM_Y CMP DEREF_MEM_Y then la1 — distinct mem bindings.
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
        appendBuildPtrAt(out, leftBinding,  RegisterId.A, "$fc", "$fd");
        appendBuildPtrAt(out, rightBinding, RegisterId.A, "$fe", "$ff");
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

        // X↔Y transfers route via A on 6502 (TYA+TAX / TXA+TAY), so A is also clobbered.
        if ((dstLoc == AsmFragmentGeneratorLocation.REG_X && srcLoc == AsmFragmentGeneratorLocation.REG_Y)
                || (dstLoc == AsmFragmentGeneratorLocation.REG_Y && srcLoc == AsmFragmentGeneratorLocation.REG_X)) {
            cA = true;
        }

        return new AsmFragmentClobber(cA, cX, cY, cZ);
    }
}



