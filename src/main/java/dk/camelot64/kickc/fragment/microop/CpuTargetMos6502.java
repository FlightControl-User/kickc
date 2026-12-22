package dk.camelot64.kickc.fragment.microop;

import dk.camelot64.cpufamily6502.Cpu65xx;
import dk.camelot64.cpufamily6502.CpuOpcode;
import dk.camelot64.kickc.model.TargetCpu;

import java.util.Locale;

/** Renders the native instructions selected by the same CPU table used to score graph edges. */
public class CpuTargetMos6502 implements CpuTarget {

    public static final CpuTargetMos6502 INSTANCE = new CpuTargetMos6502(TargetCpu.MOS6502);

    private final TargetCpu target;
    private final Cpu65xx cpu;

    protected CpuTargetMos6502(TargetCpu target) {
        this.target = target;
        this.cpu = target.getCpu65xx();
    }

    @Override
    public String getId() {
        return target.getName();
    }

    @Override
    public AsmLines lowerAll(MicroOps sequence, ScratchLayout layout) {
        AsmLines.Builder out = AsmLines.builder();
        for (MicroOp op : sequence.getOps())
            emit(op, layout, "", out);
        return out.build();
    }

    @Override
    public AsmLines lower(MicroOp op) {
        return lowerAll(MicroOps.of(op));
    }

    private void emit(MicroOp op, ScratchLayout layout, String suffix, AsmLines.Builder out) {
        if (op instanceof MicroOp.Tagged tagged) {
            emit(tagged.op(), layout, " @" + tagged.tag().name().toLowerCase(Locale.ROOT) + suffix, out);
            return;
        }
        if (op instanceof MicroOp.Label label) {
            out.add(label.name() + suffix);
            return;
        }
        if (op instanceof MicroOp.DataByte data) {
            String selector = switch (data.part()) {
                case BYTE -> "";
                case LOW -> "<";
                case HIGH -> ">";
            };
            out.add(".byte " + selector + "{" + data.binding() + "}" + suffix);
            return;
        }
        CpuOpcode instruction = op.opcode(cpu);
        if (instruction == null) {
            MicroOp.Expansion pair = op.fallback();
            if (pair == null) throw new IllegalArgumentException("Unsupported micro-op on " + getId() + ": " + op);
            emit(pair.first(), layout, suffix, out);
            emit(pair.second(), layout, suffix, out);
            return;
        }

        String operand = "";
        if (op instanceof MicroOp.LoadImm load) operand = load.imm();
        else if (op instanceof MicroOp.Branch branch) operand = branch.label();
        else if (op.addr() != null && !(op.addr() instanceof Addr.Acc)) {
            operand = fmtAddr(op.addr(), layout);
            if (op instanceof MicroOp.Jump jump && jump.indirect()) operand = "(" + operand + ")";
        }
        String mnemonic = instruction.getMnemonic();
        // An absolute index adds into the high byte. A zero-page index wraps instead.
        // Force the selected width only when the CPU also has the shorter encoding.
        var mode = instruction.getAddressingMode();
        boolean indexed = switch (mode) {
            case ABX, ABY -> !(op.addr() instanceof Addr.StackPageX);
            default -> false;
        };
        if (indexed && cpu.getOpcode(mnemonic, mode, true) != instruction) mnemonic += ".a";
        out.add(mnemonic + (operand.isEmpty() ? "" : " " + operand) + suffix);
    }

    protected String fmtAddr(Addr addr) {
        return fmtAddr(addr, ScratchLayout.EMPTY);
    }

    private String fmtAddr(Addr addr, ScratchLayout layout) {
        if (addr instanceof Addr.Fixed fixed) return "$" + Integer.toHexString(fixed.address());
        if (addr instanceof Addr.Symbol symbol) return symbol.name();
        if (addr instanceof Addr.Abs a)    return "{" + a.binding() + "}";
        if (addr instanceof Addr.AbsOff a) return "{" + a.binding() + "}+" + a.offset();
        if (addr instanceof Addr.Zp z)     return "{" + z.binding() + "}";
        if (addr instanceof Addr.ZpOff z)  return "{" + z.binding() + "}+" + z.offset();
        if (addr instanceof Addr.ImmStr i) return i.value();
        if (addr instanceof Addr.ImmInt i) {
            int v = i.value();
            if (v < 0) return "#-" + (-v);
            return String.format("#$%02x", v);
        }
        if (addr instanceof Addr.AbsIdxX a) return "{" + a.binding() + "},x";
        if (addr instanceof Addr.StackPageX) return "$100,x";
        if (addr instanceof Addr.AbsIdxY a) return "{" + a.binding() + "},y";
        if (addr instanceof Addr.AbsIdxXOff a) return "{" + a.binding() + "}+" + a.offset() + ",x";
        if (addr instanceof Addr.AbsIdxYOff a) return "{" + a.binding() + "}+" + a.offset() + ",y";
        if (addr instanceof Addr.ZpIndY z)  return "({" + z.binding() + "}),y";
        if (addr instanceof Addr.ZpIndIdx z) return "({" + z.binding() + "})," + z.reg().name().toLowerCase(Locale.ROOT);
        if (addr instanceof Addr.ZpInd z)   return "({" + z.binding() + "})";  // 65C02+
        if (addr instanceof Addr.ZpScratch z) return formatScratchAddress(layout.addressOf(z.slot()));
        if (addr instanceof Addr.ZpScratchOff z) return formatScratchAddress(layout.addressOf(z.slot(), z.offset()));
        if (addr instanceof Addr.ZpScratchIndIdx z)
            return "(" + formatScratchAddress(layout.addressOf(z.slot())) + ")," + z.reg().name().toLowerCase(Locale.ROOT);
        if (addr instanceof Addr.Acc)       return "a";
        throw new UnsupportedOperationException("Unknown Addr type: " + addr.getClass().getSimpleName());
    }

    private String formatScratchAddress(int addr) {
        return String.format("$%02x", addr & 0xff);
    }
}



