package dk.camelot64.kickc.model.linker;

import dk.camelot64.kickc.model.Directive;
import dk.camelot64.kickc.model.Registers;
import dk.camelot64.kickc.model.symbols.Variable;

public class LinkZP {
    private Integer zp;
    private Integer bytes;

    public LinkZP(Integer zp, Integer bytes) {
        this.zp = zp;
        this.bytes = bytes;
    }

    public Integer getZp() {
        return zp;
    }

    public Integer getBytes() {
        return bytes;
    }
}
