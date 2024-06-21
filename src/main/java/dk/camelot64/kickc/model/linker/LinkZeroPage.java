package dk.camelot64.kickc.model.linker;

import java.util.ArrayList;
import java.util.List;

public class LinkZeroPage {
    private Integer zp;
    private Integer bytes;

    public LinkZeroPage(Integer zp, Integer bytes) {
        this.zp = zp;
        this.bytes = bytes;
    }

    public Integer getZp() {
        return zp;
    }

    public void setZp(Integer zp) {
        this.zp = zp;
    }

    public Integer getBytes() {
        return bytes;
    }

    public List<Integer> getZpAddresses() {
        List<Integer> zpAddresses = new ArrayList<>();
        for(int i=0; i < bytes; i++) {
            zpAddresses.add(zp + i);
        }
        return zpAddresses;
    }

    @Override
    public String toString() {
        return zp.toString();
    }
}
