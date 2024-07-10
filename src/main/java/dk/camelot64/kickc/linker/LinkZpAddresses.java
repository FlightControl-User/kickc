package dk.camelot64.kickc.linker;

import java.util.ArrayList;

public class LinkZpAddresses {

    /** A list of zero-page addresses. */
    private final ArrayList<Integer> linkZpAddressList;

    public LinkZpAddresses() {
        this.linkZpAddressList = new ArrayList<>();
    }

    /**
     * Get the list of zero-page addresses.
     * @return the list of zero-page addresses.
     */
    public ArrayList<Integer> valuesLinkZpAddresses() {
        return linkZpAddressList;
    }

    /**
     * Add a zero-page address.
     * @param linkZpAddress the integer of the zero-page address.
     */
    public void addLinkZpAddress(Integer linkZpAddress) {
        linkZpAddressList.add(linkZpAddress);
    }
}
