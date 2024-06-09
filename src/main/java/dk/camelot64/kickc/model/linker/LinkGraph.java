package dk.camelot64.kickc.model.linker;

import dk.camelot64.cpufamily6502.CpuClobber;
import dk.camelot64.kickc.asm.AsmProgram;
import dk.camelot64.kickc.model.TargetPlatform;
import dk.camelot64.kickc.model.values.ScopeRef;

import java.util.*;

public class LinkGraph {
    private LinkProcedures linkProcedures;
    private LinkProcedureCalls procedureCalls;
    private Map<String, LinkNode> nodeMap;

    public LinkGraph() {
        this.linkProcedures = new LinkProcedures();
        this.procedureCalls = new LinkProcedureCalls();
        this.nodeMap = new HashMap<String, LinkNode>();
    }

    public LinkProcedureCalls getProcedureCalls() {
        return procedureCalls;
    }

    public Map<String, LinkNode> getNodeMap() {
        return nodeMap;
    }

    public void addProcedure(String procedureName, LinkProcedures calledProcedureNames) {
        procedureCalls.addProcedureCalls(procedureName, calledProcedureNames);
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

    public void setProcedureCalls(LinkProcedureCalls procedureCalls) {
        this.procedureCalls = procedureCalls;
    }

    public LinkNode buildCallGraph(String rootFunction) {
        return buildCallGraphRecursive(rootFunction);
    }

    private LinkNode buildCallGraphRecursive(String functionName) {
        if (nodeMap.containsKey(functionName)) {
            return nodeMap.get(functionName);
        }

        LinkProcedure procedure = linkProcedures.getProcedure(functionName);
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



    public AsmProgram generateAssembler(List<LinkProcedures> procedureLevels, TargetPlatform targetPlatform) {
        AsmProgram asm = new AsmProgram(targetPlatform.getCpu());
        for (LinkProcedures procedures : procedureLevels) {
            for (String procedureName : procedures.getProcedureNames()) {
                LinkProcedure procedure = procedures.getProcedure(procedureName);
                asm.startChunk(ScopeRef.ROOT, null, null, null);
                asm.addInlinedKickAsm(procedure.asmBegin, 0L, 0L, CpuClobber.CLOBBER_ALL);
                asm.addInlinedKickAsm(procedure.asmZp, 0L, 0L, CpuClobber.CLOBBER_ALL);
                asm.addInlinedKickAsm(procedure.asmBody, 0L, 0L, CpuClobber.CLOBBER_ALL);
            }
        }
        return asm;
    }

}