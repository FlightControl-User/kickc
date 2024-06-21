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
    private static final int ZP_START = 0;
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

    public void mergeAndAllocate() {
        // Normalize zero-page addresses for all libraries
        normalizeZeroPageAddresses();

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

        // Step 2: Reallocate Zero-Page Addresses
        allocateZeroPagesForGlobals(mergedGlobals);
        allocateZeroPagesForProcedures(mergedProcedures);
    }

    private void normalizeZeroPageAddresses() {
        for (LinkLibrary linkLibrary : linkLibraries.getLibraries()) {
            int currentAddress = ZP_START;
            Set<Integer> updatedAddresses = new HashSet<>();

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
                    for (LinkZeroPage zp : proc.getZPs().getLinkZeroPages().values()) {
                        if (!updatedAddresses.contains(zp.getZp())) {
                            int originalAddress = zp.getZp();
                            zp.setZp(currentAddress);

                            // Track the original address to avoid reallocation
                            for (int i = 0; i < zp.getBytes(); i++) {
                                updatedAddresses.add(originalAddress + i);
                            }

                            // Baseline zero-page allocation for all procedures in the same library using the same original zero-page address
                            baselineZeroPageAllocationForLibrary(linkLibrary, originalAddress, currentAddress, zp.getBytes());

                            currentAddress += zp.getBytes();
                        }
                    }
                }
            }
        }
    }

    private void baselineZeroPageAllocationForLibrary(LinkLibrary linkLibrary, int originalAddress, int newAddress, int bytes) {
        LinkProcedures procedures = linkLibraryProcedures.getLinkProcedures(linkLibrary);
        if (procedures != null) {
            for (LinkProcedure proc : procedures.getLinkProcedures()) {
                for (LinkZeroPage zp : proc.getZPs().getLinkZeroPages().values()) {
                    if (zp.getZp() == originalAddress) {
                        zp.setZp(newAddress);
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

    private void allocateZeroPagesForProcedures(Map<String, LinkProcedure> procedures) {
        Map<LinkLibrary, Map<Integer, Integer>> libraryZeroPageAllocations = new HashMap<>();

        for (LinkLibrary linkLibrary : linkLibraries.getLibraries()) {
            libraryZeroPageAllocations.put(linkLibrary, new HashMap<>());
            for (LinkProcedure proc : linkLibraryProcedures.getLinkProcedures(linkLibrary).getLinkProcedures()) {
                updateZeroPageAllocationsForProcedure(proc, libraryZeroPageAllocations.get(linkLibrary));
            }
        }
    }

    private void updateZeroPageAllocationsForProcedure(LinkProcedure proc, Map<Integer, Integer> zeroPageAllocations) {
        for (LinkZeroPage zp : proc.getZPs().getLinkZeroPages().values()) {
            if (zeroPageAllocations.containsKey(zp.getZp())) {
                int newAddress = zeroPageAllocations.get(zp.getZp());
                zp.setZp(newAddress);
            } else {
                int requiredBytes = zp.getBytes();
                int address = findFreeZeroPage(requiredBytes);
                int originalAddress = zp.getZp();
                zp.setZp(address);

                // Mark the allocated addresses as used and track them
                for (int i = 0; i < requiredBytes; i++) {
                    usedZeroPages.add(address + i);
                    zeroPageAllocations.put(originalAddress + i, address + i);
                }

                // Propagate the updated zero-page allocations to nested procedures within the same library
                propagateZeroPageAllocation(proc.getLinkLibraryName(), originalAddress, address, requiredBytes, zeroPageAllocations);
            }
        }
    }

    private void propagateZeroPageAllocation(String libraryName, int originalAddress, int newAddress, int requiredBytes, Map<Integer, Integer> zeroPageAllocations) {
        LinkLibrary linkLibrary = linkLibraries.getLinkLibrary(libraryName);
        if (linkLibrary != null) {
            for (LinkProcedure proc : linkLibraryProcedures.getLinkProcedures(linkLibrary).getLinkProcedures()) {
                for (LinkZeroPage nestedZp : proc.getZPs().getLinkZeroPages().values()) {
                    if (zeroPageAllocations.containsKey(nestedZp.getZp())) {
                        nestedZp.setZp(zeroPageAllocations.get(nestedZp.getZp()));
                    } else if (nestedZp.getZp() == originalAddress) {
                        nestedZp.setZp(newAddress);
                        for (int i = 0; i < requiredBytes; i++) {
                            zeroPageAllocations.put(originalAddress + i, newAddress + i);
                        }
                    }
                }
            }
        }
    }

    private int findFreeZeroPage(int requiredBytes) {
        for (int address = ZP_START; address + requiredBytes - 1 <= ZP_END; address++) {
            boolean isFree = true;
            for (int i = 0; i < requiredBytes; i++) {
                if (usedZeroPages.contains(address + i)) {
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
        int address = findFreeZeroPage(requiredBytes);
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
