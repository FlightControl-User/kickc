package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.MicroOps;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;

/**
 * Resolves an ASM fragment signature expression to a semantic access object.
 * <p>
 * This is the recursive visitor-backed replacement for the old
 * {@code AsmFragmentTableGenerator.resolveOperand()} instanceof chain.
 */
final class AsmFragmentOperandResolver
        extends AsmFragmentSignatureExpr.BaseVisitor<AsmFragmentSemanticAccess> {

    @Override
    public AsmFragmentSemanticAccess visitVariable(AsmFragmentSignatureExpr.Variable var) {
        AsmFragmentGeneratorLocation loc = AsmFragmentGeneratorLocation.fromSignatureVar(var.getName());
        if (loc == null) return null;
        String binding = AsmFragmentTableGenerator.extractBinding(var.getName());
        return switch (loc) {
            case REG_A -> new AsmFragmentRegisterAccess(loc, RegisterId.A);
            case REG_X -> new AsmFragmentRegisterAccess(loc, RegisterId.X);
            case REG_Y -> new AsmFragmentRegisterAccess(loc, RegisterId.Y);
            case REG_Z -> new AsmFragmentRegisterAccess(loc, RegisterId.Z);
            default -> new AsmFragmentDirectAccess(loc, binding);
        };
    }

    @Override
    public AsmFragmentSemanticAccess visitDerefIdx(AsmFragmentSignatureExpr.DerefIdx derefIdx) {
        // e.g. pbuc1_derefidx_vbuxx -> indexed access
        AsmFragmentSignatureExpr pointer = derefIdx.getPointer();
        AsmFragmentSignatureExpr index = derefIdx.getIndex();
        // pointer must be a variable, index must be a variable
        if (!(pointer instanceof AsmFragmentSignatureExpr.Variable)) return null;
        if (!(index instanceof AsmFragmentSignatureExpr.Variable)) return null;
        AsmFragmentSemanticAccess ptr = pointer.accept(this);
        AsmFragmentSemanticAccess idx = index.accept(this);
        if (ptr == null || idx == null) return null;
        String ptrBinding = ptr.binding;
        String idxBinding = idx.binding;
        AsmFragmentGeneratorLocation ptrLoc = ptr.location;
        AsmFragmentGeneratorLocation idxLoc = idx.location;
        if (ptrLoc == null || idxLoc == null) return null;
        // Determine the indexed location type
        if (ptrLoc == AsmFragmentGeneratorLocation.CONSTANT && idxLoc == AsmFragmentGeneratorLocation.REG_X) {
            return new AsmFragmentIndexedAccess(AsmFragmentGeneratorLocation.IDX_CONST_X, ptrBinding,
                    ptrLoc, idxLoc, idxBinding, MicroOps.builder().build());
        }
        if (ptrLoc == AsmFragmentGeneratorLocation.CONSTANT && idxLoc == AsmFragmentGeneratorLocation.REG_Y) {
            return new AsmFragmentIndexedAccess(AsmFragmentGeneratorLocation.IDX_CONST_Y, ptrBinding,
                    ptrLoc, idxLoc, idxBinding, MicroOps.builder().build());
        }
        if (ptrLoc == AsmFragmentGeneratorLocation.ZEROPAGE && idxLoc == AsmFragmentGeneratorLocation.REG_Y) {
            return new AsmFragmentIndexedAccess(AsmFragmentGeneratorLocation.IDX_ZP_Y, ptrBinding,
                    ptrLoc, idxLoc, idxBinding, MicroOps.builder().build());
        }
        if (ptrLoc == AsmFragmentGeneratorLocation.ZEROPAGE && idxLoc == AsmFragmentGeneratorLocation.REG_Z) {
            return new AsmFragmentIndexedAccess(AsmFragmentGeneratorLocation.IDX_ZP_Z, ptrBinding,
                    ptrLoc, idxLoc, idxBinding, MicroOps.builder().build());
        }
        if (ptrLoc == AsmFragmentGeneratorLocation.ZEROPAGE && idxLoc == AsmFragmentGeneratorLocation.REG_X) {
            return new AsmFragmentIndexedAccess(AsmFragmentGeneratorLocation.IDX_ZP_X, ptrBinding,
                    ptrLoc, idxLoc, idxBinding, MicroOps.builder().build());
        }
        if (ptrLoc == AsmFragmentGeneratorLocation.MEMORY && idxLoc == AsmFragmentGeneratorLocation.REG_Y) {
            return new AsmFragmentDerefAccess(AsmFragmentGeneratorLocation.DEREF_MEM_Y, ptrBinding,
                    ptrLoc, idxLoc, idxBinding, MicroOps.builder().build());
        }
        if (ptrLoc == AsmFragmentGeneratorLocation.MEMORY && idxLoc == AsmFragmentGeneratorLocation.REG_A) {
            return new AsmFragmentDerefAccess(AsmFragmentGeneratorLocation.DEREF_MEM_Y, ptrBinding,
                    ptrLoc, idxLoc, idxBinding,
                    MicroOps.of(new MicroOp.Transfer(RegisterId.A, RegisterId.Y)));
        }
        // Index by A: needs TAY preamble, then use IDX_CONST_Y / IDX_ZP_Y
        if (ptrLoc == AsmFragmentGeneratorLocation.CONSTANT && idxLoc == AsmFragmentGeneratorLocation.REG_A) {
            return new AsmFragmentIndexedAccess(AsmFragmentGeneratorLocation.IDX_CONST_Y, ptrBinding,
                    ptrLoc, idxLoc, idxBinding,
                    MicroOps.of(new MicroOp.Transfer(RegisterId.A, RegisterId.Y)));
        }
        if (ptrLoc == AsmFragmentGeneratorLocation.ZEROPAGE && idxLoc == AsmFragmentGeneratorLocation.REG_A) {
            return new AsmFragmentIndexedAccess(AsmFragmentGeneratorLocation.IDX_ZP_Y, ptrBinding,
                    ptrLoc, idxLoc, idxBinding,
                    MicroOps.of(new MicroOp.Transfer(RegisterId.A, RegisterId.Y)));
        }
        // Index by ZP/MEM/CONST: needs LDY preamble
        if (ptrLoc == AsmFragmentGeneratorLocation.CONSTANT
                && (idxLoc == AsmFragmentGeneratorLocation.ZEROPAGE
                 || idxLoc == AsmFragmentGeneratorLocation.MEMORY
                 || idxLoc == AsmFragmentGeneratorLocation.CONSTANT)) {
            MicroOp preOp = AsmFragmentIndexedDerefOps.buildLoadYFromLoc(idxLoc, idxBinding);
            if (preOp == null) return null;
            return new AsmFragmentIndexedAccess(AsmFragmentGeneratorLocation.IDX_CONST_Y, ptrBinding,
                    ptrLoc, idxLoc, idxBinding, MicroOps.of(preOp));
        }
        if (ptrLoc == AsmFragmentGeneratorLocation.ZEROPAGE
                && (idxLoc == AsmFragmentGeneratorLocation.ZEROPAGE
                 || idxLoc == AsmFragmentGeneratorLocation.MEMORY
                 || idxLoc == AsmFragmentGeneratorLocation.CONSTANT)) {
            MicroOp preOp = AsmFragmentIndexedDerefOps.buildLoadYFromLoc(idxLoc, idxBinding);
            if (preOp == null) return null;
            return new AsmFragmentIndexedAccess(AsmFragmentGeneratorLocation.IDX_ZP_Y, ptrBinding,
                    ptrLoc, idxLoc, idxBinding, MicroOps.of(preOp));
        }
        if (ptrLoc == AsmFragmentGeneratorLocation.MEMORY
                && (idxLoc == AsmFragmentGeneratorLocation.ZEROPAGE
                 || idxLoc == AsmFragmentGeneratorLocation.MEMORY
                 || idxLoc == AsmFragmentGeneratorLocation.CONSTANT)) {
            MicroOp preOp = AsmFragmentIndexedDerefOps.buildLoadYFromLoc(idxLoc, idxBinding);
            if (preOp == null) return null;
            return new AsmFragmentDerefAccess(AsmFragmentGeneratorLocation.DEREF_MEM_Y, ptrBinding,
                    ptrLoc, idxLoc, idxBinding, MicroOps.of(preOp));
        }
        return null;
    }

    @Override
    public AsmFragmentSemanticAccess visitDerefSimple(AsmFragmentSignatureExpr.DerefSimple deref) {
        // e.g. _deref_pbuz1 -> indirect via ZP pointer
        AsmFragmentSignatureExpr pointer = deref.getPointer();
        if (!(pointer instanceof AsmFragmentSignatureExpr.Variable)) return null;
        AsmFragmentSemanticAccess ptr = pointer.accept(this);
        if (ptr == null) return null;
        if (ptr.location == AsmFragmentGeneratorLocation.ZEROPAGE) {
            return new AsmFragmentDerefAccess(AsmFragmentGeneratorLocation.DEREF_ZP, ptr.binding,
                    ptr.location, null, null, MicroOps.builder().build());
        }
        if (ptr.location == AsmFragmentGeneratorLocation.MEMORY) {
            return new AsmFragmentDerefAccess(AsmFragmentGeneratorLocation.DEREF_MEM, ptr.binding,
                    ptr.location, null, null, MicroOps.builder().build());
        }
        if (ptr.location == AsmFragmentGeneratorLocation.CONSTANT) {
            // _deref_pbuc1 -> absolute load/store: lda {c1} / sta {c1}
            return new AsmFragmentDirectAccess(AsmFragmentGeneratorLocation.MEMORY, ptr.binding);
        }
        return null;
    }

    @Override
    public AsmFragmentSemanticAccess visitNumber(AsmFragmentSignatureExpr.Number num) {
        // Small constant number (0, 1, 2, ...)
        return new AsmFragmentLiteralAccess(num.getName());
    }
}

