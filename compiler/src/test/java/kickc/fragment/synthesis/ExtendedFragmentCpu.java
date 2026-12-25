package kickc.fragment.synthesis;

import kickc.cpu.CpuClobber;
import kickc.cpu.CpuOpcode;
import kickc.model.TargetCpu;
import kickc.runtime.InProcess6502Runtime;
import kickc.runtime.RuntimeCpu;

import java.util.Arrays;
import java.util.Comparator;

/**
 * Run assembled fragments on RT with the compiler's target CPU. Verify the observed
 * register changes against the instruction metadata and check fragment control flow.
 * Cycle costs are static sums of KickC metadata, including a loop body once.
 */
final class ExtendedFragmentCpu extends InProcess6502Runtime {
    static final int START = 0x1000;
    private final byte[] code;
    private final CpuOpcode[] instructions;
    private CpuClobber clobber = CpuClobber.CLOBBER_NONE;
    private double cycles;

    ExtendedFragmentCpu(TargetCpu target, byte[] prg) {
        super(RuntimeCpu.parse(target.getName()));
        if ((prg[0] & 255) + ((prg[1] & 255) << 8) != START || prg[prg.length - 2] != 0 || prg[prg.length - 1] != 0)
            throw new IllegalArgumentException("Expected fragment followed by two BRKs");
        code = Arrays.copyOfRange(prg, 2, prg.length - 2);
        instructions = new CpuOpcode[code.length];
        // Longest prefix wins, e.g. $42 $42 $43 (ASRQ) before $42 (NEG).
        var opcodes = target.getCpu65xx().getAllOpcodes().stream()
                .sorted(Comparator.comparingInt((CpuOpcode op) -> op.getOpcode().length).reversed()).toList();
        for (int pc = 0; pc < code.length; ) {
            int offset = pc;
            CpuOpcode op = opcodes.stream().filter(o -> matches(offset, o.getOpcode())).findFirst()
                    .orElseThrow(() -> new IllegalArgumentException("Unknown opcode at offset " + offset));
            instructions[pc] = op;
            clobber = new CpuClobber(clobber, op.getClobber());
            cycles += op.getCycles();
            pc += op.getBytes();
            if (pc > code.length) throw new IllegalArgumentException("Truncated instruction at offset " + offset);
        }
    }

    private boolean matches(int offset, int[] bytes) {
        if (offset + bytes.length > code.length) return false;
        for (int i = 0; i < bytes.length; i++) if ((code[offset + i] & 255) != bytes[i]) return false;
        return true;
    }

    int size() { return code.length; }
    String mnemonics() {
        var names = new java.util.StringJoiner(" ");
        for (CpuOpcode op : instructions) if (op != null) names.add(op.getMnemonic());
        return names.toString();
    }
    CpuClobber nativeClobber() { return clobber; }
    double estimatedCycles() { return cycles; }

    void reset(int carry) {
        resetTo(START);
        System.arraycopy(code, 0, getMemory(), START, code.length);
        // Preserve the CE02 emulation bit set at reset when seeding arithmetic flags.
        setStatus(getStatus() | carry);
        setAccumulator(0x35);
        setX(0x9a);
        setY(0x67);
        setZ(0xe2);
    }

    /** The first BRK is fallthrough, the second is the target of {la1}. */
    boolean execute() {
        return execute(128, false);
    }

    /** A byte-counted shift can execute its loop up to 255 times. */
    boolean executeCheckingClobber() {
        return execute(2048, true);
    }

    private boolean execute(int limit, boolean checkClobber) {
        for (int i = 0; i < limit; i++) {
            int offset = getProgramCounter() - START;
            if (offset == code.length || offset == code.length + 1) return offset == code.length + 1;
            if (offset < 0 || offset >= code.length || instructions[offset] == null)
                throw new IllegalStateException("Invalid control flow at offset " + offset);
            CpuOpcode op = instructions[offset];
            int registers = q(), sp = getStackPointer(), status = getStatus();
            step();
            if (checkClobber) checkWrites(op, registers ^ q(), sp != getStackPointer(), status ^ getStatus());
        }
        throw new IllegalStateException("Fragment did not terminate");
    }

    /** Check changes at instruction granularity, including registers restored later in a fragment. */
    private static void checkWrites(CpuOpcode op, int changed, boolean stack, int flags) {
        CpuClobber c = op.getClobber();
        int allowed = (c.isRegisterA() ? 0xff : 0) | (c.isRegisterX() ? 0xff00 : 0)
                | (c.isRegisterY() ? 0xff0000 : 0) | (c.isRegisterZ() ? 0xff000000 : 0);
        int allowedFlags = (c.isFlagC() ? 1 : 0) | (c.isFlagZ() ? 2 : 0)
                | (c.isFlagV() ? 0x40 : 0) | (c.isFlagN() ? 0x80 : 0);
        if ((changed & ~allowed) != 0 || stack && !c.isRegisterSP() || (flags & 0xc3 & ~allowedFlags) != 0)
            throw new AssertionError(op.getMnemonic() + " " + op.getAddressingMode()
                    + " unreported register bits $" + Integer.toHexString(changed & ~allowed)
                    + " SP=" + (stack && !c.isRegisterSP()) + " flags=$" + Integer.toHexString(flags & 0xc3 & ~allowedFlags));
    }

    int read(int address, int width) {
        int value = 0;
        for (int i = 0; i < width; i++) value |= (getMemory()[address + i] & 255) << (8 * i);
        return value;
    }

    void write(int address, int width, int value) {
        for (int i = 0; i < width; i++) getMemory()[address + i] = (byte) (value >>> (8 * i));
    }

    private int q() {
        return getAccumulator() | getX() << 8 | getY() << 16 | getZ() << 24;
    }
}
