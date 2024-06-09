package dk.camelot64.kickc;

import dk.camelot64.cpufamily6502.CpuClobber;
import dk.camelot64.kickc.asm.AsmProgram;
import dk.camelot64.kickc.model.TargetPlatform;
import dk.camelot64.kickc.model.linker.*;
import dk.camelot64.kickc.model.CompileError;
import dk.camelot64.kickc.model.Program;
import dk.camelot64.kickc.model.symbols.Procedure;
import dk.camelot64.kickc.model.values.ScopeRef;

import java.io.File;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;

/**
 * Perform KickC compilation and optimizations
 */
public class Linker {

    private final Program program;
    private LinkFiles linkFiles;

    public Linker(Program program) {
        this.program = program;
        this.linkFiles = new LinkFiles();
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

    public Integer getMaxZp(HashMap<String, Integer> ZPs) {
        int maxZp = -1;
        for (String label : ZPs.keySet()) {
            if(ZPs.get(label) > maxZp)
                maxZp = ZPs.get(label);
        }
        return maxZp;
    }

    //    public void allocateZp(Integer startZp, List<Integer> reservedZp) {
    //    }
    public int allocateZp(HashMap<String, Integer> ZPs, Integer addZp, Integer maxZp, List<Integer> reservedZp) {

        int currentZp = 0;
        int allocateZp = addZp;

        // Loop from startZp to endZp
        while (currentZp <= maxZp) {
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
            for (String label : ZPs.keySet()) {
                if (ZPs.get(label) != null && ZPs.get(label) == currentZp) {
                    ZPs.put(label, allocateZp);
                }
            }

            // Increment currentZp for the next iteration
            currentZp++;
            allocateZp++;
        }

        return allocateZp;
    }

    public int allocateProcedureZp(List<LinkProcedures> procedureLevels, TargetPlatform targetPlatform) {
        int cumulativeZeroPageUsage = 0;

        List<Integer> reservedZp = targetPlatform.getReservedZps();

        List<LinkProcedures> reversedProcedureLevelsList = new ArrayList<>(procedureLevels);
        Collections.reverse(reversedProcedureLevelsList);
        for (LinkProcedures procedures : reversedProcedureLevelsList) {
            int maxZeroPageUsage = -1;

            for (String procedureName : procedures.getProcedureNames()) {
                LinkProcedure procedure = procedures.getProcedure(procedureName);
                if(procedure.isAllocatedZp()) continue; // skip already allocated procedures.
                int zeroPageUsage = getMaxZp(procedure.getZPs());
                zeroPageUsage = allocateZp(procedure.getZPs(), cumulativeZeroPageUsage, zeroPageUsage, reservedZp);
                maxZeroPageUsage = Math.max(maxZeroPageUsage, zeroPageUsage);
                procedure.setAllocatedZp(true);
            }
            cumulativeZeroPageUsage = maxZeroPageUsage+1;
        }
        return cumulativeZeroPageUsage;
    }

    public int allocateGlobalZp(LinkFiles linkFiles, TargetPlatform targetPlatform, int cumulativeZeroPageUsage) {
        List<Integer> reservedZp = targetPlatform.getReservedZps();

        for (String fileName : linkFiles.getFileNames()) {
            int maxZeroPageUsage = -1;

            LinkGlobals globals = linkFiles.getGlobals(fileName);
            int zeroPageUsage = getMaxZp(globals.getZPs());
            zeroPageUsage = this.allocateZp(globals.getZPs(), cumulativeZeroPageUsage, zeroPageUsage, reservedZp);
            maxZeroPageUsage = Math.max(maxZeroPageUsage, zeroPageUsage);
            cumulativeZeroPageUsage = maxZeroPageUsage+1;
        }
        return cumulativeZeroPageUsage;
    }

    public void printProcedureLevels(List<LinkProcedures> procedureLevels) {
        int level = 0;
        int cumulativeZeroPageUsage = 0;

        for (LinkProcedures procedures : procedureLevels) {
            String indentation = "  ".repeat(level);
            int maxZeroPageUsage = -1;

            System.out.println("Level " + level + ":");
            for (String procedureName : procedures.getProcedureNames()) {
                StringBuilder zpText = new StringBuilder();
                LinkProcedure procedure = procedures.getProcedure(procedureName);
                for(String label: procedure.getZPsKeySet()) {
                    zpText.append(label + ":" + procedure.getZp(label) + " ");
                }
                int zeroPageUsage = getMaxZp(procedure.getZPs());
                maxZeroPageUsage = Math.max(maxZeroPageUsage, zeroPageUsage);
                System.out.println(indentation + procedureName + " - " + zpText.toString() + " (ZeroPage Usage: " + zeroPageUsage + ")");
            }

            cumulativeZeroPageUsage += maxZeroPageUsage+1;

            level++;
        }
    }

    public void link(List<Path> oFiles) {
        if (oFiles.size() == 0)
            throw new CompileError("Error! You must supply at least one object (.o) file to link!");

        Path currentPath = new File(".").toPath();
        linkFiles(oFiles, currentPath);
    }

    private void linkFiles(List<Path> oFiles, Path currentPath) {
        LinkGraph linkGraph = new LinkGraph();
        for (Path oFile : oFiles) {
            final LinkObjectFile linkObjectFile = new LinkObjectFile(program);
            linkObjectFile.readObjectFile(oFile, currentPath, program.getLibraryPaths());
            String platformName = linkObjectFile.parseTargetPlatform();
            assert (platformName.equals(program.getTargetPlatform().getName()));
            String init = linkObjectFile.parseInit();
            String upstart = linkObjectFile.parseUpstart();
            LinkProcedures procedures = linkObjectFile.parseProcedures();
            linkGraph.addProcedures(procedures);
            LinkProcedureCalls procedureCalls = linkObjectFile.parseProcedureCalls(procedures);
            linkGraph.addProcedureCalls(procedureCalls);
            String libraryName = linkObjectFile.parseLibrary();
            LinkGlobals globals = linkObjectFile.parseGlobals();
            linkFiles.addFile(oFile.getFileName().toFile().getName(), init, upstart, procedures, globals, libraryName);
        }
        LinkNode node = linkGraph.buildCallGraph("__start");
        // Now we traverse the node and allocate zeropage for each procedure that requires it.
        List<LinkProcedures> procedureLevels = linkGraph.levelOrderTraversal("__start");
        int maxZp = allocateProcedureZp(procedureLevels, program.getTargetPlatform());
        allocateGlobalZp(linkFiles, program.getTargetPlatform(), maxZp);
        printProcedureLevels(procedureLevels);

        // Generate assembler
        AsmProgram asm = new AsmProgram(program.getTargetPlatform().getCpu());
        asm.startChunk(ScopeRef.ROOT, null, null, null);

        asm.addInlinedKickAsm(linkFiles.getUpstart(oFiles.get(0).getFileName().toFile().getName()), 0L, 0L, CpuClobber.CLOBBER_ALL);

        for (String fileName : linkFiles.getFileNames()) {


            String libraryName = linkFiles.getLibraryName(fileName);

            asm.addInlinedKickAsm(linkFiles.getInit(fileName), 0L, 0L, CpuClobber.CLOBBER_ALL);

            // Add if the source is a library (contains exported procedures).
            if(libraryName != null) {
                asm.addNamespaceBegin(program, libraryName);
            }


            // Add the globals and initialization.
            LinkGlobals globals = linkFiles.getGlobals(fileName);
            asm.addInlinedKickAsm(globals.getAsmBegin(), 0L, 0L, CpuClobber.CLOBBER_ALL);
            for(String zpLabel: globals.getZPsKeySet()) {
                asm.addLabelDecl(zpLabel, globals.getZp(zpLabel).toString());
            }
            asm.addInlinedKickAsm(globals.getAsmInit(), 0L, 0L, CpuClobber.CLOBBER_ALL);

            // Add the procedures.
            LinkProcedures procedures = linkFiles.getProcedures(fileName);
            for (String procedureName : procedures.getProcedureNames()) {
                LinkProcedure procedure = procedures.getProcedure(procedureName);
                if (procedure.isCalled()) {
                    asm.addInlinedKickAsm(procedure.getAsmCode(), 0L, 0L, CpuClobber.CLOBBER_ALL);
                    asm.addInlinedKickAsm(procedure.getAsmBegin(), 0L, 0L, CpuClobber.CLOBBER_ALL);
                    for (String labelZP : procedure.getZPsKeySet()) {
                        asm.addLabelDecl(labelZP, procedure.getZp(labelZP).toString());
                    }
                    asm.addInlinedKickAsm(procedure.getAsmZp(), 0L, 0L, CpuClobber.CLOBBER_ALL);
                    asm.addInlinedKickAsm(procedure.getAsmBody(), 0L, 0L, CpuClobber.CLOBBER_ALL);
                }
            }

            // Add the file data.
            asm.addInlinedKickAsm(globals.getAsmData(), 0L, 0L, CpuClobber.CLOBBER_ALL);

            // Close the namespace if a library.
            if (libraryName != null) {
                asm.addNamespaceEnd(program);
            }
        }
        program.setAsm(asm);
    }

}
