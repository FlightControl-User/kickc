package dk.camelot64.kickc.fragment.microop;

/**
 * Addressing-mode descriptor for a micro-op operand.
 * <p>
 * Fragment bindings (e.g., {@code "m1"}, {@code "z1"}, {@code "c1"}) are preserved
 * as strings so that the emitted ASM template still contains KickC binding slots
 * (e.g., <code>{m1}</code>). All formatting to KickC template syntax is done by
 * {@link CpuTargetMos6502#fmtAddr(Addr)}.
 * <p>
 * See [FRAG-MICROOP-IR] for addressing-mode notation.
 */
public sealed interface Addr
        permits Addr.Abs, Addr.AbsOff, Addr.Fixed, Addr.Symbol,
                Addr.Zp, Addr.ZpOff,
                Addr.ImmStr, Addr.ImmInt,
                Addr.AbsIdxX, Addr.AbsIdxY, Addr.StackPageX,
                Addr.AbsIdxXOff, Addr.AbsIdxYOff,
                Addr.ZpIndY, Addr.ZpIndIdx, Addr.ZpInd,
                Addr.ZpScratch, Addr.ZpScratchOff, Addr.ZpScratchIndIdx,
                Addr.Acc {

    // -------------------------------------------------------------------------
    // Subtypes
    // -------------------------------------------------------------------------

    /** Absolute memory address via binding — emits <code>{binding}</code>. */
    record Abs(String binding) implements Addr {}

    /** A machine address supplied by the target ABI. */
    record Fixed(int address) implements Addr {
        public Fixed {
            if (address < 0 || address > 0xffff) throw new IllegalArgumentException("Invalid address " + address);
        }
    }

    /** A target ABI symbol resolved by the assembler. */
    record Symbol(String name) implements Addr {}

    /** Absolute memory address at byte offset — emits <code>{binding}+N</code>. */
    record AbsOff(String binding, int offset) implements Addr {}

    /** Zero-page address via binding — emits <code>{binding}</code>. */
    record Zp(String binding) implements Addr {}

    /** Zero-page address at byte offset — emits <code>{binding}+N</code>. */
    record ZpOff(String binding, int offset) implements Addr {}

    /**
     * Immediate value as a pre-formatted string.
     * Use for values already in KickC immediate syntax:
     * {@code "#0"}, {@code "#$ff"}, {@code "#<{c1}"}, {@code "#>{c1}>>$10"}.
     */
    record ImmStr(String value) implements Addr {}

    /**
     * Immediate integer literal — emits {@code #$NN} (hex, 2 digits, lower-case).
     * Use for simple compile-time constants like {@code 0}, {@code 1}, {@code 127}, {@code 255}.
     */
    record ImmInt(int value) implements Addr {}

    /** Absolute indexed by X — emits <code>{binding},x</code>. */
    record AbsIdxX(String binding) implements Addr {}

    /** Absolute indexed access to the 6502 hardware stack at $0100+X. */
    record StackPageX() implements Addr {}

    /** Absolute indexed by Y — emits <code>{binding},y</code>. */
    record AbsIdxY(String binding) implements Addr {}

    /** Absolute indexed by X with byte offset — emits <code>{binding}+N,x</code> (N&gt;0). */
    record AbsIdxXOff(String binding, int offset) implements Addr {}

    /** Absolute indexed by Y with byte offset — emits <code>{binding}+N,y</code> (N&gt;0). */
    record AbsIdxYOff(String binding, int offset) implements Addr {}

    /** Zero-page indirect post-indexed by Y — emits <code>({binding}),y</code>. */
    record ZpIndY(String binding) implements Addr {}

    /** Zero-page indirect post-indexed by a register — emits <code>({binding}),reg</code>. */
    record ZpIndIdx(String binding, RegisterId reg) implements Addr {}

    /**
     * Zero-page indirect (65C02+) — emits <code>({binding})</code>.
     * No index register; requires WDC 65C02 or later.
     */
    record ZpInd(String binding) implements Addr {}

    // -------------------------------------------------------------------------
    // Scratch ZP slots — dynamically assigned per fragment path (see [FRAG-SCRATCH])
    // -------------------------------------------------------------------------

    /**
     * A scratch ZP slot resolved at lowering time via {@link ScratchLayout}.
     * <p>
     * Carries an abstract {@link ScratchSlot} handle vended during edge generation.
     * The concrete ZP address is NOT known at this point — it is assigned by
     * {@link ScratchLayout} after the A* solver selects the optimal path.
     * <p>
     * {@link CpuTarget#lower} resolves this to the equivalent of a concrete ZP indirect operand
     * with the actual address: {@code layout.addressOf(slot)}.
     */
    record ZpScratch(ScratchSlot slot) implements Addr {}

    /**
     * A scratch ZP slot with a byte offset, resolved at lowering time.
     * <p>
     * Used to address non-zero bytes within a multi-byte scratch region,
     * e.g. the high byte ({@code offset=1}) of a 2-byte pointer slot.
     * {@code offset} must be &gt;= 0 and &lt; {@code slot.byteSize()}.
     */
    record ZpScratchOff(ScratchSlot slot, int offset) implements Addr {}

    /**
     * Scratch ZP slot indirect post-indexed — emits <code>($addr),reg</code>
     * where {@code $addr} is resolved from the slot at lowering time.
     * <p>
     * Used together with {@link ZpScratch} for the {@code (zp),y} deref idiom after
     * a pointer has been copied into the scratch slot.
     */
    record ZpScratchIndIdx(ScratchSlot slot, RegisterId reg) implements Addr {}

    /**
     * Accumulator (implicit operand).
     * Used for shift/rotate and, on 65C02, for {@code inc A} / {@code dec A}.
     * Lowered to the bare mnemonic (no operand) by 6502 targets.
     */
    record Acc() implements Addr {}

    // -------------------------------------------------------------------------
    // Static factory helpers
    // -------------------------------------------------------------------------

    /** Absolute memory binding. */
    static Addr abs(String binding) {
        return new Abs(binding);
    }

    /**
     * Absolute memory binding with offset.
     * Returns {@link Abs} when offset==0, {@link AbsOff} otherwise.
     */
    static Addr absOff(String binding, int offset) {
        return offset == 0 ? new Abs(binding) : new AbsOff(binding, offset);
    }

    /** Zero-page binding. */
    static Addr zp(String binding) {
        return new Zp(binding);
    }

    /**
     * Zero-page binding with offset.
     * Returns {@link Zp} when offset==0, {@link ZpOff} otherwise.
     */
    static Addr zpOff(String binding, int offset) {
        return offset == 0 ? new Zp(binding) : new ZpOff(binding, offset);
    }

    /** Pre-formatted immediate string (e.g. {@code "#<{c1}"}). */
    static Addr imm(String value) {
        return new ImmStr(value);
    }

    /** Integer immediate literal. */
    static Addr imm(int value) {
        return new ImmInt(value);
    }

    /** Accumulator addressing-mode singleton. */
    static Addr acc() {
        return new Acc();
    }
}

