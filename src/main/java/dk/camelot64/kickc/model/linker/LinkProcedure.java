package dk.camelot64.kickc.model.linker;

import java.util.HashMap;
import java.util.Set;

public class LinkProcedure {

    String name;
    boolean allocatedZp;
    HashMap<String, Integer> ZPs;
    String asmCode;
    String asmBegin;
    String asmZp;
    String asmBody;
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

    public void setAsmCode(String asmCode) {
        this.asmCode = asmCode;
    }

    public void setAsmBegin(String asmBegin) {
        this.asmBegin = asmBegin;
    }

    public void setAsmZp(String asmZp) {
        this.asmZp = asmZp;
    }

    public void setAsmBody(String asmBody) {
        this.asmBody = asmBody;
    }

    public String getAsmCode() {
        return asmCode;
    }

    public String getAsmBegin() {
        return asmBegin;
    }

    public String getAsmZp() {
        return asmZp;
    }

    public String getAsmBody() {
        return asmBody;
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