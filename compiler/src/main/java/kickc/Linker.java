package kickc;

import kickc.cpu.CpuClobber;
import kickc.asm.AsmFormat;
import kickc.asm.AsmProgram;
import kickc.linker.*;
import kickc.model.CompileError;
import kickc.model.Program;
import kickc.model.values.ScopeRef;

import java.io.File;
import java.nio.file.Path;
import java.util.*;

/**
 * Performs KickC compilation and optimizations.
 */
public class Linker {

    private final Program program;
    private final LinkLibraries linkLibraries;
    private final LinkProcedures linkProcedures;
    private LinkPlatform linkPlatform;
    private LinkUpstart linkUpstart;
    private final LinkJson linkJson;

    // Match Pass4RegistersFinalize for relocatable variables and scratch.
    // Explicit bindings may still target $00 or $01.
    private static final int ZP_START = 2;
    private static final int ZP_END = 255;
    private final Set<Integer> allocatedZps;

    private LinkLibrary linkExportLibrary;

    /**
     * Constructs a new Linker instance with the specified program.
     *
     * @param program the program to be linked
     */
    public Linker(Program program) {
        this.program = program;
        this.linkLibraries = new LinkLibraries();
        this.linkJson = new LinkJson(program);
        this.linkProcedures = new LinkProcedures(program);
        this.allocatedZps = new HashSet<>();
        this.linkPlatform = null;
        this.linkExportLibrary = null;
    }

    /**
     * Allocates zero-page memory for reserved zero-page memory.
     */
    private void allocateReservedZeroPages() {
        for (LinkLibrary linkLibrary : linkLibraries.getLibraries()) {
            // Allocate the reserved zero-page addresses from each library.
            for (Integer zpAddress : linkLibrary.getLinkReservedZpAddresses().valuesLinkZpAddresses()) {
                if(!allocatedZps.contains(zpAddress))
                    allocateZeroPageAddress(zpAddress);
            }
        }
    }

    /**
     * Allocates any hardcoded zero-page memory. Such memory addresses are flagged as used.
     */
    private void allocateHardcodedZeroPages() {
        for (LinkLibrary linkLibrary : linkLibraries.getLibraries()) {
            // Allocate the reserved zero-page addresses from each library.
            for (LinkZpVariable zpGlobalVariable : linkLibrary.getLinkGlobalsZpVariables()) {
                if (zpGlobalVariable.isHardcoded())
                    hardcodeZeroPageVariable(zpGlobalVariable);
            }

            for (LinkProcedure linkProcedure : linkLibrary.getLinkProcedures().getLinkProcedures()) {
                for (LinkZpVariable zpProcedureVariable : linkProcedure.getZpVariables().getLinkZpVariables().values()) {
                    if (zpProcedureVariable.isHardcoded())
                        hardcodeZeroPageVariable(zpProcedureVariable);
                }
            }
        }
    }

    /**
     * Relocate each object's globals, keeping coalesced aliases at the same address.
     * Procedure locals can share these slots when the compiler has elided a copy.
     */
    private Map<LinkLibrary, Map<Integer, Integer>> allocateGlobalVariablesZeroPages() {
        Map<LinkLibrary, Map<Integer, Integer>> globals = new HashMap<>();
        for (LinkLibrary linkLibrary : linkLibraries.getLibraries()) {
            Map<Integer, Integer> relocated = new HashMap<>();
            globals.put(linkLibrary, relocated);
            for (LinkZpVariable zpGlobalVariable : linkLibrary.getLinkGlobalsZpVariables()) {
                if (zpGlobalVariable.isHardcoded()) continue;
                int oldAddress = zpGlobalVariable.getAddress();
                if (relocated.containsKey(oldAddress)) {
                    zpGlobalVariable.setAddress(relocated.get(oldAddress));
                } else {
                    allocateZeroPageVariable(zpGlobalVariable);
                    for (int i = 0; i < zpGlobalVariable.getSize(); i++)
                        relocated.put(oldAddress + i, zpGlobalVariable.getAddress() + i);
                }
            }
        }
        return globals;
    }

    /**
     * Allocates zero-page memory for procedures, considering call graph levels.
     *
     * @param levels the call graph levels of procedures
     * @param globals object-relative addresses already relocated for global variables
     */
    private void allocateProceduresZeroPages(List<LinkProcedures> levels, Map<LinkLibrary, Map<Integer, Integer>> globals) {
        // Process levels in reverse order
        Collections.reverse(levels);

        Map<LinkLibrary, Map<Integer, Integer>> allZeroPageAllocations = new HashMap<>();
        for (LinkLibrary linkLibrary : linkLibraries.getLibraries()) {
            allZeroPageAllocations.put(linkLibrary, new HashMap<>(globals.get(linkLibrary)));
        }

        int currentLevel = levels.size() - 1;
        for (LinkProcedures level : levels) {
            // Temporary zero-page usage set for the current level
            List<Integer> tempUsedZeroPages = new ArrayList<>(allocatedZps);
            for (LinkLibrary linkLibrary : linkLibraries.getLibraries()) {
                Map<Integer, Integer> linkLibraryZeroPageAllocations = allZeroPageAllocations.get(linkLibrary);
                for (LinkProcedure proc : level.getLinkProcedures()) {
                    if ((proc.getLinkLibraryName() == null && linkLibrary.getLibraryName() == null) ||
                            (proc.getLinkLibraryName() != null && proc.getLinkLibraryName().equals(linkLibrary.getLibraryName()))) {
                        if (!proc.isAllocatedLevel()) {
                            updateZeroPageAllocationsForProcedure(proc, linkLibraryZeroPageAllocations, tempUsedZeroPages);
                            proc.setAllocatedLevel(currentLevel);
                        }
                    }
                }
            }
            // Update the global usedZeroPages set after processing the level
            allocatedZps.addAll(tempUsedZeroPages);
            currentLevel--;
        }
    }

    /**
     * Updates zero-page allocations for a specific procedure.
     * This method ensures that the procedure's zero-page variables are allocated in memory,
     * considering the zero-page allocations for the link library and the temporary set of used zero pages.
     *
     * @param proc                     the procedure to update
     * @param linkLibraryZpAllocations the zero-page allocations for the link library
     * @param libraryZpsUsed           the temporary set of used zero pages for the current level
     */
    private void updateZeroPageAllocationsForProcedure(LinkProcedure proc, Map<Integer, Integer> linkLibraryZpAllocations, List<Integer> libraryZpsUsed) {

        // Iterate over each zero-page variable in the procedure
        for (LinkZpVariable zpVariable : proc.getZpVariables().getLinkZpVariables().values()) {

            if(!zpVariable.isHardcoded()) {
                // Retrieve the zero-page variable and its properties
                int oldZpVariableSize = zpVariable.getSize();
                int oldZpVariableAddress = zpVariable.getAddress();

                // Check if the zero-page variable is already allocated in the link library
                if (linkLibraryZpAllocations.containsKey(zpVariable.getAddress())) {

                    // The zero-page variable has been allocated before; reuse the allocation
                    int newZpVariableAddress = linkLibraryZpAllocations.get(oldZpVariableAddress);

                    // Update the procedure's zero-page variable to the new address
                    proc.updateZpVariableAddress(zpVariable, newZpVariableAddress);

                    // Mark the new zero-page addresses as used
                    for (int i = 0; i < oldZpVariableSize; i++) {
                        int newProcedureZpAddress = newZpVariableAddress + i;
                        libraryZpsUsed.add(newProcedureZpAddress);
                    }

                } else {

                    // The zero-page variable has not been allocated before; find a free zero-page address
                    int newZpVariableAddress = findFreeZeroPage(oldZpVariableSize, libraryZpsUsed);

                    // Update the procedure's zero-page variable to the new address
                    proc.updateZpVariableAddress(zpVariable, newZpVariableAddress);

                    // Mark the allocated addresses as used and track them
                    for (int i = 0; i < oldZpVariableSize; i++) {
                        int newProcedureZpAddress = newZpVariableAddress + i;
                        int oldProcedureZpAddress = oldZpVariableAddress + i;
                        linkLibraryZpAllocations.put(oldProcedureZpAddress, newProcedureZpAddress);
                        libraryZpsUsed.add(newProcedureZpAddress);
                    }
                }
            }
        }

    }

    /**
     * Validates that every {@code unresolved_externs} entry across all loaded {@code .o} files
     * is satisfied by exactly one exported procedure across all loaded libraries.
     *
     * <p>See [AOT-UNRESOLVED-01], [AOT-LINK-PHASE-01] (AOT4).
     *
     * @param objectFiles the loaded object files whose {@code unresolved_externs} sections are checked
     * @throws CompileError if any extern is missing or matched by more than one export
     */
    private void validateUnresolvedExterns(List<LinkObjectFile> objectFiles) {
        // Build name → export-count map across all libraries
        Map<String, Integer> exportCounts = new HashMap<>();
        for (LinkLibrary lib : linkLibraries.getLibraries()) {
            if (lib.getLinkProcedures() == null) continue;
            for (LinkProcedure proc : lib.getLinkProcedures().getLinkProcedures()) {
                if (proc.isExported()) {
                    exportCounts.merge(proc.getLinkProcedureName(), 1, Integer::sum);
                }
            }
        }
        // Collect all unresolved externs and validate
        List<LinkObjectFile.UnresolvedExtern> allExterns = new ArrayList<>();
        for (LinkObjectFile objectFile : objectFiles) {
            allExterns.addAll(objectFile.parseUnresolvedExterns());
        }
        validateUnresolvedExternsImpl(exportCounts, allExterns);
    }

    /**
     * Package-private static helper that performs unresolved-extern cross-checking.
     *
     * <p>Exposed at package scope so that unit tests in {@code kickc}
     * can exercise the validation logic directly without running the full link phase.
     *
     * @param exportCounts      map of exported procedure name → number of libraries that export it
     * @param unresolvedExterns the flat list of unresolved-extern entries to validate
     * @throws CompileError if any extern is not satisfied (count == 0) or ambiguous (count &gt; 1)
     */
    static void validateUnresolvedExternsImpl(
            Map<String, Integer> exportCounts,
            List<LinkObjectFile.UnresolvedExtern> unresolvedExterns) {
        for (LinkObjectFile.UnresolvedExtern extern : unresolvedExterns) {
            String name = extern.getName();
            int count = exportCounts.getOrDefault(name, 0);
            if (count == 0) {
                String sig = extern.getTypeSignature() != null
                        ? " (expected signature: " + extern.getTypeSignature() + ")"
                        : "";
                throw new CompileError(
                        "Link error: unresolved extern '" + name + "' — no loaded library exports this function." + sig);
            }
            if (count > 1) {
                throw new CompileError(
                        "Link error: unresolved extern '" + name + "' is ambiguous — exported by " + count + " different libraries.");
            }
        }
    }

    /**
     * Finds a free zero-page address that can accommodate the required bytes.
     *
     * @param requiredBytes     the number of bytes required
     * @param tempUsedZeroPages the temporary set of used zero pages
     * @return the starting address of the allocated zero-page memory
     */
    private int findFreeZeroPage(int requiredBytes, List<Integer> tempUsedZeroPages) {
        for (int address = ZP_START; address + requiredBytes - 1 <= ZP_END; address++) {
            boolean isFree = true;
            for (int i = 0; i < requiredBytes; i++) {
                if (allocatedZps.contains(address + i) || tempUsedZeroPages.contains(address + i)) {
                    isFree = false;
                    break;
                }
            }
            if (isFree) {
                return address;
            }
        }
        throw new CompileError("Insufficient zero-page memory for " + requiredBytes + " consecutive bytes at link time.");
    }

    /**
     * Allocates zero-page memory for a specific zero-page address.
     *
     * @param zpAddress the zero-page address to allocate
     */
    private void allocateZeroPageAddress(Integer zpAddress) {
        // Mark the allocated addresses as used
        allocatedZps.add(zpAddress);
    }

    /**
     * Allocates zero-page memory for a specific zero-page variable.
     *
     * @param zpVariable the zero-page variable to allocate
     */
    private void allocateZeroPageVariable(LinkZpVariable zpVariable) {
        if (!zpVariable.isHardcoded()) {
            int requiredBytes = zpVariable.getSize();
            int address = findFreeZeroPage(requiredBytes, new ArrayList<>());
            zpVariable.setAddress(address);

            // Mark the allocated addresses as used
            for (int i = 0; i < requiredBytes; i++) {
                allocatedZps.add(address + i);
            }
        } else {
            throw new CompileError("This zero page variable has a hardcoded zero page address and cannot be allocated to an other zero page address: " + zpVariable.getFullLabel());
        }
    }

    /**
     * Hardcode zero-page memory for a specific zero-page variable.
     *
     * @param zpVariable the hardcoded zero-page variable to allocate
     */
    private void hardcodeZeroPageVariable(LinkZpVariable zpVariable) {
        if (zpVariable.isHardcoded()) {
            int requiredBytes = zpVariable.getSize();
            int address = zpVariable.getAddress();
            if (!allocatedZps.contains(address) || program.getReservedZps().contains(address)) {
                // Mark the hardcoded zero-page addresses as used
                for (int i = 0; i < requiredBytes; i++) {
                    allocatedZps.add(address + i);
                }
            } else {
                throw new CompileError("This zero page variable is conflicting with an already allocated zero page address in an other library: " + zpVariable.getFullLabel());
            }
        } else {
            throw new CompileError("This zero page variable does not have a hardcoded zero page address: " + zpVariable.getFullLabel());
        }
    }

    /**
     * Sets the compile log for the linker.
     *
     * @param compileLog the compile log to set
     */
    public void setLog(CompileLog compileLog) {
        program.setLog(compileLog);
    }

    /**
     * Gets the compile log associated with the program.
     *
     * @return the compile log
     */
    public CompileLog getLog() {
        return program.getLog();
    }

    /**
     * Sets the upstart code for the linker.
     *
     * @param linkUpstart the upstart code to set
     */
    public void setLinkUpstart(LinkUpstart linkUpstart) {
        this.linkUpstart = linkUpstart;
    }

    /**
     * Sets the platform information for the linker.
     *
     * @param linkPlatform the platform information to set
     */
    public void setLinkPlatform(LinkPlatform linkPlatform) {
        this.linkPlatform = linkPlatform;
    }


    /**
     * Set the output of the linkage. If it is a library then there shall be no .prg.
     * For this, on program level the library name must be set.
     * @param linkLibrary The link library containing the name of the library.
     */
    public void setExportLibrary(LinkLibrary linkLibrary) {
        if(linkLibrary.getLibraryName() != null)
            // If the object file contains a library, and it is the first object file,
            // then we register on linker level that the artefact of the linkage is a library,
            // and not a program. Thus, there won't be any .prg created later on in KickC.java.
            this.linkExportLibrary = linkLibrary;
    }

    /**
     * If the main artefact of the linkage is an export library
     * @return true if an export library, otherwise false.
     */
    public boolean isExportLibrary() {
        return this.linkExportLibrary != null;
    }

    /**
     * Gets the maximum zero-page address used by the specified zero-page variables.
     *
     * @param zpVariables the zero-page variables
     * @return the maximum zero-page address used
     */
    public Integer getMaxZp(LinkZpVariables zpVariables) {
        int maxZp = -1;
        for (String label : zpVariables.getLinkZpVariables().keySet()) {
            Integer zp = zpVariables.getLinkZpVariable(label).getAddress();
            if (zp != null && zp > maxZp)
                maxZp = zpVariables.getLinkZpVariable(label).getAddress() + zpVariables.getLinkZpVariable(label).getSize() - 1;
        }
        return maxZp;
    }

    /**
     * Gets the minimum zero-page address used by the specified zero-page variables.
     *
     * @param zpVariables the zero-page variables
     * @return the minimum zero-page address used
     */
    public Integer getMinZp(LinkZpVariables zpVariables) {
        int minZp = 256;
        for (String label : zpVariables.getLinkZpVariables().keySet()) {
            Integer zp = zpVariables.getLinkZpVariable(label).getAddress();
            if (zp != null && zp < minZp)
                minZp = zp;
        }
        return minZp;
    }

    /**
     * Gets the maximum linked zero-page address used by all linked globals and procedures.
     *
     * @return the maximum linked zero-page address, or {@code null} if no linked ZP variables exist
     */
    public Integer getLinkedZpMaxRegister() {
        int maxZp = -1;
        for (LinkLibrary linkLibrary : linkLibraries.getLibraries()) {
            maxZp = Math.max(maxZp, maxZp(linkLibrary.getLinkGlobalsZpVariables()));
            LinkProcedures procedures = linkLibrary.getLinkProcedures();
            if (procedures == null) continue;
            for (LinkProcedure procedure : procedures.getLinkProcedures()) {
                maxZp = Math.max(maxZp, maxZp(procedure.getZpVariables().getLinkZpVariables().values()));
            }
        }
        return maxZp < 0 ? null : maxZp;
    }

    /**
     * Gets the total number of linked zero-page bytes used by all linked globals and procedures.
     *
     * @return the number of linked zero-page bytes, or {@code null} if no linked ZP variables exist
     */
    public Integer getLinkedZpBytes() {
        // Preserve the existing metric across all procedures in the object files.
        Set<Integer> usedBytes = collectZpAddresses(false);
        return usedBytes.isEmpty() ? null : usedBytes.size();
    }

    /**
     * Exact post-link addresses of zero-page variables, including all bytes of
     * overlapping allocations. Reserved but unallocated addresses are excluded.
     */
    public Set<Integer> getLinkedZpAddresses() {
        return Set.copyOf(collectZpAddresses(true));
    }

    private Set<Integer> collectZpAddresses(boolean emittedOnly) {
        Set<Integer> usedBytes = new HashSet<>();
        for (LinkLibrary linkLibrary : linkLibraries.getLibraries()) {
            addZpUsage(usedBytes, linkLibrary.getLinkGlobalsZpVariables());
            LinkProcedures procedures = linkLibrary.getLinkProcedures();
            if (procedures == null) continue;
            for (LinkProcedure procedure : procedures.getLinkProcedures()) {
                if (emittedOnly && !isEmitted(procedure)) continue;
                addZpUsage(usedBytes, procedure.getZpVariables().getLinkZpVariables().values());
            }
        }
        return usedBytes;
    }

    private boolean isEmitted(LinkProcedure procedure) {
        return isExportLibrary() || procedure.isCalled() || procedure.isInterrupt();
    }

    private static int maxZp(Collection<LinkZpVariable> zpVariables) {
        int maxZp = -1;
        if (zpVariables == null) return maxZp;
        for (LinkZpVariable variable : zpVariables) {
            if (variable == null || variable.getAddress() == null || variable.getSize() == null) continue;
            maxZp = Math.max(maxZp, variable.getAddress() + variable.getSize() - 1);
        }
        return maxZp;
    }

    private static void addZpUsage(Set<Integer> usedBytes, Collection<LinkZpVariable> zpVariables) {
        if (usedBytes == null || zpVariables == null) return;
        for (LinkZpVariable variable : zpVariables) {
            if (variable == null || variable.getAddress() == null || variable.getSize() == null) continue;
            for (int i = 0; i < variable.getSize(); i++) {
                usedBytes.add(variable.getAddress() + i);
            }
        }
    }

    /**
     * Prints the zero-page usage of procedures at different levels.
     *
     * @param procedureLevels the levels of procedures in the call graph
     * @param isCalled        true if the list should represent the called procedures after graph analysis.
     */
    public void logProcedureZeroPageUsagePerCallLevel(List<LinkProcedures> procedureLevels, boolean isCalled) {
        int level = 0;

        Collections.reverse(procedureLevels);

        if (getLog().isVerboseLink())
            getLog().append("\nProcedures zero-page usage: [$zp(-$zp)]:(library.)procedure - ([$zp(-$zp)]:parameters})");

        for (LinkProcedures linkProcedures : procedureLevels) {

            String indentation = "  ".repeat(level);
            int maxZPUsage = -1;
            int minZPUsage = 256;

            if (getLog().isVerboseLink())
                getLog().append("\nProcedures level " + level + ":");
            for (LinkProcedure linkProcedure : linkProcedures.getLinkProcedures()) {
                if (!isCalled || linkProcedure.isCalled()) {
                    StringBuilder zpText = new StringBuilder();
                    for (String linkZeroPageLabel : linkProcedure.getZpVariables().getLinkZpVariables().keySet()) {
                        Integer zp = linkProcedure.getZpVariable(linkZeroPageLabel).getAddress();
                        Integer bytes = linkProcedure.getZpVariable(linkZeroPageLabel).getSize();
                        if (bytes == 1)
                            zpText.append("[").append(AsmFormat.getAsmNumber(zp)).append("]:").append(linkZeroPageLabel).append(" ");
                        else
                            zpText.append("[").append(AsmFormat.getAsmNumber(zp)).append("-").append(AsmFormat.getAsmNumber(zp + bytes - 1)).append("]:").append(linkZeroPageLabel).append(" ");
                    }
                    Integer maxZP = getMaxZp(linkProcedure.getZpVariables());
                    Integer minZP = getMinZp(linkProcedure.getZpVariables());
                    maxZPUsage = Math.max(maxZPUsage, maxZP);
                    minZPUsage = Math.min(minZPUsage, minZP);
                    if (maxZP == -1) maxZP = 0;
                    if (minZP == 256) minZP = 0;
                    if (getLog().isVerboseLink())
                        getLog().append(indentation + "(" + linkProcedure.getAllocatedLevel() + ") " + "[" + AsmFormat.getAsmNumber(minZP) + "-" + AsmFormat.getAsmNumber(maxZP) + "]:" + linkProcedure.getLinkProcedureLibraryName() + (!zpText.isEmpty() ? " - " + zpText : ""));
                }
            }
            level++;
        }
    }

    /**
     * Prints the zero-page usage of global variables.
     */
    void logGlobalZeroPageUsage() {
        if (getLog().isVerboseLink()) getLog().append("\nGlobal variables zero-page usage:\n");
        for (LinkLibrary linkLibrary : linkLibraries.getLibraries()) {
            LinkGlobals linkGlobals = linkLibrary.getLinkGlobals();
            for (String linkZeroPageLabel : linkGlobals.getLinkZpVariables().getLinkZpVariables().keySet()) {
                if (getLog().isVerboseLink()) {
                    Integer zp = linkGlobals.getZpVariable(linkZeroPageLabel).getAddress();
                    linkZeroPageLabel = (linkLibrary.getLibraryName() == null ? "" : linkLibrary.getLibraryName() + ".") + linkZeroPageLabel;
                    getLog().append("  " + "[" + AsmFormat.getAsmNumber(zp) + "]:" + linkZeroPageLabel);
                }
            }
        }
        getLog().append(System.lineSeparator());
    }

    /**
     * Links the specified object files with the given search paths.
     *
     * @param oFiles      the object files to link
     * @param searchPaths the search paths for locating the object files
     */
    public void link(List<Path> oFiles, List<String> searchPaths) {
        if (oFiles.isEmpty())
            throw new CompileError("Error! You must supply at least one object (.o) file to link!");

        Path currentPath = new File(".").toPath();
        List<Path> oLinkFiles = new ArrayList<>();
        for (Path oFile : oFiles) {
            File oFileFound = SourceLoader.loadFile(oFile.toFile().toString(), currentPath, searchPaths);
            if (oFileFound == null) {
                // If the file, which included potentially a path, is not found, try searching without the path for linkage.
                oFile = oFile.getFileName();
                oFileFound = SourceLoader.loadFile(oFile.toFile().toString(), currentPath, searchPaths);
            }
            if (oFileFound != null) {
                oLinkFiles.add(oFileFound.toPath().toAbsolutePath());
                System.out.println("Linking     " + FileNameUtils.clickablePath(oFileFound.toPath()));
            } else {
                throw new CompileError("Error object file not found: " + oFile.toFile().getName() + "\nSearch paths: " + searchPaths + "\n");
            }
        }
        linkFiles(oLinkFiles);
    }

    /**
     * Links the specified object files.
     *
     * @param oFiles the object files to link
     */
    private void linkFiles(List<Path> oFiles) {
        LinkGraph linkGraph = new LinkGraph(program, linkLibraries);

        for (Path oFile : oFiles) {
            final LinkObjectFile linkObjectFile = new LinkObjectFile(program, oFile);
            linkObjectFile.readObjectFile();
            linkJson.addLinkObjectFile(linkObjectFile);
        }

        LinkObjectFile linkObjectMainFile = linkJson.getLinkObjectFiles().get(0);
        setLinkPlatform(linkObjectMainFile.parseTargetPlatform());
        setExportLibrary(linkObjectMainFile.parseLibrary());
        setLinkUpstart(linkObjectMainFile.parseUpstart());

        for (LinkObjectFile linkObjectFile : linkJson.getLinkObjectFiles()) {
            LinkLibrary linkLibrary = linkObjectFile.parseLibrary();
            linkLibraries.addLinkLibrary(linkLibrary);
            LinkProcedures objectProcedures = linkObjectFile.parseProcedures(linkLibrary);
            LinkGlobals objectGlobals = linkObjectFile.parseGlobals(linkLibrary);
            linkProcedures.addLinkProcedures(objectProcedures);
            linkLibrary.setLinkProcedures(objectProcedures);
            linkLibrary.setLinkGlobals(objectGlobals);
            linkLibrary.setLinkReservedZpAddresses(linkObjectFile.parseReservedZpAddresses());
            linkLibrary.setLinkResources(linkObjectFile.parseResources());
        }

        for (LinkObjectFile linkObjectFile : linkJson.getLinkObjectFiles()) {
            LinkLibrary linkLibrary = linkObjectFile.parseLibrary();
            LinkProcedureCalls procedureCalls = linkObjectFile.parseProcedureCalls(linkProcedures, linkLibrary);
            linkGraph.addProcedureCalls(procedureCalls);
        }

        // Retrieve the set of procedures that are the root of a call graph (not called by anything).
        List<LinkProcedure> rootProcedures = linkGraph.getRootProcedures(linkLibraries);

        for(LinkProcedure rootProcedure : rootProcedures) {
            if(rootProcedure != null)
                getLog().append("Root procedure: " + rootProcedure.getLinkProcedureLibraryName());
            else
                getLog().append("Root procedure null");
        }

        // For this set, build the call graph(s), that is, return for each root procedure it's root Node.
        linkGraph.buildCallGraphsFromRootProcedures(rootProcedures);

        // Get the flattened and levelled call graphs for all root procedures.
        TreeMap<String, List<LinkProcedures>> levelledCallGraphs = linkGraph.levelOrderTraversalRootProcedures(rootProcedures);

        // Allocate the zero-page addresses.
        allocateReservedZeroPages(); // Reserved zero page (using #pragma zp_reserve).
        allocateHardcodedZeroPages(); // Any variable on zero page that have hardcoded addresses (using __address directive).
        var relocatedGlobals = allocateGlobalVariablesZeroPages();

        // Log the allocated zero-page addresses.
        logGlobalZeroPageUsage();


        // ** This is the most crucial part of the whole linker!!! **
        // Iterate through the levelled call graphs for each root procedure, and allocate zero page properly.
        for (List<LinkProcedures> levelledCallGraph : levelledCallGraphs.values()) {
            getLog().append("Allocating zero page for root procedure : " + levelledCallGraph.size());
            allocateProceduresZeroPages(levelledCallGraph, relocatedGlobals);
            logProcedureZeroPageUsagePerCallLevel(levelledCallGraph, true);
        }

        // AOT4 [AOT-UNRESOLVED-01]: Validate that every unresolved_externs entry is satisfied
        // by exactly one exported procedure across all loaded libraries.
        validateUnresolvedExterns(linkJson.getLinkObjectFiles());

        // Copy all resources from the source to the output directory.
        for (LinkLibrary linkLibrary : linkLibraries.getLibraries()) {
            for (Path resourceFile : linkLibrary.getLinkResources()) {
                program.addAsmResourceFile(resourceFile);
            }
        }
        program.copyResourceFiles();

        // Generate the assembler program, combining the assembler from all linked libraries.
        // Procedure inclusion is calculated by the call graphs, using a called flag.
        // Each included procedure has a called flag, which determines the procedures is linked or not.
        // Some procedures can be interrupt calls, and also those are included by the link.
        AsmProgram asm = new AsmProgram(program.getTargetPlatform().getCpu());
        asm.startChunk(ScopeRef.ROOT, null, null);

        asm.addInlinedKickAsm(linkUpstart.getUpstartAsm(), 0L, 0L, CpuClobber.CLOBBER_ALL);

        for (LinkLibrary linkLibrary : linkLibraries.getLibraries()) {
            String libraryName = linkLibrary.getLibraryName();
            getLog().append("Linking      " + libraryName);

            if (libraryName != null) {
                asm.addNamespaceBegin(program, libraryName);
            }

            // Add the globals and initialization.
            LinkGlobals globals = linkLibrary.getLinkGlobals();
            asm.addInlinedKickAsm(globals.getAsmBegin(), 0L, 0L, CpuClobber.CLOBBER_ALL);
            asm.addInlinedKickAsm(globals.getAsmConstants(), 0L, 0L, CpuClobber.CLOBBER_ALL);
            asm.addInlinedKickAsm(globals.getAsmVariables(), 0L, 0L, CpuClobber.CLOBBER_ALL);
            for (String linkZeroPageLabel : globals.getLinkZpVariables().getLinkZpVariables().keySet()) {
                Integer zp = globals.getZpVariable(linkZeroPageLabel).getAddress();
                asm.addLabelDecl(linkZeroPageLabel, AsmFormat.getAsmNumber(zp));
            }

            // Add the procedures.
            LinkProcedures procedures = linkLibrary.getLinkProcedures();
            for (LinkProcedure linkProcedure : procedures.getLinkProcedures()) {

                // Here we decide, whether to include the procedure assembler code.
                if (isEmitted(linkProcedure)) {
                    asm.addInlinedKickAsm(linkProcedure.getAsmBegin(), 0L, 0L, CpuClobber.CLOBBER_ALL);
                    asm.addInlinedKickAsm(linkProcedure.getAsmConstants(), 0L, 0L, CpuClobber.CLOBBER_ALL);
                    asm.addInlinedKickAsm(linkProcedure.getAsmVariables(), 0L, 0L, CpuClobber.CLOBBER_ALL);
                    for (String linkZeroPageLabel : linkProcedure.getZpVariables().getLinkZpVariables().keySet()) {
                        Integer zp = linkProcedure.getZpVariable(linkZeroPageLabel).getAddress();
                        asm.addLabelDecl(linkZeroPageLabel, AsmFormat.getAsmNumber(zp));
                    }
                    asm.addInlinedKickAsm(linkProcedure.getAsmEnd(), 0L, 0L, CpuClobber.CLOBBER_ALL);
                }
            }

            // Add the file data.
            asm.addInlinedKickAsm(globals.getAsmEnd(), 0L, 0L, CpuClobber.CLOBBER_ALL);

            if (libraryName != null) {
                asm.addNamespaceEnd(program);
            }
        }
        program.setAsm(asm);
    }
}
