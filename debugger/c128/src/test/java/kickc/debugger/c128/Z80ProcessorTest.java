package kickc.debugger.c128;

import kickc.debugger.BreakConditions;
import kickc.debugger.DebugBackend;
import kickc.debugger.Disassembler;
import kickc.debugger.Variables;
import kickc.runtime.RuntimeCpu;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class Z80ProcessorTest {
   private static DebugBackend.Stop stop(int alternate) {
      var cpu = new Z80Processor(0x100, 0xff00, 0x7f41, 0xabcd, 0x1234, 0xcafe, 0x1111, 0x2222,
            alternate, 0x8888, 0x9999, 0xffff, 0x80, 0x45, 2, true, false, false);
      var memory = new byte[65536];
      memory[0x100] = (byte)0xcd;
      memory[0x101] = 5;
      return new DebugBackend.Stop("Test", false, cpu.pc(), 0x7f, 0, 0, cpu.sp(), 0x41, 0, memory,
            List.of(), null, RuntimeCpu.defaultCpu(), 0, cpu);
   }

   @Test void debuggerUsesZ80RegisterWidthsAndInstructionBoundaries() {
      var state = stop(0x3f08);
      var cpu = state.processor();
      assertEquals("SZYHXPNC", cpu.flagNames());
      assertEquals(new Disassembler.Instruction(3, "call $0005"), cpu.decode(state, 0x100));
      var vars = Variables.empty();
      for(var register : cpu.registers(state)) {
         var watch = vars.inspect("%" + register.name(), state);
         assertEquals(register.name(), watch.address());
         assertTrue(watch.value().endsWith((register.word() ? "$%04X" : "$%02X").formatted(register.value())));
      }
      assertEquals("171  $AB", vars.inspect("%B", state).value());
      assertEquals("205  $CD", vars.inspect("%C", state).value());
      assertEquals("43981  $ABCD", vars.inspect("%bc", state).value());
      assertEquals("65535  $FFFF", vars.inspect("%hl2", state).value());
      assertEquals("Unknown register", vars.inspect("%X", state).value());
   }

   @Test void conditionParserSupportsAlternatePairsAndInterruptFlipFlops() {
      var vars = Variables.empty();
      var rule = new BreakConditions(List.of("changed(%af2) && %IFF1 == 1 && %IFF2 == 0 && %HL == $CAFE"));
      var monitor = rule.monitor(vars);
      assertNull(monitor.check(stop(1)));
      assertNotNull(monitor.check(stop(0x101)));
      assertNull(monitor.check(stop(0x101)));
      assertThrows(IllegalArgumentException.class, () -> new BreakConditions(List.of("%AF3 == 0")).monitor(vars));
      assertThrows(IllegalArgumentException.class, () -> new BreakConditions(List.of("%2AF == 0")));
   }
}
