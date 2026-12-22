package dk.camelot64.kickc.fragment.synthesis;

/** Expected fragment values computed directly from the operands, independent of generator goals and CPU flags. */
final class SignatureArithmetic {
    private SignatureArithmetic() {}

    static long binary(String operator, long left, long right, int width, boolean signed) {
        return binary(operator, left, right, width, signed, signed);
    }

    /** Extend each source before operating. In particular a byte shifted into a word can set bit 8. */
    static long binary(String operator, long left, long right, int leftWidth, boolean leftSigned,
                       int rightWidth, boolean rightSigned, int destinationWidth) {
        int width = Math.max(destinationWidth, Math.max(leftWidth, rightWidth));
        long a = interpret(left, mask(leftWidth), leftSigned);
        long b = interpret(right, mask(rightWidth), rightSigned);
        return binary(operator, a, b, width, leftSigned, rightSigned);
    }

    /** Width is measured in bytes. Mixed ordered comparisons interpret each operand in its own type. */
    static long binary(String operator, long left, long right, int width, boolean leftSigned, boolean rightSigned) {
        long mask = mask(width);
        long a = interpret(left, mask, leftSigned);
        long b = interpret(right, mask, rightSigned);
        int bits = Byte.SIZE * width;
        return switch (operator) {
            case "_plus_" -> a + b;
            case "_minus_" -> a - b;
            case "_mul_" -> a * b;
            case "_div_" -> a / b;
            case "_mod_" -> a % b;
            case "_band_" -> a & b;
            case "_bor_" -> a | b;
            case "_bxor_" -> a ^ b;
            case "_and_" -> a != 0 && b != 0 ? 1 : 0;
            case "_or_" -> a != 0 || b != 0 ? 1 : 0;
            // Shift counts are raw, including counts at or above the operand width.
            case "_rol_" -> right >= bits ? 0 : a << right;
            case "_ror_" -> a >> Math.min(right, bits);
            case "_word_" -> ((a & 0xffL) << 8) | (b & 0xffL);
            case "_dword_" -> ((a & 0xffffL) << 16) | (b & 0xffffL);
            case "_setbyte0_" -> replace(a, b, 0, 0xffL);
            case "_setbyte1_" -> replace(a, b, 8, 0xffL);
            case "_setbyte2_" -> replace(a, b, 16, 0xffL);
            case "_setbyte3_" -> replace(a, b, 24, 0xffL);
            case "_setword0_" -> replace(a, b, 0, 0xffffL);
            case "_setword1_" -> replace(a, b, 16, 0xffffL);
            case "_eq_" -> (left & mask) == (right & mask) ? 1 : 0;
            case "_neq_" -> (left & mask) != (right & mask) ? 1 : 0;
            case "_lt_" -> a < b ? 1 : 0;
            case "_le_" -> a <= b ? 1 : 0;
            case "_gt_" -> a > b ? 1 : 0;
            case "_ge_" -> a >= b ? 1 : 0;
            default -> throw new IllegalArgumentException("Unsupported binary operator " + operator);
        };
    }

    private static long replace(long value, long part, int shift, long mask) {
        return (value & ~(mask << shift)) | ((part & mask) << shift);
    }

    static long unary(String operator, long operand, int sourceWidth, boolean sourceSigned) {
        // Widening preserves the source's numeric value even when the target has the opposite signedness.
        long value = interpret(operand, mask(sourceWidth), sourceSigned);
        return switch (operator) {
            case "_inc_" -> value + 1;
            case "_dec_" -> value - 1;
            case "_neg_" -> -value;
            case "_pos_" -> value;
            case "_bnot_" -> ~value;
            case "_not_" -> value == 0 ? 1 : 0;
            case "_bool_" -> value != 0 ? 1 : 0;
            case "_byte_", "_sbyte_" -> value & 0xffL;
            case "_word_", "_sword_", "_ptr_" -> value & 0xffffL;
            case "_dword_", "_sdword_" -> value & 0xffff_ffffL;
            case "_byte0_" -> operand & 0xffL;
            case "_byte1_" -> (operand >>> 8) & 0xffL;
            case "_byte2_" -> (operand >>> 16) & 0xffL;
            case "_byte3_" -> (operand >>> 24) & 0xffL;
            case "_word0_" -> value & 0xffffL;
            case "_word1_" -> (value >>> 16) & 0xffffL;
            default -> throw new IllegalArgumentException("Unsupported unary operator " + operator);
        };
    }

    private static long mask(int width) {
        if (width < 1 || width > 4) throw new IllegalArgumentException("Invalid byte width " + width);
        return (1L << (Byte.SIZE * width)) - 1;
    }

    private static long interpret(long raw, long mask, boolean signed) {
        long bits = raw & mask;
        return signed && bits > (mask >>> 1) ? bits - (mask + 1) : bits;
    }
}
