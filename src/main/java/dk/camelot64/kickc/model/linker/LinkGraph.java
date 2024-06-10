package dk.camelot64.kickc.model.linker;

import java.util.*;

public class LinkGraph {
    private final LinkProcedures linkProcedures;
    private final LinkProcedureCalls procedureCalls;
    private final Map<String, LinkNode> nodeMap;

    public LinkGraph() {
        this.linkProcedures = new LinkProcedures();
        this.procedureCalls = new LinkProcedureCalls();
        this.nodeMap = new HashMap<>();
    }

    public Map<String, LinkNode> getNodeMap() {
        return nodeMap;
    }

    public void addProcedureCalls(LinkProcedureCalls procedureCalls) {
        for (String procedureName : procedureCalls.getProcedureNames()) {
            this.procedureCalls.addProcedureCalls(procedureName, procedureCalls.getProceduresCalled(procedureName));
        }
    }

    public void addProcedures(LinkProcedures procedures) {
        for (String procedureName : procedures.getProcedureNames()) {
            this.linkProcedures.addProcedure(procedureName, procedures.getProcedure(procedureName));
        }
    }

    public LinkProcedures getProcedures() {
        return this.linkProcedures;
    }

    public LinkNode buildCallGraph(String rootFunction) {
        return buildCallGraphRecursive(rootFunction);
    }

    private LinkNode buildCallGraphRecursive(String functionName) {
        if (nodeMap.containsKey(functionName)) {
            return nodeMap.get(functionName);
        }

        LinkProcedure procedure = linkProcedures.getProcedure(functionName);
        if(procedure != null) {
            procedure.setCalled(true);
            LinkNode node = new LinkNode(procedure);
            nodeMap.put(functionName, node);

            LinkProcedures called = procedureCalls.getProceduresCalled(functionName);
            if (called != null) {
                for (String calledFunction : called.getProcedureNames()) {
                    LinkNode childNode = buildCallGraphRecursive(calledFunction);
                    node.addCalledFunction(childNode);
                }
            }
            return node;
        }
        return null;
    }

    // New method for level-order traversal
    public List<LinkProcedures> levelOrderTraversal(String rootProcedure) {
        List<LinkProcedures> result = new LinkedList<>();
        if (!nodeMap.containsKey(rootProcedure)) {
            return result;
        }

        Queue<LinkNode> queue = new LinkedList<>();
        queue.add(nodeMap.get(rootProcedure));

        while (!queue.isEmpty()) {
            int levelSize = queue.size();
            LinkProcedures currentLevel = new LinkProcedures();

            for (int i = 0; i < levelSize; i++) {
                LinkNode currentNode = queue.poll();
                assert currentNode != null;
                currentLevel.addProcedure(currentNode.getProcedure().getName(), currentNode.getProcedure());

                queue.addAll(currentNode.getCalledProcedures());
            }

            result.add(currentLevel);
        }

        return result;
    }
}