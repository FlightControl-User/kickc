package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.model.operators.OperatorUnary;
import dk.camelot64.kickc.model.operators.Operators;

/**
 * Resolves and normalizes the small semantic-expression subset currently used by synthesis.
 */
final class AsmFragmentSemanticExprResolver
        extends AsmFragmentSignatureExpr.BaseVisitor<AsmFragmentSemanticExpr> {

    @Override
    public AsmFragmentSemanticExpr visitVariable(AsmFragmentSignatureExpr.Variable var) {
        AsmFragmentSemanticAccess access = AsmFragmentTableGenerator.resolveSemanticAccess(var);
        return access == null ? null : new AsmFragmentSemanticExpr.Access(access);
    }

    @Override
    public AsmFragmentSemanticExpr visitDerefIdx(AsmFragmentSignatureExpr.DerefIdx derefIdx) {
        AsmFragmentSemanticAccess access = AsmFragmentTableGenerator.resolveSemanticAccess(derefIdx);
        return access == null ? null : new AsmFragmentSemanticExpr.Access(access);
    }

    @Override
    public AsmFragmentSemanticExpr visitDerefSimple(AsmFragmentSignatureExpr.DerefSimple deref) {
        AsmFragmentSemanticAccess access = AsmFragmentTableGenerator.resolveSemanticAccess(deref);
        return access == null ? null : new AsmFragmentSemanticExpr.Access(access);
    }

    @Override
    public AsmFragmentSemanticExpr visitNumber(AsmFragmentSignatureExpr.Number num) {
        AsmFragmentSemanticAccess access = AsmFragmentTableGenerator.resolveSemanticAccess(num);
        return access == null ? null : new AsmFragmentSemanticExpr.Access(access);
    }

    @Override
    public AsmFragmentSemanticExpr visitUnary(AsmFragmentSignatureExpr.Unary unary) {
        OperatorUnary operator = unary.getOperator();
        AsmFragmentSemanticExpr operand = unary.getOperand().accept(this);
        if (operand == null) return null;

        int byteOffset = AsmFragmentTableGenerator.getByteExtractOffset(operator);
        if (byteOffset >= 0) {
            AsmFragmentSemanticAccess sourceAccess = extractAccess(operand);
            return sourceAccess == null ? null : new AsmFragmentSemanticExpr.ByteExtract(sourceAccess, byteOffset);
        }

        if (operator == Operators.CAST_BYTE || operator == Operators.CAST_SBYTE) {
            if (isByteSized(unary.getOperand(), operand)) return operand;
            return new AsmFragmentSemanticExpr.TransparentCast(operator, operand);
        }

        return null;
    }

    private static AsmFragmentSemanticAccess extractAccess(AsmFragmentSemanticExpr expr) {
        if (expr instanceof AsmFragmentSemanticExpr.Access access) return access.access();
        if (expr instanceof AsmFragmentSemanticExpr.ByteExtract byteExtract) return byteExtract.sourceAccess();
        if (expr instanceof AsmFragmentSemanticExpr.TransparentCast transparentCast) {
            return extractAccess(transparentCast.operand());
        }
        return null;
    }

    private static boolean isByteSized(AsmFragmentSignatureExpr originalOperand, AsmFragmentSemanticExpr operand) {
        if (operand instanceof AsmFragmentSemanticExpr.ByteExtract) return true;
        if (originalOperand instanceof AsmFragmentSignatureExpr.Variable variable) {
            return AsmFragmentTableGenerator.isByteVar(variable.getName());
        }
        return false;
    }
}

