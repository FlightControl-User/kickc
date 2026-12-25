package kickc.runtime;

import kickc.cpu.Cpu65xx;
import kickc.cpu.CpuOpcode;
import kickc.ic.CpuModule;
import kickc.ic.IcModules;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.ServiceConfigurationError;
import java.util.function.IntUnaryOperator;
import java.util.stream.Collectors;

/** A discovered RT CPU. The runner and debugger share one descriptor per provider. */
public final class RuntimeCpu {
   private record Registry(List<RuntimeCpu> available, Map<String, RuntimeCpu> names) {}
   private static volatile Registry registry = new Registry(List.of(), Map.of());
   static final String NO_CPUS = "No RT CPU providers found. Place a CPU JAR in the ic directory next to " +
         "the executable JAR or use -Dkickc.ic.path=path/to/cpu.jar before -jar.";

   static {
      register(IcModules.discover(), true);
   }

   private final IcModules.CpuEntry entry;
   private volatile Loaded loaded;
   private record Loaded(CpuModule module, Cpu65xx instructions, Decoder decoder) {}

   private RuntimeCpu(IcModules.CpuEntry entry) {
      this.entry = entry;
   }

   private Loaded loaded() {
      Loaded result = loaded;
      return result == null ? initialize() : result;
   }

   private synchronized Loaded initialize() {
      if(loaded == null) {
         CpuModule module = entry.factory().get();
         Cpu65xx instructions = module.instructionSet();
         if(instructions == null)
            throw new ServiceConfigurationError("Missing instruction set in " + module.getClass().getName());
         Decoder decoder = new Decoder();
         for(CpuOpcode opcode : instructions.getAllOpcodes()) decoder.add(opcode);
         loaded = new Loaded(module, instructions, decoder);
      }
      return loaded;
   }

   /**
    * Register all CPU providers in a trusted JAR for the lifetime of this process.
    * Returns just the new descriptors, or throws without publishing any of them.
    */
   public static synchronized List<RuntimeCpu> load(Path jar) {
      IcModules catalog = IcModules.load(jar);
      try {
         return register(catalog, false);
      } catch(RuntimeException | Error failure) {
         try { catalog.close(); } catch(IOException ex) { failure.addSuppressed(ex); }
         if(failure instanceof Error error && !(error instanceof ServiceConfigurationError || error instanceof LinkageError))
            throw error;
         throw new ServiceConfigurationError("Cannot load CPU JAR " + jar + ": " + failure.getMessage(), failure);
      }
   }

   /** Bind an embedded machine to a specific provider independently of the runner selection. */
   public static RuntimeCpu of(CpuModule provider) {
      for(RuntimeCpu cpu : available())
         if(cpu.loaded != null && cpu.loaded.module() == provider) return cpu;
      return new RuntimeCpu(new IcModules.CpuEntry(provider));
   }

   private static List<RuntimeCpu> register(IcModules catalog, boolean startup) {
      var added = catalog.cpus().stream().map(RuntimeCpu::new).toList();
      if(added.isEmpty() && !startup) throw new ServiceConfigurationError("No CPU providers found");
      Registry previous = registry;
      var names = new HashMap<>(previous.names());
      for(RuntimeCpu cpu : added) {
         cpu.register(names, cpu.id());
         for(String alias : cpu.entry.aliases()) cpu.register(names, alias);
         if(!startup) cpu.initialize();
      }
      var cpus = new ArrayList<>(previous.available());
      cpus.addAll(added);
      registry = new Registry(List.copyOf(cpus), Map.copyOf(names));
      return added;
   }

   private void register(Map<String, RuntimeCpu> names, String name) {
      if(name == null || name.isBlank() || !name.equals(name.strip()))
         throw new ServiceConfigurationError("Invalid CPU name '" + name + "' in " + id());
      var conflict = names.putIfAbsent(name.toLowerCase(Locale.ROOT), this);
      if(conflict != null)
         throw new ServiceConfigurationError("Duplicate CPU name '" + name + "' in " +
               conflict.id() + " and " + id());
   }

   public static List<RuntimeCpu> available() {
      return registry.available();
   }

   /** Preferred RT processor, or null until the first CPU module is loaded. */
   public static RuntimeCpu preferred() {
      Registry current = registry;
      if(current.available().isEmpty()) return null;
      return current.names().getOrDefault("mos6502", current.available().getFirst());
   }

   /** Select a CPU for execution, including providers loaded after startup. */
   public static RuntimeCpu defaultCpu() {
      RuntimeCpu cpu = preferred();
      if(cpu == null) throw new IllegalStateException(NO_CPUS);
      return cpu;
   }

   public static RuntimeCpu parse(String name) {
      Registry current = registry;
      if(current.available().isEmpty()) throw new IllegalArgumentException(NO_CPUS);
      RuntimeCpu cpu = name == null ? null : current.names().get(name.toLowerCase(Locale.ROOT));
      if(cpu != null) return cpu;
      throw new IllegalArgumentException("Unknown CPU '" + name + "'. Choose " +
            current.available().stream().map(RuntimeCpu::id).collect(Collectors.joining(", ")));
   }

   public String id() { return entry.id(); }
   @Override public String toString() { return id(); }
   public Cpu65xx instructionSet() { return loaded().instructions(); }
   CpuModule module() { return loaded().module(); }

   /** Decode an instruction for inspection without accessing the CPU's data bus. */
   public CpuOpcode decode(int pc, IntUnaryOperator peek) {
      return decode(peek.applyAsInt(pc), pc, peek);
   }

   /** Format the operands after all prefix bytes, using the assembler's addressing syntax. */
   public static String disassemble(CpuOpcode op, int pc, IntUnaryOperator peek) {
      if(op == null) return ".byte " + hexByte(peek.applyAsInt(pc));
      int start = pc + op.getOpcode().length;
      var mode = op.getAddressingMode();
      if(mode.getBytes() == 0) return op.getMnemonic();
      int lo = peek.applyAsInt(start & 0xffff) & 255;
      int hi = mode.getBytes() < 2 ? 0 : peek.applyAsInt((start + 1) & 0xffff) & 255;
      int word = lo | hi << 8;
      return switch(mode) {
         case REL -> op.getAsm(hexWord(start + 1 + (byte) lo), null, null);
         // CE02 long branch offsets are relative to the high displacement byte.
         case REW -> op.getAsm(hexWord(start + 1 + word), null, null);
         case REZ -> op.getAsm(hexByte(lo), hexWord(start + 2 + (byte) hi), null);
         case IZP, IZPX -> op.getAsm(hexByte(lo), hexByte(hi), null);
         case IAB, IABX -> op.getAsm(hexByte(lo), hexWord(hi | peek.applyAsInt((start + 2) & 0xffff) << 8), null);
         case ABS3 -> op.getAsm(hexWord(word), readWord(peek, start + 2), readWord(peek, start + 4));
         default -> op.getAsm(mode.getBytes() == 1 ? hexByte(lo) : hexWord(word), null, null);
      };
   }

   static String traceOperand(CpuOpcode op, int pc, IntUnaryOperator peek) {
      String asm = disassemble(op, pc, peek);
      int space = asm.indexOf(' ');
      return space < 0 ? "" : asm.substring(space + 1).toUpperCase(Locale.ROOT);
   }

   private static String readWord(IntUnaryOperator peek, int address) {
      return hexWord((peek.applyAsInt(address & 0xffff) & 255) | peek.applyAsInt((address + 1) & 0xffff) << 8);
   }

   private static String hexByte(int value) { return "$%02X".formatted(value & 255); }
   private static String hexWord(int value) { return "$%04X".formatted(value & 0xffff); }

   CpuOpcode decode(int first, int pc, IntUnaryOperator peek) {
      Decoder node = loaded().decoder();
      int code = first & 0xff;
      CpuOpcode found = node.opcodes[code];
      // NEG and EOM are instructions in their own right when a prefix doesn't match.
      for(int offset = 1; node.prefixes != null && node.prefixes[code] != null; offset++) {
         node = node.prefixes[code];
         code = peek.applyAsInt((pc + offset) & 0xffff) & 255;
         if(node.opcodes[code] != null) found = node.opcodes[code];
      }
      return found;
   }

   private static final class Decoder {
      final CpuOpcode[] opcodes = new CpuOpcode[256];
      Decoder[] prefixes;

      void add(CpuOpcode opcode) {
         int[] bytes = opcode.getOpcode();
         Decoder node = this;
         for(int i = 0; i < bytes.length - 1; i++) {
            if(node.prefixes == null) node.prefixes = new Decoder[256];
            if(node.prefixes[bytes[i]] == null) node.prefixes[bytes[i]] = new Decoder();
            node = node.prefixes[bytes[i]];
         }
         node.opcodes[bytes[bytes.length - 1]] = opcode;
      }
   }
}
