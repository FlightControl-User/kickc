package dk.camelot64.kickc.linker;

import java.util.Collections;
import java.util.List;

/**
 * Compile-time ABI descriptor for an AOT-linked procedure.
 * Populated from the {@code abi} block in a pre-built {@code .o} object file.
 *
 * <p>This is the internal, type-safe representation used during the compile phase.
 * The on-disk representation uses {@link LinkProcedure.ProcedureAbi} (string-based registers).
 * Conversion is handled by {@link AotAbiRegistry}.
 */
public class AotProcedureAbi {

    /** CPU/memory register kinds supported by the ABI. */
    public enum RegisterType { A, X, Y, Z, ZP, MEM }

    /**
     * A single parameter or return value binding in the ABI.
     */
    public static class AotRegisterBinding {

        private final RegisterType register;
        private final int zpAddr;
        private final int size;

        public AotRegisterBinding(RegisterType register, int zpAddr, int size) {
            this.register = register;
            this.zpAddr = zpAddr;
            this.size = size;
        }

        public RegisterType getRegister() { return register; }
        public int getZpAddr() { return zpAddr; }
        public int getSize() { return size; }
    }

    private final String callingConvention;
    private final String libraryName;
    private final List<AotRegisterBinding> params;
    private final AotRegisterBinding returns;

    public AotProcedureAbi(String callingConvention, String libraryName,
                           List<AotRegisterBinding> params, AotRegisterBinding returns) {
        this.callingConvention = callingConvention;
        this.libraryName = libraryName;
        this.params = Collections.unmodifiableList(params);
        this.returns = returns;
    }

    public String getCallingConvention() { return callingConvention; }
    public String getLibraryName() { return libraryName; }
    public List<AotRegisterBinding> getParams() { return params; }
    public AotRegisterBinding getReturns() { return returns; }
}

