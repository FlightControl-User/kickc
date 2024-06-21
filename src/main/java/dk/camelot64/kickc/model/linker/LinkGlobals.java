package dk.camelot64.kickc.model.linker;

import dk.camelot64.kickc.model.Program;

import java.util.HashMap;
import java.util.Set;

public class LinkGlobals extends LinkBase {
    LinkZeroPages ZPs;
    int ZPSize;
    String asmBegin;
    String asmConstants;
    String asmVariables;
    String asmEnd;

    public LinkGlobals(Program program) {
        super(program);
        this.ZPs = new LinkZeroPages();
    }

    public void addZp(String globalLabel, LinkZeroPage Zp) {
        ZPs.addLinkZeroPage(globalLabel, Zp);
    }

    public LinkZeroPage getZp(String globalLabel) {
        return ZPs.getLinkZeroPage(globalLabel);
    }

    public LinkZeroPages getZPs() {
        return ZPs;
    }

    public void setZPs(LinkZeroPages linkZPs) {
        ZPs = linkZPs;
    }

    public int getZPSize() {
        return ZPSize;
    }

    public void setZPSize(int ZPSize) {
        this.ZPSize = ZPSize;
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

