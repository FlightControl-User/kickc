package dk.camelot64.kickc.model.linker;

import java.util.HashMap;
import java.util.Set;

public class LinkProcedure {

    String linkProcedureName;
    String linkLibraryName;
    boolean exported;
    boolean allocatedZp;
    HashMap<String, Integer> ZPs; // Zeropage parameters, local values and return values.
    int ZPSize;
    String asmBegin;
    String asmConstants;
    String asmVariables;
    String asmZp;
    String asmEnd;
    boolean called;

    public LinkProcedure() {
        ZPs = new HashMap<>();
        ZPSize = 0;
        allocatedZp = false;
        called = false;
    }

    public LinkProcedure(String procedureName, String libraryName, boolean exported) {
        this.linkProcedureName = procedureName;
        this.linkLibraryName = libraryName;
        this.exported = exported;
        ZPs = new HashMap<>();
        ZPSize = 0;
        allocatedZp = false;
        called = false;
    }

    public boolean equals(String linkProcedureName, String linkLibraryName) {
        if(this.linkProcedureName.equals(linkProcedureName)) {
            if(linkLibraryName == null && this.linkLibraryName == null) {
                return true;
            }
            if(this.linkLibraryName != null && this.linkLibraryName.equals(linkLibraryName) ) {
                return true;
            }
            return false;
        }
        return false;
    }

    public boolean matches(String linkProcedureName, String linkLibraryName) {
        if(this.linkProcedureName.equals(linkProcedureName)){
            if (isExported()) {
                return true;
            } else {
                if(linkLibraryName == null && this.linkLibraryName == null)
                    return true;
                if (this.linkLibraryName != null && this.linkLibraryName.equals(linkLibraryName))
                    return true;
                }
        }
        return false;
    }

    public void addZp(String label, Integer Zp) {
        ZPs.put(label, Zp);
    }

    public Integer getZp(String label) {
        return ZPs.get(label);
    }

    public HashMap<String, Integer> getZPs() {
        return ZPs;
    }

    public Set<String> getZPsKeySet() {
        return ZPs.keySet();
    }

    public void setZPSize(int ZPSize) {
        this.ZPSize = ZPSize;
    }

    public int getZPSize() {
        return ZPSize;
    }

    public void setAsmBegin(String asmBegin) {
        this.asmBegin = asmBegin;
    }

    public void setAsmZp(String asmZp) {
        this.asmZp = asmZp;
    }

    public void setAsmConstants(String asmConstants) {
        this.asmConstants = asmConstants;
    }

    public void setAsmVariables(String asmVariables) {
        this.asmVariables = asmVariables;
    }

    public void setAsmEnd(String asmEnd) {
        this.asmEnd = asmEnd;
    }

    public String getAsmBegin() {
        return asmBegin;
    }

    public String getAsmZp() {
        return asmZp;
    }

    public String getAsmConstants() {
        return asmConstants;
    }

    public String getAsmEnd() {
        return asmEnd;
    }

    public String getAsmVariables() {
        return asmVariables;
    }

    public String getLinkProcedureName() {
        return linkProcedureName;
    }

    public void setCalled(boolean called) {
        this.called = called;
    }

    public boolean isCalled() {
        return called;
    }

    public boolean isAllocatedZp() {
        return allocatedZp;
    }

    public void setAllocatedZp(boolean allocatedZp) {
        this.allocatedZp = allocatedZp;
    }

    public boolean isExported() {
        return exported;
    }

    @Override
    public String toString() {
        return (linkLibraryName != null ? (linkLibraryName + ".") : "") + linkProcedureName;
    }
}