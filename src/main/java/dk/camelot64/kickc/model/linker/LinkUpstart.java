package dk.camelot64.kickc.model.linker;

public class LinkUpstart {
    private String asmUpstart;

    public LinkUpstart(String asmUpstart) {
        this.asmUpstart = asmUpstart;
    }

    public String getUpstartAsm() {
        return asmUpstart;
    }

    public void setAsmUpstart(String asmUpstart) {
        this.asmUpstart = asmUpstart;
    }
}
