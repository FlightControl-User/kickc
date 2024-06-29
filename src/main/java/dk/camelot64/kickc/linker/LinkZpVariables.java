package dk.camelot64.kickc.linker;

import java.util.Map;
import java.util.TreeMap;

/**
 * Manages the collection of zero-page variable allocations.
 * This class is used to add, retrieve, and manage zero-page variable allocations.
 */
public class LinkZpVariables {

    /** A map of zero-page labels to their corresponding zero-page memory allocations. */
    private final Map<String, LinkZpVariable> linkZpVariables;

    /**
     * Constructs a new {@link TreeMap} instance with an empty collection of zero-pages variables.
     */
    public LinkZpVariables() {
        super();
        this.linkZpVariables = new TreeMap<>();
    }

    /**
     * Adds a zero-page memory allocation to the collection.
     *
     * @param linkZpLabel the label of the zero-page memory allocation
     * @param linkZpVariable the zero-page memory allocation to add
     */
    public void addLinkZpVariable(String linkZpLabel, LinkZpVariable linkZpVariable) {
        linkZpVariables.put(linkZpLabel, linkZpVariable);
    }

    /**
     * Gets a zero-page variable allocation by its label.
     *
     * @param linkZpLabel the label of the zero-page memory allocation
     * @return the zero-page variable allocation with the specified label, or null if not found
     */
    public LinkZpVariable getLinkZpVariable(String linkZpLabel) {
        return linkZpVariables.get(linkZpLabel);
    }

    /**
     * Gets the collection of zero-page variable allocations.
     *
     * @return the collection of zero-page variable allocations
     */
    public Map<String, LinkZpVariable> getLinkZpVariables() {
        return linkZpVariables;
    }

    /**
     * Returns a string representation of the zero-page variable allocations.
     *
     * @return a string representation of the zero-page variable allocations
     */
    @Override
    public String toString() {
        StringBuilder str = new StringBuilder();
        String sep = "";
        str.append("(");
        for (LinkZpVariable linkZpVariable : linkZpVariables.values()) {
            str.append(sep).append(linkZpVariable.toString());
            if (sep.isEmpty()) sep = ",";
        }
        str.append(")");
        return str.toString();
    }
}
