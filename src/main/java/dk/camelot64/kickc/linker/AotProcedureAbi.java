package dk.camelot64.kickc.linker;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * ABI descriptor for a single exported AOT procedure.
 *
 * <p>Records the calling convention, parameter register bindings, and return register binding
 * that the compiler produced for an exported procedure. This is the machine-readable ABI
 * contract stored inside the library {@code .o} file.
 *
 * <p>Binding rules (see [AOT-ABI-DESCRIPTOR-01]):
 * <ul>
 *   <li>{@code register=A/X/Y/Z} — CPU register, no extra fields.</li>
 *   <li>{@code register=ZP} — zero-page variable, {@code zpAddr} holds the numeric
 *       object-relative ZP address subject to linker remap.</li>
 *   <li>{@code register=MEM} — main-memory variable, {@code memRef} holds a symbolic
 *       label resolved by KickAssembler; never numerically remapped.</li>
 * </ul>
 *
 * <p>Both ABI ZP bindings and {@code local.fields[]} use the same numeric object-relative
 * address space and the same linker old→new ZP remap (see [AOT-ZP-ALLOC-01]).
 *
 * <p>Part of the {@code Aot*} naming scope (see [AOT-NAMING-01]).
 */
public class AotProcedureAbi {

    /**
     * Enumeration of register-binding kinds recorded in the ABI descriptor.
     *
     * <p>See [AOT-ABI-DESCRIPTOR-01] — Register Enum and Binding Rules.
     */
    public enum RegisterKind {
        /** CPU A register. No extra field. */
        A,
        /** CPU X register. No extra field. */
        X,
        /** CPU Y register. No extra field. */
        Y,
        /** CPU Z register (65CE02 / 45GS02). No extra field. */
        Z,
        /** Zero-page variable. Requires {@code zpAddr} (numeric, object-relative). */
        ZP,
        /** Main-memory variable. Requires {@code memRef} (symbolic label string). */
        MEM
    }

    /**
     * A single parameter or return register binding in an AOT ABI descriptor.
     *
     * <p>See [AOT-ABI-DESCRIPTOR-01].
     */
    public static class AotRegisterBinding {

        private final String name;
        private final String type;
        private final RegisterKind register;
        private final int size;
        /** Numeric ZP address (object-relative). Non-null only when {@code register == ZP}. */
        private final Integer zpAddr;
        /** Symbolic label for main-memory binding. Non-null only when {@code register == MEM}. */
        private final String memRef;

        /**
         * Constructs a CPU-register binding (A/X/Y/Z).
         *
         * @param name     parameter name (may be null for the return binding)
         * @param type     type prefix string (e.g. {@code "vbu"}, {@code "vwu"})
         * @param register the CPU register kind — must be A, X, Y, or Z
         * @param size     byte size of the value
         */
        public AotRegisterBinding(String name, String type, RegisterKind register, int size) {
            this(name, type, register, size, null, null);
        }

        /**
         * Full constructor supporting all binding kinds.
         *
         * @param name     parameter name (may be null for the return binding)
         * @param type     type prefix string (e.g. {@code "vbu"}, {@code "pbu"})
         * @param register binding kind (A/X/Y/Z/ZP/MEM)
         * @param size     byte size of the value
         * @param zpAddr   numeric ZP address when {@code register == ZP}; null otherwise
         * @param memRef   symbolic label when {@code register == MEM}; null otherwise
         */
        public AotRegisterBinding(String name, String type, RegisterKind register, int size,
                                  Integer zpAddr, String memRef) {
            if (register == RegisterKind.ZP && zpAddr == null) {
                throw new IllegalArgumentException("AotRegisterBinding: register=ZP requires zpAddr");
            }
            if (register == RegisterKind.MEM && memRef == null) {
                throw new IllegalArgumentException("AotRegisterBinding: register=MEM requires memRef");
            }
            this.name = name;
            this.type = type;
            this.register = register;
            this.size = size;
            this.zpAddr = zpAddr;
            this.memRef = memRef;
        }

        /** Returns the parameter name, or null for return bindings. */
        public String getName() {
            return name;
        }

        /** Returns the type prefix string (e.g. {@code "vbu"}, {@code "vwu"}). */
        public String getType() {
            return type;
        }

        /** Returns the register binding kind (A/X/Y/Z/ZP/MEM). */
        public RegisterKind getRegister() {
            return register;
        }

        /** Returns the byte size of the value. */
        public int getSize() {
            return size;
        }

        /**
         * Returns the numeric ZP address (object-relative).
         * Non-null only when {@code register == ZP}.
         */
        public Integer getZpAddr() {
            return zpAddr;
        }

        /**
         * Returns the symbolic main-memory label.
         * Non-null only when {@code register == MEM}.
         */
        public String getMemRef() {
            return memRef;
        }

        @Override
        public String toString() {
            return switch (register) {
                case ZP -> name + ":" + type + "=ZP(" + zpAddr + ")[" + size + "]";
                case MEM -> name + ":" + type + "=MEM(" + memRef + ")[" + size + "]";
                default -> name + ":" + type + "=" + register + "[" + size + "]";
            };
        }
    }

    private final String callingConvention;
    private final List<AotRegisterBinding> params;
    private final AotRegisterBinding returns;
    /** Library name read from the {@code .o} file's top-level {@code library} field. May be {@code null}. */
    private final String libraryName;

    /**
     * Constructs an ABI descriptor (no library name).
     *
     * @param callingConvention calling convention string ({@code "varcall"} or {@code "stackcall"})
     * @param params            parameter bindings (in declaration order)
     * @param returns           return binding, or {@code null} for void procedures
     */
    public AotProcedureAbi(String callingConvention, List<AotRegisterBinding> params,
                           AotRegisterBinding returns) {
        this(callingConvention, params, returns, null);
    }

    /**
     * Constructs an ABI descriptor with an explicit library name.
     *
     * @param callingConvention calling convention string ({@code "varcall"} or {@code "stackcall"})
     * @param params            parameter bindings (in declaration order)
     * @param returns           return binding, or {@code null} for void procedures
     * @param libraryName       library name from the {@code .o} file's {@code library} field; may be {@code null}
     */
    public AotProcedureAbi(String callingConvention, List<AotRegisterBinding> params,
                           AotRegisterBinding returns, String libraryName) {
        this.callingConvention = callingConvention;
        this.params = Collections.unmodifiableList(new ArrayList<>(params));
        this.returns = returns;
        this.libraryName = libraryName;
    }

    /**
     * Returns the calling convention string ({@code "varcall"} or {@code "stackcall"}).
     */
    public String getCallingConvention() {
        return callingConvention;
    }

    /**
     * Returns the parameter register bindings in declaration order.
     */
    public List<AotRegisterBinding> getParams() {
        return params;
    }

    /**
     * Returns the return register binding, or {@code null} for void procedures.
     */
    public AotRegisterBinding getReturns() {
        return returns;
    }

    /**
     * Returns the library name from the {@code .o} file's {@code library} field, or {@code null}
     * if the {@code .o} file did not declare a library name.
     */
    public String getLibraryName() {
        return libraryName;
    }

    @Override
    public String toString() {
        return callingConvention + " (" + params + ") -> " + returns;
    }
}

