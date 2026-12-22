package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.model.TargetCpu;
import dk.camelot64.kickc.runtime.InProcess6502Runtime;
import dk.camelot64.kickc.runtime.PrgLoader;
import kickass.KickAssembler65CE02;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/** Assemble the public generator's output and check the effects on a real 6502 instruction model. */
class TestGeneratedMos6502Semantics {

    private static final int M1 = 0x3000;
    private static final int M2 = 0x3010;
    private static final int Z1 = 0x20;
    private static final int Z2 = 0x22;
    private static final int C2 = 0x7654;
    private static final int C1 = 0x65432109;

    @ParameterizedTest
    @CsvSource({"1,vwum1", "1,vwuz1", "2,vdum1", "3,vdum1", "1,vwuc1", "2,vduc1", "3,vduc1"})
    void extractsSelectedByte(int index, String source) throws IOException {
        Program program = assemble("vbuaa=_byte" + index + "_" + source);
        InProcess6502Runtime cpu = program.reset();
        int base = source.endsWith("z1") ? Z1 : M1;
        writeWord(cpu, base, C1);
        writeWord(cpu, base + 2, C1 >>> 16);
        program.run();
        assertEquals((C1 >>> (8 * index)) & 0xff, cpu.getAccumulator());
    }

    @ParameterizedTest
    @CsvSource({"pwuc1_derefidx_vbuyy,true,0", "pwuz1_derefidx_vbuyy,true,0", "_deref_pwuz1,false,0",
            "pwuc1_derefidx_vbuyy,true,1", "pwuz1_derefidx_vbuyy,true,1", "_deref_pwuz1,false,1",
            "qvoz1_derefidx_vbuc1,true,0", "qvoz1_derefidx_vbuc1,true,1", "_deref_qvoz1,false,0"})
    void extractsByteOfIndirectWord(String source, boolean indexed, int offset) throws IOException {
        int c1 = 0x20f0;
        int pointer = 0x40f0;
        int base = source.startsWith("pwuc1") ? c1 : pointer;
        boolean constantIndex = source.endsWith("vbuc1");
        Program program = assemble("vbuaa=_byte" + offset + "_" + source, constantIndex ? 254 : c1);
        for (int y : new int[]{0, 42, 254}) {
            InProcess6502Runtime cpu = program.reset();
            writeWord(cpu, Z1, pointer);
            writeWord(cpu, base, 0x1234);
            int index = constantIndex ? 254 : indexed ? y : 0;
            writeWord(cpu, base + index, 0xa57b);
            cpu.setY(y);
            program.run();
            assertEquals(offset == 0 ? 0x7b : 0xa5, cpu.getAccumulator(), "Y=" + y);
            assertEquals(pointer >>> 8, cpu.getMemory()[Z1 + 1] & 0xff);
        }
    }

    @Test
    void extractsHighByteAfterWordCast() throws IOException {
        Program program = assemble("vbuaa=_byte1__word_vdum1");
        InProcess6502Runtime cpu = program.reset();
        writeWord(cpu, M1, 0xa57b);
        writeWord(cpu, M1 + 2, 0x1234);
        program.run();
        assertEquals(0xa5, cpu.getAccumulator());
    }

    @ParameterizedTest
    @CsvSource({"rol,1", "rol,5", "rol,6", "rol,7", "ror,1", "ror,5", "ror,6", "ror,7"})
    void unsignedLiteralShift(String op, int count) throws IOException {
        Program program = assemble("vbuaa=vbuaa_" + op + "_" + count);
        for (int value = 0; value < 256; value++) {
            for (int carry = 0; carry <= 1; carry++) {
                InProcess6502Runtime cpu = program.reset();
                cpu.setAccumulator(value);
                cpu.setStatus(carry);
                program.run();
                int expected = op.equals("rol") ? (value << count) & 0xff : value >>> count;
                assertEquals(expected, cpu.getAccumulator(), "value=" + value + " carry=" + carry);
            }
        }
    }

    @ParameterizedTest
    @CsvSource({"1,1", "2,2", "vbuxx,0", "vbuxx,7", "vbuyy,3"})
    void signedRightShiftPropagatesSign(String operand, int count) throws IOException {
        Program program = assemble("vbsaa=vbsaa_ror_" + operand);
        for (int value = 0; value < 256; value++) {
            InProcess6502Runtime cpu = program.reset();
            cpu.setAccumulator(value);
            cpu.setX(count);
            cpu.setY(count);
            program.run();
            assertEquals(((byte) value >> count) & 0xff, cpu.getAccumulator(), "value=" + value);
        }
    }

    @ParameterizedTest
    @CsvSource({"rol,vbuxx", "ror,vbuxx", "rol,vbuyy", "ror,vbuyy"})
    void unsignedShiftDoesNotRotateThroughCarry(String op, String register) throws IOException {
        Program program = assemble("vbuaa=vbuaa_" + op + "_" + register);
        for (int count = 0; count <= 7; count++) {
            for (int value = 0; value < 256; value++) {
                for (int carry = 0; carry <= 1; carry++) {
                    InProcess6502Runtime cpu = program.reset();
                    cpu.setAccumulator(value);
                    cpu.setX(register.equals("vbuxx") ? count : 9);
                    cpu.setY(register.equals("vbuyy") ? count : 9);
                    cpu.setStatus(carry);
                    program.run();
                    int expected = op.equals("rol") ? (value << count) & 0xff : value >>> count;
                    assertEquals(expected, cpu.getAccumulator(),
                            "value=" + value + " count=" + count + " carry=" + carry);
                }
            }
        }
    }

    @ParameterizedTest
    @CsvSource({"vbsaa=_deref_pbsz1_ror_1,true,0", "vbsaa=pbsz1_derefidx_vbuyy_ror_1,true,255",
            "vbuaa=_deref_pbuz1_ror_1,false,0", "vbuaa=pbuz1_derefidx_vbuyy_ror_1,false,255"})
    void shiftOfPointedByteUsesItsSignedness(String signature, boolean signed, int index) throws IOException {
        Program program = assemble(signature);
        int base = 0x40f0;
        for (int value = 0; value < 256; value++) {
            InProcess6502Runtime cpu = program.reset();
            writeWord(cpu, Z1, base);
            cpu.getMemory()[base + index] = (byte) value;
            cpu.setY(index);
            cpu.setStatus(value & 1);
            program.run();
            int operand = signed ? (byte) value : value;
            assertEquals((operand >> 1) & 0xff, cpu.getAccumulator(), "value=" + value);
            assertEquals(base, readWord(cpu, Z1));
        }
    }

    @ParameterizedTest
    @CsvSource({"_deref_pbsz1_gt_vbsaa_then_la1,true", "_deref_pbsz1_le_vbsaa_then_la1,false"})
    void swappedPointerComparisonRetainsSignedOrder(String signature, boolean greater) throws IOException {
        Program program = assemble(signature);
        for (int value = 0; value < 256; value++) {
            for (int a : new int[]{0, 1, 0x7f, 0x80, 0xff}) {
                InProcess6502Runtime cpu = program.reset();
                writeWord(cpu, Z1, M1);
                cpu.getMemory()[M1] = (byte) value;
                cpu.setAccumulator(a);
                program.checkBranch(((byte) value > (byte) a) == greater, "*p=" + value + " A=" + a);
            }
        }
    }

    @ParameterizedTest
    @CsvSource({"vbu,xx,gt", "vbu,yy,le", "vbs,aa,gt", "vbs,aa,le"})
    void comparesRegisterWithZero(String type, String reg, String op) throws IOException {
        Program program = assemble(type + reg + "_" + op + "_0_then_la1");
        for (int value = 0; value < 256; value++) {
            InProcess6502Runtime cpu = program.reset();
            setByteOperand(cpu, reg, value);
            int operand = type.equals("vbs") ? (byte) value : value;
            program.checkBranch((operand > 0) == op.equals("gt"), "value=" + value);
        }
    }

    @ParameterizedTest
    @CsvSource({"vboaa=vbsxx_ge_0,true", "vboyy=vbsyy_lt_0,false"})
    void signedBooleansUseTheTransferredSignEvenWithStaleInputFlags(String signature, boolean ge) throws IOException {
        Program program = assemble(signature);
        for (int value = 0; value < 256; value++) {
            for (int flags : new int[]{0, 0xc3}) {
                InProcess6502Runtime cpu = program.reset();
                cpu.setX(value);
                cpu.setY(value);
                cpu.setAccumulator(value ^ 255);
                cpu.setStatus(flags);
                program.run();
                boolean expected = ge ? (byte) value >= 0 : (byte) value < 0;
                assertEquals(expected ? 1 : 0, ge ? cpu.getAccumulator() : cpu.getY(),
                        signature + " value=" + value + " flags=" + flags);
            }
        }
    }

    @Test
    void unsignedOrderBooleansAreCanonicalForAllBytePairs() throws IOException {
        for (String op : new String[]{"ge", "lt"}) {
            Program program = assemble("vboaa=vbuaa_" + op + "_vbum1");
            for (int lhs = 0; lhs < 256; lhs++) {
                for (int rhs = 0; rhs < 256; rhs++) {
                    for (int carry = 0; carry <= 1; carry++) {
                        InProcess6502Runtime cpu = program.reset();
                        cpu.setAccumulator(lhs);
                        cpu.getMemory()[M1] = (byte) rhs;
                        cpu.setStatus(carry);
                        program.run();
                        boolean expected = op.equals("ge") ? lhs >= rhs : lhs < rhs;
                        assertEquals(expected ? 1 : 0, cpu.getAccumulator(),
                                lhs + " " + op + " " + rhs + " carry=" + carry);
                    }
                }
            }
        }
    }

    @Test
    void zeroComparisonChecksBothBytes() throws IOException {
        Program program = assemble("vwum1_eq_0_then_la1");
        for (int value : new int[]{0, 1, 0x100, 0x8000, 0xffff}) {
            InProcess6502Runtime cpu = program.reset();
            writeWord(cpu, M1, value);
            program.checkBranch(value == 0, "value=" + value);
        }
    }

    @ParameterizedTest
    @CsvSource({"vbu,aa,lt,xx", "vbu,xx,lt,aa", "vbu,yy,ge,aa", "vbu,xx,ge,yy",
            "vbu,yy,eq,xx", "vbu,xx,neq,yy", "vbs,aa,gt,z1", "vbs,aa,le,m1",
            "vbu,xx,gt,m1", "vbu,yy,le,z1", "vbu,m1,eq,aa", "vbu,z1,neq,xx",
            "vbs,xx,gt,z1", "vbs,yy,le,m1"})
    void comparesRegisterOperandsInSourceOrder(String type, String left, String op, String right) throws IOException {
        Program program = assemble(type + left + "_" + op + "_" + type + right + "_then_la1");
        // Subtracting $80 from $7f or vice versa overflows a signed byte.
        int[] values = {0, 1, 0x7f, 0x80, 0xff};
        for (int a : values) {
            for (int b : values) {
                InProcess6502Runtime cpu = program.reset();
                setByteOperand(cpu, left, a);
                setByteOperand(cpu, right, b);
                int lhs = type.equals("vbs") ? (byte) a : a;
                int rhs = type.equals("vbs") ? (byte) b : b;
                boolean expected = switch (op) {
                    case "eq" -> lhs == rhs;
                    case "neq" -> lhs != rhs;
                    case "lt" -> lhs < rhs;
                    case "ge" -> lhs >= rhs;
                    case "gt" -> lhs > rhs;
                    case "le" -> lhs <= rhs;
                    default -> throw new IllegalArgumentException(op);
                };
                program.checkBranch(expected, "left=" + lhs + " right=" + rhs);
            }
        }
    }

    private static void setByteOperand(InProcess6502Runtime cpu, String operand, int value) {
        switch (operand) {
            case "aa" -> cpu.setAccumulator(value);
            case "xx" -> cpu.setX(value);
            case "yy" -> cpu.setY(value);
            case "z1" -> cpu.getMemory()[Z1] = (byte) value;
            case "m1" -> cpu.getMemory()[M1] = (byte) value;
            default -> throw new IllegalArgumentException(operand);
        }
    }

    @ParameterizedTest
    @CsvSource({"vwu,ge", "vwu,neq", "vwu,lt", "vws,ge", "vws,lt", "vws,le"})
    void comparesWholeWords(String type, String op) throws IOException {
        Program program = assemble(type + "m1_" + op + "_" + type + "m2_then_la1");
        int[] values = {0, 1, 0xff, 0x100, 0x101, 0x7fff, 0x8000, 0xffff};
        for (int left : values) {
            for (int right : values) {
                InProcess6502Runtime cpu = program.reset();
                writeWord(cpu, M1, left);
                writeWord(cpu, M2, right);
                int lhs = type.equals("vws") ? (short) left : left;
                int rhs = type.equals("vws") ? (short) right : right;
                boolean expected = switch (op) {
                    case "ge" -> lhs >= rhs;
                    case "lt" -> lhs < rhs;
                    case "le" -> lhs <= rhs;
                    case "neq" -> lhs != rhs;
                    default -> throw new IllegalArgumentException(op);
                };
                program.checkBranch(expected, "left=" + left + " right=" + right);
            }
        }
    }

    @ParameterizedTest
    @CsvSource({"vwsm1_le_0_then_la1", "0_ge_vwsm1_then_la1"})
    void signedLiteralCanBeLeftOperand(String signature) throws IOException {
        Program program = assemble(signature);
        for (int value : new int[]{0, 1, 0x100, 0x7fff, 0x8000, 0xffff}) {
            writeWord(program.reset(), M1, value);
            program.checkBranch((short) value <= 0, "value=" + value);
        }
    }

    @ParameterizedTest
    @CsvSource({"vbuaa=pbuz1_derefidx_vbuxx,false", "vbuaa=vbuaa_plus_pbuz1_derefidx_vbuxx,true"})
    void indexesZeroPagePointerWithX(String signature, boolean add) throws IOException {
        Program program = assemble(signature);
        int base = 0x40f0;
        for (int x = 0; x < 256; x++) {
            InProcess6502Runtime cpu = program.reset();
            int y = x ^ 0xff;
            int a = (x + 0x97) & 0xff;
            int operand = x ^ 0x5a;
            writeWord(cpu, Z1, base);
            cpu.getMemory()[base + x] = (byte) operand;
            cpu.getMemory()[base + y] = (byte) ~operand;
            cpu.setX(x);
            cpu.setY(y);
            cpu.setAccumulator(a);
            cpu.setStatus(x & 1);
            program.run();
            assertEquals(add ? (a + operand) & 0xff : operand, cpu.getAccumulator(),
                    "A=" + a + " X=" + x + " Y=" + y);
        }
    }

    @ParameterizedTest
    @CsvSource({"vbum2=pbum1_derefidx_vbuyy,false", "vbuaa=vbuaa_minus_pbum1_derefidx_vbuyy,true"})
    void stagesMemoryPointerWithLiveIndex(String signature, boolean subtract) throws IOException {
        Program program = assemble(signature);
        int base = 0x40f0;
        for (int y = 0; y < 256; y++) {
            InProcess6502Runtime cpu = program.reset();
            int operand = y ^ 0xa5;
            writeWord(cpu, M1, base);
            cpu.getMemory()[base + y] = (byte) operand;
            cpu.setY(y);
            cpu.setAccumulator(0x71);
            cpu.setStatus(y & 1);
            program.run();
            if (subtract) assertEquals((0x71 - operand) & 0xff, cpu.getAccumulator());
            else assertEquals(operand, cpu.getMemory()[M2] & 0xff);
            assertEquals(y, cpu.getY());
            assertEquals(base, readWord(cpu, M1));
        }
    }

    @Test
    void loadsByteThroughBothPointerLevels() throws IOException {
        Program program = assemble("vbuaa=_deref_(_deref_qbuz1)");
        for (int value : new int[]{0, 0x42, 0xff}) {
            InProcess6502Runtime cpu = program.reset();
            writeWord(cpu, Z1, 0x20ff);
            writeWord(cpu, 0x20ff, 0x3456);
            cpu.getMemory()[0x3456] = (byte) value;
            cpu.setAccumulator(0xa5);
            cpu.setX(0x31);
            cpu.setY(0x7f);
            program.run();
            assertEquals(value, cpu.getAccumulator());
        }
    }

    @Test
    void compareReadsByteThroughBothPointerLevels() throws IOException {
        Program program = assemble("vbuaa_eq__deref_(_deref_qbuz1)_then_la1");
        // Include both bytes of the intermediate address so a single dereference fails.
        for (int value : new int[]{0x42, 0x56, 0x34, 0}) {
            InProcess6502Runtime cpu = program.reset();
            writeWord(cpu, Z1, 0x2000);
            writeWord(cpu, 0x2000, 0x3456);
            cpu.getMemory()[0x3456] = 0x42;
            cpu.setY(0x7f);
            cpu.setAccumulator(value);
            program.checkBranch(value == 0x42, "A=" + value);
        }
    }

    @ParameterizedTest
    @CsvSource({"vwum2,0,4660,4660", "pwuz2_derefidx_vbuyy,0,4660,4660",
            "pwuz1_derefidx_vbuyy_plus_vwum2,255,1,256",
            "_inc_pwuz1_derefidx_vbuyy,65535,0,0", "_dec_pwuz1_derefidx_vbuyy,256,0,255"})
    void indirectWordStoreHandlesPageCrossingAndCarry(String rhs, int initial, int operand, int expected)
            throws IOException {
        Program program = assemble("pwuz1_derefidx_vbuyy=" + rhs);
        for (int y : new int[]{0, 2, 0x80, 0xfe}) {
            InProcess6502Runtime cpu = program.reset();
            int dst = 0x40ff;
            int src = 0x50ff;
            writeWord(cpu, Z1, dst);
            writeWord(cpu, Z2, src);
            writeWord(cpu, M2, operand);
            writeWord(cpu, src + y, operand);
            writeWord(cpu, dst + y, initial);
            if (y != 0) cpu.getMemory()[dst] = 0x55;
            cpu.setY(y);
            program.run();
            assertEquals(expected, readWord(cpu, dst + y), "Y=" + y);
            assertEquals(dst, readWord(cpu, Z1));
            assertEquals(src, readWord(cpu, Z2));
            if (y != 0) assertEquals(0x55, cpu.getMemory()[dst]);
        }
    }

    @ParameterizedTest
    @CsvSource({"qbuc1,vbum2,vbuxx", "qbuz1,vbum2,vbuxx",
            "qbuc1,vbuxx,vbum2", "qbuz1,vbuxx,vbum2",
            "qbuc1,vbuxx,vbuyy", "qbuz1,vbuxx,vbuyy"})
    void orThroughPointerUsesBothIndices(String pointer, String dstIndex, String srcIndex) throws IOException {
        String lhs = "(_deref_" + pointer + ")_derefidx_" + dstIndex;
        int c1 = 0x2000;
        int table = pointer.equals("qbuc1") ? c1 : 0x3300;
        int dst = 0x40f0;
        Program program = assemble(lhs + "=" + lhs + "_bor_pbuc1_derefidx_" + srcIndex, c1);
        for (int x : new int[]{13, 255}) {
            InProcess6502Runtime cpu = program.reset();
            int y = 41;
            int m2 = 52;
            int target = dst + (dstIndex.equals("vbuxx") ? x : m2);
            int source = c1 + switch (srcIndex) {
                case "vbuxx" -> x;
                case "vbuyy" -> y;
                case "vbum2" -> m2;
                default -> throw new IllegalArgumentException(srcIndex);
            };
            writeWord(cpu, Z1, 0x3300);
            writeWord(cpu, table, dst);
            cpu.getMemory()[M2] = (byte) m2;
            cpu.getMemory()[target] = 0x43;
            cpu.getMemory()[source] = (byte) 0x95;
            cpu.setX(x);
            cpu.setY(y);
            cpu.setAccumulator(0x28);
            program.run();
            assertEquals(0x43 | 0x95, cpu.getMemory()[target] & 0xff, "X=" + x);
            assertEquals(0x95, cpu.getMemory()[source] & 0xff);
            assertEquals(dst, readWord(cpu, table));
            assertEquals(0x3300, readWord(cpu, Z1));
            assertEquals(m2, cpu.getMemory()[M2]);
        }
    }

    @ParameterizedTest
    @CsvSource({"qbuc1", "qbuz1"})
    void storesThroughIndexedPointerAtConstantOffset(String pointer) throws IOException {
        int c1 = 0x2001;
        int table = pointer.equals("qbuc1") ? c1 : 0x3301;
        int offset = 0x24;
        int dst = 0x40f0;
        Program program = assemble("(" + pointer + "_derefidx_vbuxx)_derefidx_vbuc2=vbuaa", c1, offset);
        for (int x : new int[]{12, 254}) {
            InProcess6502Runtime cpu = program.reset();
            writeWord(cpu, Z1, 0x3301);
            // At X=254 the last pointer straddles the page boundary.
            cpu.getMemory()[table] = 0x66;
            writeWord(cpu, table + x, dst);
            cpu.getMemory()[dst] = 0x77;
            cpu.getMemory()[dst + offset] = 0x55;
            cpu.setX(x);
            cpu.setY(41);
            cpu.setAccumulator(0xa5);
            program.run();
            assertEquals(0xa5, cpu.getMemory()[dst + offset] & 0xff, "X=" + x);
            assertEquals(0x77, cpu.getMemory()[dst]);
            assertEquals(dst, readWord(cpu, table + x));
            assertEquals(0x3301, readWord(cpu, Z1));
        }
    }

    @ParameterizedTest
    @CsvSource({"qwuc1", "qwuz1"})
    void indirectWordStorePreservesIndexWhileLoadingPointer(String pointer) throws IOException {
        Program program = assemble("(_deref_" + pointer + ")_derefidx_vbuyy=vwuc2", 0x2000);
        for (int y = 0; y <= 0xfe; y += 2) {
            InProcess6502Runtime cpu = program.reset();
            writeWord(cpu, Z1, 0x2000);
            writeWord(cpu, 0x2000, 0x3456);
            cpu.setY(y);
            program.run();
            assertEquals(C2, readWord(cpu, 0x3456 + y), "Y=" + y);
            assertEquals(0x3456, readWord(cpu, 0x2000));
        }
    }

    @ParameterizedTest
    @CsvSource({"vbuc1,0", "vbuc1,5", "vbuxx,0", "vbuxx,5"})
    void indirectMemcpyWritesExactlyCountBytes(String countOperand, int count) throws IOException {
        Program program = assemble("_deref_pvoz1=_deref_pvoz2_memcpy_" + countOperand, count);
        InProcess6502Runtime cpu = program.reset();
        int src = 0x20fe;
        int dst = 0x40fe;
        writeWord(cpu, Z1, dst);
        writeWord(cpu, Z2, src);
        for (int i = 0; i < 256; i++) {
            cpu.getMemory()[src + i] = (byte) (i + 1);
            cpu.getMemory()[dst + i] = 0x55;
        }
        cpu.setX(countOperand.equals("vbuxx") ? count : 3);
        cpu.setY(0x28);
        program.run();
        for (int i = 0; i < 256; i++)
            assertEquals(i < count ? i + 1 : 0x55, cpu.getMemory()[dst + i] & 0xff, "offset=" + i);
    }

    @ParameterizedTest
    @CsvSource({"pbuc1,vbuxx", "pbuc1,vbuyy", "pbuz1,vbuyy"})
    void storeAddressesTheBoundPointerWithoutReadingAnExtraWord(String pointer, String index) throws IOException {
        int base = 0x40f0;
        Program program = assemble(pointer + "_derefidx_" + index + "=vbuaa", base);
        for (int offset : new int[]{0, 0x10, 0xff}) {
            InProcess6502Runtime cpu = program.reset();
            writeWord(cpu, Z1, base);
            writeWord(cpu, base, 0x5120);
            cpu.getMemory()[0x5120 + offset] = 0x42;
            cpu.setX(index.equals("vbuxx") ? offset : 17);
            cpu.setY(index.equals("vbuyy") ? offset : 19);
            cpu.setAccumulator(0xa6);
            program.run();
            assertEquals(0xa6, cpu.getMemory()[base + offset] & 0xff);
            assertEquals(0x42, cpu.getMemory()[0x5120 + offset]);
            assertEquals(base, readWord(cpu, Z1));
        }
    }

    private static int readWord(InProcess6502Runtime cpu, int address) {
        return (cpu.getMemory()[address] & 0xff) | ((cpu.getMemory()[address + 1] & 0xff) << 8);
    }

    private static void writeWord(InProcess6502Runtime cpu, int address, int value) {
        cpu.getMemory()[address] = (byte) value;
        cpu.getMemory()[address + 1] = (byte) (value >>> 8);
    }

    private Program assemble(String signature) throws IOException {
        return assemble(signature, C1);
    }

    private Program assemble(String signature, int c1) throws IOException {
        return assemble(signature, c1, C2);
    }

    private Program assemble(String signature, int c1, int c2) throws IOException {
        AsmFragmentTemplate template = AsmFragmentTableGenerator.generate(
                AsmFragmentSignature.parse(signature), TargetCpu.MOS6502);
        assertNotNull(template, signature);
        String body = template.getBody()
                .replace("{m1}", Integer.toString(M1))
                .replace("{m2}", Integer.toString(M2))
                .replace("{c1}", Integer.toString(c1))
                .replace("{c2}", Integer.toString(c2))
                .replace("{z1}", Integer.toString(Z1))
                .replace("{z2}", Integer.toString(Z2))
                .replace("{la1}", "branchTaken");
        // Record fallthrough and taken paths in X, leaving the shift result in A intact.
        String source = "*=$1000\n" + body + "\nldx #0\nbrk\nbranchTaken:\nldx #1\nbrk\n";
        // KickAssembler may keep file handles open past the test on Windows.
        // Keep each assembly under the build directory for inspection and Maven clean.
        String caseName = c1 == C1 ? signature : signature + "_" + c1;
        Path directory = Files.createDirectories(Path.of("target", "generated-mos6502", caseName)).toAbsolutePath();
        Path asm = Files.writeString(directory.resolve("fragment.asm"), source);
        Path prg = directory.resolve("fragment.prg");
        assertEquals(0, KickAssembler65CE02.main2(new String[]{asm.toString(), "-o", prg.toString()}),
                signature + "\n" + source);
        InProcess6502Runtime cpu = new InProcess6502Runtime();
        int start = PrgLoader.loadToMemory(Files.readAllBytes(prg), cpu.getMemory()).startAddress();
        return new Program(cpu, start, signature);
    }

    private record Program(InProcess6502Runtime cpu, int start, String signature) {
        InProcess6502Runtime reset() {
            cpu.resetTo(start);
            return cpu;
        }

        void run() {
            InProcess6502Runtime.ExecutionResult result = cpu.runUntilStop(100);
            assertEquals(InProcess6502Runtime.StopReason.BRK, result.stopReason(),
                    signature + " " + result.detail());
        }

        void checkBranch(boolean expected, String inputs) {
            run();
            assertEquals(expected ? 1 : 0, cpu.getX(), signature + " " + inputs);
        }
    }
}
