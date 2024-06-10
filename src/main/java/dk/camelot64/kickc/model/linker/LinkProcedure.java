package dk.camelot64.kickc.model.linker;

import dk.camelot64.kickc.asm.AsmChunk;

import java.util.HashMap;
import java.util.Set;

public class LinkProcedure {

    String name;
    boolean allocatedZp;
    HashMap<String, Integer> ZPs;
    String asmBegin;
    String asmConstants;
    String asmVariables;
    String asmZp;
    String asmEnd;
    boolean called;

    public LinkProcedure() {
        ZPs = new HashMap<>();
        allocatedZp = false;
        called = false;
    }

    public LinkProcedure(String procedureName) {
        this.name = procedureName;
        ZPs = new HashMap<>();
        allocatedZp = false;
        called = false;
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

    public String getName() {
        return name;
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
}