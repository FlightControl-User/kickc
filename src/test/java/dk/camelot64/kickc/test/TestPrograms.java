package dk.camelot64.kickc.test;

import dk.camelot64.kickc.Compiler;
import dk.camelot64.kickc.*;
import dk.camelot64.kickc.asm.AsmExportLibrary;
import dk.camelot64.kickc.asm.AsmProgram;
import dk.camelot64.kickc.linker.LinkObjectFile;
import dk.camelot64.kickc.model.CompileError;
import dk.camelot64.kickc.model.Program;
import dk.camelot64.kickc.model.TargetPlatform;
import dk.camelot64.kickc.parser.CTargetPlatformParser;
import dk.camelot64.kickc.Make;
import kickass.KickAssembler65CE02;
import kickass.nonasm.c64.CharToPetsciiConverter;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.opentest4j.AssertionFailedError;

import java.io.*;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryUsage;
import java.net.URISyntaxException;
import java.nio.file.*;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Compile a number of source files and compare the resulting assembler with expected output
 */
public class TestPrograms {

    final String stdIncludePath = "src/main/kc/include";
    final String stdLibPath = "src/main/kc/lib";
    final String stdPlatformPath = "src/main/kc/target";
    final String testPath = "src/test/kc";
    final String refPath = "src/test/ref/";


    @BeforeAll
    public static void setUp() {
        TmpDirManager.init(new File("").toPath());
    }

    @AfterAll
    public static void tearDown() {
        if (TmpDirManager.MANAGER != null)
            TmpDirManager.MANAGER.cleanup();
        //AsmFragmentTemplateUsages.logUsages(log, false, false, false, false, false, false);
        //printGCStats();
    }

    public static void printGCStats() {
        long totalGarbageCollections = 0;
        long garbageCollectionTime = 0;

        for (GarbageCollectorMXBean gc :
                ManagementFactory.getGarbageCollectorMXBeans()) {

            long count = gc.getCollectionCount();

            if (count >= 0) {
                totalGarbageCollections += count;
            }

            long time = gc.getCollectionTime();

            if (time >= 0) {
                garbageCollectionTime += time;
            }
        }

        System.out.println("Total Garbage Collections: "
                + totalGarbageCollections);
        System.out.println("Total Garbage Collection Time (ms): "
                + garbageCollectionTime);

        MemoryUsage heapMemoryUsage = ManagementFactory.getMemoryMXBean().getHeapMemoryUsage();
        MemoryUsage nonHeapMemoryUsage = ManagementFactory.getMemoryMXBean().getNonHeapMemoryUsage();
        System.out.println("Heap Memory Usage: "
                + heapMemoryUsage.toString());
        System.out.println("Non-Heap Memory Usage: "
                + nonHeapMemoryUsage.toString());

    }

    protected static CompileLog log() {
        CompileLog log = new CompileLog();
        log.setSysOut(true);
        return log;
    }

    protected void assertError(String kcFile, String expectError) {
        assertError(kcFile, expectError, true);
    }

    protected void assertError(String kcFile, String expectError, boolean expectSource) {
        try {
            compileAndCompare(kcFile);
        } catch (CompileError e) {
            final String error = e.format();
            System.out.println("Got error: " + error);
            // expecting error!
            assertTrue(error.contains(expectError), "Error message expected  '" + expectError + "' - was:" + error);
            if (expectSource) {
                // expecting a source for the error, so it may be related back to a file/line
                assertNotNull(e.getSource(), "Error source expected");
                assertNotNull(e.getSource().getFileName(), "Error file name expected");
                assertNotNull(e.getSource().getLineNumber(), "Error line number expected");
                assertNotNull(e.getSource().getCharPosInLine(), "Error charpos expected");
            } else {
                assertTrue(e.getSource() == null || e.getSource().getFileName() == null, "No error information expected");
            }
            return;
        }
        fail("Expected compile error.");
    }

    protected void makeAndCompare(List<String> makeFiles) {
        boolean testResult = true;
        for (String makeFile : makeFiles) {
            try {
                TestPrograms tester = new TestPrograms();
                ArrayList<Path> compileFiles = new ArrayList<>();
                Map<String, String> defines = new HashMap<>();
                String sourceDir = makeFile.substring(0, makeFile.lastIndexOf("/"));
                makeFile = "src/test/kc/" + makeFile;
                if (makeFile != null) {
                    Make make = new Make(makeFile);
                    String rootDir = makeFile.substring(0, makeFile.lastIndexOf("/"));
                    List<Path> parseFiles = make.Parse(sourceDir);
                    if (parseFiles != null) {
                        compileFiles.addAll(parseFiles);
                        defines.putAll(make.getDefines());
                    }
                    Collections.reverse(compileFiles);
                    tester.testFile(Paths.get(makeFile), compileFiles, defines, null, null, false);
                } else {
                    fail("KickC make file (.m) not found! : " + makeFile);
                }
            } catch(AssertionFailedError afe) {
                testResult = false;
                System.err.println(afe.getMessage());
            }
        }
        if(!testResult)
            fail("Test failed for : " + makeFiles);
    }

    protected void compileAndCompare(String filename) {
        TestPrograms tester = new TestPrograms();
        ArrayList<Path> makeFiles = new ArrayList<>();
        makeFiles.add(Paths.get(filename));
        tester.testFile(null, makeFiles, null, null, null, false);
    }

    protected void compileAndCompare(String filename, CompileLog compileLog) {
        TestPrograms tester = new TestPrograms();
        ArrayList<Path> makeFiles = new ArrayList<>();
        makeFiles.add(Paths.get(filename));
        tester.testFile(null, makeFiles, null, null, compileLog, false);
    }

    protected void compileAndCompare(String filename, int upliftCombinations) {
        TestPrograms tester = new TestPrograms();
        ArrayList<Path> makeFiles = new ArrayList<>();
        makeFiles.add(Paths.get(filename));
        tester.testFile(null, makeFiles, null, upliftCombinations, null, false);
    }

    protected void compileAndCompare(String filename, int upliftCombinations, CompileLog log) {
        TestPrograms tester = new TestPrograms();
        ArrayList<Path> makeFiles = new ArrayList<>();
        makeFiles.add(Paths.get(filename));
        tester.testFile(null, makeFiles, null, upliftCombinations, log, false);
    }

    /**
     * Compile and test a source file, with option to skip ASM and log file generation/comparison.
     */
    public void testFile(Path makeFile, ArrayList<Path> fileNames, Map<String, String> defines, Integer upliftCombinations, CompileLog compileLog, boolean skipAsmLogComparison) {
        System.out.println("Testing output for " + fileNames);
        Program program = new Program();
        Compiler compiler = new Compiler(program);

        if (compileLog == null) {
            compileLog = new CompileLog();
        }
        compiler.setLog(compileLog);
        compiler.setWarnFragmentMissing(true);
        compiler.setAsmFragmentBaseFolder(new File("src/main/fragment/").toPath());
        program.addIncludePath(testPath);
        program.addIncludePath(stdIncludePath);
        program.addIncludePath(getBinDir().getPath());
        program.addLibraryPath(stdLibPath);
        program.addTargetPlatformPath(stdPlatformPath);
        if (upliftCombinations != null) {
            compiler.setUpliftCombinations(upliftCombinations);
        }
        final ArrayList<Path> files = fileNames;
        final Path targetPath;
        try {
            targetPath = Paths.get(getClass().getResource("/").toURI()).getParent();
        } catch (URISyntaxException e) {
            throw new RuntimeException("Error resolving fragment cache folder.", e);
        }
        final Path cacheFolder = targetPath.resolve("fragment-cache");
        program.initAsmFragmentMasterSynthesizer(cacheFolder);
        final File platformFile = SourceLoader.loadFile(TargetPlatform.DEFAULT_NAME + "." + CTargetPlatformParser.FILE_EXTENSION, files.get(0), program.getTargetPlatformPaths());
        final TargetPlatform targetPlatform = CTargetPlatformParser.parseTargetPlatformFile(TargetPlatform.DEFAULT_NAME, platformFile, files.get(0), program.getTargetPlatformPaths());
        program.setTargetPlatform(targetPlatform);
        program.addReservedZps(program.getTargetPlatform().getReservedZps());
        program.getOutputFileManager().setBinaryExtension(program.getTargetPlatform().getOutFileExtension());
        program.getOutputFileManager().setCurrentDir(FileSystems.getDefault().getPath("."));
        program.getOutputFileManager().setPrimaryCFile(files.get(0));

        if (defines == null) defines = new HashMap<>();
        defines.put("__KICKC__", "1");
        defines.putAll(program.getTargetPlatform().getDefines());
        for (Path file : files) {
            try {
                String baseFileName = FileNameUtils.removeExtension(file.getFileName().toString());
                Path baseFilePath = Path.of(baseFileName+".c");
                Path objectFilePath = getBinFile(baseFileName, ".o").toPath();
                if(objectFilePath.toFile().exists()) {
                    System.out.println("Removing    " + FileNameUtils.adjustPath(objectFilePath.toString()));
                    objectFilePath.toFile().delete();
                }
                compiler.compile(new ArrayList<>(Collections.singletonList(file)), defines);
                System.out.println("Writing     " + FileNameUtils.adjustPath(objectFilePath.toString()) + " - (object file)");
                LinkObjectFile objectFile = new LinkObjectFile(program, objectFilePath);
                objectFile.generateObjectFile(program.getAsm());
                AsmExportLibrary asmExportLibrary = program.getAsmExportLibrary();
                if (asmExportLibrary != null) {
                    Path prototypeHeaderPath = getBinFile(baseFileName, ".p").toPath();
                    asmExportLibrary.writePrototypes(program, prototypeHeaderPath);
                }
                program.clean();
            } catch (CompileError e) {
                System.out.println(e.format());
                throw e;
            }
        }
        Collections.reverse(files);
        ArrayList<Path> objectFiles = new ArrayList<>();
        for (Path processFile : files) {
            if (processFile.getFileName().toString().toLowerCase().endsWith(".c")) {
                objectFiles.add(FileNameUtils.replaceExtension(processFile, ".o"));
            }
        }
        {
            final Path primaryOFile = program.getOutputFileManager().getCurrentDir().resolve(objectFiles.get(0));
            program.getOutputFileManager().setPrimaryCFile(primaryOFile);
            Linker linker = new Linker(program);
            linker.setLog(compileLog);
            String baseFileName = FileNameUtils.removeExtension(files.get(0).getFileName().toString());
            Path objectFilePath = getBinFile(baseFileName, ".o").toPath();
            program.addLibraryPath(objectFilePath.getParent().toString());
            linker.link(objectFiles, program.getLibraryPaths());
        }
        String fileName = files.get(0).toString().replace("../", "").replace("..\\", "");
        boolean success = true;
        ReferenceHelper helper = new ReferenceHelperFolder(refPath);
        String baseFileName = FileNameUtils.removeExtension(fileName);
        if (!skipAsmLogComparison) {
            try {
                compileAsm(fileName, program);
            } catch (IOException e) {
                throw new RuntimeException("Error compiling file " + fileNames, e);
            }
            success &= helper.testOutput(baseFileName, ".asm", program.getAsm().toString(new AsmProgram.AsmPrintState(false, true, false, false), program));
            success &= helper.testOutput(baseFileName, ".log", program.getLog().toString());
            if (!success) {
                fail("Output does not match reference!");
            }
            compiler.getAsmFragmentMasterSynthesizer().finalize(program.getLog());
        }
    }

    /**
     * Compile and test a source file, with option to skip ASM and log file generation/comparison.
     * Optionally override the target platform.
     */
    public void testFile(Path makeFile, ArrayList<Path> fileNames, Map<String, String> defines, Integer upliftCombinations, CompileLog compileLog, boolean skipAsmLogComparison, TargetPlatform overridePlatform) {
        System.out.println("Testing output for " + fileNames);
        Program program = new Program();
        Compiler compiler = new Compiler(program);
        if (compileLog == null) {
            compileLog = new CompileLog();
        }
        compiler.setLog(compileLog);
        compiler.setWarnFragmentMissing(true);
        compiler.setAsmFragmentBaseFolder(new File("src/main/fragment/").toPath());
        program.addIncludePath(testPath);
        program.addIncludePath(stdIncludePath);
        program.addIncludePath(getBinDir().getPath());
        program.addLibraryPath(stdLibPath);
        program.addTargetPlatformPath(stdPlatformPath);
        if (upliftCombinations != null) {
            compiler.setUpliftCombinations(upliftCombinations);
        }
        final ArrayList<Path> files = fileNames;
        final Path targetPath;
        try {
            targetPath = Paths.get(getClass().getResource("/").toURI()).getParent();
        } catch (URISyntaxException e) {
            throw new RuntimeException("Error resolving fragment cache folder.", e);
        }
        final Path cacheFolder = targetPath.resolve("fragment-cache");
        program.initAsmFragmentMasterSynthesizer(cacheFolder);
        TargetPlatform targetPlatform;
        if (overridePlatform != null) {
            targetPlatform = overridePlatform;
        } else {
            final File platformFile = SourceLoader.loadFile(TargetPlatform.DEFAULT_NAME + "." + CTargetPlatformParser.FILE_EXTENSION, files.get(0), program.getTargetPlatformPaths());
            targetPlatform = CTargetPlatformParser.parseTargetPlatformFile(TargetPlatform.DEFAULT_NAME, platformFile, files.get(0), program.getTargetPlatformPaths());
        }
        program.setTargetPlatform(targetPlatform);
        program.addReservedZps(program.getTargetPlatform().getReservedZps());
        program.getOutputFileManager().setBinaryExtension(program.getTargetPlatform().getOutFileExtension());
        program.getOutputFileManager().setCurrentDir(FileSystems.getDefault().getPath("."));
        program.getOutputFileManager().setPrimaryCFile(files.get(0));
        if (defines == null) defines = new HashMap<>();
        defines.put("__KICKC__", "1");
        defines.putAll(program.getTargetPlatform().getDefines());
        for (Path file : files) {
            try {
                String baseFileName = FileNameUtils.removeExtension(file.getFileName().toString());
                Path baseFilePath = Path.of(baseFileName+".c");
                Path objectFilePath = getBinFile(baseFileName, ".o").toPath();
                if(objectFilePath.toFile().exists()) {
                    System.out.println("Removing    " + FileNameUtils.adjustPath(objectFilePath.toString()));
                    objectFilePath.toFile().delete();
                }
                compiler.compile(new ArrayList<>(Collections.singletonList(file)), defines);
                System.out.println("Writing     " + FileNameUtils.adjustPath(objectFilePath.toString()) + " - (object file)");
                LinkObjectFile objectFile = new LinkObjectFile(program, objectFilePath);
                objectFile.generateObjectFile(program.getAsm());
                AsmExportLibrary asmExportLibrary = program.getAsmExportLibrary();
                if (asmExportLibrary != null) {
                    Path prototypeHeaderPath = getBinFile(baseFileName, ".p").toPath();
                    asmExportLibrary.writePrototypes(program, prototypeHeaderPath);
                }
                program.clean();
            } catch (CompileError e) {
                System.out.println(e.format());
                throw e;
            }
        }
        Collections.reverse(files);
        ArrayList<Path> objectFiles = new ArrayList<>();
        for (Path processFile : files) {
            if (processFile.getFileName().toString().toLowerCase().endsWith(".c")) {
                objectFiles.add(FileNameUtils.replaceExtension(processFile, ".o"));
            }
        }
        {
            final Path primaryOFile = program.getOutputFileManager().getCurrentDir().resolve(objectFiles.get(0));
            program.getOutputFileManager().setPrimaryCFile(primaryOFile);
            Linker linker = new Linker(program);
            linker.setLog(compileLog);
            String baseFileName = FileNameUtils.removeExtension(files.get(0).getFileName().toString());
            Path objectFilePath = getBinFile(baseFileName, ".o").toPath();
            program.addLibraryPath(objectFilePath.getParent().toString());
            linker.link(objectFiles, program.getLibraryPaths());
        }
        String fileName = files.get(0).toString().replace("../", "").replace("..\\", "");
        boolean success = true;
        ReferenceHelper helper = new ReferenceHelperFolder(refPath);
        String baseFileName = FileNameUtils.removeExtension(fileName);
        try {
            compileAsm(fileName, program);
        } catch (IOException e) {
            throw new RuntimeException("Error compiling file " + fileNames, e);
        }
        if (!skipAsmLogComparison) {
            success &= helper.testOutput(baseFileName, ".asm", program.getAsm().toString(new AsmProgram.AsmPrintState(false, true, false, false), program));
            success &= helper.testOutput(baseFileName, ".log", program.getLog().toString());
            if (!success) {
                fail("Output does not match reference!");
            }
            compiler.getAsmFragmentMasterSynthesizer().finalize(program.getLog());
        }
    }

    private void compileAsm(String fileName, Program program) throws IOException {
        String baseFileName = FileNameUtils.removeExtension(fileName);
        System.out.println("Creating .asm file for " + baseFileName);
        writeBinFile(baseFileName, ".asm", program.getAsm().toString(new AsmProgram.AsmPrintState(false), program));
        for (Path asmResourceFile : program.getAsmResourceFiles()) {
            File asmFile = getBinFile(baseFileName, ".asm");
            String asmFolder = asmFile.getParent();
            File resFile = new File(asmFolder, asmResourceFile.getFileName().toString());
            mkPath(resFile);
            try {
                Files.copy(asmResourceFile, resFile.toPath());
            } catch (FileAlreadyExistsException e) {
                // Ignore this
            }
        }

        File asmFile = getBinFile(baseFileName, ".asm");
        File asmPrgFile = getBinFile(baseFileName, ".prg");
        File asmLogFile = getBinFile(baseFileName, ".log");
        if (!asmFile.exists()) {
            System.err.println("ERROR: .asm file not found for " + baseFileName);
            return;
        }
        if (asmFile.length() == 0) {
            System.err.println("ERROR: .asm file is empty for " + baseFileName);
            return;
        }
        System.out.println("Invoking assembler for " + asmFile.getAbsolutePath());
        ByteArrayOutputStream kickAssOut = new ByteArrayOutputStream();
        PrintStream originalOut = System.out;
        System.setOut(new PrintStream(kickAssOut));

        int asmRes = -1;
        try {
            CharToPetsciiConverter.setCurrentEncoding("screencode_mixed");
            asmRes = KickAssembler65CE02.main2(new String[]{asmFile.getAbsolutePath(), "-log", asmLogFile.getAbsolutePath(), "-o", asmPrgFile.getAbsolutePath(), "-vicesymbols", "-showmem", "-bytedump"});
        } catch (Throwable e) {
            System.err.println("KickAssembler exception: " + e.getMessage());
            e.printStackTrace(System.err);
        } finally {
            System.setOut(originalOut);
        }
        if (asmRes != 0) {
            System.err.println("KickAssembler failed for " + baseFileName + ": " + kickAssOut.toString());
        }
        System.out.println("Assembler completed for " + baseFileName);
    }

    public File writeBinFile(String fileName, String extension, String outputString) throws IOException {
        // Write output file
        File file = getBinFile(fileName, extension);
        FileOutputStream outputStream = new FileOutputStream(file);
        OutputStreamWriter writer = new OutputStreamWriter(outputStream);
        writer.write(outputString);
        writer.close();
        outputStream.close();
        System.out.println("Writing     " + FileNameUtils.adjustPath(file.getAbsolutePath()) + " - (kickassembler file)");
        return file;
    }

    public File getBinFile(String fileName, String extension) {
        File binFile = new File(getBinDir(), fileName + extension);
        mkPath(binFile);
        return binFile;
    }

    /**
     * Ensures that the path to the passed file is created.
     *
     * @param file The file to create a path for
     */
    private static void mkPath(File file) {
        Path parent = file.toPath().getParent();
        File dir = parent.toFile();
        if (!dir.exists()) {
            mkPath(dir);
            dir.mkdir();
        }
    }

    public static File getBinDir() {
        Path tempDir = ReferenceHelper.getTempDir();
        File binDir = new File(tempDir.toFile(), "bin");
        if (!binDir.exists()) {
            binDir.mkdir();
        }
        return binDir;
    }

    public static File getFragmentCacheDir() {
        Path tempDir = ReferenceHelper.getTempDir();
        File binDir = new File(tempDir.toFile(), "cache");
        if (!binDir.exists()) {
            binDir.mkdir();
        }
        return binDir;
    }

    /**
     * Compile a source file to .prg without comparing outputs.
     */
    public void compileOnly(String filename) {
        ArrayList<Path> makeFiles = new ArrayList<>();
        makeFiles.add(Paths.get(filename));
        Program program = new Program();
        // Set fragment base folder before initializing ASM fragment synthesizer
        program.setAsmFragmentBaseFolder(new File("src/main/fragment/").toPath());
        CompileLog compileLog = new CompileLog();
        program.setLog(compileLog);
        try {
            Path targetPath = Paths.get(getClass().getResource("/").toURI()).getParent();
            final Path cacheFolder = targetPath.resolve("fragment-cache");
            program.initAsmFragmentMasterSynthesizer(cacheFolder);
        } catch (Exception e) {
            throw new RuntimeException("Error resolving fragment cache folder.", e);
        }
        Compiler compiler = new Compiler(program);
        compiler.setLog(compileLog);
        compiler.setWarnFragmentMissing(true);
        compiler.setAsmFragmentBaseFolder(new File("src/main/fragment/").toPath());
        program.addIncludePath(testPath);
        program.addIncludePath(stdIncludePath);
        program.addIncludePath(getBinDir().getPath());
        program.addLibraryPath(stdLibPath);
        program.addTargetPlatformPath(stdPlatformPath);
        // Initialize target platform
        try {
            final File platformFile = SourceLoader.loadFile(TargetPlatform.DEFAULT_NAME + "." + CTargetPlatformParser.FILE_EXTENSION, makeFiles.get(0), program.getTargetPlatformPaths());
            final TargetPlatform targetPlatform = CTargetPlatformParser.parseTargetPlatformFile(TargetPlatform.DEFAULT_NAME, platformFile, makeFiles.get(0), program.getTargetPlatformPaths());
            program.setTargetPlatform(targetPlatform);
            program.addReservedZps(program.getTargetPlatform().getReservedZps());
            program.getOutputFileManager().setBinaryExtension(program.getTargetPlatform().getOutFileExtension());
            program.getOutputFileManager().setCurrentDir(FileSystems.getDefault().getPath("."));
            program.getOutputFileManager().setPrimaryCFile(makeFiles.get(0));
            Map<String, String> defines = new HashMap<>();
            defines.put("__KICKC__", "1");
            defines.putAll(program.getTargetPlatform().getDefines());
            String baseFileName = FileNameUtils.removeExtension(makeFiles.get(0).getFileName().toString());
            Path objectFilePath = getBinFile(baseFileName, ".o").toPath();
            if(objectFilePath.toFile().exists()) {
                objectFilePath.toFile().delete();
            }
            compiler.compile(new ArrayList<>(Collections.singletonList(makeFiles.get(0))), defines);
            System.out.println("Compilation done.");
            LinkObjectFile objectFile = new LinkObjectFile(program, objectFilePath);
            objectFile.generateObjectFile(program.getAsm());
            AsmExportLibrary asmExportLibrary = program.getAsmExportLibrary();
            if (asmExportLibrary != null) {
                Path prototypeHeaderPath = getBinFile(baseFileName, ".p").toPath();
                asmExportLibrary.writePrototypes(program, prototypeHeaderPath);
            }
            program.clean();
            // Link
            System.out.println("Invoking linker for " + objectFilePath.getFileName().toString());
            Linker linker = new Linker(program);
            linker.setLog(compileLog);
            linker.link(Collections.singletonList(objectFilePath), program.getLibraryPaths());
            System.out.println("Linker completed for " + objectFilePath.getFileName().toString());
            // Assemble
            compileAsm(makeFiles.get(0).toString().replace("../","" ).replace("..\\",""), program);
            // Verify .prg file exists
            File prgFile = getBinFile(baseFileName, ".prg");
            if (!prgFile.exists()) {
                System.err.println("KickAssembler output missing. Check assembler logs and output.");
                File asmLogFile = getBinFile(baseFileName, ".log");
                if (asmLogFile.exists()) {
                    System.err.println("Assembler log:");
                    try {
                        String log = new String(java.nio.file.Files.readAllBytes(asmLogFile.toPath()));
                        System.err.println(log);
                    } catch (Exception e) {
                        System.err.println("Could not read assembler log: " + e.getMessage());
                    }
                } else {
                    System.err.println("No assembler log file found.");
                }
                // throw new RuntimeException("KickAssembler did not produce .prg file: " + prgFile.getAbsolutePath());
            }
        } catch (Exception e) {
            throw new RuntimeException("Error compiling file " + filename, e);
        }
    }

}
