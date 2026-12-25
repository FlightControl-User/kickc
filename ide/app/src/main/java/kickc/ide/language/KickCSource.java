package kickc.ide.language;

import kickc.ide.language.KickCLanguage.*;
import kickc.parser.CParser;
import kickc.parser.KickCLexer;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.Token;

import java.nio.file.Path;
import java.util.*;

import static kickc.parser.KickCLexer.*;

/**
 * Index declarations on the compiler's tokens, without running the preprocessor or requiring
 * a complete translation unit. A half-typed statement should not invalidate the entire outline.
 */
final class KickCSource {

   private record Lexeme(int type, int start, int end, int line, String text, String doc, int span) {}

   private final Path path;
   private final String text;
   private final List<Span> spans = new ArrayList<>();
   private final List<Lexeme> code = new ArrayList<>();
   private final List<Symbol> symbols = new ArrayList<>();
   private final List<Symbol> macros = new ArrayList<>();
   private final List<Symbol> outline = new ArrayList<>();
   private final List<Local> locals = new ArrayList<>();
   private final Map<String, List<Symbol>> members = new HashMap<>();
   private final Set<String> includes = new HashSet<>();
   private final Map<Integer, Integer> closing = new HashMap<>();
   private final Map<String, Kind> names = new HashMap<>();

   KickCSource(Path path, String text) {
      this.path = path;
      this.text = text;
   }

   Document analyze() {
      lex();
      declarations();
      // Colour calls even when the function is declared in another translation unit.
      for(int i = 0; i < code.size(); i++) {
         Lexeme token = code.get(i);
         if(token.type() == NAME) {
            Kind kind = names.getOrDefault(token.text(), type(i + 1) == PAR_BEGIN ? Kind.FUNCTION : Kind.VARIABLE);
            spans.set(token.span(), new Span(token.start(), token.end(), kind));
         }
      }
      // Show each macro once as its #define line, but complete it by name.
      outline.addAll(symbols);
      outline.sort(Comparator.comparingInt(Symbol::line));
      symbols.addAll(macros);
      symbols.sort(Comparator.comparingInt(Symbol::line));
      members.replaceAll((key, fields) -> List.copyOf(fields));
      return new Document(path, text, List.copyOf(spans), List.copyOf(symbols), List.copyOf(outline), List.copyOf(locals),
            Map.copyOf(members), Set.copyOf(includes));
   }

   private void lex() {
      var lexer = new KickCLexer(CharStreams.fromString(text), new CParser(null));
      lexer.removeErrorListeners();
      if(path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".asm"))
         lexer.pushMode(ASM_MODE);

      Deque<Integer> braces = new ArrayDeque<>(), parentheses = new ArrayDeque<>(), brackets = new ArrayDeque<>();
      StringBuilder documentation = new StringBuilder();
      int position = 0, codePoint = 0, directiveLine = -1;
      Symbol define = null;
      for(Token token = lexer.nextToken(); token.getType() != Token.EOF; token = lexer.nextToken()) {
         // ANTLR counts code points, editor offsets count UTF-16 code units.
         int start = text.offsetByCodePoints(position, token.getStartIndex() - codePoint);
         codePoint = token.getStopIndex() + 1;
         position = text.offsetByCodePoints(start, codePoint - token.getStartIndex());
         String value = text.substring(start, position);
         if(token.getChannel() == CParser.CHANNEL_WHITESPACE) {
            if(value.indexOf('\n') != value.lastIndexOf('\n')) documentation.setLength(0);
            continue;
         }
         int type = token.getType();
         // A complete block comment wins the longest-match rule in KickCLexer.
         if((type == DIVIDE || type == ASM_DIVIDE) && text.startsWith("/*", start)) {
            spans.add(new Span(start, text.length(), Kind.COMMENT));
            return;
         }
         Kind kind = kind(token);
         spans.add(new Span(start, position, kind));
         if(kind == Kind.COMMENT) {
            if(!documentation.isEmpty()) documentation.append('\n');
            documentation.append(value.replaceFirst("^//+\\s*|^/\\*+\\s*", "").replaceFirst("\\s*\\*/$", "").strip());
            continue;
         }
         Lexeme current = new Lexeme(type, start, position, token.getLine(), value, documentation.toString(), spans.size() - 1);
         documentation.setLength(0);
         if(type == DEFINE_CONTINUE) {
            directiveLine = token.getLine() + 1;
            continue;
         }
         if(type >= IMPORT && type <= ERROR) {
            directiveLine = token.getLine();
            int eol = text.indexOf('\n', position);
            String line = text.substring(start, eol < 0 ? text.length() : eol).stripTrailing();
            Symbol directive = new Symbol(line, line, current.doc(), path, directiveLine, Kind.DIRECTIVE);
            outline.add(directive);
            define = type == DEFINE ? directive : null;
         }
         if(type == IMPORT || type == INCLUDE) {
            // Until the closing delimiter is typed, IMPORT_MODE would consume subsequent lines.
            int newline = text.indexOf('\n', position);
            int end = newline < 0 ? text.length() : newline;
            String remainder = text.substring(position, end).strip();
            if(remainder.indexOf('>') < 0 && remainder.indexOf('"', 1) < 0) {
               lexer.popMode();
               int skip = text.codePointCount(position, end);
               for(int i = 0; i < skip; i++) lexer.getInterpreter().consume(lexer.getInputStream());
               if(!remainder.isEmpty()) spans.add(new Span(position, end, Kind.STRING));
            }
         }
         if(type == IMPORT_SYSTEMFILE || type == IMPORT_LOCALFILE) {
            int slash = Math.max(value.lastIndexOf('/'), value.lastIndexOf('\\'));
            includes.add(value.substring(Math.max(1, slash + 1), value.length() - 1));
         }
         if(token.getLine() == directiveLine) {
            if(define != null && type == NAME) {
               Kind macro = text.startsWith("(", position) ? Kind.FUNCTION : Kind.CONSTANT;
               macros.add(new Symbol(value, define.signature(), define.documentation(), path, define.line(), macro));
               names.put(value, macro);
               spans.set(current.span(), new Span(start, position, macro));
               define = null;
            }
            continue;
         }
         switch(type) {
            case CURLY_BEGIN, ASM_CURLY_BEGIN -> braces.push(code.size());
            case CURLY_END, ASM_CURLY_END -> close(braces);
            case PAR_BEGIN -> parentheses.push(code.size());
            case PAR_END -> close(parentheses);
            case BRACKET_BEGIN -> brackets.push(code.size());
            case BRACKET_END -> close(brackets);
         }
         code.add(current);
      }
      // The lexer discards an unfinished string at EOF. Keep completion out of its contents.
      if(position < text.length() && text.charAt(position) == '"')
         spans.add(new Span(position, text.length(), Kind.STRING));
   }

   private void close(Deque<Integer> open) {
      if(!open.isEmpty()) closing.put(open.pop(), code.size());
   }

   private static Kind kind(Token token) {
      int type = token.getType();
      if(token.getChannel() == CParser.CHANNEL_COMMENTS) return Kind.COMMENT;
      if(type >= IMPORT && type <= TOKEN_MERGE || token.getText().startsWith("__") && type != NAME)
         return Kind.DIRECTIVE;
      if(type >= TYPEDEF && type <= KICKASM) return Kind.KEYWORD;
      return switch(type) {
         case SIMPLETYPE, TYPEDEFNAME -> Kind.TYPE;
         case BOOLEAN -> Kind.CONSTANT;
         case NUMBER, ASM_NUMBER -> Kind.NUMBER;
         case STRING, CHAR, ASM_CHAR, IMPORT_LOCALFILE, IMPORT_SYSTEMFILE -> Kind.STRING;
         case ASM_BYTE, ASM_MNEMONIC, ASM_TAG, KICKASM_BODY -> Kind.ASSEMBLY;
         case NAME, ASM_NAME -> Kind.VARIABLE;
         default -> Kind.OPERATOR;
      };
   }

   private int type(int index) {
      return index < 0 || index >= code.size() ? Token.EOF : code.get(index).type();
   }

   private int endOffset(int index) {
      return index < code.size() ? code.get(index).start() : text.length() + 1;
   }

   private String signature(int from, int through) {
      return text.substring(code.get(from).start(), code.get(through).end()).replaceAll("\\s+", " ");
   }

   private Symbol symbol(int start, int name, int through, Kind kind) {
      Lexeme id = code.get(name);
      names.put(id.text(), kind);
      return new Symbol(id.text(), signature(start, through), code.get(start).doc(), path, id.line(), kind);
   }

   private void declarations() {
      Deque<Integer> blocks = new ArrayDeque<>();
      for(int i = 0; i < code.size(); i++) {
         if(type(i) == CURLY_BEGIN || type(i) == ASM_CURLY_BEGIN) {
            blocks.push(closing.getOrDefault(i, code.size()));
         } else if(type(i) == CURLY_END || type(i) == ASM_CURLY_END) {
            if(!blocks.isEmpty()) blocks.pop();
         } else if((type(i) == STRUCT || type(i) == UNION || type(i) == ENUM)
               && type(i + 1) == NAME && type(i + 2) == CURLY_BEGIN) {
            Symbol record = symbol(i, i + 1, i + 1, Kind.TYPE);
            symbols.add(record);
            int end = closing.getOrDefault(i + 2, code.size());
            if(type(i) == ENUM) {
               for(int j = i + 3; j < end; j++) {
                  if(type(j) == NAME && (type(j - 1) == COMMA || type(j - 1) == CURLY_BEGIN))
                     symbols.add(symbol(j, j, j, Kind.CONSTANT));
               }
            } else {
               for(int j = i + 3; j < end; j++)
                  j = declaration(j, -1, record.name());
            }
            i = end;
         } else {
            int end = blocks.isEmpty() ? -1 : blocks.peek();
            if(type(i - 2) == FOR && type(i - 1) == PAR_BEGIN && closing.containsKey(i - 1)) {
               int body = closing.get(i - 1) + 1;
               if(type(body) == CURLY_BEGIN) end = closing.getOrDefault(body, code.size());
            }
            i = declaration(i, end, null);
         }
      }
   }

   private static boolean qualifier(int token) {
      return token >= CONST && token <= ASM_EXPORT;
   }

   /** Recognize declarators, including KickC storage directives on either side of the type. */
   private int declaration(int start, int scopeEnd, String owner) {
      int i = start;
      boolean constant = false, typed = false, alias = type(i) == TYPEDEF;
      if(alias) i++;
      while(i < code.size()) {
         int token = type(i);
         if(qualifier(token)) {
            if(token == CONST) constant = true;
            i++;
            if(type(i) == PAR_BEGIN && closing.containsKey(i)) i = closing.get(i) + 1;
         } else if(token == SIMPLETYPE) {
            typed = true;
            i++;
         } else if((token == STRUCT || token == UNION || token == ENUM) && type(i + 1) == NAME) {
            typed = true;
            i += 2;
         } else if(token == NAME && !typed && (type(i + 1) == NAME || qualifier(type(i + 1))
               || type(i + 1) == ASTERISK && (names.get(code.get(i).text()) == Kind.TYPE || scopeEnd == -1))) {
            typed = true;
            i++;
         } else if(token == ASTERISK && typed) {
            i++;
         } else break;
      }
      if(!typed) return start;
      if(alias && type(i) == PAR_BEGIN && type(i + 1) == ASTERISK && type(i + 2) == NAME) {
         int end = closing.getOrDefault(i + 4, i + 2);
         symbols.add(symbol(start, i + 2, end, Kind.TYPE));
         return end;
      }
      if(type(i) != NAME) return start;
      if(type(i + 1) == PAR_BEGIN) {
         int end = closing.getOrDefault(i + 1, i);
         symbols.add(symbol(start, i, end, alias ? Kind.TYPE : Kind.FUNCTION));
         if(type(end + 1) == CURLY_BEGIN) {
            int scope = closing.getOrDefault(end + 1, code.size());
            for(int j = i + 2; j < end; j++) j = declaration(j, scope, null);
         }
         return end;
      }
      Kind kind = alias ? Kind.TYPE : constant ? Kind.CONSTANT : Kind.VARIABLE;
      int first = i;
      while(true) {
         int end = i;
         while(type(end + 1) == BRACKET_BEGIN && closing.containsKey(end + 1)) end = closing.get(end + 1);
         int separator = end + 1;
         if(type(separator) == ASSIGN) {
            separator++;
            while(separator < code.size() && type(separator) != SEMICOLON && type(separator) != COMMA
                  && type(separator) != CURLY_END && type(separator) != PAR_END)
               separator = closing.getOrDefault(separator, separator) + 1;
            if(constant && separator > end + 2 && endOffset(separator) - code.get(i).start() < 100)
               end = separator - 1;
         }
         Lexeme id = code.get(i);
         String declaration = signature(start, first - 1) + " " + signature(i, end);
         Symbol variable = new Symbol(id.text(), declaration, code.get(start).doc(), path, id.line(), kind);
         names.put(id.text(), kind);
         if(owner != null)
            members.computeIfAbsent(owner, k -> new ArrayList<>()).add(variable);
         else if(scopeEnd >= 0)
            locals.add(new Local(variable, id.start(), endOffset(scopeEnd)));
         else
            symbols.add(variable);
         if(type(separator) != COMMA || type(separator + 1) != NAME || type(separator + 2) == NAME
               || type(separator + 2) == ASTERISK) return separator - 1;
         i = separator + 1;
      }
   }
}
