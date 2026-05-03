package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;

import java.util.Collections;

/**
 * Resolves an ASM fragment signature expression to a table-generator operand.
 * <p>
 * This is the recursive visitor-backed replacement for the old
 * {@code AsmFragmentTableGenerator.resolveOperand()} instanceof chain.
 */
final class AsmFragmentOperandResolver
        extends AsmFragmentSignatureExpr.BaseVisitor<AsmFragmentTableGenerator.ResolvedOperand> {

    @Override
    public AsmFragmentTableGenerator.ResolvedOperand visitVariable(AsmFragmentSignatureExpr.Variable var) {
        AsmFragmentGeneratorLocation loc = AsmFragmentGeneratorLocation.fromSignatureVar(var.getName());
        if (loc == null) return null;
        String binding = AsmFragmentTableGenerator.extractBinding(var.getName());
        return new AsmFragmentTableGenerator.ResolvedOperand(loc, binding);
    }

    @Override
    public AsmFragmentTableGenerator.ResolvedOperand visitDerefIdx(AsmFragmentSignatureExpr.DerefIdx derefIdx) {
        // e.g. pbuc1_derefidx_vbuxx -> indexed access
        AsmFragmentSignatureExpr pointer = derefIdx.getPointer();
        AsmFragmentSignatureExpr index = derefIdx.getIndex();
        // pointer must be a variable, index must be a variable
        if (!(pointer instanceof AsmFragmentSignatureExpr.Variable)) return null;
        if (!(index instanceof AsmFragmentSignatureExpr.Variable)) return null;
        AsmFragmentTableGenerator.ResolvedOperand ptr = pointer.accept(this);
        AsmFragmentTableGenerator.ResolvedOperand idx = index.accept(this);
        if (ptr == null || idx == null) return null;
        String ptrBinding = ptr.binding;
        String idxBinding = idx.binding;
        AsmFragmentGeneratorLocation ptrLoc = ptr.location;
        AsmFragmentGeneratorLocation idxLoc = idx.location;
        if (ptrLoc == null || idxLoc == null) return null;
        // Determine the indexed location type
        if (ptrLoc == AsmFragmentGeneratorLocation.CONSTANT && idxLoc == AsmFragmentGeneratorLocation.REG_X) {
            return new AsmFragmentTableGenerator.ResolvedOperand(AsmFragmentGeneratorLocation.IDX_CONST_X, ptrBinding);
        }
        if (ptrLoc == AsmFragmentGeneratorLocation.CONSTANT && idxLoc == AsmFragmentGeneratorLocation.REG_Y) {
            return new AsmFragmentTableGenerator.ResolvedOperand(AsmFragmentGeneratorLocation.IDX_CONST_Y, ptrBinding);
        }
        if (ptrLoc == AsmFragmentGeneratorLocation.ZEROPAGE && idxLoc == AsmFragmentGeneratorLocation.REG_Y) {
            return new AsmFragmentTableGenerator.ResolvedOperand(AsmFragmentGeneratorLocation.IDX_ZP_Y, ptrBinding);
        }
        if (ptrLoc == AsmFragmentGeneratorLocation.ZEROPAGE && idxLoc == AsmFragmentGeneratorLocation.REG_X) {
            return new AsmFragmentTableGenerator.ResolvedOperand(AsmFragmentGeneratorLocation.IDX_ZP_X, ptrBinding);
        }
        if (ptrLoc == AsmFragmentGeneratorLocation.MEMORY && idxLoc == AsmFragmentGeneratorLocation.REG_Y) {
            return new AsmFragmentTableGenerator.ResolvedOperand(AsmFragmentGeneratorLocation.DEREF_MEM_Y, ptrBinding);
        }
        // Index by A: needs TAY preamble, then use IDX_CONST_Y / IDX_ZP_Y
        if (ptrLoc == AsmFragmentGeneratorLocation.CONSTANT && idxLoc == AsmFragmentGeneratorLocation.REG_A) {
            return new AsmFragmentTableGenerator.ResolvedOperand(AsmFragmentGeneratorLocation.IDX_CONST_Y, ptrBinding, null,
                    Collections.singletonList(new MicroOp.Transfer(RegisterId.A, RegisterId.Y)));
        }
        if (ptrLoc == AsmFragmentGeneratorLocation.ZEROPAGE && idxLoc == AsmFragmentGeneratorLocation.REG_A) {
            return new AsmFragmentTableGenerator.ResolvedOperand(AsmFragmentGeneratorLocation.IDX_ZP_Y, ptrBinding, null,
                    Collections.singletonList(new MicroOp.Transfer(RegisterId.A, RegisterId.Y)));
        }
        // Index by ZP/MEM/CONST: needs LDY preamble
        if (ptrLoc == AsmFragmentGeneratorLocation.CONSTANT
                && (idxLoc == AsmFragmentGeneratorLocation.ZEROPAGE
                 || idxLoc == AsmFragmentGeneratorLocation.MEMORY
                 || idxLoc == AsmFragmentGeneratorLocation.CONSTANT)) {
            MicroOp preOp = AsmFragmentIndexedDerefOps.buildLoadYFromLoc(idxLoc, idxBinding);
            if (preOp == null) return null;
            return new AsmFragmentTableGenerator.ResolvedOperand(AsmFragmentGeneratorLocation.IDX_CONST_Y, ptrBinding, null,
                    Collections.singletonList(preOp));
        }
        if (ptrLoc == AsmFragmentGeneratorLocation.ZEROPAGE
                && (idxLoc == AsmFragmentGeneratorLocation.ZEROPAGE
                 || idxLoc == AsmFragmentGeneratorLocation.MEMORY
                 || idxLoc == AsmFragmentGeneratorLocation.CONSTANT)) {
            MicroOp preOp = AsmFragmentIndexedDerefOps.buildLoadYFromLoc(idxLoc, idxBinding);
            if (preOp == null) return null;
            return new AsmFragmentTableGenerator.ResolvedOperand(AsmFragmentGeneratorLocation.IDX_ZP_Y, ptrBinding, null,
                    Collections.singletonList(preOp));
        }
        return null;
    }

    @Override
    public AsmFragmentTableGenerator.ResolvedOperand visitDerefSimple(AsmFragmentSignatureExpr.DerefSimple deref) {
        // e.g. _deref_pbuz1 -> indirect via ZP pointer
        AsmFragmentSignatureExpr pointer = deref.getPointer();
        if (!(pointer instanceof AsmFragmentSignatureExpr.Variable)) return null;
        AsmFragmentTableGenerator.ResolvedOperand ptr = pointer.accept(this);
        if (ptr == null) return null;
        if (ptr.location == AsmFragmentGeneratorLocation.ZEROPAGE) {
            return new AsmFragmentTableGenerator.ResolvedOperand(AsmFragmentGeneratorLocation.DEREF_ZP, ptr.binding);
        }
        if (ptr.location == AsmFragmentGeneratorLocation.MEMORY) {
            return new AsmFragmentTableGenerator.ResolvedOperand(AsmFragmentGeneratorLocation.DEREF_MEM, ptr.binding);
        }
        if (ptr.location == AsmFragmentGeneratorLocation.CONSTANT) {
            // _deref_pbuc1 -> absolute load/store: lda {c1} / sta {c1}
            return new AsmFragmentTableGenerator.ResolvedOperand(AsmFragmentGeneratorLocation.MEMORY, ptr.binding);
        }
        return null;
    }

    @Override
    public AsmFragmentTableGenerator.ResolvedOperand visitNumber(AsmFragmentSignatureExpr.Number num) {
        // Small constant number (0, 1, 2, ...)
        return new AsmFragmentTableGenerator.ResolvedOperand(AsmFragmentGeneratorLocation.CONSTANT, null, num.getName());
    }
}

