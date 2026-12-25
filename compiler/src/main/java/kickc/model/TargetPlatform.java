package kickc.model;

import kickc.model.values.StringEncoding;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The target platform the compiler is creating a program for.
 * <p>
 * The target platform is represented by a .tgt-file in the target-folder, which typically sets up
 * link script, cpu, emulator and some platform #defines
 */
public class TargetPlatform {

   /** The name of the default target platform. */
   public static String DEFAULT_NAME = "c64";

   /** The platform name. */
   private String name;

   /** The target CPU. */
   private TargetCpu cpu;

   /** The default program start address. */
   private Number startAddress;

   /** The link script file. */
   private File linkScriptFile;

   /** Holds if the link script is a default link script file or given by the program.
    * true if default
    * false in all other cases
    */
   private boolean defaultLinkScriptFile;

   /** The command to use for starting an emulator. */
   private String emulatorCommand;

   /** The output file extension. */
   private String outFileExtension;

   /** The default string encoding. */
   private StringEncoding encoding;

   /** A number of preprocessor macro defines. */
   private Map<String, String> defines = null;

   /** Reserved zeropage addresses. */
   private List<Integer> reservedZps = new ArrayList<>();

   /** Configuration for the variable builder. */
   private VariableBuilderConfig variableBuilderConfig;
   
   /** Default interrupt type. */
   private String interruptType = "hardware_all";

   public TargetPlatform(String name) {
      this.name = name;
      VariableBuilderConfig config = new VariableBuilderConfig();
      VariableBuilderConfig.defaultPreConfig(config);
      VariableBuilderConfig.defaultPostConfig(config);
      this.variableBuilderConfig = config;
   }

   public String getName() {
      return name;
   }

   public void setName(String name) {
      this.name = name;
   }

   public TargetCpu getCpu() {
      return cpu;
   }

   public void setCpu(TargetCpu cpu) {
      this.cpu = cpu;
   }

   public Number getStartAddress() {
      return startAddress;
   }

   public void setStartAddress(Number startAddress) {
      this.startAddress = startAddress;
   }

   public File getLinkScriptFile() {
      return linkScriptFile;
   }

   public boolean isDefaultLinkScriptFile() { return this.defaultLinkScriptFile; }

   public void setLinkScriptFile(File linkScriptFile, boolean defaultLinkScriptFile) {
      this.linkScriptFile = linkScriptFile;
      this.defaultLinkScriptFile = defaultLinkScriptFile;
   }

   public String getLinkScriptBody() {
      final File linkScriptFile = getLinkScriptFile();
      if(linkScriptFile == null)
         throw new InternalError("No link script found! Cannot link program.");
      String linkScriptBody = null;
      try {
         linkScriptBody = new String(Files.readAllBytes(linkScriptFile.toPath()));
      } catch(IOException e) {
         throw new CompileError("Cannot read link script file " + linkScriptFile.getAbsolutePath(), e);
      }
      // Share a link script across machines with different hardware constants.
      if(defines != null && linkScriptBody.contains("%{"))
         for(var define : defines.entrySet())
            linkScriptBody = linkScriptBody.replace("%{" + define.getKey() + "}", define.getValue());
      return linkScriptBody;
   }

   public String getEmulatorCommand() {
      return emulatorCommand;
   }

   public void setEmulatorCommand(String emulatorCommand) {
      this.emulatorCommand = emulatorCommand;
   }

   public String getOutFileExtension() {
      return outFileExtension;
   }

   public void setOutFileExtension(String outFileExtension) {
      this.outFileExtension = outFileExtension;
   }

   public Map<String, String> getDefines() {
      return defines;
   }

   public void setDefines(Map<String, String> defines) {
      this.defines = defines;
   }

   public void setReservedZps(List<Integer> reservedZps) {
      this.reservedZps = reservedZps;
   }

   public List<Integer> getReservedZps() {
      return reservedZps;
   }

   public VariableBuilderConfig getVariableBuilderConfig() {
      return variableBuilderConfig;
   }

   public void setVariableBuilderConfig(VariableBuilderConfig variableBuilderConfig) {
      this.variableBuilderConfig = variableBuilderConfig;
   }

   public StringEncoding getEncoding() {
      return encoding;
   }

   public void setEncoding(StringEncoding encoding) {
      this.encoding = encoding;
   }

   public void setInterruptType(String interruptType) {
      this.interruptType = interruptType;
   }

   public String getInterruptType() {
      return interruptType;
   }
}
