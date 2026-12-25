package kickc.test;

import kickc.Emulator;
import kickc.model.TargetCpu;
import kickc.runtime.RuntimeCpu;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class TestEmulator {
   private static final Path BINARY = Path.of("demo program.prg").toAbsolutePath();
   private static final Path SYMBOLS = Path.of("demo program.vs");

   @ParameterizedTest
   @EnumSource(TargetCpu.class)
   void runtimeUsesTheCompiledInstructionSet(TargetCpu cpu) {
      var command = Emulator.command("runtime --screen", BINARY, SYMBOLS, cpu);
      assertEquals(List.of("runtime", "--cpu", cpu.getName(), "--screen", BINARY.toString()), command);
      assertSame(cpu.getCpu65xx(), RuntimeCpu.parse(command.get(2)).instructionSet());
   }

   @ParameterizedTest
   @ValueSource(strings = {"--cpu", "-cpu"})
   void runtimeKeepsAnExplicitCpu(String option) {
      assertEquals(List.of("runtime", option, "wdc65c02", BINARY.toString()),
            Emulator.command("runtime " + option + " wdc65c02", BINARY, null, TargetCpu.MOS6502));
      assertEquals(List.of("runtime", option + "=wdc65c02", BINARY.toString()),
            Emulator.command("runtime " + option + "=wdc65c02", BINARY, null, TargetCpu.MOS6502));
   }

   @Test
   void viceKeepsMachineOptions() {
      assertEquals(List.of("xvic", "-memory", "8k", "-moncommands", SYMBOLS.toAbsolutePath().toString(), BINARY.toString()),
            Emulator.command("xvic -memory 8k", BINARY, SYMBOLS));
   }

   @Test
   void quotedWindowsPathAndArguments() {
      String exe = "C:\\Program Files\\VICE\\x64sc.exe";
      assertEquals(List.of(exe, "-config", "my settings.ini", "-moncommands", SYMBOLS.toAbsolutePath().toString(), BINARY.toString()),
            Emulator.command("\"" + exe + "\" -config \"my settings.ini\"", BINARY, SYMBOLS));
   }

   @Test
   void debuggerReceivesSymbolAndLaunchFlags() {
      assertEquals(List.of("C64Debugger", "-symbol", SYMBOLS.toString(), "-autojmp", "-prg", BINARY.toString()),
            Emulator.command("C64Debugger", BINARY, SYMBOLS));
   }

   @Test
   void otherEmulatorsReceiveLiteralArguments() {
      assertEquals(List.of("other", "$HOME", "*.cfg", BINARY.toString()),
            Emulator.command("other $HOME *.cfg", BINARY, SYMBOLS, TargetCpu.WDC65C02));
      assertThrows(IllegalArgumentException.class, () -> Emulator.command("\"other", BINARY, SYMBOLS));
   }
}
