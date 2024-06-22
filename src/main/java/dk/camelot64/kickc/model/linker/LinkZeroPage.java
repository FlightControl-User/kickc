package dk.camelot64.kickc.model.linker;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents a zero page memory allocation for the linker.
 * This class manages the zero page memory addresses and their sizes.
 */
public class LinkZeroPage {

    /** The starting address of the zero page memory allocation. */
    private Integer zp;

    /** The number of bytes allocated in the zero page memory. */
    private Integer bytes;

    /**
     * Constructs a new LinkZeroPage instance with the specified zero page address and size in bytes.
     *
     * @param zp the starting address of the zero page memory allocation
     * @param bytes the number of bytes allocated in the zero page memory
     */
    public LinkZeroPage(Integer zp, Integer bytes) {
        this.zp = zp;
        this.bytes = bytes;
    }

    /**
     * Gets the starting address of the zero page memory allocation.
     *
     * @return the starting address of the zero page memory allocation
     */
    public Integer getZp() {
        return zp;
    }

    /**
     * Sets the starting address of the zero page memory allocation.
     *
     * @param zp the starting address of the zero page memory allocation to set
     */
    public void setZp(Integer zp) {
        this.zp = zp;
    }

    /**
     * Gets the number of bytes allocated in the zero page memory.
     *
     * @return the number of bytes allocated in the zero page memory
     */
    public Integer getBytes() {
        return bytes;
    }

    /**
     * Gets the list of addresses allocated in the zero page memory.
     *
     * @return the list of addresses allocated in the zero page memory
     */
    public List<Integer> getZpAddresses() {
        List<Integer> zpAddresses = new ArrayList<>();
        for (int i = 0; i < bytes; i++) {
            zpAddresses.add(zp + i);
        }
        return zpAddresses;
    }

    /**
     * Returns a string representation of the zero page memory allocation.
     *
     * @return the starting address of the zero page memory allocation as a string
     */
    @Override
    public String toString() {
        return zp.toString();
    }
}
