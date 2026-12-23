package kickc.ide.language;

import kickc.cpu.CpuOpcode;
import kickc.cpu.cpus.Cpu6502Official;
import kickc.ide.language.KickCLanguage.Kind;
import kickc.ide.language.KickCLanguage.Symbol;
import kickc.parser.CParser;
import kickc.parser.KickCLexer;

import java.util.ArrayList;
import java.util.List;

/** Compiler vocabulary with short usage notes for KickC-specific forms. */
final class KickCVocabulary {

   private KickCVocabulary() {}

   static final List<Symbol> WORDS = words();
   static final List<Symbol> PRAGMAS = List.of(
         CParser.PRAGMA_TARGET, CParser.PRAGMA_CPU, CParser.PRAGMA_VAR_MODEL, CParser.PRAGMA_LINKSCRIPT,
         CParser.PRAGMA_EXTENSION, CParser.PRAGMA_EMULATOR, CParser.PRAGMA_ENCODING, CParser.PRAGMA_CODE_SEG,
         CParser.PRAGMA_DATA_SEG, CParser.PRAGMA_START_ADDRESS, CParser.PRAGMA_CALLING, CParser.PRAGMA_ZP_RESERVE,
         CParser.PRAGMA_CONSTRUCTOR_FOR, CParser.PRAGMA_INTERRUPT, CParser.PRAGMA_STRUCT_MODEL, CParser.PRAGMA_RESOURCE,
         CParser.PRAGMA_BANK, CParser.PRAGMA_NOBANK, CParser.PRAGMA_ASM_LIBRARY, CParser.PRAGMA_ASM_IMPORT,
         CParser.PRAGMA_ASM_EXPORT
   ).stream().map(name -> new Symbol(name, "#pragma " + name, description(name), null, 0, Kind.DIRECTIVE)).toList();

   static final List<Symbol> OPCODES = Cpu6502Official.INSTANCE.getAllOpcodes().stream()
         .map(CpuOpcode::getMnemonic).distinct()
         .map(name -> new Symbol(name, name, "6502 instruction", null, 0, Kind.ASSEMBLY)).toList();

   private static List<Symbol> words() {
      List<Symbol> words = new ArrayList<>();
      for(int token = KickCLexer.TYPEDEF; token <= KickCLexer.ERROR; token++) {
         String literal = KickCLexer.VOCABULARY.getLiteralName(token);
         if(literal != null && token != KickCLexer.LOGIC_NOT) {
            String name = literal.substring(1, literal.length() - 1);
            words.add(word(name, name.startsWith("#") || name.startsWith("__") ? Kind.DIRECTIVE : Kind.KEYWORD));
         }
      }
      // Multi-alternative lexer rules do not have a single literal name.
      for(String type : List.of("byte", "word", "dword", "bool", "char", "short", "int", "long", "void", "signed", "unsigned"))
         words.add(word(type, Kind.TYPE));
      for(String name : List.of("__register", "__stackcall", "__phicall", "__varcall", "__intrinsiccall"))
         words.add(word(name, Kind.DIRECTIVE));
      words.add(word("register", Kind.KEYWORD));
      words.add(word("true", Kind.CONSTANT));
      words.add(word("false", Kind.CONSTANT));
      return List.copyOf(words);
   }

   private static Symbol word(String name, Kind kind) {
      return new Symbol(name, name, description(name), null, 0, kind);
   }

   private static String description(String name) {
      return switch(name) {
         case "byte", "char" -> "Unsigned 8-bit integer by default (0 to 255).";
         case "word" -> "Unsigned 16-bit integer (0 to 65535).";
         case "dword" -> "Unsigned 32-bit integer.";
         case "int", "short" -> "Signed 16-bit integer by default.";
         case "long" -> "Signed 32-bit integer by default.";
         case "bool" -> "Boolean value, true or false.";
         case "void" -> "No value or no parameters.";
         case "const" -> "Declare a value that cannot be modified.";
         case "volatile" -> "Keep the value in memory. Useful for hardware registers and interrupt handlers.";
         case "for" -> "Iterate over an inclusive range, e.g. for(byte i : 0..39) { … }, or use a C for loop.";
         case "asm" -> "Inline assembly, e.g. asm { lda #$01 sta $d020 }.";
         case "kickasm" -> "Embed Kick Assembler code in double braces, e.g. kickasm {{ … }}.";
         case "__address" -> "Place a variable at a fixed address, e.g. __address(0x0400).";
         case "__align" -> "Align storage on a byte boundary, e.g. __align(256).";
         case "__zp" -> "Allocate in zero page. An optional argument selects an address.";
         case "__mem" -> "Allocate in main memory.";
         case "__interrupt" -> "Declare an interrupt handler, e.g. __interrupt void irq() { … }.";
         case "__zp_reserve", "zp_reserve" -> "Reserve zero-page addresses for other code.";
         case "__bank", "bank" -> "Select a memory bank by area and number.";
         case "__stackcall" -> "Use the stack calling convention.";
         case "__phicall" -> "Pass arguments through SSA phi nodes.";
         case "__varcall" -> "Use variables to pass arguments and return values.";
         case "__export" -> "Keep a declaration available to external code.";
         case "sizeof" -> "Size of a type or expression in bytes.";
         case "typeid" -> "KickC type identifier of a type or expression.";
         case "#include", "#import" -> "Load a local file with quotes or a system header with angle brackets.";
         case "#define" -> "Define a preprocessor macro.";
         case "#pragma" -> "Select compiler settings, e.g. #pragma target(c64).";
         case "target" -> "Select a target platform, e.g. #pragma target(c64).";
         case "encoding" -> "Select the character encoding for strings and characters.";
         case "cpu" -> "Select the target processor.";
         case "link" -> "Select a .ld script with Kick Assembler layout directives.";
         default -> name.startsWith("#") ? "Preprocessor directive" : "KickC language";
      };
   }
}
