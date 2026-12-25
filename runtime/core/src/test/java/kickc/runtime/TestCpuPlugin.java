package kickc.runtime;

import kickc.cpu.Cpu65xx;
import kickc.cpu.CpuAddressingMode;
import kickc.cpu.CpuOpcode;
import kickc.ic.CpuBus;
import kickc.ic.CpuEngine;
import kickc.ic.CpuModule;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.json.Json;
import javax.swing.SwingUtilities;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.ServiceConfigurationError;
import java.util.StringJoiner;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;

import static org.junit.jupiter.api.Assertions.*;

/** Exercise discovery in a fresh runner JVM with the provider available only in the external JAR. */
public class TestCpuPlugin {
   @TempDir Path directory;

   /** A test CPU with a single instruction that adds an immediate and displays the running sum. */
   public static class Adder extends Cpu65xx implements CpuModule {
      public Adder() {
         super("adder", false);
         addOpcode(0x02, "addshow", CpuAddressingMode.IMM, 3, "A");
      }

      @Override public String id() { return "adder"; }
      @Override public List<String> aliases() { return List.of("sum"); }
      @Override public Cpu65xx instructionSet() { return this; }
      @Override public CpuEngine create(CpuBus bus) { return new AdderEngine(bus); }
   }

   public static final class AdderEngine extends CpuEngine {
      public AdderEngine(CpuBus bus) { super(bus); }

      @Override public void execute(CpuOpcode opcode) {
         a = (a + bus.fetch(pc++)) & 255;
         bus.write(0x0400, a);
      }

      @Override public void interrupt(int vector) { throw new UnsupportedOperationException(); }
   }

   public static final class Duplicate extends Adder {
      @Override public String id() { return "mos6502x"; }
   }

   @Test
   void externalInstructionSetAppearsInHelpAndExecutesByAlias() throws Exception {
      Path plugin = providerJar(Adder.class);
      String help = run(plugin, 0, "--help");
      assertTrue(help.contains("adder"), help);

      Path prg = Files.write(directory.resolve("add.prg"), new byte[]{1, 8, 2, 0x10, 2, 0x12, 0});
      String output = run(plugin, 0, "--cpu", "sum", "--log", "--json", "--no-default-regions",
            "--screen=false", "--state=false", "-n", "4", prg.toString());
      assertTrue(output.contains("cpu=adder"), output);
      assertTrue(output.contains("ADDSHOW #$12"), output);
      try(var input = Files.newInputStream(directory.resolve("add.runtime.json"));
          var reader = Json.createReader(input)) {
         var screen = reader.readObject().getJsonArray("observations").getJsonObject(0);
         assertTrue(screen.getString("actual").startsWith("22 "));
      }
   }

   @Test
   void externalModuleCannotReplaceABuiltInCpu() throws Exception {
      String output = run(providerJar(Duplicate.class), 2, "--help");
      assertTrue(output.contains("Duplicate CPU name") && output.contains("mos6502x"), output);
   }

   @Test
   void loadAfterStartupRejectsConflictsAtomicallyAndRunsTheNewCpu() throws Exception {
      Path conflict = providerJar(Adder.class, Duplicate.class);
      Path valid = providerJar(Adder.class);
      // Copy just the probe into the child classpath. The providers must come from the JARs.
      String name = LoadProbe.class.getName().replace('.', '/') + ".class";
      Path probe = directory.resolve(name);
      Files.createDirectories(probe.getParent());
      try(var bytes = LoadProbe.class.getResourceAsStream("/" + name)) {
         assertNotNull(bytes, name);
         Files.copy(bytes, probe);
      }
      launch(LoadProbe.class, "", 0, conflict.toString(), valid.toString());
   }

   /** Keep the registry and any open provider JARs confined to the lifetime of the child process. */
   public static final class LoadProbe {
      public static void main(String[] args) throws Exception {
         var original = RuntimeCpu.available();
         var before = new ArrayList<>(original);
         var defaultCpu = RuntimeCpu.defaultCpu();
         var runtime = new InProcess6502Runtime(defaultCpu);
         runtime.resetTo(0x1000);
         runtime.write(0x1000, 0x02); // ADDSHOW #42 on the new CPU
         runtime.write(0x1001, 42);
         var run = new C64ScreenViewer.InteractiveRun(runtime, 2);
         var menu = new AtomicReference<RuntimeCpuMenu>();
         SwingUtilities.invokeAndWait(() -> menu.set(run.cpuMenu()));
         runtime.write(0x1000, 0xa9); // Change the live image to LDA #7, BRK
         runtime.write(0x1001, 7);
         runtime.write(0x0401, 7);
         assertEquals(InProcess6502Runtime.StopReason.BRK, run.execute(100));
         assertEquals(7, runtime.getAccumulator());
         assertThrows(IllegalArgumentException.class, () -> RuntimeCpu.parse("adder"));

         // The valid provider precedes the duplicate in the same service file.
         var error = assertThrows(ServiceConfigurationError.class, () -> RuntimeCpu.load(Path.of(args[0])));
         assertTrue(error.getMessage().contains("Duplicate CPU name"), error.getMessage());
         assertEquals(before, RuntimeCpu.available());
         assertSame(defaultCpu, RuntimeCpu.parse("mos6502"));
         assertThrows(IllegalArgumentException.class, () -> RuntimeCpu.parse("adder"));
         assertThrows(IllegalArgumentException.class, () -> RuntimeCpu.parse("sum"));

         var added = RuntimeCpu.load(Path.of(args[1]));
         var adder = RuntimeCpu.parse("adder");
         assertEquals(List.of(adder), added);
         assertSame(adder, RuntimeCpu.parse("sum"));
         assertEquals(before, original);
         assertEquals(before.size() + 1, RuntimeCpu.available().size());
         assertTrue(RuntimeCpu.available().contains(adder));

         // Refresh alone is passive. Completing a load from this menu requests a reset.
         SwingUtilities.invokeAndWait(() -> {
            menu.get().refresh();
            var item = menu.get().getItem(before.size());
            assertEquals("adder", item.getText());
            assertFalse(item.isSelected());
            menu.get().jarLoaded(added);
            assertTrue(item.isSelected());
         });
         assertSame(defaultCpu, runtime.getCpu()); // Only the emulation thread changes CPUs.
         assertEquals(InProcess6502Runtime.StopReason.BRK, run.execute(100));
         assertSame(adder, runtime.getCpu());
         assertEquals(42, runtime.peek(0x0400));
         assertEquals(0x20, runtime.peek(0x0401));
         assertEquals(0x1003, runtime.getProgramCounter());
         assertEquals(10, runtime.getCycles()); // ADDSHOW + BRK
      }
   }

   @SafeVarargs
   private final Path providerJar(Class<? extends CpuModule>... providers) throws IOException {
      Path file = Files.createTempFile(directory, "test cpu", ".jar");
      try(var jar = new JarOutputStream(Files.newOutputStream(file))) {
         jar.putNextEntry(new JarEntry("META-INF/services/" + CpuModule.class.getName()));
         for(var provider : providers)
            jar.write((provider.getName() + "\n").getBytes(StandardCharsets.UTF_8));
         for(Class<?> type : List.of(Adder.class, AdderEngine.class, Duplicate.class)) {
            String name = type.getName().replace('.', '/') + ".class";
            jar.putNextEntry(new JarEntry(name));
            try(var bytes = type.getResourceAsStream("/" + name)) {
               assertNotNull(bytes, name);
               bytes.transferTo(jar);
            }
         }
      }
      return file;
   }

   private String run(Path plugin, int expectedExit, String... args) throws Exception {
      return launch(Mos6502Runner.class, plugin.toString(), expectedExit, args);
   }

   private String launch(Class<?> main, String cpuPath, int expectedExit, String... args) throws Exception {
      Path tests = Path.of(getClass().getProtectionDomain().getCodeSource().getLocation().toURI());
      String classpath = System.getProperty("surefire.test.class.path", System.getProperty("java.class.path"));
      var mainClasses = new StringJoiner(File.pathSeparator);
      for(String entry : classpath.split(File.pathSeparator))
         if(!Path.of(entry).toAbsolutePath().normalize().equals(tests)) mainClasses.add(entry);
      mainClasses.add(directory.toString());

      var command = new ArrayList<>(List.of(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
            "-Dkickc.ic.path=" + cpuPath, "-cp", mainClasses.toString(), main.getName()));
      command.addAll(List.of(args));
      Path log = directory.resolve("runner.log");
      Process runner = new ProcessBuilder(command).redirectErrorStream(true).redirectOutput(log.toFile()).start();
      if(!runner.waitFor(45, TimeUnit.SECONDS)) {
         runner.destroyForcibly().waitFor();
         fail("RT runner timed out");
      }
      String output = Files.readString(log);
      assertEquals(expectedExit, runner.exitValue(), output);
      return output;
   }
}
