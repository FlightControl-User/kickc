package dk.camelot64.kickc.model.linker;

import java.util.HashMap;
import java.util.Set;

public class LinkGlobals {
    HashMap<String, Integer> ZPs;
    String asmBegin;
    String asmInit;
    String asmData;

    public LinkGlobals() {
        this.ZPs = new HashMap<>();
    }

    public void addZp(String globalLabel, Integer Zp) {
        ZPs.put(globalLabel, Zp);
    }

    public Integer getZp(String globalLabel) {
        return ZPs.get(globalLabel);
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

    public void setAsmInit(String asmInit) {
        this.asmInit = asmInit;
    }

    public void setAsmData(String asmData) {
        this.asmData = asmData;
    }

    public String getAsmBegin() {
        return asmBegin;
    }

    public String getAsmInit() {
        return asmInit;
    }

    public String getAsmData() {
        return asmData;
    }
}

