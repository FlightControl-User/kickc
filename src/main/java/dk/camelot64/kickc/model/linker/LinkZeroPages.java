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

    /**
     * Constructs a new LinkZeroPages instance with an empty collection of zero pages.
     */
    public LinkZeroPages() {
        this.linkZeroPages = new HashMap<>();
    }


    /**
     * Adds a zero page memory allocation to the collection.
     *
     * @param linkZeroPageLabel the label of the zero page memory allocation
     * @param linkZeroPage the zero page memory allocation to add
     */
    public void addLinkZeroPage(String linkZeroPageLabel, LinkZeroPage linkZeroPage) {
        linkZeroPages.put(linkZeroPageLabel, linkZeroPage);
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
