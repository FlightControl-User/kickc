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
 * Perform KickC compilation and optimizations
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

    public Linker(Program program) {
        this.program = program;
        this.linkLibraries = new LinkLibraries();
        this.linkJson = new LinkJson(program);
        this.linkProcedures = new LinkProcedures(program);
        this.verboseLinker = false;
        this.usedZeroPages = new HashSet<>();
    }

    private void allocateZeroPagesForGlobals() {
        for(LinkLibrary linkLibrary : linkLibraries.getLibraries()) {
            for (LinkZeroPage zpGlobal : linkLibrary.getLinkGlobals().getZPs().getLinkZeroPages().values()) {
                allocateZeroPage(zpGlobal);
            }
        }
    }

    private void allocateZeroPagesForProcedures(List<LinkProcedures> levels, LinkProcedure rootProcedure) {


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


    public Program getProgram() {
        return program;
    }

    public void setLog(CompileLog compileLog) {
        program.setLog(compileLog);
    }

    public CompileLog getLog() {
        return program.getLog();
    }

    public void setLinkInit(LinkInit linkInit) {
        this.linkInit = linkInit;
    }

    public void setLinkUpstart(LinkUpstart linkUpstart) {
        this.linkUpstart = linkUpstart;
    }

    public void setLinkPlatform(LinkPlatform linkPlatform) {
        this.linkPlatform = linkPlatform;
    }

    public Integer getMaxZp(LinkZeroPages ZPs) {
        int maxZp = -1;
        for (String label : ZPs.getLinkZeroPages().keySet()) {
            Integer zp = ZPs.getLinkZeroPage(label).getZp();
            if (zp != null && zp > maxZp)
                maxZp = ZPs.getLinkZeroPage(label).getZp() + ZPs.getLinkZeroPage(label).getBytes() - 1;
        }
        return maxZp;
    }

    public Integer getMinZp(LinkZeroPages ZPs) {
        int minZp = 256;
        for (String label : ZPs.getLinkZeroPages().keySet()) {
            Integer zp = ZPs.getLinkZeroPage(label).getZp();
            if (zp != null && zp < minZp)
                minZp = zp;
        }
        return minZp;
    }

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
