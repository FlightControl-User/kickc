package dk.camelot64.kickc.fragment.synthesis.graph;

import dk.camelot64.kickc.asm.fragment.signature.AsmFragmentSignatureLexer;
import dk.camelot64.kickc.asm.fragment.signature.AsmFragmentSignatureParser;
import dk.camelot64.kickc.fragment.signature.AsmFragmentBindings;
import dk.camelot64.kickc.model.Program;
import dk.camelot64.kickc.model.Registers;
import dk.camelot64.kickc.model.symbols.Scope;
import dk.camelot64.kickc.model.symbols.Variable;
import dk.camelot64.kickc.model.types.SymbolType;
import dk.camelot64.kickc.model.types.SymbolTypeIntegerFixed;
import dk.camelot64.kickc.model.types.SymbolTypePointer;
import dk.camelot64.kickc.model.types.SymbolTypeProcedure;
import dk.camelot64.kickc.model.types.SymbolTypeStruct;
import dk.camelot64.kickc.model.values.ConstantInteger;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.Token;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/** Derive the signature reference from the generated parser and the compiler's operand binder. */
final class SignatureReference {
    private SignatureReference() {}

    private static final List<String> LITERALS = IntStream.rangeClosed(1, AsmFragmentSignatureParser.VOCABULARY.getMaxTokenType())
            .mapToObj(AsmFragmentSignatureParser.VOCABULARY::getLiteralName)
            .filter(Objects::nonNull)
            .map(quoted -> quoted.substring(1, quoted.length() - 1))
            .toList();

    // Test both positions independently. For example, "word" is both a cast and a constructor.
    static List<String> unaryTokens() {
        return LITERALS.stream().filter(token -> parses(token + "_1", AsmFragmentSignatureParser.UnaryContext.class)).toList();
    }

    static List<String> binaryTokens() {
        return LITERALS.stream().filter(token -> parses("1_" + token + "_1", AsmFragmentSignatureParser.BinaryContext.class)).toList();
    }

    private static boolean parses(String expression, Class<? extends AsmFragmentSignatureParser.ExprContext> form) {
        var lexer = new AsmFragmentSignatureLexer(CharStreams.fromString(expression));
        var parser = new AsmFragmentSignatureParser(new CommonTokenStream(lexer));
        parser.removeErrorListeners();
        return form.isInstance(parser.expr()) && parser.getNumberOfSyntaxErrors() == 0
                && parser.getCurrentToken().getType() == Token.EOF;
    }

    static List<String> stackSuffixes() {
        List<String> push = stackSuffixes("stackpush");
        for (String prefix : List.of("stackpull", "stackidx")) {
            List<String> other = stackSuffixes(prefix);
            if (!Set.copyOf(push).equals(Set.copyOf(other)))
                throw new IllegalStateException("Different scalar stack types for stackpush " + push + " and " + prefix + " " + other);
        }
        return push;
    }

    private static List<String> stackSuffixes(String prefix) {
        return LITERALS.stream().filter(token -> token.startsWith(prefix))
                .map(token -> token.substring(prefix.length()))
                .filter(suffix -> !suffix.equals("struct") && !suffix.equals("padding"))
                .toList();
    }

    static Map<String, List<String>> bindings() {
        var rows = new LinkedHashMap<String, List<String>>();
        var pointer = new SymbolTypePointer(SymbolType.BYTE);
        rows.put("Depth", Stream.of(SymbolType.BYTE, pointer, new SymbolTypePointer(pointer))
                .map(AsmFragmentBindings::getTypePrefix).map(prefix -> prefix.substring(0, 1)).toList());
        rows.put("Integer base type", SymbolTypeIntegerFixed.getIntegerFixedTypes().stream()
                .sorted(Comparator.comparingInt(SymbolTypeIntegerFixed::getBits).thenComparing(SymbolTypeIntegerFixed::isSigned))
                .map(SignatureReference::baseType).toList());
        rows.put("Other base type", Stream.of(SymbolType.BOOLEAN, SymbolType.VOID,
                        new SymbolTypeStruct("example", false, 1, false, false), new SymbolTypeProcedure(SymbolType.VOID, List.of()))
                .map(SignatureReference::baseType).toList());

        // Register all variables before the first bind initializes the program's symbol cache.
        var program = new Program();
        var binder = new AsmFragmentBindings(program);
        var zp = variable(program, "zp");
        zp.setAllocation(new Registers.RegisterZpMem(0x20, 1));
        var memory = variable(program, "memory");
        memory.setAllocation(new Registers.RegisterMainMem(memory.getVariableRef(), 1, null, false));
        var registers = Stream.of(Registers.RegisterType.values()).map(Enum::name)
                .filter(name -> name.startsWith("REG_")).sorted()
                .map(name -> {
                    var variable = variable(program, name);
                    variable.setAllocation(Objects.requireNonNull(Registers.getRegister(name.substring(4)), name));
                    return variable;
                }).toList();
        int prefixSize = AsmFragmentBindings.getTypePrefix(SymbolType.BYTE).length();
        rows.put("Storage", Stream.of(zp, memory).map(v -> binder.bind(v.getVariableRef()).getName().substring(prefixSize)).toList());
        rows.put("Constant", List.of(binder.bind(new ConstantInteger(1L, SymbolType.BYTE)).getName().substring(prefixSize)));
        rows.put("Register", registers.stream().map(v -> binder.bind(v.getVariableRef()).getName().substring(prefixSize)).toList());
        return rows;
    }

    private static String baseType(SymbolType type) {
        return AsmFragmentBindings.getTypePrefix(type).substring(1);
    }

    private static Variable variable(Program program, String name) {
        var variable = new Variable(name, Variable.Kind.LOAD_STORE, SymbolType.BYTE, program.getScope(),
                Variable.MemoryArea.MAIN_MEMORY, Scope.SEGMENT_DATA_DEFAULT, null);
        program.getScope().add(variable);
        return variable;
    }
}
