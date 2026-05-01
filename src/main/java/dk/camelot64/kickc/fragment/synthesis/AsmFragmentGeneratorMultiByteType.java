package dk.camelot64.kickc.fragment.synthesis;

/**
 * Enum modelling multi-byte integer types for the fragment generator.
 * Each entry maps a 2-letter binding prefix to byte width and signedness.
 * <p>
 * See [FRAG-MULTIBYTE-TABLES] Table A in fragment.md.
 */
public enum AsmFragmentGeneratorMultiByteType {

    /** Unsigned word (2 bytes). Binding prefix: wu */
    WORD_U("wu", 2, false),

    /** Signed word (2 bytes). Binding prefix: ws */
    WORD_S("ws", 2, true),

    /** Unsigned tword (3 bytes). Binding prefix: tu */
    TWORD_U("tu", 3, false),

    /** Signed tword (3 bytes). Binding prefix: ts */
    TWORD_S("ts", 3, true),

    /** Unsigned dword (4 bytes). Binding prefix: du */
    DWORD_U("du", 4, false),

    /** Signed dword (4 bytes). Binding prefix: ds */
    DWORD_S("ds", 4, true);

    /** The 2-letter type prefix as it appears in fragment signatures (e.g. "wu", "ts", "du"). */
    private final String typePrefix;

    /** The number of bytes for this type (2, 3, or 4). */
    private final int byteWidth;

    /** Whether this is a signed type. */
    private final boolean signed;

    AsmFragmentGeneratorMultiByteType(String typePrefix, int byteWidth, boolean signed) {
        this.typePrefix = typePrefix;
        this.byteWidth = byteWidth;
        this.signed = signed;
    }

    public String getTypePrefix() { return typePrefix; }
    public int getByteWidth() { return byteWidth; }
    public boolean isSigned() { return signed; }

    /**
     * Look up a multi-byte type from a variable name like "vwum1", "vtuz2", "vdsm1".
     * <p>
     * The variable name is expected to start with "v" followed by the 2-letter type prefix.
     *
     * @param varName The variable name from the fragment signature
     * @return The matching multi-byte type, or null if the name doesn't match any known type
     */
    public static AsmFragmentGeneratorMultiByteType fromVarName(String varName) {
        if (varName == null || varName.length() < 3) return null;
        if (varName.charAt(0) != 'v') return null;
        // Extract the 2-letter type prefix (positions 1-2)
        String prefix = varName.substring(1, 3);
        for (AsmFragmentGeneratorMultiByteType type : values()) {
            if (type.typePrefix.equals(prefix)) {
                return type;
            }
        }
        return null;
    }

    /**
     * Check if a variable name represents a multi-byte type (word, tword, or dword).
     *
     * @param varName The variable name from the fragment signature
     * @return true if the name starts with a recognized multi-byte prefix
     */
    public static boolean isMultiByteVar(String varName) {
        return fromVarName(varName) != null;
    }

    /**
     * Get the byte width for any multi-byte LHS name, including pointer and quad-pointer types.
     * <p>
     * All pointer types ({@code p}/{@code q} prefix with a valid location suffix
     * {@code m/z/c + digit}) are 2-byte values on the 6502 (16-bit address bus).
     * This covers void-pointers ({@code pvo}, {@code qvo}), word pointers ({@code pwu},
     * {@code pws}), dword pointers ({@code pdu}, {@code pds}), and any other KickC pointer
     * type that does not have an explicit entry in this enum.
     *
     * @param varName The variable name from the fragment signature
     * @return The byte width, or {@code null} if not a recognised multi-byte name
     */
    public static Integer getByteWidthForAnyName(String varName) {
        if (varName == null || varName.length() < 2) return null;
        // Value types (v prefix) — use the enum
        AsmFragmentGeneratorMultiByteType t = fromVarName(varName);
        if (t != null) return t.getByteWidth();
        // Pointer / quad-pointer types (p/q prefix) are always 2-byte on 6502
        char first = varName.charAt(0);
        if (first == 'p' || first == 'q') {
            AsmFragmentGeneratorLocation loc = AsmFragmentGeneratorLocation.fromSignatureVar(varName);
            if (loc == AsmFragmentGeneratorLocation.MEMORY
                    || loc == AsmFragmentGeneratorLocation.ZEROPAGE
                    || loc == AsmFragmentGeneratorLocation.CONSTANT) {
                return 2;
            }
        }
        return null;
    }

    /**
     * Returns {@code true} if the name represents any multi-byte type,
     * including pointer types ({@code p}/{@code q} prefix).
     *
     * @param varName The variable name from the fragment signature
     * @return true if the name represents a multi-byte value or pointer
     */
    public static boolean isAnyMultiByteVar(String varName) {
        return getByteWidthForAnyName(varName) != null;
    }

    /**
     * Get the unsigned equivalent of this type.
     * For unsigned types, returns itself. For signed types, returns the matching unsigned type.
     *
     * @return The unsigned equivalent type
     */
    public AsmFragmentGeneratorMultiByteType toUnsigned() {
        switch (this) {
            case WORD_S: return WORD_U;
            case TWORD_S: return TWORD_U;
            case DWORD_S: return DWORD_U;
            default: return this;
        }
    }
}

