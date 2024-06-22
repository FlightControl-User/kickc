package dk.camelot64.kickc.model.linker;

import dk.camelot64.kickc.model.Program;
import java.util.*;

public class LinkGraph {

    private final Program program;
    private final LinkLibraryGlobals linkLibraryGlobals;
    private final LinkLibraryProcedures linkLibraryProcedures;
    private final LinkLibraries linkLibraries;
    private final LinkProcedureCalls procedureCalls;
    private final Map<LinkProcedure, LinkNode> nodeMap;
    private static final int ZP_START = 2;
    private static final int ZP_END = 255;
    private final Set<Integer> usedZeroPages;

    public LinkGraph(Program program, LinkLibraryGlobals linkLibraryGlobals, LinkLibraryProcedures linkLibraryProcedures, LinkLibraries linkLibraries) {
        this.program = program;
        this.linkLibraryGlobals = linkLibraryGlobals;
        this.linkLibraryProcedures = linkLibraryProcedures;
        this.linkLibraries = linkLibraries;
        this.procedureCalls = new LinkProcedureCalls();
        this.nodeMap = new HashMap<>();
        this.usedZeroPages = new HashSet<>();
    }

    public void mergeAndAllocate(LinkProcedure rootProcedure) {
        // Normalize zero-page addresses for all libraries
//        normalizeZeroPageAddresses();

        // Step 1: Merge Procedures and Global Variables
        Map<String, LinkProcedure> mergedProcedures = new HashMap<>();
        Map<String, LinkZeroPage> mergedGlobals = new HashMap<>();

        for (LinkGlobals globals : linkLibraryGlobals.getLinkLibraryGlobalsHashMap().values()) {
            mergedGlobals.putAll(globals.getZPs().getLinkZeroPages());
        }

        for (LinkLibrary linkLibrary : linkLibraries.getLibraries()) {
            for (LinkProcedure proc : linkLibraryProcedures.getLinkProcedures(linkLibrary).getLinkProcedures()) {
                mergedProcedures.put(proc.getLinkProcedureLibraryName(), proc);
            }
        }

        // Step 2: Allocate Zero-Page Addresses
        allocateZeroPagesForGlobals(mergedGlobals);
        allocateZeroPagesForProcedures(mergedProcedures, rootProcedure);
    }


    private void normalizeZeroPageAddresses() {
        for (LinkLibrary linkLibrary : linkLibraries.getLibraries()) {
            int currentAddress = ZP_START;
            HashMap<Integer, Integer> newLinkLibraryZeroPageAddresses = new HashMap<>();

            // Normalize globals
            LinkGlobals globals = linkLibraryGlobals.getLinkGlobals(linkLibrary);
            if (globals != null) {
                for (LinkZeroPage zp : globals.getZPs().getLinkZeroPages().values()) {
                    zp.setZp(currentAddress);
                    currentAddress += zp.getBytes();
                }
            }

            // Normalize procedures
            LinkProcedures procedures = linkLibraryProcedures.getLinkProcedures(linkLibrary);
            if (procedures != null) {
                for (LinkProcedure proc : procedures.getLinkProcedures()) {
                    for (String linkZeroPageLabel : proc.getZPs().getLinkZeroPages().keySet()) {
                        LinkZeroPage zp = proc.getZp(linkZeroPageLabel);
                        if (!newLinkLibraryZeroPageAddresses.containsKey(zp.getZp())) {
                            int originalAddress = zp.getZp();
                            proc.updateZeroPage(currentAddress, zp.getBytes(), linkZeroPageLabel);
                            // Track the original address to avoid reallocation
                            for (int i = 0; i < zp.getBytes(); i++) {
                                newLinkLibraryZeroPageAddresses.put(originalAddress + i, currentAddress);
                            }
                            currentAddress += zp.getBytes();
                        } else {
                            proc.updateZeroPage(newLinkLibraryZeroPageAddresses.get(zp.getZp()), zp.getBytes(), linkZeroPageLabel);
                        }
                    }
                }
            }
        }
    }


    private void allocateZeroPagesForGlobals(Map<String, LinkZeroPage> globals) {
        for (LinkZeroPage zpGlobal : globals.values()) {
            allocateZeroPage(zpGlobal);
        }
    }

    private void allocateZeroPagesForProcedures(Map<String, LinkProcedure> procedures, LinkProcedure rootProcedure) {

        // Get the call graph levels for all procedures
        List<LinkProcedures> levels = levelOrderTraversal(rootProcedure);

        // Process levels in reverse order
        Collections.reverse(levels);

        Map<LinkLibrary, Map<Integer, Integer>> allZeroPageAllocations = new HashMap<>();
        for(LinkLibrary linkLibrary : linkLibraries.getLibraries()) {
            allZeroPageAllocations.put(linkLibrary, new HashMap<>());
        }

        int currentLevel = levels.size()-1;
        for (LinkProcedures level : levels) {
            // Temporary zero-page usage set for the current level
            Set<Integer> tempUsedZeroPages = new HashSet<>(usedZeroPages);
            for (LinkLibrary linkLibrary : linkLibraries.getLibraries()) {
                Map<Integer, Integer> linkLibraryZeroPageAllocations = allZeroPageAllocations.get(linkLibrary);
                for (LinkProcedure proc : level.getLinkProcedures()) {
                    if ((proc.getLinkLibraryName() == null && linkLibrary.getLibraryName() == null) ||
                            (proc.getLinkLibraryName() != null && proc.getLinkLibraryName().equals(linkLibrary.getLibraryName()))) {
                        if(!proc.isAllocatedLevel()) {
                            updateZeroPageAllocationsForProcedure(proc, linkLibraryZeroPageAllocations, tempUsedZeroPages);
                            proc.setAllocatedLevel(currentLevel);
                        }
                    }
                }
            }
            // Update the global usedZeroPages set after processing the level
            usedZeroPages.addAll(tempUsedZeroPages);
            currentLevel--;
        }
    }

    private void updateZeroPageAllocationsForProcedure(LinkProcedure proc, Map<Integer, Integer> linkLibraryZeroPageAllocations, Set<Integer> tempUsedZeroPages) {

        Set<Integer> procedureUsedZeroPages = new HashSet<>();

        for (String linkZeroPageLabel : proc.getZPs().getLinkZeroPages().keySet()) {

            LinkZeroPage zp = proc.getZp(linkZeroPageLabel);
            int requiredBytes = zp.getBytes();
            int originalAddress = zp.getZp();

            if (linkLibraryZeroPageAllocations.containsKey(zp.getZp())) {
                int oldZeroPageAddress = zp.getZp();
                int newZeroPageAddress = linkLibraryZeroPageAllocations.get(oldZeroPageAddress);
//                int newZeroPageAddress = findFreeZeroPage(requiredBytes, procedureUsedZeroPages);
                proc.updateZeroPage(newZeroPageAddress, requiredBytes, linkZeroPageLabel);
                for (int i = 0; i < requiredBytes; i++) {
                    int procedureUsedZeroPageAddress = newZeroPageAddress + i;
                    procedureUsedZeroPages.add(procedureUsedZeroPageAddress);
                    tempUsedZeroPages.add(procedureUsedZeroPageAddress);
                }
            } else {
                int newZeroPageAddress = findFreeZeroPage(requiredBytes, tempUsedZeroPages);
                proc.updateZeroPage(newZeroPageAddress, requiredBytes, linkZeroPageLabel);

                // Mark the allocated addresses as used and track them
                for (int i = 0; i < requiredBytes; i++) {
                    int procedureUsedZeroPageAddress = newZeroPageAddress + i;
                    linkLibraryZeroPageAllocations.put(originalAddress + i, newZeroPageAddress + i);

                    // tempUsedZeroPages will only add zeropage if not already added.
                    procedureUsedZeroPages.add(procedureUsedZeroPageAddress);
                    tempUsedZeroPages.add(procedureUsedZeroPageAddress);
                }
            }
        }
    }

    private int findFreeZeroPage(int requiredBytes, Set<Integer> tempUsedZeroPages) {
        for (int address = ZP_START; address + requiredBytes - 1 <= ZP_END; address++) {
            boolean isFree = true;
            for (int i = 0; i < requiredBytes; i++) {
                if (usedZeroPages.contains(address + i) || tempUsedZeroPages.contains(address + i)) {
                    isFree = false;
                    break;
                }
            }
            if (isFree) {
                return address;
            }
        }
        throw new RuntimeException("Insufficient zero-page memory available for allocation.");
    }

    private void allocateZeroPage(LinkZeroPage zp) {
        int requiredBytes = zp.getBytes();
        int address = findFreeZeroPage(requiredBytes, new HashSet<>());
        zp.setZp(address);

        // Mark the allocated addresses as used
        for (int i = 0; i < requiredBytes; i++) {
            usedZeroPages.add(address + i);
        }
    }

    public void addProcedureCalls(LinkProcedureCalls procedureCalls) {
        for (LinkProcedure linkProcedure : procedureCalls.getLinkProcedures()) {
            this.procedureCalls.addProcedureCalls(linkProcedure, procedureCalls.getProceduresCalled(linkProcedure));
        }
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

    public List<LinkProcedures> levelOrderTraversal(LinkProcedure linkProcedure) {
        List<LinkProcedures> result = new LinkedList<>();
        if (linkProcedure == null || !nodeMap.containsKey(linkProcedure)) {
            return result;
        }

        Queue<TraversalNode> queue = new LinkedList<>();
        LinkNode startNode = nodeMap.get(linkProcedure);

        queue.add(new TraversalNode(startNode, new HashSet<>()));

        while (!queue.isEmpty()) {
            int levelSize = queue.size();
            LinkProcedures currentLevel = new LinkProcedures(program);
            Set<LinkNode> currentLevelVisited = new HashSet<>();

            for (int i = 0; i < levelSize; i++) {
                TraversalNode traversalNode = queue.poll();
                LinkNode currentNode = traversalNode.node;
                Set<LinkNode> currentPath = traversalNode.path;

                assert currentNode != null;
                currentLevel.addProcedure(currentNode.getProcedure());
                currentLevelVisited.add(currentNode);

                for (LinkNode calledNode : currentNode.getCalledProcedures()) {
                    if (!currentPath.contains(calledNode)) {
                        Set<LinkNode> newPath = new HashSet<>(currentPath);
                        newPath.add(currentNode);
                        queue.add(new TraversalNode(calledNode, newPath));
                    }
                }
            }

            result.add(currentLevel);
        }

        return result;
    }

    private static class TraversalNode {
        LinkNode node;
        Set<LinkNode> path;

        TraversalNode(LinkNode node, Set<LinkNode> path) {
            this.node = node;
            this.path = path;
        }
    }
}
