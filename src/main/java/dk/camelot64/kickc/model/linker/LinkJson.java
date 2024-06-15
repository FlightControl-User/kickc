package dk.camelot64.kickc.model.linker;

import dk.camelot64.kickc.model.Program;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

public class LinkJson extends LinkBase {
    ArrayList<LinkObjectFile> linkObjectFileMap;

    public LinkJson(Program program) {
        super(program);
        this.linkObjectFileMap = new ArrayList<>();
    }

    public void addLinkObjectFile(LinkObjectFile linkObjectFile) {
        this.linkObjectFileMap.add(linkObjectFile);
    }

    public ArrayList<LinkObjectFile> getLinkObjectFiles() {
        return this.linkObjectFileMap;
    }
}
