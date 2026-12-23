package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.Cpu65xx;
import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.microop.*;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.fragment.synthesis.AsmFragmentGeneratorLocation;
import dk.camelot64.kickc.fragment.synthesis.AsmFragmentSolutionLowerer;
import dk.camelot64.kickc.fragment.synthesis.AsmFragmentTemplateSynthesizer;
import dk.camelot64.kickc.model.TargetCpu;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

import static dk.camelot64.kickc.fragment.microop.RegisterId.*;
import static dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr.unwrapPar;

/** The target owns the call and IRQ frames. Only the callee address is computed here. */
public final class CallingConventionRules {
    private CallingConventionRules() {}

    public static AsmFragmentTemplate generate(AsmFragmentSignature signature, TargetCpu target) {
        String body;
        if (signature instanceof AsmFragmentSignature.Call call) {
            body = call(call, target);
        } else if (signature instanceof AsmFragmentSignature.CallBanked
                || signature instanceof AsmFragmentSignature.Isr isr && isr.getEntryExit() != null) {
            body = frame(signature.getName(), target);
        } else return null;
        return body == null ? null : AsmFragmentSolutionLowerer.template(signature.getName(), body, target);
    }

    /** Exact ABI resources only. A ROM which saves registers before entering the
     * handler can legitimately have an empty entry file. Missing files are distinct. */
    private static String frame(String name, TargetCpu target) {
        if (!name.chars().allMatch(c -> c == '_' || Character.isLetterOrDigit(c))) return null;
        var features = target.getFeatures();
        for (int i = features.size() - 1; i >= 0; i--) {
            String path = "/dk/camelot64/kickc/fragment/abi/" + features.get(i).getName() + "/" + name + ".asm";
            try (var input = CallingConventionRules.class.getResourceAsStream(path)) {
                if (input != null)
                    return AsmFragmentTemplateSynthesizer.fixNewlines(new String(input.readAllBytes(), StandardCharsets.UTF_8));
            } catch (IOException e) {
                throw new UncheckedIOException("Cannot read ABI fragment " + path, e);
            }
        }
        return null;
    }

    private static String call(AsmFragmentSignature.Call call, TargetCpu target) {
        AsmFragmentSignatureExpr procedure = unwrapPar(call.getProcedure());
        boolean deref = procedure instanceof AsmFragmentSignatureExpr.DerefSimple;
        if (procedure instanceof AsmFragmentSignatureExpr.DerefSimple simple) procedure = unwrapPar(simple.getPointer());
        if (procedure instanceof AsmFragmentSignatureExpr.Variable variable) {
            String name = procedureBinding(variable, deref ? "ppr" : "vpr");
            if (name == null || !deref && !name.startsWith("c")) return null;
            String slot = name.charAt(0) + "1";
            String body = frame((deref ? "call__deref_ppr" : "call_vpr") + slot, target);
            return body == null ? null : body.replace("{" + slot + "}", "{" + name + "}");
        }
        if (!deref) return null;
        AsmFragmentSignatureExpr pointer, index;
        if (procedure instanceof AsmFragmentSignatureExpr.DerefIdx indexed) {
            pointer = indexed.getPointer();
            index = unwrapPar(indexed.getIndex());
        } else if (procedure instanceof AsmFragmentSignatureExpr.DerefSimple simple) {
            pointer = simple.getPointer();
            index = null;
        } else return null;
        if (!(unwrapPar(pointer) instanceof AsmFragmentSignatureExpr.Variable table)) return null;
        String name = procedureBinding(table, "qpr");
        String indirect = frame("call__deref_pprz1", target);
        if (indirect == null) return null;
        Cpu65xx cpu = target.getCpu65xx();
        var ops = new ArrayList<MicroOp>();
        if (name == null || !(index == null || index instanceof AsmFragmentSignatureExpr.Number
                || index instanceof AsmFragmentSignatureExpr.Variable v && v.getName().startsWith("vbu"))) return null;
        // A procedure table is an ordinary indexed word read. The call ABI additionally
        // requires all the argument registers to survive until the callee starts.
        var base = name.startsWith("m") ? IndexedAddressRules.Base.SCRATCH : PointerRules.directBase(name);
        ValueSlot offset = index == null ? new ValueSlot.Const(0) : FragmentGoal.valueSlotFromExpr(index);
        RegisterId input = WideAccess.reg(offset);
        if (input == Z && !cpu.hasRegisterZ()) return null;
        RegisterId carrier = input == X && base != IndexedAddressRules.Base.SCRATCH ? X : Y;
        ScratchAllocator scratch = new ScratchAllocator();
        ScratchSlot ptr = scratch.alloc2();
        for (IndexedAddressRules.Fetch row : ProducerRegistry.WORD_FETCHES) {
            if (row.source() != base || row.index() != carrier) continue;
            Addr source = offset instanceof ValueSlot.Binding b ? BindingRules.direct(b.name())
                    : offset instanceof ValueSlot.Const c && c.value() >= 0 && c.value() <= 255 ? Addr.imm(c.value()) : null;
            if (input != null && input != carrier) {
                // Saving Y uses A on NMOS. Capture an incoming register index first.
                source = new Addr.ZpScratch(scratch.alloc1());
                ops.add(new MicroOp.Store(input, source));
            }
            if (input != carrier && source == null) return null;
            boolean preserveY = source != null || row.finalY() != null;
            ops.add(new MicroOp.Push(A));
            if (preserveY) ops.add(new MicroOp.Push(Y));
            if (source != null) ops.add(new MicroOp.Load(carrier, source));
            if (base == IndexedAddressRules.Base.SCRATCH) PointerRules.stage(ops, ptr, name, false, A);
            row.reader().read(ops, name, ptr, carrier);
            if (preserveY) ops.add(new MicroOp.Pull(Y));
            ops.add(new MicroOp.Pull(A));
            if (ops.stream().anyMatch(op -> op.info(cpu) == null)) return null;
            // Bind the ordinary zero-page indirect call to the computed pointer.
            MicroOps sequence = MicroOps.builder(cpu).addAll(ops).build();
            ScratchLayout layout = ScratchLayout.fromSolution(sequence, AsmFragmentSolutionLowerer.DEFAULT_SCRATCH_TOP);
            String prefix = CpuTargetRegistry.of(target).lowerAll(sequence, layout).toAsmBody();
            return prefix + "\n" + indirect.replace("{z1}", "$" + Integer.toHexString(layout.addressOf(ptr)));
        }
        return null;
    }

    private static String procedureBinding(AsmFragmentSignatureExpr.Variable var, String type) {
        String name = var.getName();
        if (name == null || name.length() != 5 || !name.startsWith(type)) return null;
        var location = AsmFragmentGeneratorLocation.fromSignatureVar(name);
        return location == null || location.isRegister() ? null : name.substring(3);
    }
}
