package dk.camelot64.kickc.linker;

import java.util.ArrayList;

public class LinkZeroPageAddresses {
    ArrayList<Integer> linkZpAddresses;

    public LinkZeroPageAddresses() {
        this.linkZpAddresses = new ArrayList<>();
    }

    public LinkZeroPageAddresses(ArrayList<Integer> linkZpAddresses) {
        this.linkZpAddresses = linkZpAddresses;
    }

    public ArrayList<Integer> getLinkZpAddresses() {
        return linkZpAddresses;
    }

    public void setLinkZpAddresses(ArrayList<Integer> linkZpAddresses) {
        this.linkZpAddresses = linkZpAddresses;
    }

    public void addLinkZpAddress(Integer linkZpAddress) {
        linkZpAddresses.add(linkZpAddress);
    }
}
