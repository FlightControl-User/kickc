package dk.camelot64.kickc.model.linker;

import dk.camelot64.kickc.model.Program;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class LinkZeroPages {
    Map<String, LinkZeroPage> linkZeroPages;
    int ZPSize;

    public LinkZeroPages() {
        this.linkZeroPages = new HashMap<>();
    }

    public LinkZeroPages(Map<String, LinkZeroPage> linkZeroPages) {
        this.linkZeroPages = linkZeroPages;
    }

    public LinkZeroPages addLinkZeroPage(String linkZeroPageLabel, LinkZeroPage linkZeroPage) {
        linkZeroPages.put(linkZeroPageLabel, linkZeroPage);
        return this;
    }

    public LinkZeroPages removeLinkZeroPage(String linkZeroPageLabel) {
        linkZeroPages.remove(linkZeroPageLabel);
        return this;
    }

    public LinkZeroPage getLinkZeroPage(String linkZeroPageLabel) {
        return linkZeroPages.get(linkZeroPageLabel);
    }

    public Map<String, LinkZeroPage> getLinkZeroPages() {
        return linkZeroPages;
    }

    public void setLinkZeroPages(HashMap<String, LinkZeroPage> linkZeroPages) {
        this.linkZeroPages = linkZeroPages;
    }

    public int getZPSize() {
        return ZPSize;
    }

    public void setZPSize(int ZPSize) {
        this.ZPSize = ZPSize;
    }

    @Override
    public String toString() {
        StringBuilder str = new StringBuilder();
        String sep = "";
        str.append("(");
        for(LinkZeroPage linkZeroPage: linkZeroPages.values()) {
            str.append(sep).append(linkZeroPage.toString());
            if(sep.isEmpty()) sep = ",";
        }
        str.append(")");
        return str.toString();
    }
}
