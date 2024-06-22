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
    private final LinkLibraryProcedures linkLibraryProcedures;
    private final LinkLibraryGlobals linkLibraryGlobals;
    private LinkInit linkInit;
    private LinkUpstart linkUpstart;
    private LinkPlatform linkPlatform;
    private final LinkJson linkJson;

    boolean verboseLinker;

    public Linker(Program program) {
        this.program = program;
        this.linkLibraries = new LinkLibraries();
        this.linkJson = new LinkJson(program);
        this.linkProcedures = new LinkProcedures(program);
        this.linkLibraryProcedures = new LinkLibraryProcedures(program);
        this.linkLibraryGlobals = new LinkLibraryGlobals(program);
        this.verboseLinker = false;
    }

    /**
     * The initial calling convention to use when compiling (from command line parameter).
     */
    private Procedure.CallingConvention callingConvention;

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
            if(zp != null && zp > maxZp)
                maxZp = ZPs.getLinkZeroPage(label).getZp()+ZPs.getLinkZeroPage(label).getBytes()-1;
        }
        return maxZp;
    }

    public Integer getMinZp(LinkZeroPages ZPs) {
        int minZp = 256;
        for (String label : ZPs.getLinkZeroPages().keySet()) {
            Integer zp = ZPs.getLinkZeroPage(label).getZp();
            if(zp != null && zp < minZp)
                minZp = zp;
        }
        return minZp;
    }

    //    public void allocateZp(Integer startZp, List<Integer> reservedZp) {
    //    }
    public int allocateZp(LinkZeroPages ZPs, Integer addZp, Integer maxZp, List<Integer> reservedZp) {

        int currentZp = 0;
        int allocateZp = addZp;
        HashMap<String, LinkZeroPage> allocatedZPs = new HashMap<>();

        // Loop from startZp to endZp
        while (currentZp < maxZp) {
            // Skip reserved Zp values
            if (reservedZp.contains(allocateZp)) {
                allocateZp++;
                continue;
            }

            // Check if all labels have been assigned within the range
            if (allocateZp > 255) {
                throw new IllegalStateException("No available Zp left. Cannot link.");
            }

            // Iterate over the keys of ZPs and assign the currentZp
            for (String linkZeroPageLabel : ZPs.getLinkZeroPages().keySet()) {
                if (ZPs.getLinkZeroPage(linkZeroPageLabel) != null && ZPs.getLinkZeroPage(linkZeroPageLabel).getZp() == currentZp) {
                    allocatedZPs.put(linkZeroPageLabel, new LinkZeroPage(allocateZp,ZPs.getLinkZeroPage(linkZeroPageLabel).getBytes()));
                }
            }

            // Increment currentZp for the next iteration
            currentZp++;
            allocateZp++;
        }

        ZPs.getLinkZeroPages().clear();
        ZPs.getLinkZeroPages().putAll(allocatedZPs);
        return allocateZp;
    }


    public int allocateProcedureZp(List<LinkProcedures> procedureLevels, TargetPlatform targetPlatform) {
        int cumulativeZeroPageUsage = 0;

        List<Integer> reservedZp = targetPlatform.getReservedZps();

        List<LinkProcedures> reversedProcedureLevelsList = new ArrayList<>(procedureLevels);
        Collections.reverse(reversedProcedureLevelsList);
        for (LinkProcedures procedures : reversedProcedureLevelsList) {
            int maxZeroPageUsage = -1;

            for (LinkProcedure linkProcedure : procedures.getLinkProcedures()) {
                if(linkProcedure.isAllocatedLevel()) continue; // skip already allocated procedures.
                int zeroPageUsage = linkProcedure.getZPSize();
                zeroPageUsage = allocateZp(linkProcedure.getZPs(), cumulativeZeroPageUsage, zeroPageUsage, reservedZp);
                maxZeroPageUsage = Math.max(maxZeroPageUsage, zeroPageUsage);
                linkProcedure.setAllocatedLevel(1);
            }
            cumulativeZeroPageUsage = maxZeroPageUsage;
        }
        return cumulativeZeroPageUsage;
    }

    public int allocateGlobalZp(LinkLibraryGlobals linkLibraryGlobals, TargetPlatform targetPlatform, int cumulativeZeroPageUsage) {
        List<Integer> reservedZp = targetPlatform.getReservedZps();

        for(LinkLibrary linkLibrary : linkLibraryGlobals.getLinkLibraryKeySet()) {
            LinkGlobals linkGlobals = linkLibraryGlobals.getLinkGlobals(linkLibrary);
            int zeroPageUsage = linkGlobals.getZPSize();
            zeroPageUsage = this.allocateZp(linkGlobals.getZPs(), cumulativeZeroPageUsage, zeroPageUsage, reservedZp);
            cumulativeZeroPageUsage = zeroPageUsage;
        }
        return cumulativeZeroPageUsage;
    }

    public void printProcedureLevels(List<LinkProcedures> procedureLevels) {
        int level = 0;

        if(getLog().isVerboseLink()) getLog().append("\nProcedures zero-page usage: [$zp(-$zp)]:(library.)procedure - ([$zp(-$zp)]:parameters})");
        for (LinkProcedures linkProcedures : procedureLevels) {
            String indentation = "  ".repeat(level);
            int maxZPUsage = -1;
            int minZPUsage = 256;

            if(getLog().isVerboseLink())
                getLog().append("\nProcedures level " + level + ":");
            for (LinkProcedure linkProcedure : linkProcedures.getLinkProcedures()) {
                StringBuilder zpText = new StringBuilder();
                for(String linkZeroPageLabel: linkProcedure.getZPs().getLinkZeroPages().keySet()) {
                    Integer zp = linkProcedure.getZp(linkZeroPageLabel).getZp();
                    Integer bytes = linkProcedure.getZp(linkZeroPageLabel).getBytes();
                    if(bytes == 1)
                        zpText.append("[").append(AsmFormat.getAsmNumber(zp)).append("]:").append(linkZeroPageLabel).append(" ");
                    else
                        zpText.append("[").append(AsmFormat.getAsmNumber(zp)).append("-").append(AsmFormat.getAsmNumber(zp + bytes - 1)).append("]:").append(linkZeroPageLabel).append(" ");
                }
                Integer maxZP = getMaxZp(linkProcedure.getZPs());
                Integer minZP = getMinZp(linkProcedure.getZPs());
                maxZPUsage = Math.max(maxZPUsage, maxZP);
                minZPUsage = Math.min(minZPUsage, minZP);
                if(maxZP == -1) maxZP = 0;
                if(minZP == 256) minZP = 0;
                if(getLog().isVerboseLink())
                    getLog().append(indentation + "(" + linkProcedure.getAllocatedLevel() + ") " + "[" + AsmFormat.getAsmNumber(minZP) + "-" + AsmFormat.getAsmNumber(maxZP) + "]:" +  linkProcedure + (!zpText.isEmpty() ? " - " + zpText : ""));
            }
            level++;
        }
    }

    void printGlobals(LinkLibraryGlobals linkLibraryGlobals) {

        if(getLog().isVerboseLink()) getLog().append("\nGlobal variables zero-page usage:\n");
        for(LinkLibrary linkLibrary: linkLibraryGlobals.getLinkLibraryKeySet()) {
            LinkGlobals linkGlobals = linkLibraryGlobals.getLinkGlobals(linkLibrary);
            for(String linkZeroPageLabel: linkGlobals.getZPs().getLinkZeroPages().keySet()) {
                if(getLog().isVerboseLink()) {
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
            if(oFileFound != null) {
                oLinkFiles.add(oFileFound.toPath().toAbsolutePath());
                System.out.println("Linking " + oFileFound.toPath().toAbsolutePath());
            } else {
                throw new CompileError("Error object file not found! " + oFile.toFile().getName() + "\n");
            }
        }
        linkFiles(oLinkFiles);
    }

    private void linkFiles(List<Path> oFiles) {
        LinkGraph linkGraph = new LinkGraph(program, linkLibraryGlobals, linkLibraryProcedures, linkLibraries);

        for (Path oFile : oFiles) {
            final LinkObjectFile linkObjectFile = new LinkObjectFile(program, oFile);
            linkObjectFile.readObjectFile();
            linkJson.addLinkObjectFile(linkObjectFile);
        }

        LinkObjectFile linkObjectMainFile =  linkJson.getLinkObjectFiles().get(0);
        setLinkPlatform(linkObjectMainFile.parseTargetPlatform());
        setLinkInit(linkObjectMainFile.parseInit());
        setLinkUpstart(linkObjectMainFile.parseUpstart());

        for (LinkObjectFile linkObjectFile :  linkJson.getLinkObjectFiles()) {
            LinkLibrary linkLibrary = linkObjectFile.parseLibrary();
            linkLibraries.addLinkLibrary(linkLibrary);
            LinkProcedures objectProcedures = linkObjectFile.parseProcedures(linkLibrary);
            LinkGlobals objectGlobals = linkObjectFile.parseGlobals(linkLibrary);
            linkProcedures.addLinkProcedures(objectProcedures);
            linkLibraryProcedures.addLinkLibraryProcedures(linkLibrary, objectProcedures);
            linkLibraryGlobals.setLinkLibraryGlobals(linkLibrary, objectGlobals);
        }

        for (LinkObjectFile linkObjectFile :  linkJson.getLinkObjectFiles()) {
            LinkLibrary linkLibrary = linkObjectFile.parseLibrary();
            LinkProcedureCalls procedureCalls = linkObjectFile.parseProcedureCalls(linkProcedures, linkLibrary);
            linkGraph.addProcedureCalls(procedureCalls);
        }

        LinkProcedure mainProcedure = linkProcedures.getProcedure("main", null);
        if(linkProcedures.getProcedure("__start", null) != null) {
            mainProcedure = linkProcedures.getProcedure("__start", null);
        }

        LinkNode node = linkGraph.buildCallGraph(mainProcedure);
        linkGraph.mergeAndAllocate(mainProcedure);
        // Now we traverse the node and allocate zeropage for each procedure that requires it.
        List<LinkProcedures> procedureLevels = linkGraph.levelOrderTraversal(mainProcedure);
//        int maxZp = allocateProcedureZp(procedureLevels, program.getTargetPlatform());
//        maxZp = allocateGlobalZp(linkLibraryGlobals, program.getTargetPlatform(), maxZp);
        printProcedureLevels(procedureLevels);
        printGlobals(linkLibraryGlobals);

        // Generate assembler
        AsmProgram asm = new AsmProgram(program.getTargetPlatform().getCpu());
        asm.startChunk(ScopeRef.ROOT, null, null);

        asm.addInlinedKickAsm(linkUpstart.getUpstartAsm(), 0L, 0L, CpuClobber.CLOBBER_ALL);

        for (LinkLibrary linkLibrary: linkLibraries.getLibraries()) {

            String libraryName = linkLibrary.getLibraryName();

            if(libraryName != null) {
                asm.addNamespaceBegin(program, libraryName);
            }

            // Add the globals and initialization.
            LinkGlobals globals = linkLibraryGlobals.getLinkGlobals(linkLibrary);
            asm.addInlinedKickAsm(globals.getAsmBegin(), 0L, 0L, CpuClobber.CLOBBER_ALL);
            asm.addInlinedKickAsm(globals.getAsmConstants(), 0L, 0L, CpuClobber.CLOBBER_ALL);
            asm.addInlinedKickAsm(globals.getAsmVariables(), 0L, 0L, CpuClobber.CLOBBER_ALL);
            for(String linkZeroPageLabel: globals.getZPs().getLinkZeroPages().keySet()) {
                Integer zp = globals.getZp(linkZeroPageLabel).getZp();
                asm.addLabelDecl(linkZeroPageLabel, AsmFormat.getAsmNumber(zp));
            }

            // Add the procedures.
            LinkProcedures procedures = linkLibraryProcedures.getLinkProcedures(linkLibrary);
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

            if(libraryName != null) {
                asm.addNamespaceEnd(program);
            }
        }
        program.setAsm(asm);
    }

}
