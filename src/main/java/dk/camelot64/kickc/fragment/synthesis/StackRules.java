package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.microop.MicroOps;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.fragment.synthesis.graph.StackAccess;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentGoal;
import dk.camelot64.kickc.fragment.synthesis.graph.ValueSlot;
import dk.camelot64.kickc.fragment.synthesis.graph.WideOperand;
import dk.camelot64.kickc.model.TargetCpu;
import dk.camelot64.kickc.model.operators.Operators;
import dk.camelot64.kickc.model.types.SymbolType;
import dk.camelot64.kickc.model.types.SymbolTypeIntegerFixed;
import dk.camelot64.kickc.model.types.SymbolTypePointer;
import dk.camelot64.kickc.model.types.SymbolTypeStruct;

import static dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr.*;
import static dk.camelot64.kickc.fragment.synthesis.graph.StackAccess.*;

/** Match the stack side of a transfer once, then use the ordinary typed operand on the other side. */
final class StackRules {
    private StackRules() {}

    static AsmFragmentTemplate generate(AsmFragmentSignature signature, TargetCpu target) {
        MicroOps ops = null;
        if (signature instanceof AsmFragmentSignature.ExprSideEffect effect) {
            var expr = unwrapPar(effect.getExpr());
            if (expr instanceof StackPullPadding pad)
                ops = PULL.padding(target.getCpu65xx(), pad.getBytes().getInteger());
            if (expr instanceof StackPushPadding pad)
                ops = PUSH.padding(target.getCpu65xx(), pad.getBytes().getInteger());
        } else if (signature instanceof AsmFragmentSignature.Assignment assign) {
            FragmentGoal goal;
            var dst = unwrapPar(assign.getLValue());
            var src = unwrapPar(assign.getRValue());
            if (dst instanceof StackPush push)
                goal = transfer(target, PUSH, push.getType(), push.getStructTypeSize(), null, src);
            else if (src instanceof StackPull pull)
                goal = transfer(target, PULL, pull.getType(), pull.getStructTypeSize(), null, dst);
            else if (dst instanceof StackIdx slot)
                goal = transfer(target, STORE, slot.getType(), slot.getStructTypeSize(), slot.getOffset(), src);
            else if (src instanceof StackIdx slot)
                goal = transfer(target, LOAD, slot.getType(), slot.getStructTypeSize(), slot.getOffset(), dst);
            else return null;
            return goal == null ? null : AsmFragmentSolutionLowerer.solveToTemplate(signature.getName(), goal, target);
        }
        return ops == null ? null : AsmFragmentSolutionLowerer.lower(signature.getName(), ops, target);
    }

    private static FragmentGoal transfer(TargetCpu target, StackAccess mode, SymbolType type,
                                     AsmFragmentSignatureExpr size, AsmFragmentSignatureExpr offset,
                                     AsmFragmentSignatureExpr value) {
        WideOperand index = byteCount(offset);
        if (mode.indexed() && (index == null || index.storage() != WideOperand.Storage.IMMEDIATE)) return null;
        if (type instanceof SymbolTypeStruct) {
            WideOperand count = byteCount(size);
            if (count == null) return null;
            if (value instanceof Variable var && var.getName().startsWith("vss")) {
                var location = AsmFragmentGeneratorLocation.fromSignatureVar(var.getName());
                if (location != AsmFragmentGeneratorLocation.MEMORY && location != AsmFragmentGeneratorLocation.ZEROPAGE)
                    return null;
            } else if (!"ss".equals(FragmentGoalBuilder.dereferencedType(value))
                    || !FragmentGoalBuilder.validAddress(value)) return null;
            var block = new Structure(count, FragmentGoal.valueSlotFromExpr(value));
            return FragmentGoal.stackTransfer(new ValueSlot.StackTransfer(mode, index, block), target.getCpu65xx());
        }
        if (size != null || !(type instanceof SymbolTypeIntegerFixed || type instanceof SymbolTypePointer
                || SymbolType.BOOLEAN.equals(type))) return null;
        int width = type.getSizeBytes();
        boolean signed = type instanceof SymbolTypeIntegerFixed integer && integer.isSigned();
        if (mode.toStack()) {
            // A cast matching the destination width promotes the value after reading its original bytes.
            if (value instanceof Unary cast && (width == 2 && (cast.getOperator() == Operators.CAST_WORD
                    || cast.getOperator() == Operators.CAST_SWORD) || width == 4 && (cast.getOperator() == Operators.CAST_DWORD
                    || cast.getOperator() == Operators.CAST_SDWORD))) value = cast.getOperand();
        } else if (!(value instanceof Variable || value instanceof DerefIdx || value instanceof DerefSimple)) return null;
        var operand = FragmentGoalBuilder.wideOperand(value, mode.toStack() ? width : 4, signed);
        if (operand == null || !mode.toStack() && (operand.width() < width
                || operand.storage() == WideOperand.Storage.IMMEDIATE)) return null;
        return FragmentGoal.stackTransfer(new ValueSlot.StackTransfer(mode, index,
                new Scalar(width, signed, operand)), target.getCpu65xx());
    }

    private static WideOperand byteCount(AsmFragmentSignatureExpr expr) {
        expr = unwrapPar(expr);
        if (expr instanceof AsmFragmentSignatureExpr.Number n) {
            long value = n.getNumber().getInteger();
            if (value < 0 || value > 255) return null;
        } else if (!(expr instanceof Variable var && var.getName().startsWith("vbu"))) return null;
        return FragmentGoalBuilder.wideOperand(expr, 1, false);
    }
}
