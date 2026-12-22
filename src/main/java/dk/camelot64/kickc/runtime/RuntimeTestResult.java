package dk.camelot64.kickc.runtime;

import javax.json.Json;
import javax.json.JsonArrayBuilder;
import javax.json.JsonObject;
import javax.json.JsonObjectBuilder;
import java.util.HexFormat;
import java.util.List;

/** A run and its observations. A CLI run without expectations has no pass/fail verdict. */
public record RuntimeTestResult(String program, String mode, InProcess6502Runtime.ExecutionResult execution,
                                int payloadBytes, Integer codeBytes, Integer zeroPageBytes,
                                List<Observation> observations, RuntimeMemoryMonitor.Summary memory) {
   public RuntimeTestResult(String program, String mode, InProcess6502Runtime.ExecutionResult execution,
                            int payloadBytes, Integer codeBytes, Integer zeroPageBytes, List<Observation> observations) {
      this(program, mode, execution, payloadBytes, codeBytes, zeroPageBytes, observations, null);
   }

   public RuntimeTestResult {
      observations = List.copyOf(observations);
   }

   public record Observation(String name, Integer address, String expected, String actual) {
      public boolean matches() {
         return expected == null || expected.equals(actual);
      }

      public static Observation memory(String name, int address, byte[] memory, int length) {
         return new Observation(name, address, null, hex(memory, address, length));
      }
   }

   public static String hex(byte[] ram, int start, int count) {
      return HexFormat.ofDelimiter(" ").withUpperCase().formatHex(ram, start, start + count);
   }

   public JsonObject toJson() {
      JsonArrayBuilder checks = Json.createArrayBuilder();
      boolean evaluated = false;
      boolean passed = true;
      for (Observation observation : observations) {
         JsonObjectBuilder item = Json.createObjectBuilder().add("name", observation.name())
               .add("actual", observation.actual());
         if (observation.address() != null)
            item.add("address", String.format("$%04X", observation.address()));
         if (observation.expected() != null) {
            item.add("expected", observation.expected()).add("passed", observation.matches());
            evaluated = true;
            passed &= observation.matches();
         }
         checks.add(item);
      }
      JsonObjectBuilder report = Json.createObjectBuilder()
            .add("program", program).add("mode", mode)
            .add("termination", execution.returnedByRts() ? "RETURN" : execution.stopReason().name())
            .add("pc", execution.programCounter()).add("sp", execution.stackPointer())
            .add("instructions", execution.executedInstructions()).add("cycles", execution.cycles())
            .add("payloadBytes", payloadBytes).add("observations", checks);
      if (execution.detail() != null) report.add("detail", execution.detail());
      if (codeBytes != null) report.add("codeBytes", codeBytes);
      if (zeroPageBytes != null) report.add("zeroPageBytes", zeroPageBytes);
      if (memory != null) {
         JsonObjectBuilder stats = Json.createObjectBuilder()
               .add("writes", memory.writes()).add("distinctWrites", memory.distinctWrites())
               .add("guardBytes", memory.guardBytes()).add("requiredBytes", memory.requiredBytes())
               .add("missingBytes", memory.missingBytes())
               .add("stackDepth", memory.stackDepth()).add("maxStackDepth", memory.maxStackDepth())
               .add("stackLimit", memory.stackLimit()).add("pushes", memory.pushes()).add("pops", memory.pops());
         if (memory.firstMissingWrite() != null) stats.add("firstMissingWrite", memory.firstMissingWrite());
         RuntimeMemoryMonitor.Violation fault = memory.fault();
         if (fault != null) {
            JsonObjectBuilder error = Json.createObjectBuilder().add("pc", fault.pc()).add("message", fault.message());
            if (fault.address() != null) error.add("address", fault.address());
            if (fault.previousValue() != null) error.add("previousValue", fault.previousValue());
            if (fault.attemptedValue() != null) error.add("attemptedValue", fault.attemptedValue());
            stats.add("violation", error);
         }
         report.add("memory", stats);
      }
      if (evaluated) report.add("passed", passed);
      return report.build();
   }
}
