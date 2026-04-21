package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentClobber;
import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.BranchCond;
import dk.camelot64.kickc.fragment.microop.CpuTarget;
import dk.camelot64.kickc.fragment.microop.CpuTargetRegistry;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.MicroOpFeatureFlag;
import dk.camelot64.kickc.fragment.microop.MicroOpSequence;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.model.TargetCpu;
import dk.camelot64.kickc.model.operators.OperatorBinary;
import dk.camelot64.kickc.model.operators.OperatorUnary;
import dk.camelot64.kickc.model.operators.Operators;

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
        if (!isPhase1Location(dstLoc) || !isPhase1Location(srcLoc)) return null;

        // Cannot store into a constant
        if (dstLoc == AsmFragmentGeneratorLocation.CONSTANT) return null;

        String srcBinding = extractBinding(srcName);
        String dstBinding = extractBinding(dstName);

        String body;
        if (MicroOpFeatureFlag.isEnabled()) {
            // Stage M2: micro-op path — identical output for mos6502/mos6502x; no byte-level STZ difference
            body = generateByteAssignBodyViaOps(
                    dstLoc, dstBinding, srcLoc, srcBinding, CpuTargetRegistry.of(targetCpu));
        } else {
            body = generateByteAssignBody(dstLoc, dstBinding, srcLoc, srcBinding);
        }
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
        if (MicroOpFeatureFlag.isEnabled()) {
            // Stage M2 Phase 5a: micro-op path — wdc65c02 uses STZ for zero-extend tails
            body = generateMultiByteAssignBodyViaOps(
                    dstLoc, dstBinding, dstWidth, srcLoc, srcBinding, srcWidth,
                    CpuTargetRegistry.of(targetCpu));
        } else {
            body = generateMultiByteAssignBody(dstLoc, dstBinding, dstWidth,
                    srcLoc, srcBinding, srcWidth);
        }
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
        if (MicroOpFeatureFlag.isEnabled()) {
            // Stage M2 Phase 5b: micro-op path.
            // In this phase all three CPU targets produce identical output — the
            // micro-op IR scaffolding is laid here so future peepholes (e.g.
            // mos6502x ISC/DCP composites) can be added without changing callers.
            // See [FRAG-MICROOP-PHASE-REWORK] Phase 5b and [FRAG-MICROOP-CPU-OPTIMS-P5B].
            body = generateMultiByteAluBodyViaOps(aluOp,
                    dstLoc, dstBinding, leftLoc, leftBinding, rightLoc, rightBinding,
                    width, CpuTargetRegistry.of(targetCpu));
        } else {
            body = generateMultiByteAluBody(aluOp, dstLoc, dstBinding, leftLoc, leftBinding, rightLoc, rightBinding, width);
        }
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
        if (MicroOpFeatureFlag.isEnabled()) {
            // Stage M2 Phase 5c: micro-op path.
            // ShlWide/ShrWide produce identical output on all three CPU targets —
            // the macro-ops are scaffolding for future native-wide-shift instructions
            // (e.g. 65CE02's ASW/LSR). See [FRAG-MICROOP-PHASE-REWORK] Phase 5c.
            MicroOp op = isLeft
                    ? new MicroOp.ShlWide(dstBinding, dstType.getByteWidth())
                    : new MicroOp.ShrWide(dstBinding, dstType.getByteWidth(), dstType.isSigned());
            body = CpuTargetRegistry.of(targetCpu).lower(op).toAsmBody();
        } else {
            body = strategy.generateShiftSequence(dstBinding, dstType.getByteWidth());
        }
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
        if (MicroOpFeatureFlag.isEnabled()) {
            // Stage M2 Phase 5d: micro-op path.
            // IncWide/DecWide produce identical output on all three CPU targets at this phase.
            // See [FRAG-MICROOP-PHASE-REWORK] Phase 5d and [FRAG-MICROOP-CPU-OPTIMS-P5D].
            MicroOp wideOp = isIncrement
                    ? new MicroOp.IncWide(dstBinding, dstType.getByteWidth())
                    : new MicroOp.DecWide(dstBinding, dstType.getByteWidth());
            body = CpuTargetRegistry.of(targetCpu).lower(wideOp).toAsmBody();
        } else {
            body = strategy.generateSequence(dstBinding, dstType.getByteWidth());
        }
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

        // Destination must be REG_A (lda instruction)
        if (dstLoc != AsmFragmentGeneratorLocation.REG_A) return null;

        String srcBinding = extractBinding(srcName);
        return new AsmFragmentTemplate(sigName, "lda " + memRef(srcBinding, byteOffset), targetCpu);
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

        // Resolve the right operand to a location and binding
        ResolvedOperand rightOperand = resolveOperand(rightExpr);
        if (rightOperand == null) return null;

        // Right operand must be a supported ALU location
        if (!isAluOperandLocation(rightOperand.location)) return null;

        String rightName = (rightExpr instanceof AsmFragmentSignatureExpr.Variable)
                ? ((AsmFragmentSignatureExpr.Variable) rightExpr).getName() : "";

        String body;
        if (MicroOpFeatureFlag.isEnabled()) {
            // Stage M2 Phase 2: micro-op path — identical output for all three targets in this phase.
            // CPU-specific peepholes (ANC/ALR for mos6502x, BIT#imm/TRB/TSB for wdc65c02) are deferred.
            // See [FRAG-MICROOP-PHASE-REWORK] Phase 2 and [FRAG-MICROOP-CPU-OPTIMS-P2].
            body = generateByteAluBodyViaOps(aluOp, rightOperand.location, rightOperand.binding,
                    rightOperand.immediateValue, CpuTargetRegistry.of(targetCpu));
        } else {
            body = generateByteAluBody(aluOp, rightOperand.location, rightOperand.binding,
                    rightOperand.immediateValue, leftName, rightName);
        }
        if (body == null) return null;

        return new AsmFragmentTemplate(sigName, body, targetCpu);
    }

    /**
     * A resolved operand: its location and binding placeholder.
     */
    private static class ResolvedOperand {
        final AsmFragmentGeneratorLocation location;
        final String binding; // null for registers, e.g. "c1", "m1", "z1" for memory/const
        final String immediateValue; // non-null for literal numbers (e.g. "1", "2")
        ResolvedOperand(AsmFragmentGeneratorLocation location, String binding) {
            this.location = location;
            this.binding = binding;
            this.immediateValue = null;
        }
        ResolvedOperand(AsmFragmentGeneratorLocation location, String binding, String immediateValue) {
            this.location = location;
            this.binding = binding;
            this.immediateValue = immediateValue;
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
     * @param leftName     The left operand name (for self-op detection)
     * @param rightName    The right operand name (for self-op detection)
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
            case IDX_ZP_Y:
            case DEREF_ZP:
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
            if (MicroOpFeatureFlag.isEnabled()) {
                body = generateByteIncDecBodyViaOps(dstLoc, dstBinding, operandLoc, operandBinding,
                        true, CpuTargetRegistry.of(targetCpu));
            } else {
                body = generateByteIncDec(dstLoc, dstBinding, operandLoc, operandBinding, true);
            }
        } else if (operator == Operators.DECREMENT) {
            if (MicroOpFeatureFlag.isEnabled()) {
                body = generateByteIncDecBodyViaOps(dstLoc, dstBinding, operandLoc, operandBinding,
                        false, CpuTargetRegistry.of(targetCpu));
            } else {
                body = generateByteIncDec(dstLoc, dstBinding, operandLoc, operandBinding, false);
            }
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

        // Left operand (the value being shifted) must be a variable
        if (!(leftExpr instanceof AsmFragmentSignatureExpr.Variable)) return null;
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
            AsmFragmentGeneratorLocation dstLoc, String dstName,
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
                String dstBinding = extractBinding(dstName);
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
                && dstLoc == leftLoc && java.util.Objects.equals(extractBinding(dstName), extractBinding(leftName))) {
            if (shiftCount == 1 && !isSignedRightShift) {
                String dstBinding = extractBinding(dstName);
                return (isLeft ? "asl" : "lsr") + " {" + dstBinding + "}";
            }
            return null;
        }

        return null;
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
        if (MicroOpFeatureFlag.isEnabled()) {
            // Stage M2 Phase 5e: micro-op path.
            // In this phase all three CPU targets produce identical output — the
            // micro-op scaffolding is laid here so future peepholes (e.g. wdc65c02 BRA for
            // GE-0 multi-byte) can be added without changing callers.
            // See [FRAG-MICROOP-PHASE-REWORK] Phase 5e and [FRAG-MICROOP-CPU-OPTIMS-P5E].
            body = generateMultiByteCompareBodyViaOps(cmpBranch,
                    leftLoc, leftBinding, rightLoc, rightBinding, width,
                    CpuTargetRegistry.of(targetCpu));
        } else {
            body = generateMultiByteCompareBody(cmpBranch, leftLoc, leftBinding, rightLoc, rightBinding, width);
        }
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

        AsmFragmentGeneratorLocation leftLoc = AsmFragmentGeneratorLocation.fromSignatureVar(leftName);
        if (leftLoc == null) return null;

        // Resolve the right operand
        ResolvedOperand rightOperand = resolveOperand(rightExpr);
        if (rightOperand == null) return null;

        String body;
        if (MicroOpFeatureFlag.isEnabled()) {
            // Stage M2 Phase 3: micro-op path.
            // The only CPU-specific delta in this phase is that wdc65c02 emits "bra {la1}"
            // for the unconditional-jump case (GE 0 is always true).  All other comparison
            // bodies are generated by the legacy string helpers and wrapped transparently.
            // See [FRAG-MICROOP-PHASE-REWORK] Phase 3 and [FRAG-MICROOP-CPU-OPTIMS-P3].
            body = generateByteCompareBodyViaOps(isSigned, leftLoc, leftName,
                    cmpBranch, rightExpr, CpuTargetRegistry.of(targetCpu));
        } else {
            if (isSigned) {
                body = generateSignedByteCompare(leftLoc, leftName, cmpBranch, rightOperand, rightExpr);
            } else {
                body = generateUnsignedByteCompare(leftLoc, leftName, cmpBranch, rightOperand, rightExpr);
            }
        }
        if (body == null) return null;

        return new AsmFragmentTemplate(condJump.getName(), body, targetCpu);
    }

    // =====================================================================
    // Phase 3: Byte Compare — Micro-Op-based path (Stage M2)
    // =====================================================================

    /**
     * Generate the ASM body for a byte conditional-jump via the micro-op IR.
     * <p>
     * <b>Stage M2 scope:</b> the only CPU-specific transformation at this phase is that
     * {@code wdc65c02} emits {@code bra {la1}} for the unconditional-jump case
     * ({@code GE 0} is always true) instead of the 3-byte {@code jmp {la1}}.
     * All other comparison bodies are generated by the existing legacy string helpers
     * and are identical across all three CPU targets.
     * <p>
     * Future phases will add proper micro-op sequences for comparison bodies
     * (see [FRAG-MICROOP-PHASE-REWORK] Phase 3 and [FRAG-MICROOP-CPU-OPTIMS-P3]).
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

        // Unconditional jump (GE 0 is always true): emit via JUMP micro-op so
        // wdc65c02 can substitute "bra {la1}" for "jmp {la1}".
        if (!isSigned
                && cmpBranch == AsmFragmentGeneratorCompareBranch.GE
                && isZeroOperand(rightExpr)) {
            return cpuTarget.lower(new MicroOp.Branch(BranchCond.JUMP, "{la1}")).toAsmBody();
        }

        // All other patterns: delegate to the legacy string generators.
        // CPU output is identical across mos6502 / mos6502x / wdc65c02 at this stage.
        ResolvedOperand rightOperand = resolveOperand(rightExpr);
        if (rightOperand == null) return null;

        if (isSigned) {
            return generateSignedByteCompare(leftLoc, leftName, cmpBranch, rightOperand, rightExpr);
        } else {
            return generateUnsignedByteCompare(leftLoc, leftName, cmpBranch, rightOperand, rightExpr);
        }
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

        // General case not handled for memory yet — fall back
        return null;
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
                sb.append("beq !e+\n");
                sb.append("bvc !+\neor #$80\n!:\n");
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
    // Phase 1 / Phase 5a: Micro-Op-based emission (Stage M2)
    // See [FRAG-MICROOP-PHASE-REWORK] Phase 1 and Phase 5a
    // =====================================================================

    /**
     * Generate the ASM body for a byte assignment via the micro-op IR.
     * <p>
     * Produces a {@link MicroOpSequence} from the location/binding info and lowers it
     * through the given {@link CpuTarget}.  For {@code mos6502} and {@code mos6502x} the
     * output is byte-for-byte identical to {@link #generateByteAssignBody}; no byte-level
     * CPU differences exist at this phase (STZ only affects multi-byte zero-fill in Phase 5a).
     * <p>
     * Called by {@link #generateAssignment} when {@code MicroOpFeatureFlag.isEnabled()}.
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
     * {@link MicroOp.LoadImm} for clean mappings; falls back to {@link MicroOp.RawAsm}
     * for the X↔Y via-temp-$ff corner cases that are not modelled by the starter IR.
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
            // X↔Y via temp $ff: no native instruction — use RawAsm fallback
            String raw = getRegToRegTransfer(dstLoc, srcLoc);
            if (raw == null) return null;
            return MicroOpSequence.of(new MicroOp.RawAsm(raw));
        }

        // --- DST = A ---
        if (dstLoc == AsmFragmentGeneratorLocation.REG_A) {
            MicroOp op = buildLoadToAOp(srcLoc, srcBinding);
            if (op == null) return null;
            return MicroOpSequence.of(op);
        }

        // --- DST = X ---
        if (dstLoc == AsmFragmentGeneratorLocation.REG_X) {
            switch (srcLoc) {
                case REG_A:
                    return MicroOpSequence.of(new MicroOp.Transfer(RegisterId.A, RegisterId.X));
                case MEMORY:
                    return MicroOpSequence.of(new MicroOp.Load(RegisterId.X, Addr.abs(srcBinding)));
                case ZEROPAGE:
                    return MicroOpSequence.of(new MicroOp.Load(RegisterId.X, Addr.zp(srcBinding)));
                case CONSTANT:
                    return MicroOpSequence.of(new MicroOp.LoadImm(RegisterId.X, "#" + formatBinding(srcBinding)));
                default:
                    // REG_Y → temp: RawAsm
                    break;
            }
            String raw = loadToX(srcLoc, srcBinding);
            if (raw == null) return null;
            return MicroOpSequence.of(new MicroOp.RawAsm(raw));
        }

        // --- DST = Y ---
        if (dstLoc == AsmFragmentGeneratorLocation.REG_Y) {
            switch (srcLoc) {
                case REG_A:
                    return MicroOpSequence.of(new MicroOp.Transfer(RegisterId.A, RegisterId.Y));
                case MEMORY:
                    return MicroOpSequence.of(new MicroOp.Load(RegisterId.Y, Addr.abs(srcBinding)));
                case ZEROPAGE:
                    return MicroOpSequence.of(new MicroOp.Load(RegisterId.Y, Addr.zp(srcBinding)));
                case CONSTANT:
                    return MicroOpSequence.of(new MicroOp.LoadImm(RegisterId.Y, "#" + formatBinding(srcBinding)));
                default:
                    // REG_X → temp: RawAsm
                    break;
            }
            String raw = loadToY(srcLoc, srcBinding);
            if (raw == null) return null;
            return MicroOpSequence.of(new MicroOp.RawAsm(raw));
        }

        // --- DST = MEMORY or ZEROPAGE ---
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

    /**
     * Build the {@link MicroOp} that loads {@code srcLoc}/{@code srcBinding} into A.
     * Returns {@code null} for locations that cannot be loaded into A directly.
     */
    private static MicroOp buildLoadToAOp(
            AsmFragmentGeneratorLocation srcLoc, String srcBinding) {
        switch (srcLoc) {
            case REG_X:   return new MicroOp.Transfer(RegisterId.X, RegisterId.A);
            case REG_Y:   return new MicroOp.Transfer(RegisterId.Y, RegisterId.A);
            case MEMORY:  return new MicroOp.Load(RegisterId.A, Addr.abs(srcBinding));
            case ZEROPAGE:return new MicroOp.Load(RegisterId.A, Addr.zp(srcBinding));
            case CONSTANT:return new MicroOp.LoadImm(RegisterId.A, "#" + formatBinding(srcBinding));
            default:      return null;
        }
    }

    // =====================================================================
    // Phase 5a: Micro-Op-based multi-byte assignment (Stage M2)
    // =====================================================================

    /**
     * Generate the ASM body for a multi-byte assignment via the micro-op IR.
     * <p>
     * Uses {@link MicroOp.ZeroFillRun} for zero-extend tail bytes, which lets
     * {@link dk.camelot64.kickc.fragment.microop.CpuTargetWdc65c02} replace the legacy
     * {@code lda #0; sta; sta; …} sequence with individual {@code stz} instructions
     * (one STZ saves 2 bytes per byte; a 4-byte dword zero-extension saves 4 bytes total).
     * On {@code mos6502} the {@code ZeroFillRun} lowers to the same optimized
     * {@code lda #0; sta; sta; …} output as the legacy path.
     *
     * @param dstLoc     destination storage class
     * @param dstBinding destination binding name
     * @param dstWidth   destination byte width (2, 3, or 4)
     * @param srcLoc     source storage class
     * @param srcBinding source binding name
     * @param srcWidth   source byte width (may differ from dstWidth)
     * @param cpuTarget  CPU target for lowering
     * @return the lowered ASM body, or {@code null} if unsupported
     */
    static String generateMultiByteAssignBodyViaOps(
            AsmFragmentGeneratorLocation dstLoc, String dstBinding, int dstWidth,
            AsmFragmentGeneratorLocation srcLoc, String srcBinding, int srcWidth,
            CpuTarget cpuTarget) {

        int copyWidth = Math.min(dstWidth, srcWidth);

        MicroOpSequence.Builder b = MicroOpSequence.builder();

        // Copy bytes from source to destination
        for (int i = 0; i < copyWidth; i++) {
            MicroOp load  = buildMultiByteLoadOp(srcLoc, srcBinding, i);
            MicroOp store = buildMultiByteStoreOp(dstLoc, dstBinding, i);
            if (load == null || store == null) return null;
            b.add(load).add(store);
        }

        // Zero-fill tail (ZeroFillRun enables STZ on wdc65c02)
        if (dstWidth > srcWidth) {
            boolean dstIsZp = dstLoc == AsmFragmentGeneratorLocation.ZEROPAGE;
            b.add(new MicroOp.ZeroFillRun(dstBinding, dstIsZp, copyWidth, dstWidth - copyWidth));
        }

        return cpuTarget.lowerAll(b.build()).toAsmBody();
    }

    /**
     * Build the micro-op that loads byte {@code byteIndex} of a multi-byte source into A.
     */
    private static MicroOp buildMultiByteLoadOp(
            AsmFragmentGeneratorLocation srcLoc, String srcBinding, int byteIndex) {
        switch (srcLoc) {
            case MEMORY:   return new MicroOp.Load(RegisterId.A, Addr.absOff(srcBinding, byteIndex));
            case ZEROPAGE: return new MicroOp.Load(RegisterId.A, Addr.zpOff(srcBinding, byteIndex));
            case CONSTANT: return new MicroOp.LoadImm(RegisterId.A, constByteImm(srcBinding, byteIndex));
            default:       return null;
        }
    }

    /**
     * Build the micro-op that stores A into byte {@code byteIndex} of a multi-byte destination.
     */
    private static MicroOp buildMultiByteStoreOp(
            AsmFragmentGeneratorLocation dstLoc, String dstBinding, int byteIndex) {
        switch (dstLoc) {
            case MEMORY:   return new MicroOp.Store(RegisterId.A, Addr.absOff(dstBinding, byteIndex));
            case ZEROPAGE: return new MicroOp.Store(RegisterId.A, Addr.zpOff(dstBinding, byteIndex));
            default:       return null;
        }
    }

    // =====================================================================
    // Phase 1: Byte Assignment (legacy string-building path)
    // =====================================================================

    /**
     * Generate the ASM body for a byte assignment: dst = src.
     */
    static String generateByteAssignBody(
            AsmFragmentGeneratorLocation dstLoc, String dstBinding,
            AsmFragmentGeneratorLocation srcLoc, String srcBinding) {

        // Same location and same binding: no-op
        if (dstLoc == srcLoc && java.util.Objects.equals(dstBinding, srcBinding)) return "";

        // --- Register to Register (special transfer instructions) ---
        if (dstLoc.isRegister() && srcLoc.isRegister()) {
            return getRegToRegTransfer(dstLoc, srcLoc);
        }

        // --- Register destination: load into that register ---
        if (dstLoc == AsmFragmentGeneratorLocation.REG_A) {
            // Load src into A
            return loadToA(srcLoc, srcBinding);
        }
        if (dstLoc == AsmFragmentGeneratorLocation.REG_X) {
            return loadToX(srcLoc, srcBinding);
        }
        if (dstLoc == AsmFragmentGeneratorLocation.REG_Y) {
            return loadToY(srcLoc, srcBinding);
        }

        // --- Memory/ZP destination ← register source ---
        if ((dstLoc == AsmFragmentGeneratorLocation.ZEROPAGE || dstLoc == AsmFragmentGeneratorLocation.MEMORY)) {
            if (srcLoc == AsmFragmentGeneratorLocation.REG_A) {
                return "sta " + formatBinding(dstBinding);
            }
            if (srcLoc == AsmFragmentGeneratorLocation.REG_X) {
                return "stx " + formatBinding(dstBinding);
            }
            if (srcLoc == AsmFragmentGeneratorLocation.REG_Y) {
                return "sty " + formatBinding(dstBinding);
            }
            // Memory ← Memory/ZP/Constant: must go through A
            String load = loadToA(srcLoc, srcBinding);
            String store = "sta " + formatBinding(dstBinding);
            if (load == null) return null;
            return load + "\n" + store;
        }

        return null;
    }

    // --- Helper: register-to-register transfer ---

    private static String getRegToRegTransfer(AsmFragmentGeneratorLocation dst, AsmFragmentGeneratorLocation src) {
        if (dst == src) return "";
        if (dst == AsmFragmentGeneratorLocation.REG_A && src == AsmFragmentGeneratorLocation.REG_X) return "txa";
        if (dst == AsmFragmentGeneratorLocation.REG_A && src == AsmFragmentGeneratorLocation.REG_Y) return "tya";
        if (dst == AsmFragmentGeneratorLocation.REG_X && src == AsmFragmentGeneratorLocation.REG_A) return "tax";
        if (dst == AsmFragmentGeneratorLocation.REG_Y && src == AsmFragmentGeneratorLocation.REG_A) return "tay";
        if (dst == AsmFragmentGeneratorLocation.REG_X && src == AsmFragmentGeneratorLocation.REG_Y) return "sty $ff\nldx $ff";
        if (dst == AsmFragmentGeneratorLocation.REG_Y && src == AsmFragmentGeneratorLocation.REG_X) return "stx $ff\nldy $ff";
        return null;
    }

    // --- Helper: load value into A ---

    private static String loadToA(AsmFragmentGeneratorLocation srcLoc, String srcBinding) {
        switch (srcLoc) {
            case REG_A: return null; // no-op, but handled by same-location check
            case REG_X: return "txa";
            case REG_Y: return "tya";
            case ZEROPAGE:
            case MEMORY:
                return "lda " + formatBinding(srcBinding);
            case CONSTANT:
                return "lda #" + formatBinding(srcBinding);
            default:
                return null;
        }
    }

    // --- Helper: load value into X ---

    private static String loadToX(AsmFragmentGeneratorLocation srcLoc, String srcBinding) {
        switch (srcLoc) {
            case REG_A: return "tax";
            case REG_Y: return "sty $ff\nldx $ff";
            case ZEROPAGE:
            case MEMORY:
                return "ldx " + formatBinding(srcBinding);
            case CONSTANT:
                return "ldx #" + formatBinding(srcBinding);
            default:
                return null;
        }
    }

    // --- Helper: load value into Y ---

    private static String loadToY(AsmFragmentGeneratorLocation srcLoc, String srcBinding) {
        switch (srcLoc) {
            case REG_A: return "tay";
            case REG_X: return "stx $ff\nldy $ff";
            case ZEROPAGE:
            case MEMORY:
                return "ldy " + formatBinding(srcBinding);
            case CONSTANT:
                return "ldy #" + formatBinding(srcBinding);
            default:
                return null;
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
    private static boolean isPhase1Location(AsmFragmentGeneratorLocation loc) {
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

        // X↔Y transfer via temp: only target register clobbered (already set above)

        return new AsmFragmentClobber(cA, cX, cY, cZ);
    }
}



