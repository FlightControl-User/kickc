package dk.camelot64.kickc;

import dk.camelot64.cpufamily6502.CpuClobber;
import dk.camelot64.kickc.asm.AsmFormat;
import dk.camelot64.kickc.asm.AsmProgram;
import dk.camelot64.kickc.model.TargetPlatform;
import dk.camelot64.kickc.model.linker.*;
import dk.camelot64.kickc.model.CompileError;
import dk.camelot64.kickc.model.Program;
import dk.camelot64.kickc.model.symbols.Procedure;
import dk.camelot64.kickc.model.values.ScopeRef;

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
    private LinkInit linkInit;
    private LinkUpstart linkUpstart;
    private LinkPlatform linkPlatform;
    private final LinkJson linkJson;

    private static final int ZP_START = 2;
    private static final int ZP_END = 255;
    private final Set<Integer> usedZeroPages;

    boolean verboseLinker;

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
        this.verboseLinker = false;
        this.usedZeroPages = new HashSet<>();
    }

    /**
     * Allocates zero-page memory for global variables.
     */
    private void allocateZeroPagesForGlobals() {
        for (LinkLibrary linkLibrary : linkLibraries.getLibraries()) {
            for (LinkZeroPage zpGlobal : linkLibrary.getLinkGlobals().getZPs().getLinkZeroPages().values()) {
                allocateZeroPage(zpGlobal);
            }
        }
    }

    /**
     * Allocates zero-page memory for procedures, considering call graph levels.
     *
     * @param levels        the call graph levels of procedures
     * @param rootProcedure the root procedure of the call graph
     */
    private void allocateZeroPagesForProcedures(List<LinkProcedures> levels, LinkProcedure rootProcedure) {
        // Process levels in reverse order
        Collections.reverse(levels);

        Map<LinkLibrary, Map<Integer, Integer>> allZeroPageAllocations = new HashMap<>();
        for (LinkLibrary linkLibrary : linkLibraries.getLibraries()) {
            allZeroPageAllocations.put(linkLibrary, new HashMap<>());
        }

        int currentLevel = levels.size() - 1;
        for (LinkProcedures level : levels) {
            // Temporary zero-page usage set for the current level
            Set<Integer> tempUsedZeroPages = new HashSet<>(usedZeroPages);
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
            usedZeroPages.addAll(tempUsedZeroPages);
            currentLevel--;
        }
    }

    /**
     * Updates zero-page allocations for a specific procedure.
     * This method ensures that the procedure's zero-page variables are allocated in memory,
     * considering the zero-page allocations for the link library and the temporary set of used zero pages.
     *
     * @param proc                          the procedure to update
     * @param linkLibraryZeroPageAllocations the zero-page allocations for the link library
     * @param tempUsedZeroPages             the temporary set of used zero pages for the current level
     */
    private void updateZeroPageAllocationsForProcedure(LinkProcedure proc, Map<Integer, Integer> linkLibraryZeroPageAllocations, Set<Integer> tempUsedZeroPages) {
        // A set to keep track of zero pages used by the current procedure
        Set<Integer> procedureUsedZeroPages = new HashSet<>();

        // Iterate over each zero-page variable in the procedure
        for (String linkZeroPageLabel : proc.getZPs().getLinkZeroPages().keySet()) {
            // Retrieve the zero-page variable and its properties
            LinkZeroPage zp = proc.getZp(linkZeroPageLabel);
            int requiredBytes = zp.getBytes();
            int originalAddress = zp.getZp();

            // Check if the zero-page variable is already allocated in the link library
            if (linkLibraryZeroPageAllocations.containsKey(zp.getZp())) {
                // The zero-page variable has been allocated before; reuse the allocation
                int oldZeroPageAddress = zp.getZp();
                int newZeroPageAddress = linkLibraryZeroPageAllocations.get(oldZeroPageAddress);

                // Update the procedure's zero-page variable to the new address
                proc.updateZeroPage(newZeroPageAddress, requiredBytes, linkZeroPageLabel);

                // Mark the new zero-page addresses as used
                for (int i = 0; i < requiredBytes; i++) {
                    int procedureUsedZeroPageAddress = newZeroPageAddress + i;
                    procedureUsedZeroPages.add(procedureUsedZeroPageAddress);
                    tempUsedZeroPages.add(procedureUsedZeroPageAddress);
                }
            } else {
                // The zero-page variable has not been allocated before; find a free zero-page address
                int newZeroPageAddress = findFreeZeroPage(requiredBytes, tempUsedZeroPages);

                // Update the procedure's zero-page variable to the new address
                proc.updateZeroPage(newZeroPageAddress, requiredBytes, linkZeroPageLabel);

                // Mark the allocated addresses as used and track them
                for (int i = 0; i < requiredBytes; i++) {
                    int procedureUsedZeroPageAddress = newZeroPageAddress + i;
                    linkLibraryZeroPageAllocations.put(originalAddress + i, newZeroPageAddress + i);

                    // tempUsedZeroPages will only add zero-page if not already added
                    procedureUsedZeroPages.add(procedureUsedZeroPageAddress);
                    tempUsedZeroPages.add(procedureUsedZeroPageAddress);
                }
            }
        }
    }

    /**
     * Finds a free zero-page address that can accommodate the required bytes.
     *
     * @param requiredBytes      the number of bytes required
     * @param tempUsedZeroPages the temporary set of used zero pages
     * @return the starting address of the allocated zero-page memory
     */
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

    /**
     * Allocates zero-page memory for a specific zero-page variable.
     *
     * @param zp the zero-page variable to allocate
     */
    private void allocateZeroPage(LinkZeroPage zp) {
        int requiredBytes = zp.getBytes();
        int address = findFreeZeroPage(requiredBytes, new HashSet<>());
        zp.setZp(address);

        // Mark the allocated addresses as used
        for (int i = 0; i < requiredBytes; i++) {
            usedZeroPages.add(address + i);
        }
    }

    /**
     * Gets the program being linked.
     *
     * @return the program being linked
     */
    public Program getProgram() {
        return program;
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
     * Sets the initialization code for the linker.
     *
     * @param linkInit the initialization code to set
     */
    public void setLinkInit(LinkInit linkInit) {
        this.linkInit = linkInit;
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
     * Gets the maximum zero-page address used by the specified zero-page variables.
     *
     * @param ZPs the zero-page variables
     * @return the maximum zero-page address used
     */
    public Integer getMaxZp(LinkZeroPages ZPs) {
        int maxZp = -1;
        for (String label : ZPs.getLinkZeroPages().keySet()) {
            Integer zp = ZPs.getLinkZeroPage(label).getZp();
            if (zp != null && zp > maxZp)
                maxZp = ZPs.getLinkZeroPage(label).getZp() + ZPs.getLinkZeroPage(label).getBytes() - 1;
        }
        return maxZp;
    }

    /**
     * Gets the minimum zero-page address used by the specified zero-page variables.
     *
     * @param ZPs the zero-page variables
     * @return the minimum zero-page address used
     */
    public Integer getMinZp(LinkZeroPages ZPs) {
        int minZp = 256;
        for (String label : ZPs.getLinkZeroPages().keySet()) {
            Integer zp = ZPs.getLinkZeroPage(label).getZp();
            if (zp != null && zp < minZp)
                minZp = zp;
        }
        return minZp;
    }

    /**
     * Prints the zero-page usage of procedures at different levels.
     *
     * @param procedureLevels the levels of procedures in the call graph
     */
    public void printProcedureLevels(List<LinkProcedures> procedureLevels) {
        int level = 0;

        if (getLog().isVerboseLink())
            getLog().append("\nProcedures zero-page usage: [$zp(-$zp)]:(library.)procedure - ([$zp(-$zp)]:parameters})");
        for (LinkProcedures linkProcedures : procedureLevels) {
            String indentation = "  ".repeat(level);
            int maxZPUsage = -1;
            int minZPUsage = 256;

            if (getLog().isVerboseLink())
                getLog().append("\nProcedures level " + level + ":");
            for (LinkProcedure linkProcedure : linkProcedures.getLinkProcedures()) {
                StringBuilder zpText = new StringBuilder();
                for (String linkZeroPageLabel : linkProcedure.getZPs().getLinkZeroPages().keySet()) {
                    Integer zp = linkProcedure.getZp(linkZeroPageLabel).getZp();
                    Integer bytes = linkProcedure.getZp(linkZeroPageLabel).getBytes();
                    if (bytes == 1)
                        zpText.append("[").append(AsmFormat.getAsmNumber(zp)).append("]:").append(linkZeroPageLabel).append(" ");
                    else
                        zpText.append("[").append(AsmFormat.getAsmNumber(zp)).append("-").append(AsmFormat.getAsmNumber(zp + bytes - 1)).append("]:").append(linkZeroPageLabel).append(" ");
                }
                Integer maxZP = getMaxZp(linkProcedure.getZPs());
                Integer minZP = getMinZp(linkProcedure.getZPs());
                maxZPUsage = Math.max(maxZPUsage, maxZP);
                minZPUsage = Math.min(minZPUsage, minZP);
                if (maxZP == -1) maxZP = 0;
                if (minZP == 256) minZP = 0;
                if (getLog().isVerboseLink())
                    getLog().append(indentation + "(" + linkProcedure.getAllocatedLevel() + ") " + "[" + AsmFormat.getAsmNumber(minZP) + "-" + AsmFormat.getAsmNumber(maxZP) + "]:" + linkProcedure + (!zpText.isEmpty() ? " - " + zpText : ""));
            }
            level++;
        }
    }

    /**
     * Prints the zero-page usage of global variables.
     *
     * @param linkLibraries the link libraries containing the global variables
     */
    void printGlobals(LinkLibraries linkLibraries) {
        for (LinkLibrary linkLibrary : linkLibraries.getLibraries()) {
            if (getLog().isVerboseLink()) getLog().append("\nGlobal variables zero-page usage:\n");
            LinkGlobals linkGlobals = linkLibrary.getLinkGlobals();
            for (String linkZeroPageLabel : linkGlobals.getZPs().getLinkZeroPages().keySet()) {
                if (getLog().isVerboseLink()) {
                    Integer zp = linkGlobals.getZp(linkZeroPageLabel).getZp();
                    linkZeroPageLabel = (linkLibrary.getLibraryName() == null ? "" : linkLibrary.getLibraryName() + ".") + linkZeroPageLabel;
                    getLog().append("  " + "[" + AsmFormat.getAsmNumber(zp) + "]:" + linkZeroPageLabel);
                }
            }
        }
    }

    /**
     * Links the specified object files with the given search paths.
     *
     * @param oFiles      the object files to link
     * @param searchPaths the search paths for locating the object files
     */
    public void link(List<Path> oFiles, List<String> searchPaths) {
        if (oFiles.size() == 0)
            throw new CompileError("Error! You must supply at least one object (.o) file to link!");

        Path currentPath = new File(".").toPath();
        List<Path> oLinkFiles = new ArrayList<>();
        for (Path oFile : oFiles) {
            File oFileFound = SourceLoader.loadFile(oFile.toFile().toString(), currentPath, searchPaths);
            if (oFileFound != null) {
                oLinkFiles.add(oFileFound.toPath().toAbsolutePath());
                System.out.println("Linking " + oFileFound.toPath().toAbsolutePath());
            } else {
                throw new CompileError("Error object file not found! " + oFile.toFile().getName() + "\n");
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
        setLinkInit(linkObjectMainFile.parseInit());
        setLinkUpstart(linkObjectMainFile.parseUpstart());

        for (LinkObjectFile linkObjectFile : linkJson.getLinkObjectFiles()) {
            LinkLibrary linkLibrary = linkObjectFile.parseLibrary();
            linkLibraries.addLinkLibrary(linkLibrary);
            LinkProcedures objectProcedures = linkObjectFile.parseProcedures(linkLibrary);
            LinkGlobals objectGlobals = linkObjectFile.parseGlobals(linkLibrary);
            linkProcedures.addLinkProcedures(objectProcedures);
            linkLibrary.setLinkProcedures(objectProcedures);
            linkLibrary.setLinkGlobals(objectGlobals);
        }

        for (LinkObjectFile linkObjectFile : linkJson.getLinkObjectFiles()) {
            LinkLibrary linkLibrary = linkObjectFile.parseLibrary();
            LinkProcedureCalls procedureCalls = linkObjectFile.parseProcedureCalls(linkProcedures, linkLibrary);
            linkGraph.addProcedureCalls(procedureCalls);
        }

        LinkProcedure mainProcedure = linkProcedures.getProcedure("main", null);
        if (linkProcedures.getProcedure("__start", null) != null) {
            mainProcedure = linkProcedures.getProcedure("__start", null);
        }

        LinkNode node = linkGraph.buildCallGraph(mainProcedure);

        // Get the call graph levels for all procedures
        List<LinkProcedures> linkProceduresLevelled = linkGraph.levelOrderTraversal(mainProcedure);

        // Allocate Zero-Page Addresses
        allocateZeroPagesForGlobals();
        allocateZeroPagesForProcedures(linkProceduresLevelled, mainProcedure);

        printProcedureLevels(linkProceduresLevelled);
        printGlobals(linkLibraries);

        // Generate assembler
        AsmProgram asm = new AsmProgram(program.getTargetPlatform().getCpu());
        asm.startChunk(ScopeRef.ROOT, null, null);

        asm.addInlinedKickAsm(linkUpstart.getUpstartAsm(), 0L, 0L, CpuClobber.CLOBBER_ALL);

        for (LinkLibrary linkLibrary : linkLibraries.getLibraries()) {
            String libraryName = linkLibrary.getLibraryName();

            if (libraryName != null) {
                asm.addNamespaceBegin(program, libraryName);
            }

            // Add the globals and initialization.
            LinkGlobals globals = linkLibrary.getLinkGlobals();
            asm.addInlinedKickAsm(globals.getAsmBegin(), 0L, 0L, CpuClobber.CLOBBER_ALL);
            asm.addInlinedKickAsm(globals.getAsmConstants(), 0L, 0L, CpuClobber.CLOBBER_ALL);
            asm.addInlinedKickAsm(globals.getAsmVariables(), 0L, 0L, CpuClobber.CLOBBER_ALL);
            for (String linkZeroPageLabel : globals.getZPs().getLinkZeroPages().keySet()) {
                Integer zp = globals.getZp(linkZeroPageLabel).getZp();
                asm.addLabelDecl(linkZeroPageLabel, AsmFormat.getAsmNumber(zp));
            }

            // Add the procedures.
            LinkProcedures procedures = linkLibrary.getLinkProcedures();
            for (LinkProcedure linkProcedure : procedures.getLinkProcedures()) {
                if (linkProcedure.isCalled()) {
                    asm.addInlinedKickAsm(linkProcedure.getAsmBegin(), 0L, 0L, CpuClobber.CLOBBER_ALL);
                    asm.addInlinedKickAsm(linkProcedure.getAsmConstants(), 0L, 0L, CpuClobber.CLOBBER_ALL);
                    asm.addInlinedKickAsm(linkProcedure.getAsmVariables(), 0L, 0L, CpuClobber.CLOBBER_ALL);
                    for (String linkZeroPageLabel : linkProcedure.getZPs().getLinkZeroPages().keySet()) {
                        Integer zp = linkProcedure.getZp(linkZeroPageLabel).getZp();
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
