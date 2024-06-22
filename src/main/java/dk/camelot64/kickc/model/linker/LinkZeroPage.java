package dk.camelot64.kickc.model.linker;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents a zero page memory allocation for the linker.
 * This class manages the zero page memory addresses and their sizes.
 */
public class LinkZeroPage {

    /** The starting address of the zero page memory allocation. */
    private Integer address;

    /** The number of bytes allocated in the zero page memory. */
    private Integer size;

    /**
     * Constructs a new LinkZeroPage instance with the specified zero page address and size in bytes.
     *
     * @param address the starting address of the zero page memory allocation
     * @param size the number of bytes allocated in the zero page memory
     */
    public LinkZeroPage(Integer address, Integer size) {
        this.address = address;
        this.size = size;
    }

    /**
     * Gets the starting address of the zero page memory allocation.
     *
     * @return the starting address of the zero page memory allocation
     */
    public Integer getAddress() {
        return address;
    }

    /**
     * Sets the starting address of the zero page memory allocation.
     *
     * @param address the starting address of the zero page memory allocation to set
     */
    public void setAddress(Integer address) {
        this.address = address;
    }

    /**
     * Gets the number of bytes allocated in the zero page memory.
     *
     * @return the number of bytes allocated in the zero page memory
     */
    public Integer getSize() {
        return size;
    }

    /**
     * Returns a string representation of the zero page memory allocation.
     *
     * @return the starting address of the zero page memory allocation as a string
     */
    @Override
    public String toString() {
        return address.toString();
    }
}
