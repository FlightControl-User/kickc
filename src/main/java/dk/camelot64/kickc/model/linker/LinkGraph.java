package dk.camelot64.kickc.model.linker;

import dk.camelot64.kickc.model.Program;

import java.util.*;

public class LinkGraph extends LinkBase {
    private final LinkProcedures linkProcedures;
    private final LinkProcedureCalls procedureCalls;
    private final Map<LinkProcedure, LinkNode> nodeMap;

    public LinkGraph(Program program, LinkProcedures linkProcedures) {
        super(program);
        this.linkProcedures = linkProcedures;
        this.procedureCalls = new LinkProcedureCalls();
        this.nodeMap = new HashMap<>();
    }

    public Map<LinkProcedure, LinkNode> getNodeMap() {
        return nodeMap;
    }

    public void addProcedureCalls(LinkProcedureCalls procedureCalls) {
        for (LinkProcedure linkProcedure : procedureCalls.getLinkProcedures()) {
            this.procedureCalls.addProcedureCalls(linkProcedure, procedureCalls.getProceduresCalled(linkProcedure));
        }
    }

    public LinkProcedures getProcedures() {
        return this.linkProcedures;
    }

    public LinkNode buildCallGraph(LinkProcedure rootProcedure) {
        return buildCallGraphRecursive(rootProcedure);
    }

    private LinkNode buildCallGraphRecursive(LinkProcedure linkProcedure) {
        if (nodeMap.containsKey(linkProcedure)) {
            return nodeMap.get(linkProcedure);
        }

        if(linkProcedure != null) {
            linkProcedure.setCalled(true);
            LinkNode node = new LinkNode(linkProcedure);
            nodeMap.put(linkProcedure, node);

            LinkProcedures called = procedureCalls.getProceduresCalled(linkProcedure);
            if (called != null) {
                for (LinkProcedure calledLinkProcedure : called.getLinkProcedures()) {
                    LinkNode childNode = buildCallGraphRecursive(calledLinkProcedure);
                    node.addCalledFunction(childNode);
                }
            }
            return node;
        }
        return null;
    }

    // New method for level-order traversal
    public List<LinkProcedures> levelOrderTraversal(LinkProcedure linkProcedure) {
        List<LinkProcedures> result = new LinkedList<>();
        if (!nodeMap.containsKey(linkProcedure)) {
            return result;
        }

        Queue<LinkNode> queue = new LinkedList<>();
        Set<LinkNode> inCurrentPath = new HashSet<>();
        Set<LinkNode> fullyProcessed = new HashSet<>();
        LinkNode startNode = nodeMap.get(linkProcedure);

        queue.add(startNode);
        inCurrentPath.add(startNode);

        while (!queue.isEmpty()) {
            int levelSize = queue.size();
            LinkProcedures currentLevel = new LinkProcedures(program);

            for (int i = 0; i < levelSize; i++) {
                LinkNode currentNode = queue.poll();
                assert currentNode != null;
                currentLevel.addProcedure(currentNode.getProcedure());

                inCurrentPath.remove(currentNode);
                fullyProcessed.add(currentNode);

                for (LinkNode calledNode : currentNode.getCalledProcedures()) {
                    if (!inCurrentPath.contains(calledNode)) {
                        if (!fullyProcessed.contains(calledNode)) {
                            queue.add(calledNode);
                            inCurrentPath.add(calledNode);
                        }
                    }
                }
            }

            result.add(currentLevel);
            inCurrentPath.clear(); // Clear the path tracking set at the end of each level
        }

        return result;
    }
}