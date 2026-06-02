package dk.camelot64.kickc.fragment.synthesis;

/**
 * Enum modelling operand storage locations for the MOS 6502 CPU.
 * Each location knows how to load its value into A and store from A.
 * <p>
 * See [FRAG-TABLE-DESIGN] Table 1: Operand Access and Table 6: Register Transfer.
 */
public enum AsmFragmentGeneratorLocation {

    // --- Registers ---

    /** The A (accumulator) register. */
    REG_A(null, null),

    /** The X index register. */
    REG_X("txa", "tax"),

    /** The Y index register. */
    REG_Y("tya", "tay"),

    /** The Z index/extended register (65CE02 / 45GS02). */
    REG_Z("tza", "taz"),

    // --- Memory ---

    /** Zero-page variable (1-byte address). Signature suffix: z1–z6. */
    ZEROPAGE("lda {v}", "sta {v}"),

    /** Main-memory variable (2-byte address). Signature suffix: m1–m6. */
    MEMORY("lda {v}", "sta {v}"),

    // --- Constants ---

    /** Compile-time constant (immediate). Signature suffix: c1–c6. */
    CONSTANT("lda #{v}", null),

    // --- Indexed / Indirect ---

    /** Indexed access via constant base + X. Pattern: pbuc1_derefidx_vbuxx. */
    IDX_CONST_X("lda {v},x", "sta {v},x"),

    /** Indexed access via constant base + Y. Pattern: pbuc1_derefidx_vbuyy. */
    IDX_CONST_Y("lda {v},y", "sta {v},y"),

    /** Indexed access via ZP pointer + X (X copied to Y via $ff, then (zp),y). Pattern: pbuz1_derefidx_vbuxx. */
    IDX_ZP_X("stx $ff\nldy $ff\nlda ({v}),y", "stx $ff\nldy $ff\nsta ({v}),y"),

    /** Indexed access via ZP pointer + Y. Pattern: pbuz1_derefidx_vbuyy. */
    IDX_ZP_Y("lda ({v}),y", "sta ({v}),y"),

    /** Indexed access via ZP pointer + Z. Pattern: pbuz1_derefidx_vbuzz. */
    IDX_ZP_Z("lda ({v}),z", "sta ({v}),z"),

    /** Dereference ZP pointer (indirect with Y=0). Pattern: _deref_pbuz1. */
    DEREF_ZP("ldy #0\nlda ({v}),y", "ldy #0\nsta ({v}),y"),

    /** Dereference main-memory pointer (copy to ZP temp then indirect). Pattern: _deref_pbum1. */
    DEREF_MEM(
            "ldy {v}\nsty $fe\nldy {v}+1\nsty $ff\nldy #0\nlda ($fe),y",
            "ldy {v}\nsty $fe\nldy {v}+1\nsty $ff\nldy #0\nsta ($fe),y"),

    /** Dereference main-memory pointer indexed by current Y. Pattern: pbum1_derefidx_vbuyy.
     *  The pointer (2-byte address) is stored at {v}/{v}+1 in absolute memory;
     *  it is copied to ZP $fe/$ff and dereferenced with the current Y value.
     *  Note: the indexed/indirect dereference micro-op path ({@code buildStoreFromAOps}) is the primary
     *  code path; this legacy enum string is retained for compare/predicate callers.
     *  TODO(Phase 20): retire these enum strings once all callers use micro-ops. */
    DEREF_MEM_Y(
            "lda {v}\nsta $fe\nlda {v}+1\nsta $ff\nlda ($fe),y",
            // Correct store-from-A sequence: Y holds the live index and A holds the live
            // value; Y is saved to $fd, used as the carrier to copy {v}/{v}+1 into $fe/$ff,
            // restored, then sta ($fe),y writes the value without clobbering A.
            "sty $fd\nldy {v}\nsty $fe\nldy {v}+1\nsty $ff\nldy $fd\nsta ($fe),y");

    // --- Fields ---

    /** Instruction(s) to load this location's value into the A register. Null for REG_A (no-op). */
    private final String loadToA;

    /** Instruction(s) to store the A register's value into this location. Null for REG_A / CONSTANT. */
    private final String storeFromA;

    AsmFragmentGeneratorLocation(String loadToA, String storeFromA) {
        this.loadToA = loadToA;
        this.storeFromA = storeFromA;
    }

    public String getStoreFromA() { return storeFromA; }

    /**
     * Determine the location from a signature variable name like "vbuaa", "vbuxx", "vbuz1", "vbum1", "vbuc1".
     *
     * @param varName The variable name from the fragment signature
     * @return The location, or null if the name doesn't match any known location
     */
    public static AsmFragmentGeneratorLocation fromSignatureVar(String varName) {
        if (varName == null) return null;
        // Register locations: ends with "aa", "xx", "yy"
        if (varName.endsWith("aa")) return REG_A;
        if (varName.endsWith("xx")) return REG_X;
        if (varName.endsWith("yy")) return REG_Y;
        if (varName.endsWith("zz")) return REG_Z;
        // Memory/ZP/Constant: match suffix pattern z1-z6, m1-m6, c1-c6
        if (varName.length() >= 2) {
            char locChar = varName.charAt(varName.length() - 2);
            char numChar = varName.charAt(varName.length() - 1);
            if (numChar >= '1' && numChar <= '6') {
                switch (locChar) {
                    case 'z': return ZEROPAGE;
                    case 'm': return MEMORY;
                    case 'c': return CONSTANT;
                }
            }
        }
        return null;
    }

    /**
     * Format the loadToA template string with the given binding substituted for {@code {v}}.
     * Returns {@code null} if this location has no load-to-A instruction.
     *
     * @param binding the operand binding slot (e.g. "z1", "m1", "c1")
     * @return the formatted load instruction string, or {@code null}
     */
    public String formatLoadToA(String binding) {
        if (loadToA == null) return null;
        return loadToA.replace("{v}", "{" + binding + "}");
    }

    /**
     * Check if this is a register location (A, X, Y or Z).
     */
    public boolean isRegister() {
        return this == REG_A || this == REG_X || this == REG_Y || this == REG_Z;
    }

}
