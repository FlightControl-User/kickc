package dk.camelot64.kickc.model.linker;

import dk.camelot64.kickc.model.Program;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

/**
 * Manages the JSON representation of the linked object files.
 * This class is used to collect and manage linked object files for JSON output.
 */
public class LinkJson extends LinkBase {

    /** A list of linked object files. */
    ArrayList<LinkObjectFile> linkObjectFileMap;

    /**
     * Constructs a new LinkJson instance with the specified program.
     *
     * @param program the program being linked
     */
    public LinkJson(Program program) {
        super(program);
        this.linkObjectFileMap = new ArrayList<>();
    }

    /**
     * Adds a linked object file to the collection.
     *
     * @param linkObjectFile the linked object file to add
     */
    public void addLinkObjectFile(LinkObjectFile linkObjectFile) {
        this.linkObjectFileMap.add(linkObjectFile);
    }

    /**
     * Gets the list of linked object files.
     *
     * @return the list of linked object files
     */
    public ArrayList<LinkObjectFile> getLinkObjectFiles() {
        return this.linkObjectFileMap;
    }
}
