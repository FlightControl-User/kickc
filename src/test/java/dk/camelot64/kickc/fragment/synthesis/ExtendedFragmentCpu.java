package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.cpufamily6502.CpuClobber;
import dk.camelot64.cpufamily6502.CpuOpcode;
import dk.camelot64.kickc.model.TargetCpu;
import dk.camelot64.kickc.runtime.InProcess6502Runtime;

import java.util.Arrays;
import java.util.Comparator;

import static dk.camelot64.cpufamily6502.CpuAddressingMode.*;

/**
 * Run assembled fragments on the repository's 6502 core, implementing just the additional
 * operations exercised by the extended CPU fixtures. Checks output values and control flow.
 * Cycle costs are static sums of KickC metadata, including a loop body once.
 */
final class ExtendedFragmentCpu extends InProcess6502Runtime {
    static final int START = 0x1000;
    private final byte[] code;
    private final CpuOpcode[] instructions;
    private CpuClobber clobber = CpuClobber.CLOBBER_NONE;
    private final boolean hasRegisterZ;
    private final boolean huc6280;
    private double cycles;
    int z;

    ExtendedFragmentCpu(TargetCpu target, byte[] prg) {
        hasRegisterZ = target.getCpu65xx().hasRegisterZ();
        huc6280 = target == TargetCpu.HUC6280;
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
        setStatus(carry);
        setAccumulator(0x35);
        setX(0x9a);
        setY(0x67);
        z = 0xe2;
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
            if (!extendedStep(op)) super.step();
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

    private void carry(boolean bit) {
        setStatus((getStatus() & ~1) | (bit ? 1 : 0));
    }

    private int indexedZ(int operand) {
        int base = read(operand, 1) | read((operand + 1) & 0xff, 1) << 8;
        return read((base + z) & 0xffff, 1);
    }

    private int nz(int value, int width) {
        value &= -1 >>> (32 - 8 * width);
        int negative = (value >>> (8 * width - 8)) & 0x80;
        setStatus((getStatus() & ~0x82) | negative | (value == 0 ? 2 : 0));
        return value;
    }

    private int q() {
        return getAccumulator() | getX() << 8 | getY() << 16 | z << 24;
    }

    private void setQ(int value) {
        setAccumulator(nz(value, 4));
        setX(value >>> 8);
        setY(value >>> 16);
        z = value >>> 24;
    }

    private boolean extendedStep(CpuOpcode op) {
        var mode = op.getAddressingMode();
        int pc = getProgramCounter();
        int operand = read(pc + op.getOpcode().length, mode.getBytes());
        switch (op.getMnemonic()) {
            case "cla" -> setAccumulator(0);
            case "clx" -> setX(0);
            case "cly" -> setY(0);
            case "sax", "say", "sxy" -> {
                // The unrelated NMOS SAX store is implemented by the base emulator.
                if (!huc6280 || mode != NON) return false;
                int a = getAccumulator(), x = getX(), y = getY();
                switch (op.getMnemonic()) {
                    case "sax" -> { setAccumulator(x); setX(a); }
                    case "say" -> { setAccumulator(y); setY(a); }
                    case "sxy" -> { setX(y); setY(x); }
                }
            }
            case "inc", "dec" -> {
                if (mode != NON) return false;
                setAccumulator(nz(getAccumulator() + (op.getMnemonic().equals("inc") ? 1 : -1), 1));
            }
            case "inz" -> z = nz(z + 1, 1);
            case "dez" -> z = nz(z - 1, 1);
            case "phx", "phy", "phz" -> {
                int value = switch (op.getMnemonic()) {
                    case "phx" -> getX();
                    case "phy" -> getY();
                    default -> z;
                };
                write(0x100 + getStackPointer(), 1, value);
                setStackPointer(getStackPointer() - 1);
            }
            case "plx", "ply", "plz" -> {
                setStackPointer(getStackPointer() + 1);
                int value = nz(read(0x100 + getStackPointer(), 1), 1);
                switch (op.getMnemonic()) {
                    case "plx" -> setX(value);
                    case "ply" -> setY(value);
                    default -> z = value;
                }
            }
            case "taz" -> z = nz(getAccumulator(), 1);
            case "tza" -> setAccumulator(nz(z, 1));
            case "ldz" -> z = nz(mode == IMM ? operand : read(operand + (mode == ABX ? getX() : 0), 1), 1);
            case "tsb", "trb" -> {
                if (mode != ZP && mode != ABS) throw new IllegalArgumentException("Invalid bit update mode " + mode);
                int old = read(operand, 1), mask = getAccumulator();
                int result = op.getMnemonic().equals("tsb") ? old | mask : old & ~mask;
                if (huc6280) {
                    // https://github.com/libretro/beetle-pce-libretro/blob/master/mednafen/pce/huc6280.cpp
                    setStatus((getStatus() & ~0xc2) | (old & 0xc0) | (result == 0 ? 2 : 0));
                } else {
                    setStatus((getStatus() & ~2) | ((old & mask) == 0 ? 2 : 0));
                }
                write(operand, 1, result);
            }
            case "stz" -> {
                int address = switch (mode) {
                    case ZP, ABS -> operand;
                    case ZPX -> (operand + getX()) & 0xff;
                    case ABX -> (operand + getX()) & 0xffff;
                    default -> throw new IllegalArgumentException("Invalid STZ mode " + mode);
                };
                write(address, 1, hasRegisterZ ? z : 0);
            }
            case "cpz" -> {
                int rhs = mode == IMM ? operand : read(operand, 1);
                carry(z >= rhs);
                nz(z - rhs, 1);
            }
            case "neg" -> setAccumulator(nz(-getAccumulator(), 1));
            case "asr" -> {
                if (mode != NON) return false;
                carry((getAccumulator() & 1) != 0);
                setAccumulator(nz((byte) getAccumulator() >> 1, 1));
            }
            case "lda" -> {
                if (mode != IZZ) return false;
                setAccumulator(nz(indexedZ(operand), 1));
            }
            case "eor" -> {
                if (mode != IZZ) return false;
                setAccumulator(nz(getAccumulator() ^ indexedZ(operand), 1));
            }
            case "cmp" -> {
                if (mode != IZZ) return false;
                int rhs = indexedZ(operand);
                carry(getAccumulator() >= rhs);
                nz(getAccumulator() - rhs, 1);
            }
            case "adc" -> {
                if (mode != IZZ) return false;
                if ((getStatus() & 8) != 0) throw new UnsupportedOperationException("Decimal ADC (zp),Z");
                int a = getAccumulator(), b = indexedZ(operand);
                int sum = a + b + (getStatus() & 1);
                carry(sum > 0xff);
                boolean overflow = (~(a ^ b) & (a ^ sum) & 0x80) != 0;
                setStatus((getStatus() & ~0x40) | (overflow ? 0x40 : 0));
                setAccumulator(nz(sum, 1));
            }
            case "inw" -> write(operand, 2, nz(read(operand, 2) + 1, 2));
            case "dew" -> write(operand, 2, nz(read(operand, 2) - 1, 2));
            case "asw", "row" -> {
                int value = read(operand, 2);
                int input = op.getMnemonic().equals("row") ? getStatus() & 1 : 0;
                carry((value & 0x8000) != 0);
                write(operand, 2, nz((value << 1) | input, 2));
            }
            case "ldq" -> setQ(read(operand, 4));
            case "stq" -> {
                // NEG NEG restores A but the final NEG still sets N and Z.
                // https://github.com/MEGA65/mega65-user-guide/blob/master/appendix-instructionset.tex#L2913
                nz(getAccumulator(), 1);
                write(operand, 4, q());
            }
            case "cpq" -> {
                int rhs = read(operand, 4);
                carry(Integer.compareUnsigned(q(), rhs) >= 0);
                nz(q() - rhs, 4);
            }
            case "andq" -> setQ(q() & read(operand, 4));
            case "orq" -> setQ(q() | read(operand, 4));
            case "eorq" -> setQ(q() ^ read(operand, 4));
            case "inq", "deq" -> {
                int value = mode == NON ? q() : read(operand, 4);
                int result = value + (op.getMnemonic().equals("inq") ? 1 : -1);
                if (mode == NON) setQ(result);
                else write(operand, 4, nz(result, 4));
            }
            case "adcq", "sbcq" -> {
                if ((getStatus() & 8) != 0) throw new UnsupportedOperationException("Decimal quad arithmetic");
                int a = q(), b = read(operand, 4);
                if (op.getMnemonic().equals("sbcq")) b = ~b;
                long sum = Integer.toUnsignedLong(a) + Integer.toUnsignedLong(b) + (getStatus() & 1);
                carry(sum > 0xffffffffL);
                setStatus((getStatus() & ~0x40) | ((a ^ (int) sum) & (b ^ (int) sum) & 0x80000000) >>> 25);
                setQ((int) sum);
            }
            case "aslq", "rolq", "asrq", "lsrq", "rorq" -> {
                int value = mode == NON ? q() : read(operand, 4);
                int input = getStatus() & 1;
                int result = switch (op.getMnemonic()) {
                    case "aslq" -> value << 1;
                    case "rolq" -> (value << 1) | input;
                    case "asrq" -> value >> 1;
                    case "lsrq" -> value >>> 1;
                    default -> (value >>> 1) | (input << 31);
                };
                boolean left = op.getMnemonic().equals("aslq") || op.getMnemonic().equals("rolq");
                carry(left ? value < 0 : (value & 1) != 0);
                if (mode == NON) setQ(result);
                else write(operand, 4, nz(result, 4));
            }
            default -> { return false; }
        }
        setProgramCounter(pc + op.getBytes());
        return true;
    }
}
