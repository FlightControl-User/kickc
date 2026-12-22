package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

import static dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr.*;

/** Relocate an input pointer before evaluation. The oracle still reads the untouched source bytes. */
record AliasScenario(Variable pointer, AsmFragmentSignatureExpr access, AsmFragmentSignatureExpr target, int stride) {
    private AliasScenario(Variable pointer, AsmFragmentSignatureExpr access, AsmFragmentSignatureExpr target) {
        this(pointer, access, target, SignatureInputs.isWord(access) && SignatureInputs.isWord(target) ? 2 : 1);
    }

    static boolean hasWordPair(AsmFragmentSignature signature) {
        if (!(signature instanceof AsmFragmentSignature.Assignment assignment)) return false;
        var dst = unwrapPar(assignment.getLValue());
        var inputs = new ArrayList<AsmFragmentSignatureExpr>();
        return SignatureInputs.isWord(dst) && collect(assignment.getRValue(), inputs)
                && inputs.stream().anyMatch(src -> !src.getName().equals(dst.getName())
                        && memory(src) && SignatureInputs.isWord(src));
    }

    static List<AliasScenario> forAssignment(String name) {
        if (!(AsmFragmentSignature.parse(name) instanceof AsmFragmentSignature.Assignment assignment))
            return List.of();
        var dst = unwrapPar(assignment.getLValue());
        var src = unwrapPar(assignment.getRValue());
        // Partial overlap is outside memcpy's contract. The comparison harness seeds its own input memory.
        if (src instanceof Memcpy || src instanceof Memset || name.startsWith("vbo")) return List.of();

        var sources = new ArrayList<AsmFragmentSignatureExpr>();
        if (!collect(src, sources) || !simple(dst)) return List.of();
        var scenarios = new LinkedHashSet<AliasScenario>();
        // A pointer slot can also be a word operand. Its operand scenario already
        // covers that address, with the correct stride for the two values.
        var sourceWords = sources.stream().filter(Variable.class::isInstance).map(Variable.class::cast)
                .filter(SignatureInputs::isWord).map(AliasScenario::slot).toList();
        Variable out = movable(dst);
        if (out != null && !sourceWords.contains(slot(out))) scenarios.add(new AliasScenario(out, dst, out, 1));
        for (var input : sources) {
            Variable in = movable(input);
            if (in != null) {
                if (!(dst instanceof Variable v && SignatureInputs.isWord(v) && slot(v).equals(slot(in))))
                    scenarios.add(new AliasScenario(in, input, in, 1));
                if (memory(dst) && !in.equals(out)) scenarios.add(new AliasScenario(in, input, dst));
            }
            if (out != null && !out.equals(in)) {
                if (memory(input)) scenarios.add(new AliasScenario(out, dst, input));
                if (in != null && !sourceWords.contains(slot(in))) scenarios.add(new AliasScenario(out, dst, in, 1));
            }
        }
        return List.copyOf(scenarios);
    }

    private static boolean collect(AsmFragmentSignatureExpr expr, List<AsmFragmentSignatureExpr> inputs) {
        expr = unwrapPar(expr);
        if (expr instanceof Binary b) return collect(b.getLeft(), inputs) && collect(b.getRight(), inputs);
        if (expr instanceof Unary u) return collect(u.getOperand(), inputs);
        if (expr instanceof AsmFragmentSignatureExpr.Number) return true;
        if (!simple(expr)) return false;
        inputs.add(expr);
        return true;
    }

    private static boolean simple(AsmFragmentSignatureExpr expr) {
        if (expr instanceof Variable) return true;
        if (expr instanceof DerefSimple d) return unwrapPar(d.getPointer()) instanceof Variable;
        if (!(expr instanceof DerefIdx i) || !(unwrapPar(i.getPointer()) instanceof Variable base)) return false;
        var index = unwrapPar(i.getIndex());
        return index instanceof AsmFragmentSignatureExpr.Number || index instanceof Variable v
                && !slot(base).equals(slot(v));
    }

    private static String slot(Variable variable) {
        return variable.getName().substring(3);
    }

    private static boolean memory(AsmFragmentSignatureExpr expr) {
        if (!(expr instanceof Variable v)) return true;
        return slot(v).startsWith("z") || slot(v).startsWith("m");
    }

    private static Variable movable(AsmFragmentSignatureExpr expr) {
        if (expr instanceof Variable) return null;
        var base = (Variable) unwrapPar(expr instanceof DerefIdx i ? i.getPointer() : ((DerefSimple) expr).getPointer());
        return memory(base) ? base : null;
    }

    void relocate(SignatureInputs input, int delta) {
        int base = SignatureInputs.address(slot(pointer));
        int address = (input.before[base] & 255) | ((input.before[base + 1] & 255) << 8);
        // Keep the original subscript. Change only the pointer, never the bytes at the intended target.
        address += input.location(target) + delta * stride - input.location(access);
        input.before[base] = (byte) address;
        input.before[base + 1] = (byte) (address >>> 8);
    }
}
