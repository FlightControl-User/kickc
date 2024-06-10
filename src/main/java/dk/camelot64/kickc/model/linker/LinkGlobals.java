package dk.camelot64.kickc.model.linker;

import dk.camelot64.kickc.asm.AsmChunk;

import java.util.HashMap;
import java.util.Set;

public class LinkGlobals {
    HashMap<String, Integer> ZPs;
    String asmBegin;
    String asmConstants;
    String asmVariables;
    String asmEnd;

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

    public void setAsmEnd(String asmEnd) {
        this.asmEnd = asmEnd;
    }

    public void setAsmConstants(String asmConstants) {
        this.asmConstants = asmConstants;
    }

    public void setAsmVariables(String asmVariables) {
        this.asmVariables = asmVariables;
    }

    public String getAsmBegin() {
        return asmBegin;
    }

    public String getAsmConstants() {
        return asmConstants;
    }

    public String getAsmVariables() {
        return asmVariables;
    }

    public String getAsmEnd() {
        return asmEnd;
    }
}

