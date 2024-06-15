package dk.camelot64.kickc.model.linker;

import java.util.ArrayList;
import java.util.List;

public class LinkNode {
    private LinkProcedure linkProcedure;
    private List<LinkNode> calledProcedures;

    public LinkNode(LinkProcedure linkProcedure) {
        this.linkProcedure = linkProcedure;
        this.calledProcedures = new ArrayList<>();
    }

    public void addCalledFunction(LinkNode node) {
        calledProcedures.add(node);
    }

    public List<LinkNode> getCalledProcedures() {
        return calledProcedures;
    }

    public LinkProcedure getProcedure() {
        return linkProcedure;
    }

    @Override
    public String toString() {
        return linkProcedure.getLinkProcedureName();
    }
}
