package dk.camelot64.kickc.linker;

import java.util.HashMap;
import java.util.Map;

/**
 * Manages the collection of zero page variable allocations.
 * This class is used to add, retrieve, and manage zero page variable allocations.
 */
public class LinkZeroPageVariables {

    /** A map of zero page labels to their corresponding zero page memory allocations. */
    Map<String, LinkZeroPageVariable> linkZeroPageVariables;

    /**
     * Constructs a new LinkZeroPages instance with an empty collection of zero pages.
     */
    public LinkZeroPageVariables() {
        this.linkZeroPageVariables = new HashMap<>();
    }


    /**
     * Adds a zero page memory allocation to the collection.
     *
     * @param linkZeroPageLabel the label of the zero page memory allocation
     * @param linkZeroPageVariable the zero page memory allocation to add
     */
    public void addLinkZeroPageVariable(String linkZeroPageLabel, LinkZeroPageVariable linkZeroPageVariable) {
        linkZeroPageVariables.put(linkZeroPageLabel, linkZeroPageVariable);
    }

    /**
     * Gets a zero page variable allocation by its label.
     *
     * @param linkZeroPageLabel the label of the zero page memory allocation
     * @return the zero page variable allocation with the specified label, or null if not found
     */
    public LinkZeroPageVariable getLinkZeroPage(String linkZeroPageLabel) {
        return linkZeroPageVariables.get(linkZeroPageLabel);
    }

    /**
     * Gets the collection of zero page variable allocations.
     *
     * @return the collection of zero page variable allocations
     */
    public Map<String, LinkZeroPageVariable> getLinkZeroPageVariables() {
        return linkZeroPageVariables;
    }

    /**
     * Sets the collection of zero page variable allocations.
     *
     * @param linkZeroPageVariables the collection of zero page variable allocations to set
     */
    public void setLinkZeroPageVariables(HashMap<String, LinkZeroPageVariable> linkZeroPageVariables) {
        this.linkZeroPageVariables = linkZeroPageVariables;
    }

    /**
     * Returns a string representation of the zero page variable allocations.
     *
     * @return a string representation of the zero page variable allocations
     */
    @Override
    public String toString() {
        StringBuilder str = new StringBuilder();
        String sep = "";
        str.append("(");
        for (LinkZeroPageVariable linkZeroPageVariable : linkZeroPageVariables.values()) {
            str.append(sep).append(linkZeroPageVariable.toString());
            if (sep.isEmpty()) sep = ",";
        }
        str.append(")");
        return str.toString();
    }
}
