package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.Cpu65xx;
import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.MicroOps;
import dk.camelot64.kickc.fragment.microop.RegisterId;
import dk.camelot64.kickc.fragment.microop.ScratchAllocator;
import dk.camelot64.kickc.fragment.microop.ScratchSlot;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.fragment.synthesis.AsmFragmentGeneratorLocation;
import dk.camelot64.kickc.fragment.synthesis.AsmFragmentSolutionLowerer;
import dk.camelot64.kickc.model.TargetCpu;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static dk.camelot64.kickc.fragment.microop.MicroOp.Tag;
import static dk.camelot64.kickc.fragment.microop.RegisterId.*;
import static dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr.unwrapPar;

/** Fixed ABI obligations for interrupt frames, procedure pointers and bank switching. */
public final class CallingConventionRules {
    private CallingConventionRules() {}

    private record Save(RegisterId reg, Tag tag) {}
    private record RomHandlers(int minimum, Addr system) {}

    private static final List<Save> FRAME = List.of(
            new Save(A, Tag.CLOB_A), new Save(X, Tag.CLOB_X),
            new Save(Y, Tag.CLOB_Y), new Save(Z, Tag.CLOB_Z));
    private static final Map<String, RomHandlers> ROM = Map.of(
            "c64", new RomHandlers(0xea81, new Addr.Fixed(0xea31)),
            "cx16", new RomHandlers(0xe049, new Addr.Symbol("isr_vsync")),
            "plus4", new RomHandlers(0xfcc3, new Addr.Fixed(0xce0e)),
            "vic20", new RomHandlers(0xeb18, new Addr.Fixed(0xeabf)));

    private static final Map<String, Set<String>> DISTANCES = Map.of(
            "phi", Set.of("near", "close", "far"),
            "stack", Set.of("near", "close"),
            "var", Set.of("near"));
    private static final Map<String, Addr> BANK_REGISTERS = Map.of(
            "cx16_ram", new Addr.Fixed(0), "cx16_rom", new Addr.Fixed(1));
    private static final Addr CALL_TARGET = Addr.abs("la1");
    private static final Addr CX16_FAR_CALL = new Addr.Fixed(0xff6e);

    public static AsmFragmentTemplate generate(AsmFragmentSignature signature, TargetCpu target) {
        Cpu65xx cpu = target.getCpu65xx();
        List<MicroOp> ops = new ArrayList<>();
        boolean supported;
        if (signature instanceof AsmFragmentSignature.Isr isr) supported = interrupt(isr, cpu, ops);
        else if (signature instanceof AsmFragmentSignature.Call call) supported = call(call, ops);
        else if (signature instanceof AsmFragmentSignature.CallBanked banked) supported = banked(banked, ops);
        else return null;
        if (!supported || ops.stream().anyMatch(op -> op.info(cpu) == null)) return null;
        MicroOps sequence = MicroOps.builder(cpu).addAll(ops).build();
        return AsmFragmentSolutionLowerer.lower(signature.getName(), sequence, target);
    }

    private static boolean interrupt(AsmFragmentSignature.Isr isr, Cpu65xx cpu, List<MicroOp> ops) {
        String type = isr.getInterruptType();
        if (type == null || isr.getEntryExit() == null) return false;
        boolean entry = isr.getEntryExit() == AsmFragmentSignature.Isr.EntryExit.Entry;
        if (type.equals("hardware_all") || type.equals("hardware_none")) {
            if (type.equals("hardware_all")) {
                // On NMOS the X and Y saves borrow A, even for an ISR that doesn't use A.
                boolean borrowA = new MicroOp.Push(X).opcode(cpu) == null || new MicroOp.Push(Y).opcode(cpu) == null;
                for (int i = 0; i < FRAME.size(); i++) {
                    Save save = FRAME.get(entry ? i : FRAME.size() - 1 - i);
                    if (save.reg() == Z && !cpu.hasRegisterZ()) continue;
                    Tag tag = borrowA && save.reg() == A ? Tag.CLOB_NONE : save.tag();
                    MicroOp op = entry ? new MicroOp.Push(save.reg()) : new MicroOp.Pull(save.reg());
                    ops.add(new MicroOp.Tagged(op, tag));
                }
            }
            if (!entry) ops.add(new MicroOp.Rti());
            return true;
        }

        // The ROM has already saved the registers. Tail-call the selected ROM exit.
        String[] parts = type.split("_", 3);
        if (parts.length != 3 || !parts[0].equals("rom")) return false;
        RomHandlers handlers = ROM.get(parts[2]);
        if (handlers == null) return false;
        Addr destination = switch (parts[1]) {
            case "min" -> new Addr.Fixed(handlers.minimum());
            case "sys" -> handlers.system();
            default -> null;
        };
        if (destination == null) return false;
        if (!entry) ops.add(new MicroOp.Jump(destination, destination instanceof Addr.Symbol));
        return true;
    }

    private static boolean call(AsmFragmentSignature.Call call, List<MicroOp> ops) {
        AsmFragmentSignatureExpr procedure = unwrapPar(call.getProcedure());
        boolean deref = procedure instanceof AsmFragmentSignatureExpr.DerefSimple;
        if (procedure instanceof AsmFragmentSignatureExpr.DerefSimple simple) procedure = unwrapPar(simple.getPointer());
        if (procedure instanceof AsmFragmentSignatureExpr.Variable variable) {
            String name = procedureBinding(variable, deref ? "ppr" : "vpr");
            if (name == null) return false;
            if (name.startsWith("c")) {
                ops.add(new MicroOp.Jsr(Addr.abs(name)));
                return true;
            }
            if (!deref) return false;
            if (name.startsWith("z")) {
                indirectCall(ops, Addr.zp(name));
                return true;
            }
            // An NMOS JMP ($xxff) wraps the high-byte read within the page.
            ScratchSlot ptr = new ScratchAllocator().alloc2();
            ops.add(new MicroOp.Push(A));
            PointerRules.stage(ops, ptr, name, false, A);
            ops.add(new MicroOp.Pull(A));
            indirectCall(ops, new Addr.ZpScratch(ptr));
            return true;
        }
        if (!deref || !(procedure instanceof AsmFragmentSignatureExpr.DerefIdx indexed)
                || !(unwrapPar(indexed.getPointer()) instanceof AsmFragmentSignatureExpr.Variable table)
                || !(unwrapPar(indexed.getIndex()) instanceof AsmFragmentSignatureExpr.Variable index)
                || !index.getName().startsWith("vbu")) return false;
        String name = procedureBinding(table, "qpr");
        if (name == null) return false;
        var base = PointerRules.directBase(name);
        ValueSlot offset = FragmentGoal.valueSlotFromExpr(index);
        // An unallocated byte index must survive the lookup, as must the caller's Y.
        Addr indexAddress = base == IndexedAddressRules.Base.ABSOLUTE
                && offset instanceof ValueSlot.Binding b && b.name().startsWith("z")
                ? BindingRules.direct(b.name()) : null;
        if (indexAddress != null) offset = ProducerRegistry.WORD_INDICES.get(Y);
        for (IndexedAddressRules.Fetch row : ProducerRegistry.WORD_FETCHES) {
            if (row.source() != base || row.index() == null
                    || !offset.equals(ProducerRegistry.WORD_INDICES.get(row.index()))) continue;
            ScratchSlot ptr = new ScratchAllocator().alloc2();
            ops.add(new MicroOp.Push(A));
            boolean preserveY = indexAddress != null || row.finalY() != null;
            if (preserveY) ops.add(new MicroOp.Push(Y));
            if (indexAddress != null) ops.add(new MicroOp.Load(Y, indexAddress));
            row.reader().read(ops, name, ptr, row.index());
            if (preserveY) ops.add(new MicroOp.Pull(Y));
            ops.add(new MicroOp.Pull(A));
            indirectCall(ops, new Addr.ZpScratch(ptr));
            return true;
        }
        return false;
    }

    private static String procedureBinding(AsmFragmentSignatureExpr.Variable var, String type) {
        String name = var.getName();
        if (name == null || name.length() != 5 || !name.startsWith(type)) return null;
        var location = AsmFragmentGeneratorLocation.fromSignatureVar(name);
        return location == null || location.isRegister() ? null : name.substring(3);
    }

    /** The fragment instance places tagged lines out of flow, so RTS resumes immediately after JSR. */
    private static void indirectCall(List<MicroOp> ops, Addr ptr) {
        ops.add(new MicroOp.Jsr(CALL_TARGET));
        ops.add(new MicroOp.Tagged(new MicroOp.Label("{la1}:"), Tag.OUTSIDE_FLOW));
        ops.add(new MicroOp.Tagged(new MicroOp.Jump(ptr, true), Tag.OUTSIDE_FLOW));
    }

    private static boolean banked(AsmFragmentSignature.CallBanked call, List<MicroOp> ops) {
        String convention = call.getCallingConvention();
        String distance = call.getCallingDistance();
        String area = call.getToBankArea();
        if (convention == null || distance == null || !DISTANCES.getOrDefault(convention, Set.of()).contains(distance))
            return false;
        if (distance.equals("near")) {
            if (area != null) return false;
            ops.add(new MicroOp.Jsr(CALL_TARGET));
            return true;
        }
        Addr bank = area == null ? null : BANK_REGISTERS.get(area);
        if (bank == null) return false;
        if (distance.equals("far")) {
            ops.add(new MicroOp.Jsr(CX16_FAR_CALL));
            ops.add(new MicroOp.DataByte("la1", MicroOp.Part.LOW));
            ops.add(new MicroOp.DataByte("la1", MicroOp.Part.HIGH));
            ops.add(new MicroOp.DataByte("c1", MicroOp.Part.BYTE));
            return true;
        }

        // PHI calls can pass and return a value through A. Never keep a live value in scratch across JSR.
        boolean preserveA = convention.equals("phi");
        Addr savedA = new Addr.ZpScratch(new ScratchAllocator().alloc1());
        if (preserveA) ops.add(new MicroOp.Store(A, savedA));
        ops.add(new MicroOp.Load(A, bank));
        ops.add(new MicroOp.Push(A));
        ops.add(new MicroOp.LoadImm(A, "#{c1}"));
        ops.add(new MicroOp.Store(A, bank));
        if (preserveA) ops.add(new MicroOp.Load(A, savedA));
        ops.add(new MicroOp.Jsr(CALL_TARGET));
        if (preserveA) ops.add(new MicroOp.Store(A, savedA));
        ops.add(new MicroOp.Pull(A));
        ops.add(new MicroOp.Store(A, bank));
        if (preserveA) ops.add(new MicroOp.Load(A, savedA));
        return true;
    }
}
