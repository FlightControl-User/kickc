package dk.camelot64.kickc.linker;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Represents a procedure in the linker.
 * This class manages the attributes and zero-page information for a procedure.
 */
public class LinkProcedure {

    /** Minimal ABI descriptor parsed from object-file schema metadata. Used at compile-time by AotAbiRegistry. */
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

            public String getName() { return name; }
            public String getType() { return type; }
            public String getRegister() { return register; }
            public int getSize() { return size; }
            /** Returns the object-relative ZP address, or null if this is not a ZP binding. */
            public Integer getZpAddr() { return zpAddr; }
            /** Returns the symbolic memory label, or null if this is not a MEM binding. */
            public String getMemRef() { return memRef; }
        }

        private final String callingConvention;
        private final List<AbiBinding> params;
        private final AbiBinding returns;
        /** Library name from the .o file — null if the object file did not declare a library name. */
        private final String libraryName;

        public ProcedureAbi(String callingConvention, List<AbiBinding> params, AbiBinding returns) {
            this(callingConvention, params, returns, null);
        }

        public ProcedureAbi(String callingConvention, List<AbiBinding> params, AbiBinding returns, String libraryName) {
            this.callingConvention = callingConvention;
            this.params = Collections.unmodifiableList(new ArrayList<>(params));
            this.returns = returns;
            this.libraryName = libraryName;
        }

        public String getCallingConvention() { return callingConvention; }
        public List<AbiBinding> getParams() { return params; }
        public AbiBinding getReturns() { return returns; }

        /**
         * Returns the library name from the .o file,
         * or null if the .o file did not declare a library name.
         */
        public String getLibraryName() { return libraryName; }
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

    /**
     * Constructs a new LinkProcedure instance with the specified name and library name.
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

    public void setAsmBegin(String asmBegin) { this.asmBegin = asmBegin; }
    public void setAsmConstants(String asmConstants) { this.asmConstants = asmConstants; }
    public void setAsmVariables(String asmVariables) { this.asmVariables = asmVariables; }
    public void setAsmEnd(String asmEnd) { this.asmEnd = asmEnd; }
    public String getAsmBegin() { return asmBegin; }
    public String getAsmConstants() { return asmConstants; }
    public String getAsmEnd() { return asmEnd; }
    public String getAsmVariables() { return asmVariables; }
    public String getLinkProcedureName() { return linkProcedureName; }
    public String getLinkLibraryName() { return linkLibraryName; }

    /**
     * Gets the full name of the procedure including the library name.
     *
     * @return the full name of the procedure including the library name
     */
    public String getLinkProcedureLibraryName() {
        return ((linkLibraryName == null) ? "" : linkLibraryName + ".") + linkProcedureName;
    }

    public void setCalled(boolean called) { this.called = called; }
    public boolean isCalled() { return called; }

    /**
     * Checks whether the procedure has an allocated level.
     *
     * @return true if the procedure has an allocated level, false otherwise
     */
    public boolean isAllocatedLevel() {
        return allocatedLevel != -1;
    }

    public int getAllocatedLevel() { return allocatedLevel; }
    public void setAllocatedLevel(int allocatedLevel) { this.allocatedLevel = allocatedLevel; }
    public boolean isExported() { return exported; }
    public void setExported(boolean exported) { this.exported = exported; }
    public boolean isInterrupt() { return interrupt; }
    public void setInterrupt(boolean interrupt) { this.interrupt = interrupt; }

    @Override
    public String toString() {
        return (linkLibraryName != null ? (linkLibraryName + ".") : "") + linkProcedureName +
                " " +
                getZpVariables().toString();
    }
}
