package dk.camelot64.kickc.model.linker;

public class LinkProcedure {

    String linkProcedureName;
    String linkLibraryName;
    boolean exported;
    int allocatedLevel;
    LinkZeroPages ZPs; // Zeropage parameters, local values and return values.
    int ZPSize;
    String asmBegin;
    String asmConstants;
    String asmVariables;
    String asmZp;
    String asmEnd;
    boolean called;

    public LinkProcedure(String procedureName, String libraryName, boolean exported) {
        this.linkProcedureName = procedureName;
        this.linkLibraryName = libraryName;
        this.exported = exported;
        ZPs = new LinkZeroPages();
        ZPSize = 0;
        allocatedLevel = -1;
        called = false;
    }

    public boolean equals(String linkProcedureName, String linkLibraryName) {
        if(this.linkProcedureName.equals(linkProcedureName)) {
            if(linkLibraryName == null) {
                return this.linkLibraryName == null;
            } else {
                return linkLibraryName.equals(this.linkLibraryName);
            }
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
                return this.linkLibraryName != null && this.linkLibraryName.equals(linkLibraryName);
                }
        }
        return false;
    }

    public void addZeroPage(String label, LinkZeroPage Zp) {
        ZPs.addLinkZeroPage(label, Zp);
    }

    public void updateZeroPage(int linkZeroPageAddress, int linkZeroPageBytes, String linkZeroPageLabel) {
        LinkZeroPage newZeroPage = new LinkZeroPage(linkZeroPageAddress, linkZeroPageBytes);
        addZeroPage(linkZeroPageLabel, newZeroPage);
    }


    public void setZPs(LinkZeroPages linkZPs) {
        ZPs = linkZPs;
    }

    public LinkZeroPage getZp(String label) {
        return ZPs.getLinkZeroPage(label);
    }

    public LinkZeroPages getZPs() {
        return ZPs;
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

    public String getLinkLibraryName() {
        return linkLibraryName;
    }

    public String getLinkProcedureLibraryName() {
        return ((linkLibraryName == null) ? "" : linkLibraryName + ".") + linkProcedureName;
    }

    public void setCalled(boolean called) {
        this.called = called;
    }

    public boolean isCalled() {
        return called;
    }

    public boolean isAllocatedLevel() {
        return allocatedLevel != -1;
    }

    public int getAllocatedLevel() {
        return allocatedLevel;
    }

    public void setAllocatedLevel(int allocatedLevel) {
        this.allocatedLevel = allocatedLevel;
    }

    public boolean isExported() {
        return exported;
    }

    @Override
    public String toString() {
        return (linkLibraryName != null ? (linkLibraryName + ".") : "") + linkProcedureName +
                " " +
                getZPs().toString();
    }
}