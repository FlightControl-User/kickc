package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentClobber;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.model.TargetCpu;
import kickass.KickAssembler65CE02;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import static dk.camelot64.kickc.model.TargetCpu.*;
import static org.junit.jupiter.api.Assertions.*;

/** Assemble selected native instructions and check observable effects, including flags and scratch. */
class TestNativeCpuInstructions {
    private static final int M1 = 0x3000, M2 = 0x3020, M3 = 0x3040, Z1 = 0x20;
    private static final int[] VALUES = {0, 1, 0x80, 0xff, 0x8000, 0xffff, 0x10000,
            0x12345678, 0x7fffffff, 0x80000000, 0x80000001, 0xffffffff};
    private static final int[] FLAGS = {0, 0xc3};
    private final byte[] before = new byte[65536];

    @ParameterizedTest
    @CsvSource({"vbuaa=0, cla", "vbuxx=0, clx", "vbuyy=0, cly", "vbuxx=vbuyy, sxy"})
    void hudsonRegisterInstructions(String signature, String instruction) throws IOException {
        var cpu = assemble(HUC6280, signature, instruction);
        assertEquals(1, cpu.size());
        checkHudson(cpu, instruction);
    }

    @Test
    void hudsonAccumulatorSwapsPreserveFlags() {
        // For a simple move TAX/TAY are faster. Exercise the swap encodings independently.
        checkHudson(instruction(HUC6280, 0x22), "sax");
        checkHudson(instruction(HUC6280, 0x42), "say");
    }

    private void checkHudson(ExtendedFragmentCpu cpu, String instruction) {
        assertEquals(instruction, cpu.mnemonics());
        for (int initial : FLAGS) {
            cpu.reset(initial);
            int flags = cpu.getStatus();
            int a = cpu.getAccumulator(), x = cpu.getX(), y = cpu.getY();
            execute(cpu, false, 0, 0);
            assertEquals(switch (instruction) {
                case "cla" -> 0;
                case "sax" -> x;
                case "say" -> y;
                default -> a;
            }, cpu.getAccumulator());
            assertEquals(switch (instruction) {
                case "clx" -> 0;
                case "sax" -> a;
                case "sxy" -> y;
                default -> x;
            }, cpu.getX());
            assertEquals(switch (instruction) {
                case "cly" -> 0;
                case "say" -> a;
                case "sxy" -> x;
                default -> y;
            }, cpu.getY());
            assertEquals(flags, cpu.getStatus());
        }
    }

    @ParameterizedTest
    @CsvSource({"vwum1=vwum1_rol_1, asw, 2", "vdum1=vdum1_rol_1, asw row, 4"})
    void wordShiftsPropagateCarryToNextWord(String signature, String sequence, int width) throws IOException {
        var cpu = assemble(CSG65CE02, signature, sequence);
        for (int value : VALUES) {
            for (int initial : FLAGS) {
                cpu.reset(initial);
                int flags = cpu.getStatus(), registers = quad(cpu);
                cpu.write(M1, width, value);
                execute(cpu, false, M1, width);
                int result = width == 2 ? (value << 1) & 0xffff : value << 1;
                assertEquals(result, cpu.read(M1, width));
                assertEquals(registers, quad(cpu));
                // The last instruction sets N/Z from the final 16-bit word.
                int carry = (value >>> (width * 8 - 1)) & 1;
                int last = width == 2 ? result : result >>> 16;
                assertEquals(nz((flags & ~1) | carry, (short) last), cpu.getStatus());
            }
        }
    }

    @ParameterizedTest
    @CsvSource({
            "copy, ldq stq", "plus, ldq clc adcq stq", "minus, ldq sec sbcq stq",
            "band, ldq andq stq", "bor, ldq orq stq", "bxor, ldq eorq stq"
    })
    void quadAssignments(String operation, String sequence) throws IOException {
        String signature = "vdum1=vdum2" + (operation.equals("copy") ? "" : "_" + operation + "_vdum3");
        var cpu = assemble(MEGA45GS02, signature, sequence);
        for (int left : VALUES) {
            for (int right : VALUES) {
                for (int initial : FLAGS) {
                    cpu.reset(initial);
                    int flags = cpu.getStatus();
                    cpu.write(M2, 4, left);
                    cpu.write(M3, 4, right);
                    int result = switch (operation) {
                        case "copy" -> left;
                        case "plus" -> left + right;
                        case "minus" -> left - right;
                        case "band" -> left & right;
                        case "bor" -> left | right;
                        case "bxor" -> left ^ right;
                        default -> throw new AssertionError(operation);
                    };
                    cpu.write(M1, 4, ~result);
                    execute(cpu, false, M1, 4);
                    assertEquals(result, cpu.read(M1, 4));
                    assertEquals(result, quad(cpu));
                    if (operation.equals("plus") || operation.equals("minus")) {
                        boolean sub = operation.equals("minus");
                        flags = arithmeticFlags(flags, left, right, sub, sub ? 1 : 0);
                    }
                    // STQ executes two NEG prefixes, making N/Z reflect the low byte.
                    assertEquals(nz(flags, (byte) result), cpu.getStatus());
                }
            }
        }
    }

    @ParameterizedTest
    @CsvSource({"adcq, 109", "sbcq, 237", "ldq, 173", "andq, 45", "orq, 13", "eorq, 77"})
    void quadFlagsBeforeStore(String opcode, int encoding) {
        // Direct opcodes also cover both carry inputs without a generated SEC/CLC or a final STQ.
        var cpu = instruction(MEGA45GS02, 0x42, 0x42, encoding, M2 & 255, M2 >>> 8);
        assertEquals(opcode, cpu.mnemonics());
        for (int left : VALUES) {
            for (int right : VALUES) {
                for (int initial : FLAGS) {
                    cpu.reset(initial);
                    cpu.setAccumulator(left);
                    cpu.setX(left >>> 8);
                    cpu.setY(left >>> 16);
                    cpu.z = left >>> 24;
                    cpu.write(M2, 4, right);
                    int flags = cpu.getStatus(), carry = flags & 1;
                    int result = switch (opcode) {
                        case "ldq" -> right;
                        case "adcq" -> left + right + carry;
                        case "sbcq" -> left - right - 1 + carry;
                        case "andq" -> left & right;
                        case "orq" -> left | right;
                        case "eorq" -> left ^ right;
                        default -> throw new AssertionError(opcode);
                    };
                    execute(cpu, false, 0, 0);
                    if (opcode.equals("adcq") || opcode.equals("sbcq"))
                        flags = arithmeticFlags(flags, left, right, opcode.equals("sbcq"), carry);
                    assertEquals(result, quad(cpu));
                    assertEquals(nz(flags, result), cpu.getStatus());
                }
            }
        }
    }

    private static int arithmeticFlags(int flags, int a, int b, boolean subtract, int carry) {
        long signed = subtract ? (long) a - b - 1 + carry : (long) a + b + carry;
        long x = Integer.toUnsignedLong(a), y = Integer.toUnsignedLong(b);
        boolean c = subtract ? x >= y + 1 - carry : x + y + carry > 0xffffffffL;
        boolean v = signed < Integer.MIN_VALUE || signed > Integer.MAX_VALUE;
        return (flags & ~0x41) | (c ? 1 : 0) | (v ? 0x40 : 0);
    }

    @Test
    void quadCompareBranchesOnAllFourBytes() throws IOException {
        var cpu = assemble(MEGA45GS02, "vdum1_eq_vdum2_then_la1", "ldq cpq beq");
        for (int left : VALUES) {
            for (int right : VALUES) {
                cpu.reset(0x40);
                cpu.write(M1, 4, left);
                cpu.write(M2, 4, right);
                int flags = cpu.getStatus();
                execute(cpu, left == right, 0, 0);
                assertEquals(left, quad(cpu));
                assertEquals(nz(flags | (Integer.compareUnsigned(left, right) >= 0 ? 1 : 0), left - right), cpu.getStatus());
            }
        }
    }

    @ParameterizedTest
    @CsvSource({
            "vdum1=_inc_vdum1, inq", "vdum1=_dec_vdum1, deq",
            "vdum1=vdum1_rol_1, aslq", "vdum1=vdum1_ror_1, lsrq",
            "vdsz1=vdsz1_ror_1, asrq", "vdsm1=vdsm1_ror_2, ldq asrq asrq stq"
    })
    void quadInPlaceOperations(String signature, String sequence) throws IOException {
        var cpu = assemble(MEGA45GS02, signature, sequence);
        int address = signature.startsWith("vdsz1") ? Z1 : M1;
        boolean usesQ = sequence.endsWith("stq");
        for (int value : VALUES) {
            for (int initial : FLAGS) {
                cpu.reset(initial);
                int registers = quad(cpu), flags = cpu.getStatus();
                cpu.write(address, 4, value);
                int result = switch (sequence) {
                    case "inq" -> value + 1;
                    case "deq" -> value - 1;
                    case "aslq" -> value << 1;
                    case "lsrq" -> value >>> 1;
                    case "asrq" -> value >> 1;
                    default -> value >> 2;
                };
                execute(cpu, false, address, 4);
                assertEquals(result, cpu.read(address, 4));
                assertEquals(usesQ ? result : registers, quad(cpu));
                if (!sequence.equals("inq") && !sequence.equals("deq")) {
                    int bit = sequence.equals("aslq") ? 31 : usesQ ? 1 : 0;
                    flags = (flags & ~1) | ((value >>> bit) & 1);
                }
                assertEquals(nz(flags, usesQ ? (byte) result : result), cpu.getStatus());
            }
        }
    }

    private static int nz(int flags, int signed) {
        return (flags & ~0x82) | (signed == 0 ? 2 : 0) | (signed < 0 ? 0x80 : 0);
    }

    private static int quad(ExtendedFragmentCpu cpu) {
        return cpu.getAccumulator() | cpu.getX() << 8 | cpu.getY() << 16 | cpu.z << 24;
    }

    private void execute(ExtendedFragmentCpu cpu, boolean branch, int start, int count) {
        byte[] memory = cpu.getMemory();
        int sp = cpu.getStackPointer();
        System.arraycopy(memory, 0, before, 0, memory.length);
        assertEquals(branch, cpu.executeCheckingClobber());
        assertEquals(sp, cpu.getStackPointer());
        System.arraycopy(memory, start, before, start, count);
        assertEquals(-1, Arrays.mismatch(before, memory));
    }

    private static ExtendedFragmentCpu instruction(TargetCpu target, int... bytes) {
        byte[] prg = new byte[bytes.length + 4];
        prg[1] = (byte) (ExtendedFragmentCpu.START >>> 8);
        for (int i = 0; i < bytes.length; i++) prg[i + 2] = (byte) bytes[i];
        return new ExtendedFragmentCpu(target, prg);
    }

    private ExtendedFragmentCpu assemble(TargetCpu target, String signature, String sequence) throws IOException {
        var template = AsmFragmentTableGenerator.generate(AsmFragmentSignature.parse(signature), target);
        assertNotNull(template, signature);
        String body = template.getBody().replaceAll(" @clob_[a-z]+", "")
                .replace("{m1}", Integer.toString(M1)).replace("{m2}", Integer.toString(M2))
                .replace("{m3}", Integer.toString(M3)).replace("{z1}", Integer.toString(Z1))
                .replace("{la1}", "taken");
        String source = ".cpu " + target.getAsmName() + "\n*=$1000\n" + body + "\nbrk\ntaken: brk\n";
        var dir = Files.createDirectories(Path.of("target/fragment-verification/native-instructions")).toAbsolutePath();
        String name = target.getName() + "-" + signature;
        var asm = Files.writeString(dir.resolve(name + ".asm"), source);
        var prg = dir.resolve(name + ".prg");
        assertEquals(0, KickAssembler65CE02.main2(new String[]{asm.toString(), "-o", prg.toString()}), source);
        var cpu = new ExtendedFragmentCpu(target, Files.readAllBytes(prg));
        assertEquals(sequence, cpu.mnemonics(), signature);
        assertEquals(new AsmFragmentClobber(cpu.nativeClobber()), template.getClobber(), signature);
        return cpu;
    }
}
