package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.asm.AsmFormat;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAddresses.IndexRange;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.regex.Pattern;

import static dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr.*;

/** Concrete operands and an independent evaluation of a parsed MOS6502 fragment. */
final class SignatureInputs {
    private static final Pattern VARIABLE = Pattern.compile("[vpq][a-z]{2}[czm][1-6]");
    private static final long[] VALUES = {0, 1, 0x7f, 0x80, 0xff, 0xffff, 0x7fff, 0x8000, 0x100,
            0xfffe, 0x10000, 0x7fffffff, 0x80000000L, 0xffffffffL, 0x89abcdefL, 0x10203040};
    private static final int[] LENGTHS = {0, 1, 254, 255, 256, 257, 511, 512, 513};
    private static final int[] BYTE_LENGTHS = {0, 1, 2, 127, 128, 254, 255};
    private static final int[] INDEXED_BYTE_LENGTHS = {1, 2, 3, 127, 128, 254, 255};
    private static final int[] COUNTS = {0, 1, 2, 7, 8, 9, 15, 16, 17, 23, 24, 31, 32, 33, 127, 255};
    private static final byte[] INITIAL = new byte[65536];
    static { new Random(6502).nextBytes(INITIAL); }

    final byte[] before = INITIAL.clone();
    private final long[] constants = new long[7];
    private final long[] literals = new long[7];
    private final Map<Integer, Integer> nestedPointers = new HashMap<>();
    int a, x, y;
    final int status;
    final String signature;
    final int profile, sample;
    byte[] expected;
    String result;
    long value;

    static int profiles(String signature) {
        if (signature.contains("_memcpy_vw") || signature.contains("_memset_vw")) return LENGTHS.length;
        return signature.matches(".*v..c[1-6].*") || signature.contains("_then_") ? 7 : 1;
    }

    SignatureInputs(String signature, int profile, int sample) {
        this(AsmFragmentSignature.parse(signature), profile, sample, 0, null);
    }

    SignatureInputs(AsmFragmentSignature parsed, int profile, int sample, int carry, Map<String, IndexRange> offsets) {
        this.signature = parsed.getName();
        if (offsets == null) offsets = FragmentIndexRanges.scaledOffsets(parsed);
        this.profile = profile;
        this.sample = sample;
        status = carry | ((sample & 2) != 0 ? 0xc2 : 0);
        int count = sample < 32 ? -1 : COUNTS[(sample - 32) % COUNTS.length];
        boolean block = signature.contains("_memcpy_") || signature.contains("_memset_");
        boolean indexedBlock = block && signature.contains("_derefidx_");
        boolean counted = count >= 0 && (block || signature.contains("_rol_") || signature.contains("_ror_"));
        a = (counted && signature.endsWith("_vbuaa") ? count : (int) number(sample)) & indexMask(offsets, "aval");
        x = (counted && signature.endsWith("_vbuxx") ? count : (int) number(sample + 3)) & indexMask(offsets, "xval");
        y = (counted && signature.endsWith("_vbuyy") ? count : (int) number(sample + 7)) & indexMask(offsets, "yval");
        var variables = VARIABLE.matcher(signature);
        boolean[] pointers = new boolean[3 * 6 + 1];
        while (variables.find()) {
            String name = variables.group();
            String slot = name.substring(3);
            int n = slot.charAt(1) - '0';
            int size = width(name);
            long raw = number(sample + (n - 1) * (sample % 3 == 0 ? 0 : 5));
            // The first samples include equal operands. Also decouple memory from A and
            // rotate boundary values through adjacent slots to exercise both orderings.
            if (sample >= 32) raw = VALUES[(sample - 32 + 3 * n) % VALUES.length];
            if (counted && signature.endsWith("_" + name)) raw = count;
            if (slot.startsWith("c")) {
                raw = switch (profile) {
                    case 0 -> 0;
                    case 1 -> n;
                    case 2 -> 0x7fffffffL;
                    case 3 -> 1L << (8 * size - 1);
                    case 4 -> 0xffffffffL;
                    case 5 -> 0x92813655L + n;
                    default -> 0x100 - n;
                };
            }
            if (block && signature.endsWith("_" + name)) {
                if (size == 2) raw = LENGTHS[profile];
                // A symbolic byte size of an indexed object is positive. Literal and runtime zero remain valid.
                else if (slot.startsWith("c")) raw = indexedBlock ? INDEXED_BYTE_LENGTHS[profile] : BYTE_LENGTHS[profile];
            }
            int id = "czm".indexOf(slot.charAt(0)) * 6 + n;
            if (name.charAt(0) != 'v' && signature.contains("deref")) {
                raw = 0x60f0 + id * 0x400;
                if (!slot.startsWith("c") && sample >= 32) raw += 15; // page-crossing word at $xxff
                pointers[id] = true;
            } else if (pointers[id]) continue; // An aliased numeric view must preserve the address.
            if (size == 1) raw &= indexMask(offsets, slot);
            if (slot.startsWith("c")) {
                constants[n] = raw & mask(size);
                // The assembler sees -1 for a signed byte of $ff. This affects #> and arithmetic.
                literals[n] = SignatureArithmetic.unary("_pos_", constants[n], size, signed(name.substring(0, 3)));
            } else put(before, address(slot), raw, size);
        }
        if (indexedBlock && parsed instanceof AsmFragmentSignature.Assignment assign) {
            var source = unwrapPar(assign.getRValue());
            if (source instanceof Memcpy copy) {
                boundBlockIndex(assign.getLValue(), copy.getSize());
                boundBlockIndex(copy.getSource(), copy.getSize());
            } else if (source instanceof Memset fill) boundBlockIndex(assign.getLValue(), fill.getSize());
        }
        // Vary both first- and second-level pointer targets, including words straddling a page.
        byte variation = (byte) number(sample);
        for (int i = 0x6000; i < 0xd000; i++) before[i] ^= variation;
    }

    /** A byte-sized indexed transfer may end at offset $ff even when the base is unaligned.
     * Word-sized counts use a separate loop that can span multiple pages. */
    private void boundBlockIndex(AsmFragmentSignatureExpr access, AsmFragmentSignatureExpr size) {
        if (!(unwrapPar(access) instanceof DerefIdx indexed)) return;
        var index = unwrapPar(indexed.getIndex());
        size = unwrapPar(size);
        if (size instanceof Variable v && width(v.getName()) != 1) return;
        int length = (int) eval(size), offset = (int) eval(index);
        if (length > 255 || offset + length <= 256) return;
        if (index instanceof Variable && index.getName().equals(size.getName())) {
            setByte(index, 128); // A single binding supplies both offset and length.
        } else if (index instanceof AsmFragmentSignatureExpr.Number || fixed(index) && !fixed(size)) {
            // A fixed index must have the same encoded value for every runtime count.
            setByte(size, 256 - offset);
        } else setByte(index, 256 - length);
    }

    private static boolean fixed(AsmFragmentSignatureExpr operand) {
        return operand instanceof AsmFragmentSignatureExpr.Number ||
                operand instanceof Variable v && v.getName().charAt(3) == 'c';
    }

    private void setByte(AsmFragmentSignatureExpr operand, int value) {
        if (!(operand instanceof Variable v)) throw new IllegalArgumentException("Invalid indexed transfer " + signature);
        String key = v.getName().substring(3);
        switch (key) {
            case "aa" -> a = value;
            case "xx" -> x = value;
            case "yy" -> y = value;
            default -> {
                if (key.startsWith("c")) {
                    int slot = key.charAt(1) - '0';
                    constants[slot] = literals[slot] = value;
                } else before[address(key)] = (byte) value;
            }
        }
    }

    // For scaled byte offsets the largest valid index is also the alignment mask
    // ($fe for a word or pointer, $fc for a dword). Base addresses need no alignment.
    private static int indexMask(Map<String, IndexRange> offsets, String slot) {
        var range = offsets.get(slot);
        return range == null ? 255 : range.max();
    }

    private static long number(int i) {
        if (i < VALUES.length) return VALUES[i];
        return new Random(1234567L * i).nextInt() & 0xffffffffL;
    }

    /** A relocated absolute pointer has the same value in the assembled code and the oracle. */
    void bindPointer(int slot, int pointer) {
        constants[slot] = literals[slot] = pointer & 0xffff;
    }

    String bind(String asm) {
        for (int n = 1; n <= 6; n++)
            asm = asm.replace("{m" + n + "}", Integer.toString(address("m" + n)))
                    .replace("{z" + n + "}", Integer.toString(address("z" + n)))
                    .replace("{c" + n + "}", AsmFormat.getAsmNumber(literals[n]));
        return asm.replace("{la1}", "branchTaken");
    }

    static int address(String key) {
        return (key.charAt(0) == 'z' ? 0x20 : 0x600) + (key.charAt(1) - '0') * 8;
    }

    private static int width(String name) {
        if (name.charAt(0) != 'v') return 2;
        return switch (name.charAt(1)) {
            case 'w', 's' -> 2;
            case 't' -> 3;
            case 'd' -> 4;
            default -> 1;
        };
    }

    private static long mask(int size) { return (1L << (size * 8)) - 1; }

    private static void put(byte[] ram, int start, long value, int width) {
        for (int i = 0; i < width; i++) ram[start + i] = (byte) (value >>> (8 * i));
    }

    private long read(int start, int size) {
        long v = 0;
        for (int i = 0; i < size; i++) v |= (before[start + i] & 255L) << (8 * i);
        return v;
    }

    static boolean isWord(AsmFragmentSignatureExpr expr) {
        String type = type(expr);
        return type.startsWith("vw") || type.startsWith("p") || type.startsWith("q");
    }

    private static String type(AsmFragmentSignatureExpr expr) {
        expr = unwrapPar(expr);
        if (expr instanceof Variable v) return v.getName().substring(0, 3);
        if (expr instanceof DerefIdx i) return pointee(type(i.getPointer()));
        if (expr instanceof DerefSimple d) return pointee(type(d.getPointer()));
        if (expr instanceof Unary u) return switch (u.getOperator().getAsmOperator()) {
            case "_sbyte_" -> "vbs";
            case "_word_", "_word0_", "_word1_" -> "vwu";
            case "_sword_" -> "vws";
            case "_dword_" -> "vdu";
            case "_sdword_" -> "vds";
            case "_ptr_" -> "pvo";
            case "_neg_", "_inc_", "_dec_", "_pos_", "_bnot_" -> type(u.getOperand());
            default -> "vbu";
        };
        return "vbu";
    }

    private static String pointee(String type) { return (type.startsWith("q") ? "p" : "v") + type.substring(1); }
    private static boolean signed(String type) { return type.startsWith("v") && type.endsWith("s"); }

    int location(AsmFragmentSignatureExpr expr) {
        expr = unwrapPar(expr);
        if (expr instanceof Variable v) return address(v.getName().substring(3));
        AsmFragmentSignatureExpr ptr = expr instanceof DerefIdx i ? i.getPointer() : ((DerefSimple) expr).getPointer();
        int index = expr instanceof DerefIdx i ? (int) eval(i.getIndex()) : 0;
        return (int) (eval(ptr) + index) & 0xffff;
    }

    /** Set up the entire pointer graph before sampling either operand, including aliases. */
    private void prepare(AsmFragmentSignatureExpr expr) {
        expr = unwrapPar(expr);
        if (expr instanceof Binary b) {
            prepare(b.getLeft());
            prepare(b.getRight());
        } else if (expr instanceof Unary u) {
            prepare(u.getOperand());
        } else if (expr instanceof Makelong4 m) {
            prepare(m.getByte0());
            prepare(m.getByte1());
            prepare(m.getByte2());
            prepare(m.getByte3());
        } else if (expr instanceof Memcpy m) {
            prepare(m.getSource());
        } else if (expr instanceof DerefSimple || expr instanceof DerefIdx) {
            if (expr instanceof DerefIdx i) prepare(i.getIndex());
            var ptr = unwrapPar(expr instanceof DerefIdx i ? i.getPointer() : ((DerefSimple) expr).getPointer());
            if (ptr instanceof Variable) return;
            prepare(ptr);
            int table = location(ptr);
            int base = nestedPointers.computeIfAbsent(table, k -> 0xc0ff + 0x200 * nestedPointers.size());
            put(before, table, base, 2);
        }
    }

    /** Random wide reads almost never match each other or zero. Deliberately include equality. */
    private void comparisonInputs(AsmFragmentSignatureExpr expr) {
        if (unwrapPar(expr) instanceof Unary unary
                && (unary.getOperator().getAsmOperator().equals("_bool_")
                || unary.getOperator().getAsmOperator().equals("_not_")))
            expr = unary.getOperand();
        if (!(unwrapPar(expr) instanceof Binary b)) {
            if (sample < VALUES.length) seedRead(unwrapPar(expr), VALUES[sample]);
            return;
        }
        var left = unwrapPar(b.getLeft());
        var right = unwrapPar(b.getRight());
        if (sample < VALUES.length) {
            seedRead(left, VALUES[sample]);
            seedRead(right, VALUES[(sample + 3) % VALUES.length]);
        } else if (sample >= 32) {
            // Copy into the wider location so a forced match survives promotion.
            if (indirect(left) && (!indirect(right) || width(type(left)) >= width(type(right))))
                seedRead(left, promoted(right));
            else if (indirect(right)) seedRead(right, promoted(left));
        }
    }

    private static boolean indirect(AsmFragmentSignatureExpr expr) {
        return expr instanceof DerefSimple || expr instanceof DerefIdx;
    }

    private void seedRead(AsmFragmentSignatureExpr expr, long bits) {
        if (indirect(expr)) put(before, location(expr), bits, width(type(expr)));
    }

    private long promoted(AsmFragmentSignatureExpr expr) {
        String source = type(expr);
        return SignatureArithmetic.unary("_pos_", eval(expr), width(source), signed(source));
    }

    private long eval(AsmFragmentSignatureExpr expr) {
        return eval(expr, 1);
    }

    private long eval(AsmFragmentSignatureExpr expr, int destinationWidth) {
        expr = unwrapPar(expr);
        if (expr instanceof AsmFragmentSignatureExpr.Number n) return n.getNumber().getInteger().longValue();
        if (expr instanceof Variable v) {
            String key = v.getName().substring(3);
            return switch (key) {
                case "aa" -> a;
                case "xx" -> x;
                case "yy" -> y;
                default -> key.startsWith("c") ? constants[key.charAt(1) - '0'] : read(address(key), width(v.getName()));
            };
        }
        if (expr instanceof DerefSimple || expr instanceof DerefIdx) return read(location(expr), width(type(expr)));
        if (expr instanceof Binary b) {
            var lhs = unwrapPar(b.getLeft());
            var rhs = unwrapPar(b.getRight());
            String l = type(lhs), r = type(rhs);
            long u = eval(lhs), v = eval(rhs);
            String op = b.getOperator().getAsmOperator();
            if (lhs instanceof AsmFragmentSignatureExpr.Number) l = r;
            if (rhs instanceof AsmFragmentSignatureExpr.Number && !op.equals("_rol_") && !op.equals("_ror_")) r = l;
            return SignatureArithmetic.binary(op, u, v, width(l), signed(l), width(r), signed(r), destinationWidth);
        }
        if (expr instanceof Unary u) {
            String source = type(u.getOperand());
            return SignatureArithmetic.unary(u.getOperator().getAsmOperator(), eval(u.getOperand()), width(source), signed(source));
        }
        if (expr instanceof Makelong4 m)
            return eval(m.getByte0()) | eval(m.getByte1()) << 8 | eval(m.getByte2()) << 16 | eval(m.getByte3()) << 24;
        throw new IllegalArgumentException(expr.getName());
    }

    void evaluate(AsmFragmentSignature parsed) {
        if (parsed instanceof AsmFragmentSignature.ConditionalJump jump) {
            result = "branch";
            prepare(jump.getCondition());
            comparisonInputs(jump.getCondition());
            value = eval(jump.getCondition()) == 0 ? 0 : 1;
            expected = before.clone();
            return;
        }
        var assign = (AsmFragmentSignature.Assignment) parsed;
        var dst = unwrapPar(assign.getLValue());
        var src = unwrapPar(assign.getRValue());
        prepare(dst);
        prepare(src);
        if (type(dst).equals("vbo")) comparisonInputs(src);
        if (src instanceof Memset fill) {
            int to = location(dst), length = (int) eval(fill.getSize());
            expected = before.clone();
            Arrays.fill(expected, to, to + length, (byte) 0);
            return;
        }
        if (src instanceof Memcpy copy) {
            int from = location(copy.getSource()), to = location(dst), length = (int) eval(copy.getSize());
            expected = before.clone();
            System.arraycopy(before, from, expected, to, length);
            return;
        }
        int size = width(type(dst));
        value = signed(type(src)) && width(type(src)) < size ? promoted(src) : eval(src, size);
        value &= mask(size);
        if (dst instanceof Variable v && v.getName().matches(".*(aa|xx|yy)")) {
            result = v.getName().substring(3);
            expected = before.clone();
        } else {
            int to = location(dst);
            expected = before.clone();
            put(expected, to, value, size);
        }
    }

    String check(byte[] ram) {
        // Exclude the reserved scratch bytes, hardware stack and assembled code.
        for (int[] range : new int[][]{{0, 0xfc}, {0x200, 0x1000}, {0x6000, 65536}}) {
            int offset = Arrays.mismatch(expected, range[0], range[1], ram, range[0], range[1]);
            if (offset >= 0) {
                int pos = range[0] + offset;
                return String.format("memory $%04x expected $%02x got $%02x", pos, expected[pos], ram[pos]);
            }
        }
        return null;
    }

    String describe() {
        return String.format("profile=%d sample=%d A=$%02x X=$%02x Y=$%02x P=$%02x c1=$%x c2=$%x c3=$%x m1=$%x m2=$%x z1=$%x",
                profile, sample, a, x, y, status, constants[1], constants[2], constants[3],
                read(address("m1"), 4), read(address("m2"), 4), read(address("z1"), 4));
    }
}
