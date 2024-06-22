package dk.camelot64.kickc.model.linker;

import java.util.HashMap;
import java.util.Map;

/**
 * Manages the collection of zero page memory allocations.
 * This class is used to add, retrieve, and manage zero page memory allocations.
 */
public class LinkZeroPages {

    /** A map of zero page labels to their corresponding zero page memory allocations. */
    Map<String, LinkZeroPage> linkZeroPages;

    /** The total size of the zero page memory. */
    int ZPSize;

    /**
     * Constructs a new LinkZeroPages instance with an empty collection of zero pages.
     */
    public LinkZeroPages() {
        this.linkZeroPages = new HashMap<>();
    }

    /**
     * Constructs a new LinkZeroPages instance with the specified collection of zero pages.
     *
     * @param linkZeroPages the collection of zero pages
     */
    public LinkZeroPages(Map<String, LinkZeroPage> linkZeroPages) {
        this.linkZeroPages = linkZeroPages;
    }

    /**
     * Adds a zero page memory allocation to the collection.
     *
     * @param linkZeroPageLabel the label of the zero page memory allocation
     * @param linkZeroPage the zero page memory allocation to add
     * @return this LinkZeroPages instance
     */
    public LinkZeroPages addLinkZeroPage(String linkZeroPageLabel, LinkZeroPage linkZeroPage) {
        linkZeroPages.put(linkZeroPageLabel, linkZeroPage);
        return this;
    }

    /**
     * Removes a zero page memory allocation from the collection.
     *
     * @param linkZeroPageLabel the label of the zero page memory allocation to remove
     * @return this LinkZeroPages instance
     */
    public LinkZeroPages removeLinkZeroPage(String linkZeroPageLabel) {
        linkZeroPages.remove(linkZeroPageLabel);
        return this;
    }

    /**
     * Gets a zero page memory allocation by its label.
     *
     * @param linkZeroPageLabel the label of the zero page memory allocation
     * @return the zero page memory allocation with the specified label, or null if not found
     */
    public LinkZeroPage getLinkZeroPage(String linkZeroPageLabel) {
        return linkZeroPages.get(linkZeroPageLabel);
    }

    /**
     * Gets the collection of zero page memory allocations.
     *
     * @return the collection of zero page memory allocations
     */
    public Map<String, LinkZeroPage> getLinkZeroPages() {
        return linkZeroPages;
    }

    /**
     * Sets the collection of zero page memory allocations.
     *
     * @param linkZeroPages the collection of zero page memory allocations to set
     */
    public void setLinkZeroPages(HashMap<String, LinkZeroPage> linkZeroPages) {
        this.linkZeroPages = linkZeroPages;
    }

    /**
     * Gets the total size of the zero page memory.
     *
     * @return the total size of the zero page memory
     */
    public int getZPSize() {
        return ZPSize;
    }

    /**
     * Sets the total size of the zero page memory.
     *
     * @param ZPSize the total size of the zero page memory to set
     */
    public void setZPSize(int ZPSize) {
        this.ZPSize = ZPSize;
    }

    /**
     * Returns a string representation of the zero page memory allocations.
     *
     * @return a string representation of the zero page memory allocations
     */
    @Override
    public String toString() {
        StringBuilder str = new StringBuilder();
        String sep = "";
        str.append("(");
        for (LinkZeroPage linkZeroPage : linkZeroPages.values()) {
            str.append(sep).append(linkZeroPage.toString());
            if (sep.isEmpty()) sep = ",";
        }
        str.append(")");
        return str.toString();
    }
}
