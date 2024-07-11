package dk.camelot64.kickc.linker;

import dk.camelot64.kickc.model.Program;
import java.util.*;

/**
 * Represents the call graph for procedures in the linker.
 * This class is used to build and traverse the call graph of procedures.
 */
public class LinkGraph {

    /** The program being linked. */
    private final Program program;

    /** The procedure calls in the linker. */
    private final LinkProcedureCalls procedureCalls;

    /** A map of procedures to their corresponding nodes in the call graph. */
    private final Map<LinkProcedure, LinkProcedureNode> nodeMap;

    /**
     * Constructs a new LinkGraph instance with the specified program and libraries.
     *
     * @param program the program being linked
     * @param linkLibraries the libraries containing the procedures
     */
    public LinkGraph(Program program, LinkLibraries linkLibraries) {
        this.program = program;
        this.procedureCalls = new LinkProcedureCalls();
        this.nodeMap = new HashMap<>();
    }

    /**
     * Adds procedure calls to the call graph.
     *
     * @param procedureCalls the procedure calls to add
     */
    public void addProcedureCalls(LinkProcedureCalls procedureCalls) {
        for (String callerName : procedureCalls.getCallerNames()) {
            this.procedureCalls.addProcedureCalls(callerName, procedureCalls.getProceduresCalled(callerName));
        }
    }

    /**
     * Builds the call graph starting from the root procedure.
     *
     * @param rootProcedures the set of root procedures to start building the call graph from
     * @return the map of root nodes having each a the call graph, indexed by the root procedures.
     */
    public Map<LinkProcedure, LinkProcedureNode> buildCallGraphsFromRootProcedures(List<LinkProcedure> rootProcedures) {
        Map<LinkProcedure, LinkProcedureNode> callGraphs = new HashMap<>();
        List<LinkProcedure> removeRootProcedures = new ArrayList<>();
        for(LinkProcedure rootProcedure : rootProcedures) {
            LinkProcedureNode rootNode = buildCallGraphRecursive(rootProcedure);
            if(rootNode != null && (rootProcedure.getLinkProcedureName().equals("main") || rootProcedure.getLinkProcedureName().equals("__start") || rootProcedure.isInterrupt()) )
                callGraphs.put(rootProcedure, rootNode);
            else
                removeRootProcedures.add(rootProcedure);
        }
        rootProcedures.removeAll(removeRootProcedures);
        return callGraphs;
    }

    /**
     * Recursively builds the call graph for the given procedure.
     *
     * @param linkProcedure the procedure to build the call graph for
     * @return the node representing the procedure in the call graph
     */
    private LinkProcedureNode buildCallGraphRecursive(LinkProcedure linkProcedure) {
        // Check if the procedure is already in the node map
        if (nodeMap.containsKey(linkProcedure)) {
            return nodeMap.get(linkProcedure);
        }

        // If the procedure is not null, add it to the node map
        if(linkProcedure != null) {
            linkProcedure.setCalled(true); // Mark the procedure as called
            LinkProcedureNode node = new LinkProcedureNode(linkProcedure); // Create a new node for the procedure
            nodeMap.put(linkProcedure, node); // Add the procedure and its node to the node map

            // Get the procedures called by this procedure
            // TODO: check on potential name conflicts.
            LinkProcedures called = procedureCalls.getProceduresCalled(linkProcedure.getLinkProcedureLibraryName());
            if (called != null) {
                // Recursively add each called procedure to the call graph
                for (LinkProcedure calledLinkProcedure : called.getLinkProcedures()) {
                    LinkProcedureNode childNode = buildCallGraphRecursive(calledLinkProcedure);
                    node.addCalledProcedure(childNode); // Add the child node to the current node
                }
            }
            return node;
        }
        return null; // Return null if the procedure is null
    }

    /**
     * Identifies all root procedures (procedures that don't have a caller).
     *
     * This method is required because there are interrupts and other kind of procedures that
     * are not directly called by the main() C function, but are "set" to a function pointer,
     * using a function address reference and then later called through various means:
     *   - interrupt vectors
     *   - intrinsic procedures using pointer assigned procedures (like cputc).
     *
     * @return a list of root procedures
     */
    public List<LinkProcedure> getRootProcedures(LinkLibraries linkLibraries) {
        LinkedList<LinkProcedure> linkRootProcedures = procedureCalls.getCallerLinkProcedures(linkLibraries);
        List<LinkProcedure> allProcedures = new ArrayList<>(linkRootProcedures);
        List<LinkProcedure> calledProcedures = new ArrayList<>();

        // Collect all called procedures
        for (String callerName : procedureCalls.getCallerNames()) {
            LinkProcedures called = procedureCalls.getProceduresCalled(callerName);
            if (called != null && !called.getLinkProcedures().isEmpty()) {
                for(LinkProcedure linkProcedure : called.getLinkProcedures()) {
                    if(linkProcedure != null)
                        calledProcedures.add(linkProcedure);
                }
            }
        }

        // Root procedures are those that are not in the calledProcedures set
        allProcedures.removeAll(calledProcedures);

        return allProcedures;
    }


    /**
     * Perform for each root procedures a level-order traversal of the root procedure call graph.
     *
     * @param rootProcedures the list of root procedures to build the levelled graph for.
     */
    public TreeMap<String, List<LinkProcedures>> levelOrderTraversalRootProcedures(List<LinkProcedure> rootProcedures) {
        TreeMap<String, List<LinkProcedures>> levelledCallGraphs = new TreeMap<>();
        for(LinkProcedure rootProcedure : rootProcedures) {
            List<LinkProcedures> levelledCallGraph = levelOrderTraversal(rootProcedure, levelledCallGraphs);
            levelledCallGraphs.put(rootProcedure.getLinkProcedureLibraryName(), levelledCallGraph);
        }
        return levelledCallGraphs;
    }

    /**
     * Performs a level-order traversal of the call graph starting from the specified procedure.
     *
     * @param linkProcedure the procedure to start the traversal from
     * @return a list of procedures at each level of the call graph
     */
    public List<LinkProcedures> levelOrderTraversal(LinkProcedure linkProcedure, TreeMap<String, List<LinkProcedures>> levelledCallGraphs) {
        List<LinkProcedures> result = new LinkedList<>();
        if (linkProcedure == null || !nodeMap.containsKey(linkProcedure)) {
            return result;
        }

        Queue<TraversalNode> queue = new LinkedList<>();
        LinkProcedureNode startNode = nodeMap.get(linkProcedure);

        queue.add(new TraversalNode(startNode, new ArrayList<>())); // Start the traversal with the root node

        while (!queue.isEmpty()) {
            int levelSize = queue.size(); // Get the number of nodes at the current level
            LinkProcedures currentLevel = new LinkProcedures(program); // Create a new set for the current level
            List<LinkProcedureNode> currentLevelVisited = new ArrayList<>(); // Track visited nodes at the current level

            for (int i = 0; i < levelSize; i++) {
                TraversalNode traversalNode = queue.poll(); // Get the next node in the queue
                assert traversalNode != null;

                LinkProcedureNode currentNode = traversalNode.node;
                List<LinkProcedureNode> currentPath = traversalNode.path;

                // The below is are important checks.
                //   - currentNode should not be null and
                //   - We want to make sure that the procedure has not been seen yet
                //     as part of the other (nested) call graphs!
                assert currentNode != null;
                if(!currentLevelVisited.contains(currentNode))
                    currentLevel.addProcedure(currentNode.getProcedure()); // Add the procedure to the current level
                currentLevelVisited.add(currentNode); // Mark the node as visited

                // Add the child nodes to the queue if they haven't been visited in the current path
                for (LinkProcedureNode calledNode : currentNode.getCalledProcedures()) {
                    if (!currentPath.contains(calledNode)) {
                        List<LinkProcedureNode> newPath = new ArrayList<>(currentPath);
                        newPath.add(currentNode); // Add the current node to the path
                        queue.add(new TraversalNode(calledNode, newPath)); // Add the child node to the queue
                    }
                }
            }

            result.add(currentLevel); // Add the current level to the result
        }

        return result;
    }

    /**
     * Represents a node in the traversal queue.
     */
    private static class TraversalNode {
        /** The current node being traversed. */
        LinkProcedureNode node;

        /** The path of nodes leading to the current node. */
        List<LinkProcedureNode> path;

        /**
         * Constructs a new TraversalNode with the specified node and path.
         *
         * @param node the current node
         * @param path the path of nodes leading to the current node
         */
        TraversalNode(LinkProcedureNode node, List<LinkProcedureNode> path) {
            this.node = node;
            this.path = path;
        }
    }
}
