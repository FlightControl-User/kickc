package dk.camelot64.kickc;

import dk.camelot64.kickc.asm.AsmExportLibrary;
import dk.camelot64.kickc.asm.AsmProgram;
import dk.camelot64.kickc.fragment.AsmFragmentTemplateCache;
import dk.camelot64.kickc.fragment.AsmFragmentTemplateUsages;
import dk.camelot64.kickc.fragment.synthesis.AsmFragmentSynthesisResult;
import dk.camelot64.kickc.fragment.synthesis.AsmFragmentTemplateMasterSynthesizer;
import dk.camelot64.kickc.fragment.synthesis.AsmFragmentTemplateSynthesizer;
import dk.camelot64.kickc.model.*;
import dk.camelot64.kickc.linker.LinkObjectFile;
import dk.camelot64.kickc.model.statements.StatementSource;
import dk.camelot64.kickc.model.symbols.Procedure;
import dk.camelot64.kickc.parser.CParser;
import dk.camelot64.kickc.runtime.RuntimeMetaEmitter;
import kickass.KickAssembler65CE02;
import kickass.nonasm.c64.CharToPetsciiConverter;
import picocli.CommandLine;

import java.io.*;
import java.nio.file.FileSystems;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.Callable;
import java.util.stream.Collectors;

/** KickC Commandline */
@CommandLine.Command(
      description = "Compiles C source files. " +
            "KickC is a C-compiler creating optimized and readable 6502 assembler code.%n%n" +
            "See https://gitlab.com/camelot/kickc for detailed information about KickC.",
      name = "kickc",
      mixinStandardHelpOptions = true,
      headerHeading = "Usage:%n%n",
      synopsisHeading = "  ",
      descriptionHeading = "%nDescription:%n%n",
      parameterListHeading = "%nParameters:%n",
      optionListHeading = "%nOptions:%n",
      version = "KickC 0.8.6 BETA"
)
public class KickC implements Callable<Integer> {

   @CommandLine.Parameters(index = "0", arity = "0..n", description = "The files to process.")
   private List<Path> processFiles = null;

   @CommandLine.Option(names = {"-o", "-output"}, description = "Name of the output file. By default it is the same as the first input file with the proper extension.")
   private String outputFileName = null;

   @CommandLine.Option(names = {"-odir"}, description = "Path to the output folder, where the compiler places all generated files. By default the folder of the output file is used.")
   private Path outputDir = null;

   @CommandLine.Option(names = {"-oext"}, description = "Override the output file extension. The default is specified in the target platform / linker configuration.")
   private String outputExtension = null;

   //TODO: this needs to be removed with related functionality.
   @CommandLine.Option(names = {"--runtime-meta"},
         description = "Emit <output-basename>.runtime.meta containing inferred runtime data fields and watch types.")
   private boolean emitRuntimeMeta = false;
   //

   @CommandLine.Option(names = {"-a"}, description = "Assemble the output file using KickAssembler. Produces a binary file.")
   private boolean assemble = false;

   @CommandLine.Option(names = {"-Xassembler"}, description = "Passes the next option to the assembler. The option should generally be quoted. This option can be repeated to pass multiple options.")
   private List<String> assemblerOptions = null;

   @CommandLine.Option(names = {"-e"}, description = "Execute the assembled binary file using an appropriate emulator. The emulator chosen depends on the target platform.")
   private boolean execute = false;

   @CommandLine.Option(names = {"-emu"}, description = "Execute the assembled program file by passing it to the named emulator. Implicitly assembles the output.")
   private String emulator = null;

   @CommandLine.Option(names = {"-d"}, description = "Debug the assembled binary file using C64Debugger. Implicitly assembles the output.")
   private boolean debug = false;

   @CommandLine.Option(names = {"-D"}, parameterConsumer = DefineConsumer.class, description = "Define macro to value (1 if no value given).")
   private Map<String, String> defines = null;

   @CommandLine.Option(names = {"-E"}, description = "Only run the preprocessor. Output is sent to standard out.")
   private boolean preprocess = false;

   @CommandLine.Option(names = {"-I", "-includedir"}, description = "Path to an include folder, where the compiler looks for included files. This option can be repeated to add multiple include folders.")
   private List<Path> includeDir = null;

   @CommandLine.Option(names = {"-L", "-libdir"}, description = "Path to a library folder, where the compiler looks for library (.c) or object (.o) files. This option can be repeated to add multiple library folders.")
   private List<Path> libDir = null;

   @CommandLine.Option(names = {"-F", "-fragmentdir"}, description = "Path to the ASM fragment folder, where the compiler looks for ASM fragments.")
   private Path fragmentDir = null;

   @CommandLine.Option(names = {"-P", "-platformdir", "-targetdir"}, description = "Path to a target platform folder, where the compiler looks for target platform files. This option can be repeated to add multiple target platform folders.")
   private List<Path> targetPlatformDir = null;

   @CommandLine.Option(names = {"-Ouplift"}, description = "Optimization Option. Number of combinations to test when uplifting variables to registers in a scope. By default 100 combinations are tested.")
   private Integer optimizeUpliftCombinations = null;

   @CommandLine.Option(names = {"-Onouplift"}, description = "Optimization Option. Disable the register uplift allocation phase. This will be much faster but produce significantly slower ASM.")
   private boolean optimizeNoUplift = false;

   @CommandLine.Option(names = {"-Onolongbranchfix"}, description = "Optimization Option. Disable the pass that fixes long branches. This is relevant when using the PCEAS assembler.")
   private boolean optimizeDisableLongBranchFix = false;

   @CommandLine.Option(names = {"-Ocoalesce"}, description = "Optimization Option. Enables zero-page coalesce pass which limits zero-page usage significantly, but takes a lot of compile time.")
   private boolean optimizeZeroPageCoalesce = false;

   @CommandLine.Option(names = {"-Onocoalesce"}, description = "Optimization Option. Disables coalesce completely, which reduces compile time significantly.")
   private boolean optimizeNoCoalesce = false;

   @CommandLine.Option(names = {"-Oloophead"}, description = "Optimization Option. Enabled experimental loop-head constant pass which identifies loops where the condition is constant on the first iteration.")
   private boolean optimizeLoopHeadConstant = false;

   @CommandLine.Option(names = {"-Onoloophead"}, description = "Optimization Option. Disabled experimental loop-head constant pass which identifies loops where the condition is constant on the first iteration.")
   private boolean optimizeNoLoopHeadConstant = false;

   @CommandLine.Option(names = {"-Onocache"}, description = "Optimization Option. Disables the fragment synthesis cache. The cache is enabled by default.")
   private boolean optimizeNoFragmentCache = false;

   @CommandLine.Option(names = {"-Oliverangecallpath"}, description = "Optimization Option. Enables live ranges per call path optimization, which limits memory usage and code, but takes a lot of compile time.")
   private boolean optimizeLiveRangeCallPath = false;

   @CommandLine.Option(names = {"-v"}, description = "Verbose output describing the compilation process")
   private boolean verbose = false;

   @CommandLine.Option(names = {"-vnoasm"}, description = "Verbosity Option. Don't show any generated assembler during compilation.")
   private boolean verboseAsm = false;

   @CommandLine.Option(names = {"-vasmout"}, description = "Verbosity Option. Show KickAssembler standard output during compilation.")
   private boolean verboseAsmOut = false;

   @CommandLine.Option(names = {"-vinclude"}, description = "Verbosity Option. Show file include sequence. Use to debug what gets included.")
   private boolean verboseInclude = false;

   @CommandLine.Option(names = {"-vparse"}, description = "Verbosity Option. File parsing.")
   private boolean verboseParse = false;

   @CommandLine.Option(names = {"-vcreate"}, description = "Verbosity Option. Creation of the Single Static Assignment Control Flow Graph.")
   private boolean verboseCreateSsa = false;

   @CommandLine.Option(names = {"-voptimize"}, description = "Verbosity Option. Control Flow Graph Optimization.")
   private boolean verboseSSAOptimize = false;

   @CommandLine.Option(names = {"-vsizeinfo"}, description = "Verbosity Option. Compiler Data Structure Size Information.")
   private boolean verboseSizeInfo = false;

   @CommandLine.Option(names = {"-vnonoptimize"}, description = "Verbosity Option. Choices not to optimize.")
   private boolean verboseNonOptimization = false;

   @CommandLine.Option(names = {"-vsequence"}, description = "Verbosity Option. Sequence Plan.")
   private boolean verboseSequencePlan = false;

   @CommandLine.Option(names = {"-vloop"}, description = "Verbosity Option. Loop Analysis.")
   private boolean verboseLoopAnalysis = false;

   @CommandLine.Option(names = {"-vliverange"}, description = "Verbosity Option. Variable Live Range Analysis.")
   private boolean verboseLiveRanges = false;

   @CommandLine.Option(names = {"-vuplift"}, description = "Verbosity Option. Variable Register Uplift Combination Optimization.")
   private boolean verboseUplift = false;

   @CommandLine.Option(names = {"-vunroll"}, description = "Verbosity Option. Loop Unrolling.")
   private boolean verboseLoopUnroll = false;

   @CommandLine.Option(names = {"-vfragment"}, description = "Verbosity Option. Synthesis of Assembler fragments.")
   private boolean verboseFragments = false;

   @CommandLine.Option(names = {"-vasmoptimize"}, description = "Verbosity Option. Assembler optimization.")
   private boolean verboseAsmOptimize = false;

   @CommandLine.Option(names = {"-vfixlongbranch"}, description = "Verbosity Option. Fix Long ASM branches.")
   private boolean verboseFixLongBranch = false;

   @CommandLine.Option(names = {"-vlink"}, description = "Verbosity Option. Linking object (.o) files into a program.")
   private boolean verboseLinker = false;

   @CommandLine.Option(names = {"-vprofile"}, description = "Verbosity Option. Show wall/cpu time profiling for major compile phases.")
   private boolean verboseCompileProfile = false;

   @CommandLine.Option(names = {"-Wfragment"}, description = "Warning Option. Missing fragments produces a warning instead of an error.")
   private boolean warnFragmentMissing = false;

   @CommandLine.Option(names = {"-Warraytype"}, description = "Warning Option. Non-standard array syntax produces a warning instead of an error.")
   private boolean warnArrayType = false;

   @CommandLine.Option(names = {"-fragment"}, description = "Print the ASM code for a named fragment. The fragment is loaded/synthesized and the ASM variations are written to the output.")
   private String fragment = null;

   @CommandLine.Option(names = {"-S", "-Sc"}, description = "Interleave comments with C source code in the generated ASM.")
   private boolean interleaveSourceCode = false;

   @CommandLine.Option(names = {"-Sl"}, description = "Interleave comments with C source file name and line number in the generated ASM.")
   private boolean interleaveSourceFile = false;

   @CommandLine.Option(names = {"-Si"}, description = "Interleave comments with intermediate language code and ASM fragment names in the generated ASM.")
   private boolean interleaveIclFile = false;

   @CommandLine.Option(names = {"-p", "-t", "-target", "-platform"}, description = "The target platform. Default is C64 with BASIC upstart. See #pragma target")
   private String targetPlatform = TargetPlatform.DEFAULT_NAME;

   @CommandLine.Option(names = {"-cpu"}, description = "The target CPU. Default is 6502 with illegal opcodes. See #pragma cpu")
   private String cpu = null;

   @CommandLine.Option(names = {"-T"}, description = "Link using a linker script in KickAss segment format. See #pragma link")
   private String linkScript = null;

   @CommandLine.Option(names = {"-var_model"}, description = "Configure variable optimization/memory area. Default is ssa_zp. See #pragma var_model")
   private String varModel = null;

   @CommandLine.Option(names = {"-struct_model"}, description = "Configure struct model (Values: 'unwind' or 'classic'). Default is unwind. See #pragma struct_model")
   private String structModel = null;

   @CommandLine.Option(names = {"-calling"}, description = "Configure calling convention. Default is __phicall. See #pragma calling")
   private String calling = null;

   @CommandLine.Option(names = {"-m", "-make"}, description = "Path to a file containing a list of the .c or .o files to be compiled. Each line contains a .c or .o file, or starts with # for comments.")
   private String makefile = null;

   /** Program Exit Code signaling a compile error. */
   public static final int COMPILE_ERROR = CommandLine.ExitCode.SOFTWARE;

   public static void main(String[] args) {
      final CommandLine commandLine = new CommandLine(new KickC());
      commandLine.setTrimQuotes(true);
      commandLine.setUnmatchedOptionsAllowedAsOptionParameters(true);
      final int exitCode = commandLine.execute(args);
      System.exit(exitCode);
   }

   @Override
   public Integer call() throws Exception {
      System.out.println("//--------------------------------------------------");
      System.out.println("//   " + getVersion() + " by Jesper Gravgaard   ");
      System.out.println("//--------------------------------------------------");

      Program program = new Program();

      Path currentPath = new File(".").toPath();
      Path asmPath = new File("").toPath();

      if(includeDir != null) {
         for(Path includePath : includeDir) {
            program.addIncludePath(includePath.toString());
         }
      }

      if(libDir != null) {
         for(Path libPath : libDir) {
            program.addLibraryPath(libPath.toString());
         }
      }

      if(targetPlatformDir != null) {
         for(Path platformPath : targetPlatformDir) {
            program.addTargetPlatformPath(platformPath.toString());
         }
      }

      Map<String, String> effectiveDefines = new LinkedHashMap<>();

      if(makefile != null) {
         program.getOutputFileManager().setCurrentDir(FileSystems.getDefault().getPath("."));
         Make make = new Make(makefile);
         List<Path> makeFiles = make.Parse();
         if(makeFiles != null) {
            if (processFiles == null)
               processFiles = new ArrayList<>();
            processFiles.addAll(makeFiles);
            effectiveDefines.putAll(make.getDefines());
         }
         else
            return 1;
      }


      program.setLog(new CompileLog());

      /* For the final linkage of the program */
      Linker linker = new Linker(program);

      if (outputDir != null)
         program.getOutputFileManager().setOutputDir(outputDir);
      if (outputFileName != null)
         program.getOutputFileManager().setOutputFileName(outputFileName);

      // Set up Target Platform
      try {
         final TargetPlatform platform = CParser.loadPlatformFile(targetPlatform, currentPath, program.getTargetPlatformPaths());
         program.setTargetPlatform(platform);
         program.getOutputFileManager().setBinaryExtension(platform.getOutFileExtension());
      } catch(CompileError e) {
         // Print the error and exit with compile error
         System.err.println(e.getMessage());
         return COMPILE_ERROR;
      }

      // Update link script
      if(linkScript != null) {
         program.getTargetPlatform().setLinkScriptFile(SourceLoader.loadFile(linkScript, currentPath, program.getTargetPlatformPaths()), false);
      }

      /* compile mode */
      Compiler compiler = new Compiler(program);
      if (fragmentDir == null) {
         fragmentDir = new File("fragment/").toPath();
      }
      compiler.setAsmFragmentBaseFolder(fragmentDir);

      // Initialize tmp dir manager
      TmpDirManager.init(program.getAsmFragmentBaseFolder());

      configVerbosity(compiler);

      // Initialize the master ASM fragment synthesizer
      final Path asmFragmentCacheFolder = optimizeNoFragmentCache ? null : program.getAsmFragmentBaseFolder().resolve(AsmFragmentTemplateCache.CACHE_FOLDER_NAME);
      program.initAsmFragmentMasterSynthesizer(asmFragmentCacheFolder);

      if (fragment != null) {
         if (verbose) {
            compiler.getLog().setVerboseFragmentLog(true);
         }
         compiler.getLog().setSysOut(true);
         try {
            final AsmFragmentTemplateMasterSynthesizer masterSynthesizer = compiler.getAsmFragmentMasterSynthesizer();
            final AsmFragmentTemplateSynthesizer cpuSynthesizer = masterSynthesizer.getSynthesizer(program.getTargetCpu());
            Collection<AsmFragmentSynthesisResult> fragmentTemplates = cpuSynthesizer.getBestTemplates(fragment, compiler.getLog());
            for (AsmFragmentSynthesisResult fragmentTemplate : fragmentTemplates) {
               AsmFragmentTemplateUsages.logTemplate(compiler.getLog(), fragmentTemplate, "");
            }
            if (fragmentTemplates.size() == 0) {
               compiler.getLog().append("Cannot create " + fragment);
               return COMPILE_ERROR;
            }
         } catch (CompileError e) {
            // Print the error and exit with compile error
            System.err.println(e.format());
            return COMPILE_ERROR;
         }
      }

      if(processFiles != null && !processFiles.isEmpty()) {

         program.getOutputFileManager().setCurrentDir(FileSystems.getDefault().getPath("."));
         final Path primaryCFile = program.getOutputFileManager().getCurrentDir().resolve(processFiles.get(0));
         program.getOutputFileManager().setPrimaryCFile(primaryCFile);

         Collections.reverse(processFiles); // Compile from the least dependent to the most dependent.

         // AOT2: Pre-populate the ABI registry from any .o files in the process list.
         // This must happen after the list is finalized but before the compile loop starts
         // so that Pass1AotExternResolution can resolve extern declarations.
         program.setAotAbiRegistry(dk.camelot64.kickc.linker.AotLinker.loadAotLibAbis(processFiles, program));

         for (Path processFile : processFiles) {
            if (processFile.toFile().getName().endsWith(".c")) {

               List<Path> compileFile = new ArrayList<Path>();
               compileFile.add(processFile);

               // Update link script
               if (linkScript != null) {
                  program.getTargetPlatform().setLinkScriptFile(SourceLoader.loadFile(linkScript, currentPath, program.getTargetPlatformPaths()), false);
               }

               // Update output file extension
               if (outputExtension != null) {
                  program.getTargetPlatform().setOutFileExtension(outputExtension);
                  program.getOutputFileManager().setBinaryExtension(outputExtension);
               }

               // Update CPU
               if (cpu != null) {
                  TargetCpu targetCpu = TargetCpu.getTargetCpu(cpu, false);
                  program.getTargetPlatform().setCpu(targetCpu);
               }

               if (compileFile != null && !compileFile.isEmpty()) {

                  if (outputDir != null)
                     program.getOutputFileManager().setOutputDir(outputDir);

                  if (outputFileName != null)
                     program.getOutputFileManager().setOutputFileName(outputFileName);

                  if (optimizeNoUplift)
                     compiler.setDisableUplift(true);

                  if (optimizeDisableLongBranchFix)
                     compiler.setDisableLongBranchFix(true);

                  if (optimizeUpliftCombinations != null)
                     compiler.setUpliftCombinations(optimizeUpliftCombinations);

                  if (optimizeZeroPageCoalesce)
                     compiler.enableZeroPageCoalesce();
                  if (optimizeNoCoalesce)
                     compiler.disableCoalesce();

                  if (optimizeLoopHeadConstant)
                     compiler.enableLoopHeadConstant();
                  else if (optimizeNoLoopHeadConstant)
                     compiler.disableLoopHeadConstant();

                  compiler.setEnableLiveRangeCallPath(optimizeLiveRangeCallPath);

                  if (warnFragmentMissing)
                     compiler.setWarnFragmentMissing(true);

                  if (warnArrayType)
                     compiler.setWarnArrayType(true);

                  if (varModel != null) {
                     List<String> settings = Arrays.asList(varModel.split(","));
                     settings = settings.stream().map(String::trim).collect(Collectors.toList());
                     try {
                        VariableBuilderConfig config = VariableBuilderConfig.fromSettings(settings, StatementSource.NONE);
                        config.setStructModelClassic(program.getTargetPlatform().getVariableBuilderConfig().isStructModelClassic());
                        program.getTargetPlatform().setVariableBuilderConfig(config);
                     } catch (CompileError e) {
                        System.err.println(e.getMessage());
                        return COMPILE_ERROR;
                     }
                  }

                  if (structModel != null) {
                     boolean isClassic = structModel.equalsIgnoreCase("classic");
                     program.getTargetPlatform().getVariableBuilderConfig().setStructModelClassic(isClassic);
                  }

                  if (calling != null) {
                     Procedure.CallingConvention callingConvention = Procedure.CallingConvention.getCallingConvention(calling);
                     if (callingConvention == null) {
                        System.err.println("Unknown calling convention " + calling);
                        StringBuffer supported = new StringBuffer();
                        supported.append("The supported calling conventions are: ");
                        for (Procedure.CallingConvention value : Procedure.CallingConvention.values()) {
                           supported.append(value.getName()).append(" ");
                        }
                        System.err.println(supported);
                        return COMPILE_ERROR;
                     }
                     compiler.setCallingConvention(callingConvention);
                  }

                  StringBuilder CFileNames = new StringBuilder();
                  compileFile.forEach(path -> CFileNames.append(path.toAbsolutePath().toString()).append(" "));

                  effectiveDefines.put("__KICKC__", "1");
                  if (defines != null)
                     effectiveDefines.putAll(defines);
                  if (program.getTargetPlatform().getDefines() != null)
                     effectiveDefines.putAll(program.getTargetPlatform().getDefines());
                  program.addReservedZps(program.getTargetPlatform().getReservedZps());

                  if (assemble || execute || debug || emulator != null)
                     program.getOutputFileManager().setAssembleOutput(true);

                  if (preprocess) {
                     System.out.println("Preprocessing " + CFileNames);
                     try {
                        compiler.preprocess(compileFile, effectiveDefines);
                     } catch (CompileError e) {
                        // Print the error and exit with compile error
                        System.err.println(e.getMessage());
                        return COMPILE_ERROR;
                     }
                     return null;
                  }

                  boolean compiled = false;
                  try {
                     compiled = compiler.compile(compileFile, effectiveDefines);
                  } catch (CompileError e) {
                     // Print the error and exit with compile error
                     System.err.println(e.format());
                     return COMPILE_ERROR;
                  }
                  if (compiled) {

                     program.getOutputFileManager().setPrimaryCFile(compileFile.get(0));

                     Path objectFilePath = program.getOutputFileManager().getObjectFile("");
                     System.out.println("Writing     " + FileNameUtils.adjustPath(objectFilePath.toString()) + " - (object library file)");
                     LinkObjectFile objectFile = new LinkObjectFile(program, objectFilePath);
                     objectFile.generateObjectFile(program.getAsm());

                     asmPath = program.getOutputFileManager().getAsmObjectFile();
                     System.out.println("Writing     " + FileNameUtils.adjustPath(asmPath.toString()) + " - (intermediary assembler file)");
                     FileOutputStream asmOutputStream = new FileOutputStream(asmPath.toFile());
                     OutputStreamWriter asmWriter = new OutputStreamWriter(asmOutputStream);
                     String asmCodeString = program.getAsm().toString(new AsmProgram.AsmPrintState(interleaveSourceFile, interleaveSourceCode, interleaveIclFile, false), program);
                     asmWriter.write(asmCodeString);
                     asmWriter.close();
                     asmOutputStream.close();


                     // In case of asm library exports, we generate the exported procedure prototypes,
                     // to be imported into the C program. These prototypes set the register and zeropage usages.
                     // TODO: I need to add an assert function to validate that each exported procedure is also declared and defined!
                     AsmExportLibrary asmExportLibrary = program.getAsmExportLibrary();
                     Path asmExportHeaderPath = program.getOutputFileManager().getAsmExportHeaderFile();
                     if (asmExportLibrary != null) {
                        asmExportLibrary.writePrototypes(program, asmExportHeaderPath);
                        // AOT5: also emit the plain .i header for ABI-first consumers [AOT-I-FILE-01].
                        Path externPrototypePath = program.getOutputFileManager().getExternPrototypeFile();
                        asmExportLibrary.writePlainPrototypes(program, externPrototypePath);
                     }

                     // Save the fragment synthesizer cache files
                     program.getAsmFragmentMasterSynthesizer().finalize(compiler.getLog());

                     program.copyResourceFiles();
                  }
               }
               program.clean();
            } // Compile
         }

         Collections.reverse(processFiles); // Reverse again for the linkage, the first file is the output.

         ArrayList<Path> objectFiles = new ArrayList<>();
         for (Path processFile : processFiles) {
            if (processFile.getFileName().toString().toLowerCase().endsWith(".c")) {
               objectFiles.add(FileNameUtils.replaceExtension(processFile, ".o"));
            }
         }

         {
            final Path primaryOFile = program.getOutputFileManager().getCurrentDir().resolve(objectFiles.get(0));
            program.getOutputFileManager().setPrimaryCFile(primaryOFile);

            configVerbosity(linker);

            linker.link(objectFiles, program.getLibraryPaths());

            asmPath = program.getOutputFileManager().getAsmOutputFile();
            System.out.println("Writing      " + FileNameUtils.adjustPath(asmPath.toString()) + " - (kickassembler file)");
            FileOutputStream asmOutputStream = new FileOutputStream(asmPath.toFile());
            OutputStreamWriter asmWriter = new OutputStreamWriter(asmOutputStream);
            String asmCodeString = program.getAsm().toString(new AsmProgram.AsmPrintState(interleaveSourceFile, interleaveSourceCode, interleaveIclFile, false), program);
            asmWriter.write(asmCodeString);
            asmWriter.close();
            asmOutputStream.close();
         }


         // Assemble the asm-file if instructed
         Path outputBinaryFilePath = program.getOutputFileManager().getBinaryOutputFile();

         // Find emulator - if set by #pragma
         if (emulator == null) {
            if (program.getTargetPlatform().getEmulatorCommand() != null && (debug || execute))
               emulator = program.getTargetPlatform().getEmulatorCommand();
            else if (debug)
               emulator = "C64Debugger";
            else if (execute)
               emulator = "x64sc";
         }

         if (assemble || emulator != null) {
            Path kasmLogPath = program.getOutputFileManager().getOutputFile("klog");
            List<String> assembleCommand = new ArrayList<>();
            assembleCommand.add(asmPath.toString());
            assembleCommand.add("-log");
            assembleCommand.add(kasmLogPath.toString());
            final String linkScriptBody = program.getTargetPlatform().getLinkScriptBody();
            if (!linker.isExportLibrary()) {
               if (!linkScriptBody.contains(".file") && !linkScriptBody.contains(".disk")) {
                  assembleCommand.add("-o");
                  assembleCommand.add(outputBinaryFilePath.toString());
               }
               System.out.println("Assembling   " + FileNameUtils.adjustPath(outputBinaryFilePath.toString()));
            } else {
               // #820/47 - Do not generate a .prg for asm libraries.
               System.out.println("Assembling to library, no executable artefact created.");
               assembleCommand.add("-binfile");
            }
            assembleCommand.add("-vicesymbols");
            assembleCommand.add("-showmem");
            assembleCommand.add("-debugdump");
            // Add passed options
            if (assemblerOptions != null)
               assembleCommand.addAll(assemblerOptions);

            if (verbose) {
               System.out.print("Assembling command: java -jar KickAss.jar ");
               for (String cmd : assembleCommand) {
                  System.out.print(cmd + " ");
               }
               System.out.println();
            }
            ByteArrayOutputStream kasmLogOutputStream = new ByteArrayOutputStream();
            PrintStream originalOut = System.out;
            if (!verboseAsmOut) {
               System.setOut(new PrintStream(kasmLogOutputStream));
            }
            int kasmResult = -1;
            try {
               CharToPetsciiConverter.setCurrentEncoding("screencode_mixed");
               kasmResult = KickAssembler65CE02.main2(assembleCommand.toArray(new String[0]));
            } catch (Throwable e) {
               System.err.println("KickAssembling file failed! " + e.getMessage());
               return COMPILE_ERROR;
            } finally {
               System.setOut(originalOut);
            }
            if (kasmResult != 0) {
               System.err.println("KickAssembling file failed! " + kasmLogOutputStream.toString());
               return COMPILE_ERROR;
            }
         }

         if(emitRuntimeMeta) {
            Path vsPath = program.getOutputFileManager().getOutputFile("vs");
            Path metaPath = program.getOutputFileManager().getOutputFile("runtime.meta");
            try {
               RuntimeMetaEmitter.emit(program, vsPath, metaPath);
               System.out.println("Writing      " + FileNameUtils.adjustPath(metaPath.toString()) + " - (runtime meta)");
            } catch(Exception e) {
               System.err.println("Warning: cannot emit runtime meta file " + metaPath + " - " + e.getMessage());
            }
         }

         // Execute the binary file if instructed
         if (emulator != null) {
            List<String> emulatorCommand = new ArrayList<>();
            emulatorCommand.addAll(Arrays.asList(emulator.split(" ")));

            // Find commandline options for the emulator
            if (emulator.equals("C64Debugger")) {
               Path viceSymbolsPath = program.getOutputFileManager().getOutputFile("vs");
               emulatorCommand.add("-symbol");
               emulatorCommand.add(viceSymbolsPath.toString());
               emulatorCommand.add("-autojmp");
               emulatorCommand.add("-prg");
            }
            // The program names used by VICE emulators
            List<String> viceEmus = Arrays.asList("x64", "x64sc", "x128", "x64dtv", "xcbm2", "xcbm5x0", "xpet", "xplus4", "xscpu64", "xvic");
            if (viceEmus.contains(emulator)) {
               Path viceSymbolsPath = program.getOutputFileManager().getOutputFile("vs");
               emulatorCommand.add("-moncommands");
               emulatorCommand.add(viceSymbolsPath.toAbsolutePath().toString());
            }
            emulatorCommand.add(outputBinaryFilePath.toAbsolutePath().toString());
            System.out.println("Executing " + outputBinaryFilePath + " using " + emulator);
            if (verbose) {
               System.out.println("Executing command:  " + String.join(" ", emulatorCommand));
            }
            try {
               ProcessBuilder processBuilder = new ProcessBuilder();
               processBuilder.command(emulatorCommand);
               processBuilder.inheritIO();
               Process process = processBuilder.start();
               process.waitFor();
            } catch (Throwable e) {
               System.err.println("Executing emulator failed! " + e.getMessage());
               return COMPILE_ERROR;
            }
         }
      }

      if(TmpDirManager.MANAGER != null)
         TmpDirManager.MANAGER.cleanup();

      return CommandLine.ExitCode.OK;
   }

   private void configVerbosity(Compiler compiler) {
      boolean profileCompileSteps = verboseCompileProfile || Boolean.getBoolean("kickc.profile.compileSteps");

      if (verbose) {
         compiler.getLog().setSysOut(true);
      }

      if(profileCompileSteps) {
         compiler.getLog().setProfileCompileSteps(true);
         compiler.getLog().setSysOut(true);
      }

      if (verboseInclude) {
         compiler.getLog().setVerboseInclude(true);
      }

      if (verboseParse) {
         compiler.getLog().setVerboseParse(true);
         compiler.getLog().setSysOut(true);
      }
      if (verboseCreateSsa) {
         compiler.getLog().setVerboseCreateSsa(true);
         compiler.getLog().setSysOut(true);
      }
      if (verboseSSAOptimize) {
         compiler.getLog().setVerboseSSAOptimize(true);
         compiler.getLog().setSysOut(true);
      }
      if (verboseSizeInfo) {
         compiler.getLog().setVerboseSizeInfo(true);
         compiler.getLog().setSysOut(true);
      }
      if (verboseNonOptimization) {
         compiler.getLog().setVerboseNonOptimization(true);
         compiler.getLog().setSysOut(true);
      }
      if (verboseSequencePlan) {
         compiler.getLog().setVerboseSequencePlan(true);
         compiler.getLog().setSysOut(true);
      }
      if (verboseLoopAnalysis) {
         compiler.getLog().setVerboseLoopAnalysis(true);
         compiler.getLog().setSysOut(true);
      }
      if (verboseLoopUnroll) {
         compiler.getLog().setVerboseLoopUnroll(true);
         compiler.getLog().setSysOut(true);
      }
      if (verboseLiveRanges) {
         compiler.getLog().setVerboseLiveRanges(true);
         compiler.getLog().setSysOut(true);
      }
      if (verboseUplift) {
         compiler.getLog().setVerboseUplift(true);
         compiler.getLog().setSysOut(true);
      }
      if (verboseFragments) {
         compiler.getLog().setVerboseFragmentLog(true);
         compiler.getLog().setSysOut(true);
      }
      if (verboseAsmOptimize) {
         compiler.getLog().setVerboseAsmOptimize(true);
         compiler.getLog().setSysOut(true);
      }
      if (verboseAsm) {
         compiler.getLog().setVerboseAsm(false);
         compiler.getLog().setSysOut(true);
      }
      if (verboseFixLongBranch) {
         compiler.getLog().setVerboseFixLongBranch(true);
         compiler.getLog().setSysOut(true);
      }
   }

   private void configVerbosity(Linker linker) {
      if (verbose) {
         linker.getLog().setSysOut(true);
      }

      if (verboseLinker) {
         linker.getLog().setVerboseLink(true);
         linker.getLog().setSysOut(true);
      }

   }

   /**
    * Get the current version of KickC
    *
    * @return The name and version (eg "KickC 0.5")
    */
   private String getVersion() {
      return new CommandLine(new KickC()).getCommandSpec().version()[0];
   }

   /**
    * Picocli Parameter Consumer for -D defines that allow both -Dname and -Dname=Value
    */
   static class DefineConsumer implements CommandLine.IParameterConsumer {
      @Override
      public void consumeParameters(
            Stack<String> args,
            CommandLine.Model.ArgSpec argSpec,
            CommandLine.Model.CommandSpec commandSpec) {
         if(args.isEmpty()) {
            throw new CommandLine.ParameterException(commandSpec.commandLine(),
                  "Missing required parameter");
         }
         String parameter = args.pop();
         String[] keyValue = parameter.split("=", 2);
         String key = keyValue[0];
         String value = keyValue.length > 1
               ? keyValue[1]
               : "1";
         Map<String, String> map = argSpec.getValue();
         if(map == null) {
            map = new LinkedHashMap<>();
            argSpec.setValue(map);
         }
         map.put(key, value);
      }
   }

}
