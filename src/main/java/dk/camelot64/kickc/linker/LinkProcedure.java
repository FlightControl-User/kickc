package dk.camelot64.kickc.linker;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/**
 * Represents a procedure in the linker.
 * This class manages the attributes and zero-page information for a procedure.
 */
public class LinkProcedure {

    /** Minimal ABI descriptor parsed from object-file schema metadata. */
    public static class ProcedureAbi {

        /** Single return/parameter binding in the ABI schema. */
        public static class AbiBinding {

            private final String name;
            private final String type;
            private final String register;
            private final int size;
            /** Object-relative ZP address — set when register="ZP", otherwise null. */
            private final Integer zpAddr;
            /** Symbolic memory label — set when register="MEM", otherwise null. */
            private final String memRef;

            public AbiBinding(String name, String type, String register, int size, Integer zpAddr, String memRef) {
                this.name = name;
                this.type = type;
                this.register = register;
                this.size = size;
                this.zpAddr = zpAddr;
                this.memRef = memRef;
            }

            /** Convenience constructor for CPU-register bindings (no zpAddr/memRef). */
            public AbiBinding(String name, String type, String register, int size) {
                this(name, type, register, size, null, null);
            }

            public String getName() {
                return name;
            }

            public String getType() {
                return type;
            }

            public String getRegister() {
                return register;
            }

            public int getSize() {
                return size;
            }

            /** Returns the object-relative ZP address, or null if this is not a ZP binding. */
            public Integer getZpAddr() {
                return zpAddr;
            }

            /** Returns the symbolic memory label, or null if this is not a MEM binding. */
            public String getMemRef() {
                return memRef;
            }

            /**
             * Returns a copy of this binding with a different ZP address.
             * Only meaningful when {@code register == "ZP"}; other bindings are returned unchanged.
             *
             * <p>Used by {@link ProcedureAbi#withRemappedZpBindings(Map)} to apply the linker's
             * old→new ZP address mapping to ABI ZP bindings (see [AOT-ZP-ALLOC-01]).
             *
             * @param newZpAddr the new (post-remap) ZP address
             * @return a new {@code AbiBinding} identical to this one except for {@code zpAddr}
             */
            public AbiBinding withZpAddr(int newZpAddr) {
                return new AbiBinding(name, type, register, size, newZpAddr, memRef);
            }
        }

        private final String callingConvention;
        private final List<AbiBinding> params;
        private final AbiBinding returns;

        public ProcedureAbi(String callingConvention, List<AbiBinding> params, AbiBinding returns) {
            this.callingConvention = callingConvention;
            this.params = Collections.unmodifiableList(new ArrayList<>(params));
            this.returns = returns;
        }

        public String getCallingConvention() {
            return callingConvention;
        }

        public List<AbiBinding> getParams() {
            return params;
        }

        public AbiBinding getReturns() {
            return returns;
        }

        /**
         * Returns a copy of this {@code ProcedureAbi} with all ZP bindings remapped using the
         * given old→new address map.
         *
         * <p>Applies the same old→new ZP mapping that the linker already uses for
         * {@code local.fields[]} ZP bindings (see [AOT-ZP-ALLOC-01]).
         * {@code MEM} bindings and CPU-register bindings are returned unchanged.
         *
         * @param zpMap old ZP address → new ZP address; built by
         *              {@link dk.camelot64.kickc.Linker#updateZeroPageAllocationsForProcedure}
         * @return a new {@code ProcedureAbi} with ZP-kind bindings having remapped addresses
         */
        public ProcedureAbi withRemappedZpBindings(Map<Integer, Integer> zpMap) {
            List<AbiBinding> remapped = new ArrayList<>();
            for (AbiBinding b : params) {
                if ("ZP".equals(b.getRegister()) && b.getZpAddr() != null) {
                    Integer newAddr = zpMap.get(b.getZpAddr());
                    remapped.add(newAddr != null ? b.withZpAddr(newAddr) : b);
                } else {
                    remapped.add(b);
                }
            }
            AbiBinding remappedReturns = returns;
            if (returns != null && "ZP".equals(returns.getRegister()) && returns.getZpAddr() != null) {
                Integer newAddr = zpMap.get(returns.getZpAddr());
                if (newAddr != null) remappedReturns = returns.withZpAddr(newAddr);
            }
            return new ProcedureAbi(callingConvention, remapped, remappedReturns);
        }
    }

    /** The name of the procedure. */
    private final String linkProcedureName;

    /** The name of the library containing the procedure. */
    private final String linkLibraryName;

    /** Indicates whether the procedure is exported. */
    private boolean exported;

    /** Indicates whether the procedure hosts an interrupt routine */
    private boolean interrupt;

    /** The allocated level of the procedure. */
    private int allocatedLevel;

    /** The zero-page variables, which are parameters, local values, and return values for the procedure using zero-page. */
    private LinkZpVariables zpVariables;

    /** The assembly code to be executed at the beginning of the procedure. */
    private String asmBegin;

    /** The assembly constants used in the procedure. */
    private String asmConstants;

    /** The assembly variables used in the procedure. */
    private String asmVariables;

    /** The assembly code to be executed at the end of the procedure. */
    private String asmEnd;

    /** Indicates whether the procedure is called. */
    private boolean called;

    /** Optional ABI metadata parsed from the object-file schema. */
    private ProcedureAbi abi;

    /**
     * Constructs a new LinkProcedure instance with the specified name, library name, and export status.
     *
     * @param procedureName the name of the procedure
     * @param libraryName the name of the library containing the procedure
     */
    public LinkProcedure(String procedureName, String libraryName) {
        this.linkProcedureName = procedureName;
        this.linkLibraryName = libraryName;
        zpVariables = new LinkZpVariables();
        this.exported = false;
        this.interrupt = false;
        allocatedLevel = -1;
        called = false;
    }

    /**
     * Checks if this procedure equals the specified procedure name and library name.
     *
     * @param linkProcedureName the name of the procedure to compare
     * @param linkLibraryName the name of the library to compare
     * @return true if the procedure name and library name match, false otherwise
     */
    public boolean equals(String linkProcedureName, String linkLibraryName) {
        if (this.linkProcedureName.equals(linkProcedureName)) {
            if (linkLibraryName == null) {
                return this.linkLibraryName == null;
            } else {
                return linkLibraryName.equals(this.linkLibraryName);
            }
        }
        return false;
    }

    /**
     * Adds a zero-page variable to this procedure.
     *
     * @param label the label of the zero-page variable
     * @param zpVariable the zero-page variable to add
     */
    public void addZpVariable(String label, LinkZpVariable zpVariable) {
        zpVariables.addLinkZpVariable(label, zpVariable);
    }

    /**
     * Updates a zero-page variable for this procedure.
     *
     * @param oldZpVariable the old zero-page variable to be replaced.
     * @param address the address of the zero-page variable
     */
    public void updateZpVariableAddress(LinkZpVariable oldZpVariable, int address) {
        int size = oldZpVariable.getSize();
        boolean hardcoded = oldZpVariable.isHardcoded();
        LinkLibrary oldZpVariableLinkLibrary = oldZpVariable.getLinkLibrary();
        String oldZpVariableLabel = oldZpVariable.getLabel();
        LinkZpVariable newZpVariable = new LinkZpVariable(oldZpVariableLinkLibrary, oldZpVariableLabel, address, size, hardcoded);
        addZpVariable(oldZpVariableLabel, newZpVariable);
    }

    /**
     * Sets the zero-page variables for this procedure.
     *
     * @param linkZpVariables the zero-page variables to set
     */
    public void setZpVariables(LinkZpVariables linkZpVariables) {
        this.zpVariables = linkZpVariables;
    }

    /**
     * Gets a zero-page variable by its label.
     *
     * @param linkZpVariableLabel the label of the zero-page variable
     * @return the zero-page variable with the specified label
     */
    public LinkZpVariable getZpVariable(String linkZpVariableLabel) {
        return this.zpVariables.getLinkZpVariable(linkZpVariableLabel);
    }

    /**
     * Gets the zero-page variables for this procedure.
     *
     * @return the zero-page variables
     */
    public LinkZpVariables getZpVariables() {
        return zpVariables;
    }

    /**
     * Sets the assembly code to be executed at the beginning of the procedure.
     *
     * @param asmBegin the assembly code to set
     */
    public void setAsmBegin(String asmBegin) {
        this.asmBegin = asmBegin;
    }

    /**
     * Sets the assembly constants used in the procedure.
     *
     * @param asmConstants the assembly constants to set
     */
    public void setAsmConstants(String asmConstants) {
        this.asmConstants = asmConstants;
    }

    /**
     * Sets the assembly variables used in the procedure.
     *
     * @param asmVariables the assembly variables to set
     */
    public void setAsmVariables(String asmVariables) {
        this.asmVariables = asmVariables;
    }

    /**
     * Sets the assembly code to be executed at the end of the procedure.
     *
     * @param asmEnd the assembly code to set
     */
    public void setAsmEnd(String asmEnd) {
        this.asmEnd = asmEnd;
    }

    /**
     * Gets the assembly code to be executed at the beginning of the procedure.
     *
     * @return the assembly code to be executed at the beginning
     */
    public String getAsmBegin() {
        return asmBegin;
    }

    /**
     * Gets the assembly constants used in the procedure.
     *
     * @return the assembly constants
     */
    public String getAsmConstants() {
        return asmConstants;
    }

    /**
     * Gets the assembly code to be executed at the end of the procedure.
     *
     * @return the assembly code to be executed at the end
     */
    public String getAsmEnd() {
        return asmEnd;
    }

    /**
     * Gets the assembly variables used in the procedure.
     *
     * @return the assembly variables
     */
    public String getAsmVariables() {
        return asmVariables;
    }

    /**
     * Gets the name of the procedure.
     *
     * @return the name of the procedure
     */
    public String getLinkProcedureName() {
        return linkProcedureName;
    }

    /**
     * Gets the name of the library containing the procedure.
     *
     * @return the name of the library containing the procedure
     */
    public String getLinkLibraryName() {
        return linkLibraryName;
    }

    /**
     * Gets the full name of the procedure including the library name.
     *
     * @return the full name of the procedure including the library name
     */
    public String getLinkProcedureLibraryName() {
        return ((linkLibraryName == null) ? "" : linkLibraryName + ".") + linkProcedureName;
    }

    /**
     * Sets whether the procedure is called.
     *
     * @param called true if the procedure is called, false otherwise
     */
    public void setCalled(boolean called) {
        this.called = called;
    }

    /**
     * Checks whether the procedure is called.
     *
     * @return true if the procedure is called, false otherwise
     */
    public boolean isCalled() {
        return called;
    }

    /**
     * Checks whether the procedure has ABI metadata.
     *
     * @return true if ABI metadata exists, false otherwise
     */
    public boolean hasAbi() {
        return abi != null;
    }

    /**
     * Gets the ABI metadata for the procedure.
     *
     * @return the ABI metadata or null if absent
     */
    public ProcedureAbi getAbi() {
        return abi;
    }

    /**
     * Sets the ABI metadata for the procedure.
     *
     * @param abi the ABI metadata
     */
    public void setAbi(ProcedureAbi abi) {
        this.abi = abi;
    }

    /**
     * Checks whether the procedure has an allocated level.
     *
     * @return true if the procedure has an allocated level, false otherwise
     */
    public boolean isAllocatedLevel() {
        return allocatedLevel != -1;
    }

    /**
     * Gets the allocated level of the procedure.
     *
     * @return the allocated level of the procedure
     */
    public int getAllocatedLevel() {
        return allocatedLevel;
    }

    /**
     * Sets the allocated level of the procedure.
     *
     * @param allocatedLevel the allocated level to set
     */
    public void setAllocatedLevel(int allocatedLevel) {
        this.allocatedLevel = allocatedLevel;
    }

    /**
     * Checks whether the procedure is exported.
     *
     * @return true if the procedure is exported, false otherwise
     */
    public boolean isExported() {
        return exported;
    }

    /**
     * Sets the procedure flagged as exported.
     * @param exported true indicates the procedure is exported.
     */
    public void setExported(boolean exported) {
        this.exported = exported;
    }

    /**
     * Checks if the procedure is an interrupt service routine.
     * @return true indicates the procedure is an interrupt service routine.
     */
    public boolean isInterrupt() {
        return interrupt;
    }

    /**
     * Sets the procedure as an interrupt service routine.
     * @param interrupt true indicates the procedure is an interrupt service routine.
     */
    public void setInterrupt(boolean interrupt) {
        this.interrupt = interrupt;
    }

    /**
     * Returns a string representation of the link procedure.
     *
     * @return the full name of the procedure including the library name and zero-page information
     */
    @Override
    public String toString() {
        return (linkLibraryName != null ? (linkLibraryName + ".") : "") + linkProcedureName +
                " " +
                getZpVariables().toString();
    }
}
