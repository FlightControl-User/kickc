package kickc.debugger;

import kickc.cpu.CpuOpcode;
import kickc.runtime.C64MemoryMap;
import kickc.runtime.RuntimeMetaFile;
import kickc.runtime.RuntimeWatchFile;
import kickc.runtime.RuntimeWatchFile.WatchType;
import kickc.runtime.VsSymbolTable;

import javax.json.Json;
import javax.json.JsonArray;
import javax.json.JsonException;
import javax.json.JsonReader;
import java.io.IOException;
import java.io.StringReader;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Resolves C variables against a paused target. Does not read the bus or run expressions. */
public final class Variables {
   public record Value(String name, String type, String address, String value, String declaration) {
      public String storage() {
         if(address.isEmpty()) return "";
         if(address.equals("const")) return "Constant";
         if(!address.startsWith("$")) return "Register";
         return address.startsWith("$00") ? "Zero page" : "Memory";
      }
   }

   record Automatic(String name, boolean parameter) {}

   private record Binding(String location, WatchType type, String declaration,
                          String owner, boolean parameter, boolean inlined) {
      Binding(String location, WatchType type, String declaration) {
         this(location, type, declaration, null, false, false);
      }

      boolean register() {
         return location.equals("A") || location.equals("X") || location.equals("Y") || location.equals("Z");
      }

      boolean active(String procedure) {
         return owner != null && (inlined || procedure == null || owner.equals(procedure));
      }
   }
   private record Scope(int start, Map<String, Binding> bindings) {}
   private static final Scope EMPTY = new Scope(-1, Map.of());
   private static final String MARKER = "// @kickc ";
   private static final WatchType WORD = RuntimeWatchFile.parseType("uint");
   // Rules are validated before the first DebugState is available. The processor
   // determines whether a register is present and how wide it is at each stop.
   private static final Set<String> REGISTERS = Set.of(
         "PC", "SP", "P", "A", "X", "Y", "Z", "B", "D", "U", "S", "DP", "CC",
         "F", "C", "E", "H", "L", "AF", "BC", "DE", "HL", "IX", "IY", "AF2", "BC2", "DE2", "HL2",
         "I", "R", "IM", "IFF1", "IFF2", "HALT");
   private static final Pattern INDEX = Pattern.compile("(.+?)\\s*\\[\\s*([0-9]+)\\s*]");
   private static final Pattern ADDRESS = Pattern.compile("(?:\\$|0[xX])[a-fA-F0-9]+|[0-9]+");
   private static final HexFormat HEX = HexFormat.of().withUpperCase();

   private final VsSymbolTable symbols;
   private final DebugMap map;
   private final Map<Integer, String> labels = new HashMap<>();
   private final Map<DebugMap.Location, Scope> scopes = new HashMap<>();
   private final Map<DebugMap.Location, String> procedures = new HashMap<>();
   private final Set<String> localNames = new HashSet<>();
   private final Set<String> numericLocals = new HashSet<>();
   private final Map<String, Binding> globals = new HashMap<>();
   private final Map<String, Binding> known = new TreeMap<>();
   private final List<String> warnings = new ArrayList<>();

   private Variables(VsSymbolTable symbols, DebugMap map) {
      this.symbols = symbols;
      this.map = map;
      for(var entry : symbols.dataCandidates())
         labels.putIfAbsent(entry.getValue(), entry.getKey());
   }

   public static Variables empty() {
      return new Variables(VsSymbolTable.parseString(""), DebugMap.empty());
   }

   public static Variables load(Path prg, DebugMap map) throws IOException {
      String stem = prg.getFileName().toString().replaceFirst("\\.[^.]*$", "");
      Path vs = prg.resolveSibling(stem + ".vs");
      Variables vars;
      try {
         vars = new Variables(VsSymbolTable.parse(vs), map);
      } catch(IOException ex) {
         vars = new Variables(VsSymbolTable.parseString(""), map);
         vars.warnings.add("Cannot read " + vs.getFileName());
      }
      for(Path asm : map.assemblies()) vars.readAssembly(asm);
      vars.readMetadata(prg.resolveSibling(stem + ".runtime.meta"));
      if(vars.known.isEmpty()) {
         for(var entry : vars.symbols.dataCandidates()) {
            String name = entry.getKey();
            vars.known.put(name, new Binding("@" + name, WatchType.UCHAR, ""));
         }
         vars.globals.putAll(vars.known);
         vars.warnings.add(vars.known.isEmpty()
               ? "No symbols. Watch a register or a memory address."
               : "No C variable information. Showing assembler labels as bytes.");
      }
      return vars;
   }

   public List<String> names() { return List.copyOf(known.keySet()); }
   public List<String> warnings() { return List.copyOf(warnings); }
   public String label(int pc) { return labels.get(pc); }

   /** The caller can already be filling the callee's parameter slots. Only show
    * members owned by the procedure containing the stopped instruction. */
   List<Automatic> automatic(DebugState state, boolean locals, boolean parameters) {
      if(!locals && !parameters) return List.of();
      var line = map.assembly(state.pc());
      Scope scope = scopes.getOrDefault(line, EMPTY);
      String owner = procedures.get(line);
      var result = new ArrayList<Automatic>();
      // Only declarations live at this instruction belong in the automatic list.
      // Pinned expressions stay visible across scope changes.
      for(var entry : scope.bindings().entrySet()) {
         var binding = entry.getValue();
         if(!binding.active(owner) || !(binding.parameter() ? parameters : locals)) continue;
         if(binding.register() && !preserved(state, scope.start(), state.pc(), binding.location())) continue;
         result.add(new Automatic(entry.getKey(), binding.parameter()));
      }
      return result;
   }

   private void readMetadata(Path path) {
      try {
         for(var entry : RuntimeMetaFile.read(path)) {
            if(known.containsKey(entry.name())) continue;
            String location = "@" + entry.name();
            if("CONSTANT".equals(entry.kind()) && isScalar(entry.watchType())) {
               int address = symbols.address(entry.name());
               if(address >= 0) location = "=" + address;
            }
            Binding binding = new Binding(location, entry.watchType(), entry.cTypeDecl());
            known.put(entry.name(), binding);
            globals.put(entry.name(), binding);
         }
      } catch(IOException | IllegalArgumentException ex) {
         warnings.add(path.getFileName() + " — " + ex.getMessage());
      }
   }

   // VICE flattens two procedure locals named 'i' into i__0 and i__1. The dump
   // retains their definition lines, so resolve the original names within scope.
   private static final Pattern PROCEDURE = Pattern.compile("([\\w.]+):\\s*\\{.*");
   private static final Pattern LABEL = Pattern.compile("(?:\\.label\\s+)?([\\w.]+)\\s*[:=].*");
   private final Map<String, Integer> scopedLabels = new HashMap<>();

   private void readAssembly(Path asm) {
      String prefix = "";
      Scope scope = EMPTY;
      int number = 0;
      for(String raw : map.lines(asm)) {
         String line = raw.strip();
         var loc = new DebugMap.Location(asm, ++number);
         if(line.startsWith(MARKER)) {
            scope = EMPTY;
            try {
               scope = new Scope(-1, readMarker(line.substring(MARKER.length())));
            } catch(JsonException | IllegalArgumentException | ClassCastException | IndexOutOfBoundsException ex) {
               warnings.add("Invalid variable marker in " + asm.getFileName() + " at line " + number);
            }
            continue;
         }
         Matcher procedure = PROCEDURE.matcher(line);
         if(procedure.matches()) {
            prefix = procedure.group(1) + ".";
            scope = EMPTY;
            continue;
         } else if(line.equals("}")) {
            scope = EMPTY;
            prefix = "";
            continue;
         }
         int address = map.labelAddress(loc);
         if(address >= 0) {
            Matcher label = LABEL.matcher(line);
            if(label.matches()) scopedLabels.put(prefix + label.group(1), address);
         }
         if(map.addresses(loc).isEmpty()) continue;
         if(!prefix.isEmpty()) procedures.put(loc, prefix.substring(0, prefix.length() - 1));
         if(scope.bindings().isEmpty()) continue;
         if(scope.start() < 0) scope = new Scope(map.addresses(loc).get(0), scope.bindings());
         scopes.put(loc, scope);
      }
   }

   /** The compiler marks locations valid across the whole program with a leading '!'. */
   private Map<String, Binding> readMarker(String json) {
      var locals = new LinkedHashMap<String, Binding>();
      try(JsonReader reader = Json.createReader(new StringReader(json))) {
         for(var entry : reader.readObject().entrySet()) {
            String name = entry.getKey();
            JsonArray fields = (JsonArray) entry.getValue();
            String location = fields.getString(0);
            boolean permanent = location.startsWith("!");
            // Legacy files only carry the qualified name. Newer files distinguish
            // parameters and the active inline frame from the physical procedure.
            String owner = null;
            if(!permanent && name.contains(".")) {
               owner = fields.size() >= 5 ? fields.getString(4) : name.substring(0, name.indexOf('.'));
               localNames.add(name.substring(name.lastIndexOf('.') + 1));
            }
            boolean parameter = fields.size() >= 4 && "parameter".equals(fields.getString(3));
            boolean inlined = fields.size() >= 6 && "inline".equals(fields.getString(5));
            var binding = new Binding(permanent ? location.substring(1) : location,
                  RuntimeWatchFile.parseType(fields.getString(1)), fields.getString(2), owner, parameter, inlined);
            if(owner != null && isScalar(binding.type())) {
               numericLocals.add(name);
               numericLocals.add(name.substring(name.lastIndexOf('.') + 1));
            }
            known.put(name, binding);
            (permanent ? globals : locals).put(name, binding);
         }
      }
      return locals;
   }

   /** A numeric value or an aggregate in target memory. Formatting is deferred outside the run loop. */
   record Reading(WatchType type, String location, int address, long bits, String declaration) {
      boolean numeric() { return isScalar(type); }

      long number() {
         if(type instanceof WatchType.PointerType) return bits & 0xffff;
         if(!(type instanceof WatchType.Numeric n)) throw new IllegalArgumentException("Select an array element");
         int shift = 64 - n.byteSize() * 8;
         long value = bits << shift;
         return n.signed() ? value >> shift : value >>> shift;
      }

      String display(DebugState target) {
         if(type instanceof WatchType.PointerType) return Disassembler.hex((int)bits);
         if(type instanceof WatchType.Numeric n) {
            String decimal = n.signed() ? Long.toString(number()) : Long.toUnsignedString(number());
            return decimal + "  $" + HEX.toHexDigits(bits, type.byteSize() * 2);
         }
         return format(type, target.memory(), address, declaration);
      }
   }

   public Value inspect(String expression, DebugState target) {
      String name = expression == null ? "" : expression.strip();
      try {
         Watch watch = new Watch(name);
         Reading value = watch.read(target);
         if(value == null) {
            Binding binding = known.get(watch.key);
            return binding == null ? error(name, "Unavailable here") : unavailable(name, binding, "Unavailable here");
         }
         String address = value.location() != null ? value.location() : Disassembler.hex(value.address());
         return new Value(name, value.type().keyword(), address, value.display(target), value.declaration());
      } catch(NumberFormatException ex) {
         return error(name, "Invalid number");
      } catch(IllegalArgumentException ex) {
         return error(name, ex.getMessage());
      }
   }

   // The history recorder calls this with the same expressions on every instruction.
   private final Map<String, Watch> watches = new java.util.concurrent.ConcurrentHashMap<>();

   Watch watch(String name) {
      return watches.computeIfAbsent(name, Watch::new);
   }

   int symbol(String name) {
      return symbols.address(name);
   }

   /** A parsed watch. Re-resolve the binding at each PC because optimization can move a variable. */
   final class Watch {
      private final String key;
      private final int index;
      private final Binding fallback;
      private final boolean scoped;
      final boolean numeric;

      Watch(String name) {
         if(name.isBlank()) throw new IllegalArgumentException("Enter a symbol or address");
         Matcher indexed = INDEX.matcher(name);
         boolean hasIndex = indexed.matches();
         key = hasIndex ? indexed.group(1) : name;
         index = hasIndex ? parseUnsigned(indexed.group(2)) : -1;
         Binding binding;
         if(key.startsWith("%")) {
            String reg = key.substring(1).toUpperCase(Locale.ROOT);
            if(!REGISTERS.contains(reg))
               throw new IllegalArgumentException("Unknown register");
            binding = new Binding("%" + reg, reg.equals("PC") ? WORD : WatchType.UCHAR,
                  "CPU register");
         } else if(ADDRESS.matcher(key).matches()) {
            parseUnsigned(key);
            binding = new Binding(key, WatchType.UCHAR, "");
         } else {
            binding = globals.get(key);
         }
         Binding example = known.get(key);
         if(example == null && !key.contains("."))
            example = known.entrySet().stream().filter(e -> e.getKey().endsWith("." + key))
                  .map(Map.Entry::getValue).findFirst().orElse(null);
         scoped = localNames.contains(key) || example != null && !globals.containsKey(key);
         if(binding == null && !scoped && symbols.address(key) >= 0)
            binding = new Binding("@" + key, WatchType.UCHAR, "");
         if(binding == null && !scoped) throw new IllegalArgumentException("Unknown symbol");
         fallback = binding;
         if(example == null) example = binding;
         if(!scoped && index >= 0) validateIndex(example);
         numeric = index >= 0 || isScalar(example.type()) || numericLocals.contains(key);
      }

      private void validateIndex(Binding binding) {
         if(binding.type() instanceof WatchType.Numeric && !binding.declaration().isEmpty())
            throw new IllegalArgumentException("Not an array");
         if(!isScalar(binding.type()) && index >= binding.type().byteSize())
            throw new IllegalArgumentException("Index out of range");
      }

      Reading read(DebugState target) {
         var line = scoped ? map.assembly(target.pc()) : null;
         Scope scope = scoped ? scopes.getOrDefault(line, EMPTY) : EMPTY;
         Binding binding = scoped ? local(key, scope, procedures.get(line)) : null;
         if(binding == null) binding = fallback;
         if(binding == null) return null;
         String loc = binding.location();
         WatchType type = binding.type();
         String decl = binding.declaration();
         // Different declarations of the same C name may have different types.
         if(scoped && index >= 0) validateIndex(binding);
         if(loc.startsWith("%")) {
            String reg = loc.substring(1);
            var value = target.processor().register(target, reg);
            return new Reading(value.word() ? WORD : WatchType.UCHAR,
                  reg, -1, value.value(), decl);
         }
         if(binding.register()) {
            if(index >= 0 || type.byteSize() != 1) throw new IllegalArgumentException("Invalid register type");
            if(!preserved(target, scope.start(), target.pc(), loc)) return null;
            return new Reading(type, loc, -1, target.processor().register(target, loc).value(), decl);
         }
         boolean literal = loc.startsWith("=");
         long base = literal ? Long.parseLong(loc.substring(1)) : address(loc);
         if(index < 0 && literal) return new Reading(type, "const", -1, base, decl);
         if(index >= 0) {
            if(type instanceof WatchType.PointerType) base = literal ? base & 0xffff : Variables.read(target, (int)base, 2);
            type = elementType(decl);
            base += (long)index * type.byteSize();
         }
         if(base < 0 || base > 0xffff) throw new IllegalArgumentException("Address out of range");
         long bits = isScalar(type) ? Variables.read(target, (int)base, type.byteSize()) : 0;
         return new Reading(type, null, (int)base, bits, decl);
      }
   }

   private static Binding local(String key, Scope scope, String procedure) {
      if(key.contains(".")) return scope.bindings().get(key);
      // A call can already have a callee parameter of the same name as a
      // caller local. Bare names use the active inline frame, then the
      // procedure at the PC, then an unqualified global.
      Binding match = null;
      boolean ambiguous = false;
      for(var entry : scope.bindings().entrySet()) {
         Binding candidate = entry.getValue();
         if(!candidate.active(procedure) || !entry.getKey().endsWith("." + key)) continue;
         if(match == null || candidate.inlined() && !match.inlined()) {
            match = candidate;
            ambiguous = false;
         } else if(candidate.inlined() == match.inlined()) {
            ambiguous = true;
         }
      }
      if(ambiguous) throw new IllegalArgumentException("Use a qualified name");
      return match != null ? match : scope.bindings().get(key);
   }

   private int address(String location) {
      if(!location.startsWith("@")) return parseUnsigned(location);
      String key = location.substring(1);
      int address = scopedLabels.getOrDefault(key, symbols.address(key));
      if(address < 0) throw new IllegalArgumentException("Missing address for " + key);
      return address;
   }

   private static int parseUnsigned(String text) {
      int number;
      if(text.startsWith("$")) number = Integer.parseInt(text.substring(1), 16);
      else if(text.startsWith("0x") || text.startsWith("0X")) number = Integer.parseInt(text.substring(2), 16);
      else number = Integer.parseInt(text);
      if(number < 0 || number > 0xffff) throw new IllegalArgumentException("Address out of range");
      return number;
   }

   private static Value error(String name, String message) {
      return new Value(name, "", "", message, "");
   }

   private static Value unavailable(String name, Binding binding, String reason) {
      return new Value(name, binding.type().keyword(), "", reason, binding.declaration());
   }

   /** Register locations describe chunk inputs. Never attribute subsequent writes to the input. */
   private static boolean preserved(DebugState state, int start, int pc, String register) {
      if(start < 0 || start > pc) return false;
      while(start < pc) {
         CpuOpcode op = state.cpu().decode(start, state::peek);
         if(op == null || op.isJump()) return false;
         var clobber = op.getClobber();
         if(switch(register) {
            case "A" -> clobber.isRegisterA();
            case "X" -> clobber.isRegisterX();
            case "Y" -> clobber.isRegisterY();
            case "Z" -> clobber.isRegisterZ();
            default -> true;
         }) return false;
         start += op.getBytes();
      }
      return start == pc;
   }

   private static boolean isScalar(WatchType type) {
      return type instanceof WatchType.Numeric || type instanceof WatchType.PointerType;
   }

   private static WatchType elementType(String declaration) {
      String type = declaration.replaceAll("\\b(?:const|volatile)\\s+", "");
      if(type.startsWith("unsigned int ")) return RuntimeWatchFile.parseType("uint");
      if(type.startsWith("int ")) return RuntimeWatchFile.parseType("sint");
      if(type.startsWith("unsigned long ")) return RuntimeWatchFile.parseType("ulong");
      if(type.startsWith("long ")) return RuntimeWatchFile.parseType("slong");
      if(type.startsWith("signed char ")) return RuntimeWatchFile.parseType("schar");
      return WatchType.UCHAR;
   }

   private static long read(DebugState state, int address, int bytes) {
      long value = 0;
      for(int i = bytes - 1; i >= 0; i--)
         value = (value << 8) | state.peek(address + (state.processor().bigEndian() ? bytes - 1 - i : i));
      return value;
   }

   private static String format(WatchType type, byte[] ram, int address, String declaration) {
      StringBuilder out = new StringBuilder();
      boolean string = type instanceof WatchType.StringType;
      // KickC emits the element count in mem,N for arrays, even for word/long elements.
      int bytes = type.byteSize();
      if(!string && declaration.contains("[")) bytes *= elementType(declaration).byteSize();
      if(string) out.append('"');
      for(int i = 0; i < bytes; i++) {
         byte b = ram[(address + i) & 0xffff];
         if(string) {
            if(b == 0) break;
            char ch = C64MemoryMap.decodePetsciiLowCaps(b);
            out.append(ch == 0 ? '.' : ch);
         } else {
            if(i > 0) out.append(' ');
            out.append(HEX.toHexDigits(b));
         }
      }
      if(string) out.append('"');
      return out.toString();
   }
}
