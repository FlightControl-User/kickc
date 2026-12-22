package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.cpufamily6502.Cpu65xx;
import dk.camelot64.cpufamily6502.CpuAddressingMode;
import dk.camelot64.cpufamily6502.CpuOpcode;
import dk.camelot64.kickc.fragment.microop.Addr;
import dk.camelot64.kickc.fragment.microop.BranchCond;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.microop.ScratchSlot;
import dk.camelot64.kickc.model.TargetCpu;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.EnumMap;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;

import static dk.camelot64.kickc.fragment.microop.RegisterId.*;

/** CPU data for the design guide, extracted without assembling or executing a fragment. */
final class InstructionReference {
    private InstructionReference() {}

    /** ROM aliases share instruction tables with their RAM counterparts. */
    private static Collection<TargetCpu> targets() {
        Map<Cpu65xx, TargetCpu> tables = new LinkedHashMap<>();
        for (var target : TargetCpu.values())
            tables.merge(target.getCpu65xx(), target, (old, next) -> old.name().startsWith("ROM") ? next : old);
        return tables.values();
    }

    /** One line per addressing mode. Each entry is mnemonic=opcode/bytes/cycles. */
    static String lookup() {
        var lines = new StringJoiner("\n");
        var hex = HexFormat.of().withUpperCase();
        for (var target : targets()) {
            lines.add(":" + target.name());
            var cpu = target.getCpu65xx();
            var modes = new EnumMap<CpuAddressingMode, Map<String, String>>(CpuAddressingMode.class);
            for (CpuOpcode op : cpu.getAllOpcodes()) {
                var mode = op.getAddressingMode();
                String name = op.getMnemonic();
                // Inherited entries can be superseded. Show the encoding selected by lookup.
                if (cpu.getOpcode(name, mode, false) != op) continue;
                var bytes = new StringBuilder();
                for (int b : op.getOpcode()) bytes.append(hex.toHexDigits((byte) b));
                modes.computeIfAbsent(mode, unused -> new TreeMap<>())
                        .put(name, name + "=" + bytes + "/" + op.getBytes() + "/" + op.getCycles());
            }
            modes.forEach((mode, entries) -> lines.add(mode.name() + " " + String.join(" ", entries.values())));
        }
        return lines.toString();
    }

    /** Ask the same opcode resolver as the generator. One address type can select several modes. */
    static Map<CpuAddressingMode, List<String>> requestedModes() {
        var pointer = new ScratchSlot(0, 2);
        var addresses = List.of(
                new Addr.Abs("m1"), new Addr.AbsOff("m1", 1), new Addr.Symbol("entry"),
                new Addr.Fixed(0xff), new Addr.Fixed(0x100), new Addr.Zp("z1"), new Addr.ZpOff("z1", 1),
                new Addr.ImmInt(1), new Addr.ImmStr("#1"), new Addr.StackPageX(),
                new Addr.AbsIdxX("c1"), new Addr.AbsIdxY("c1"), new Addr.AbsIdxXOff("c1", 1),
                new Addr.AbsIdxYOff("c1", 1), new Addr.ZpInd("z1"), new Addr.ZpIndY("z1"),
                new Addr.ZpIndIdx("z1", Y), new Addr.ZpIndIdx("z1", Z),
                new Addr.ZpScratch(pointer), new Addr.ZpScratchOff(pointer, 1),
                new Addr.ZpScratchIndIdx(pointer, Y), new Addr.ZpScratchIndIdx(pointer, Z), new Addr.Acc());
        var missing = Arrays.stream(Addr.class.getPermittedSubclasses()).collect(Collectors.toSet());
        var probes = new ArrayList<MicroOp>();
        for (Addr address : addresses) {
            missing.remove(address.getClass());
            probes.add(address instanceof Addr.Acc ? new MicroOp.Asl(address) : new MicroOp.Load(A, address));
        }
        if (!missing.isEmpty()) throw new IllegalStateException("Add address probes for " + missing);
        probes.add(new MicroOp.Branch(BranchCond.NEQ, "{la1}"));
        probes.add(new MicroOp.Jump(new Addr.Abs("m1"), true));
        probes.add(new MicroOp.Jsr(new Addr.Symbol("entry")));
        var modes = new EnumMap<CpuAddressingMode, TreeSet<String>>(CpuAddressingMode.class);
        for (var target : targets()) {
            for (MicroOp probe : probes) {
                CpuOpcode op = probe.opcode(target.getCpu65xx());
                if (op == null) continue;
                String name = probe instanceof MicroOp.Load || probe instanceof MicroOp.Asl
                        ? probe.addr().getClass().getSimpleName() : probe.getClass().getSimpleName();
                modes.computeIfAbsent(op.getAddressingMode(), unused -> new TreeSet<>()).add(name);
            }
        }
        var result = new EnumMap<CpuAddressingMode, List<String>>(CpuAddressingMode.class);
        modes.forEach((mode, names) -> result.put(mode, List.copyOf(names)));
        return result;
    }
}
