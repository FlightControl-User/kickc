package kickc.ide.language;

import java.nio.file.Path;
import java.util.*;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** Language services over immutable snapshots of the editor and project files. */
public final class KickCLanguage {

   private KickCLanguage() {}

   public enum Kind {
      KEYWORD, TYPE, DIRECTIVE, NUMBER, STRING, COMMENT, FUNCTION, VARIABLE, CONSTANT, ASSEMBLY, OPERATOR
   }

   /** UTF-16 offsets, with an exclusive end, like the editor's selection. */
   public record Span(int start, int end, Kind kind) {}

   /** Source lines start at one. Language built-ins have a null path and line zero. */
   public record Symbol(String name, String signature, String documentation, Path path, int line, Kind kind) {}

   public record Local(Symbol symbol, int start, int end) {}

   /** The outline includes preprocessing directives. Only declared names participate in completion. */
   public record Document(Path path, String text, List<Span> spans, List<Symbol> symbols, List<Symbol> outline,
                          List<Local> locals, Map<String, List<Symbol>> members, Set<String> includes) {

      /** Use the lexer's directives so commented-out pragmas and strings are ignored. */
      public Optional<String> target() {
         for(Symbol symbol : outline.reversed()) {
            if(symbol.kind() != Kind.DIRECTIVE) continue;
            Matcher match = TARGET.matcher(symbol.name());
            if(match.lookingAt()) return Optional.of(match.group(1) != null ? match.group(1) : match.group(2));
         }
         return Optional.empty();
      }

      private int before(int offset) {
         int low = 0, high = spans.size();
         while(low < high) {
            int mid = (low + high) >>> 1;
            if(spans.get(mid).start() < offset)
               low = mid + 1;
            else
               high = mid;
         }
         return low - 1;
      }

      private String token(int index) {
         if(index < 0) return "";
         Span span = spans.get(index);
         return text.substring(span.start(), span.end());
      }
   }

   private static final Pattern INCLUDE = Pattern.compile("[ \\t]*#(?:include|import)\\s*[<\"]([^>\"\\r\\n]*)");
   private static final Pattern PRAGMA = Pattern.compile("[ \\t]*#pragma[ \\t]+");
   private static final Pattern TARGET = Pattern.compile("#pragma\\s+target(?:\\s*\\(\\s*(\\w+)\\s*\\)|\\s+(\\w+))");
   private static final Pattern RECORD = Pattern.compile("\\b(?:struct|union)\\s+(\\w+)");

   public static Document analyze(Path path, String text) {
      return new KickCSource(path, text).analyze();
   }

   private static Matcher include(String text, int offset) {
      return INCLUDE.matcher(text).region(text.lastIndexOf('\n', offset - 1) + 1, offset);
   }

   /** Replace this range through the caret with the completion's name. */
   public static int prefixStart(String text, int offset) {
      Matcher header = include(text, offset);
      if(header.matches())
         return Math.max(header.start(1), Math.max(text.lastIndexOf('/', offset - 1), text.lastIndexOf('\\', offset - 1)) + 1);
      int start = offset;
      while(start > 0) {
         char c = text.charAt(start - 1);
         if(c != '_' && !Character.isLetterOrDigit(c)) break;
         start--;
      }
      return start > 0 && text.charAt(start - 1) == '#' ? start - 1 : start;
   }

   public static List<Symbol> complete(Document document, int offset, Collection<Document> project) {
      String text = document.text();
      int start = prefixStart(text, offset);
      String prefix = text.substring(start, offset);
      Stream<Symbol> candidates;
      Matcher header = include(text, offset);
      if(header.matches()) {
         String folder = text.substring(header.start(1), start).replace('\\', '/');
         candidates = project.stream().map(Document::path).filter(path -> !path.equals(document.path()))
               .filter(path -> matchesPath(path, folder + path.getFileName()))
               .map(path -> new Symbol(path.getFileName().toString(), path.getFileName().toString(), path.toString(), path, 1, Kind.STRING));
      } else {
         int index = document.before(offset);
         if(index >= 0) {
            Span previous = document.spans().get(index);
            if(previous.end() >= offset && (previous.kind() == Kind.COMMENT || previous.kind() == Kind.STRING || previous.kind() == Kind.NUMBER))
               return List.of();
         }
         candidates = visible(document, start, project);
      }
      Map<String, Symbol> matches = new LinkedHashMap<>();
      candidates.filter(s -> s.name().regionMatches(true, 0, prefix, 0, prefix.length()))
            .forEach(s -> matches.putIfAbsent(s.name(), s));
      return matches.values().stream().sorted(Comparator
            .comparing((Symbol s) -> !s.name().startsWith(prefix))
            .thenComparing(Symbol::name, String.CASE_INSENSITIVE_ORDER)).toList();
   }

   /** A complete header literal, including its delimiters, on the directive or filename. */
   public static Optional<String> includeAt(Document document, int offset) {
      int i = document.before(offset + 1);
      if(i < 0) return Optional.empty();
      var spans = document.spans();
      if(spans.get(i).kind() == Kind.STRING) i--;
      if(i < 0 || i + 1 >= spans.size() || spans.get(i).kind() != Kind.DIRECTIVE
            || spans.get(i + 1).kind() != Kind.STRING || offset > spans.get(i + 1).end()) return Optional.empty();
      String directive = document.token(i);
      if(!directive.equals("#include") && !directive.equals("#import")) return Optional.empty();
      String literal = document.token(i + 1);
      if(literal.length() > 2 && (literal.startsWith("<") && literal.endsWith(">")
            || literal.startsWith("\"") && literal.endsWith("\""))) return Optional.of(literal);
      return Optional.empty();
   }

   /** Resolve the token under the mouse, or immediately before a caret. */
   public static Optional<Symbol> info(Document document, int offset, Collection<Document> project) {
      return info(document, offset, project, literal -> {
         String file = literal.substring(1, literal.length() - 1).replace('\\', '/');
         return project.stream().map(Document::path).filter(path -> matchesPath(path, file)).findFirst().orElse(null);
      });
   }

   public static Optional<Symbol> info(Document document, int offset, Collection<Document> project,
                                       Function<String, Path> resolveInclude) {
      var header = includeAt(document, offset);
      if(header.isPresent()) {
         String literal = header.get();
         Path path = resolveInclude.apply(literal);
         return Optional.of(new Symbol(literal.substring(1, literal.length() - 1), literal,
               path == null ? "Include file not found" : path.toString(), path, 1, Kind.STRING));
      }
      int index = document.before(offset + 1);
      if(index > 0 && document.spans().get(index).start() == offset && document.spans().get(index).kind() == Kind.OPERATOR)
         index--;
      if(index < 0) return Optional.empty();
      Span span = document.spans().get(index);
      if(span.end() < offset || span.kind() == Kind.COMMENT) return Optional.empty();
      String name = document.token(index);
      if(span.kind() == Kind.NUMBER) return integer(name);
      if(span.kind() == Kind.STRING) return Optional.empty();
      return visible(document, span.start(), project).filter(s -> s.name().equals(name)).findFirst();
   }

   private static boolean matchesPath(Path path, String relative) {
      String normalized = path.toString().replace('\\', '/');
      return normalized.equals(relative) || normalized.endsWith("/" + relative);
   }

   private static Optional<Symbol> integer(String literal) {
      String value = literal.toLowerCase(Locale.ROOT).replaceFirst("(?:[us][bcwisdl]|[ul])$", "");
      int radix = value.startsWith("$") || value.startsWith("0x") ? 16
            : value.startsWith("%") || value.startsWith("0b") ? 2 : 10;
      try {
         long number = Long.parseUnsignedLong(value.replaceFirst("^(?:0x|0b|[$%])", ""), radix);
         String description = "$" + Long.toHexString(number).toUpperCase(Locale.ROOT)
               + "  ·  " + Long.toUnsignedString(number) + "  ·  %" + Long.toBinaryString(number);
         return Optional.of(new Symbol(literal, literal, description, null, 0, Kind.NUMBER));
      } catch(NumberFormatException ignored) {
         return Optional.empty();
      }
   }

   /** Match the innermost open call, ignoring parentheses in comments and strings. */
   public static Optional<Symbol> callInfo(Document document, int offset, Collection<Document> project) {
      int nesting = 0;
      for(int i = document.before(offset); i >= 0; i--) {
         switch(document.token(i)) {
            case ";", "{", "}" -> { return Optional.empty(); }
            case ")" -> nesting++;
            case "(" -> {
               if(nesting > 0) {
                  nesting--;
               } else if(i > 0) {
                  Span callee = document.spans().get(i - 1);
                  if(callee.kind() == Kind.FUNCTION || callee.kind() == Kind.DIRECTIVE)
                     return info(document, callee.start(), project);
               }
            }
         }
      }
      return Optional.empty();
   }

   private static Stream<Symbol> visible(Document document, int start, Collection<Document> project) {
      int previous = document.before(start);
      String operator = document.token(previous);
      if(operator.equals("->") || operator.equals(".")) {
         String receiver = document.token(previous - 1);
         Optional<Symbol> variable = declarations(document, start, project).filter(s -> s.name().equals(receiver)).findFirst();
         if(variable.isEmpty()) return Stream.empty();
         Matcher record = RECORD.matcher(variable.get().signature());
         if(!record.find()) return Stream.empty();
         String type = record.group(1);
         return sources(document, project).flatMap(d -> d.members().getOrDefault(type, List.of()).stream());
      }
      String text = document.text();
      if(PRAGMA.matcher(text).region(text.lastIndexOf('\n', start - 1) + 1, start).matches())
         return KickCVocabulary.PRAGMAS.stream();
      boolean assembly = document.path().getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".asm")
            || (previous >= 0 && document.spans().get(previous).kind() == Kind.ASSEMBLY)
            || (operator.equals("{") && document.token(previous - 1).equals("asm"));
      return Stream.concat(declarations(document, start, project),
            (assembly ? KickCVocabulary.OPCODES : KickCVocabulary.WORDS).stream());
   }

   private static Stream<Symbol> declarations(Document document, int start, Collection<Document> project) {
      Stream<Symbol> local = document.locals().reversed().stream()
            .filter(l -> l.start() <= start && start < l.end()).map(Local::symbol);
      return Stream.concat(local, sources(document, project).flatMap(d -> d.symbols().stream()));
   }

   /** Prefer the open buffer, then its includes, then the rest of the project and SDK. */
   private static Stream<Document> sources(Document document, Collection<Document> project) {
      Stream<Document> other = project.stream().filter(d -> !d.path().equals(document.path()));
      if(!document.includes().isEmpty())
         other = other.sorted(Comparator.comparing(d -> !document.includes().contains(d.path().getFileName().toString())));
      return Stream.concat(Stream.of(document), other);
   }
}
