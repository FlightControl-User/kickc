package kickc.test;

import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import org.junit.jupiter.api.parallel.Execution;
import org.junit.jupiter.api.parallel.ExecutionMode;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Compile and assemble standalone programs using each source's target.
 * Run a category with -Dtest=CompilerCategorySuite#addresses, or select paths
 * within the suite with -Dkickc.compiler.filter=address-6.
 */
@Execution(ExecutionMode.SAME_THREAD)
public class CompilerCategorySuite extends TestPrograms {
    private static final String DIRECTORY = CompilerTestSources.DIRECTORY;
    private static final Pattern FILTER = Pattern.compile(System.getProperty("kickc.compiler.filter", ""));
    private final Path root = Path.of(testPath).resolve(DIRECTORY);

    // These sources are compiled as part of another translation unit.
    private static final Set<String> INCLUDES = Set.of(
            "algorithms/font-hex.c", "algorithms/sineb.c",
            "preprocessor/bgblacklib.c", "preprocessor/imported.c", "preprocessor/preprocessor-3b.c",
            "preprocessor/includes/lib.c", "preprocessor/includes/string.c");

    // Keep known reproducers and disabled tests out of automatic compilation.
    private static final Set<String> MANUAL = Set.of(
            "addresses/address-7.c", "arithmetic/multiply-3.c", "conditions/bool-not-operator-3.c",
            "constants/problem-const-addition.c", "declarations/shadow-variable-error-1.c",
            "functions/function-infinite-loop.c", "functions/kickasm-uses-0.c", "functions/kickasm-uses-1.c",
            "functions/library-constructor-0.c", "loops/unroll-call.c", "pointers/unknown-var-problem.c",
            "stack-calls/procedure-callingconvention-stack-6.c", "structs/problem-inline-struct-return.c",
            "structs/struct-optimize-problem.c", "structs/struct-unwinding-3.c", "types/nocast.c",
            "types/type-promotion-bool-param.c", "types/type-promotion-schar-param.c");

    @Test
    void coversEveryCategory() throws IOException {
        // Factory names are the camel-case form of the corresponding directory.
        Set<String> categories = Arrays.stream(CompilerCategorySuite.class.getDeclaredMethods())
                .filter(method -> method.isAnnotationPresent(TestFactory.class))
                .map(method -> method.getName().replaceAll("([A-Z])", "-$1").toLowerCase(Locale.ROOT))
                .collect(Collectors.toSet());
        try (Stream<Path> entries = Files.list(root)) {
            List<String> unclassified = entries.filter(path -> Files.isDirectory(path) || path.toString().endsWith(".c"))
                    .map(path -> path.getFileName().toString())
                    .filter(name -> !name.equals("legacy") && !categories.contains(name))
                    .sorted().toList();
            assertTrue(unclassified.isEmpty(), "Missing compiler category for " + unclassified);
        }
    }

    private Stream<DynamicTest> category(String name) throws IOException {
        List<String> programs;
        try (Stream<Path> entries = Files.walk(root.resolve(name))) {
            programs = entries.filter(Files::isRegularFile)
                    .filter(path -> path.toString().endsWith(".c"))
                    .map(path -> root.relativize(path).toString().replace('\\', '/'))
                    .filter(source -> !INCLUDES.contains(source) && !MANUAL.contains(source))
                    .sorted().toList();
        }
        assertFalse(programs.isEmpty(), "Empty compiler category " + name);
        return programs.stream().filter(source -> FILTER.matcher(source).find())
                .map(source -> DynamicTest.dynamicTest(source, root.resolve(source).toUri(), () -> {
                    compileSuccessfully(DIRECTORY + source);
                    assertEquals(CompilerTestSources.target(root.resolve(source)),
                            getLastBuildResult().program().getTargetPlatform().getName(), source);
                }));
    }

    @TestFactory Stream<DynamicTest> addresses() throws IOException { return category("addresses"); }
    @TestFactory Stream<DynamicTest> algorithms() throws IOException { return category("algorithms"); }
    @TestFactory Stream<DynamicTest> arithmetic() throws IOException { return category("arithmetic"); }
    @TestFactory Stream<DynamicTest> arrays() throws IOException { return category("arrays"); }
    @TestFactory Stream<DynamicTest> assembly() throws IOException { return category("assembly"); }
    @TestFactory Stream<DynamicTest> banking() throws IOException { return category("banking"); }
    @TestFactory Stream<DynamicTest> byteWordOperations() throws IOException { return category("byte-word-operations"); }
    @TestFactory Stream<DynamicTest> comments() throws IOException { return category("comments"); }
    @TestFactory Stream<DynamicTest> conditions() throws IOException { return category("conditions"); }
    @TestFactory Stream<DynamicTest> constants() throws IOException { return category("constants"); }
    @TestFactory Stream<DynamicTest> controlFlow() throws IOException { return category("control-flow"); }
    @TestFactory Stream<DynamicTest> cpu() throws IOException { return category("cpu"); }
    @TestFactory Stream<DynamicTest> declarations() throws IOException { return category("declarations"); }
    @TestFactory Stream<DynamicTest> expressions() throws IOException { return category("expressions"); }
    @TestFactory Stream<DynamicTest> functions() throws IOException { return category("functions"); }
    @TestFactory Stream<DynamicTest> graphics() throws IOException { return category("graphics"); }
    @TestFactory Stream<DynamicTest> hardware() throws IOException { return category("hardware"); }
    @TestFactory Stream<DynamicTest> interrupts() throws IOException { return category("interrupts"); }
    @TestFactory Stream<DynamicTest> kernal() throws IOException { return category("kernal"); }
    @TestFactory Stream<DynamicTest> loops() throws IOException { return category("loops"); }
    @TestFactory Stream<DynamicTest> memory() throws IOException { return category("memory"); }
    @TestFactory Stream<DynamicTest> optimization() throws IOException { return category("optimization"); }
    @TestFactory Stream<DynamicTest> platforms() throws IOException { return category("platforms"); }
    @TestFactory Stream<DynamicTest> pointers() throws IOException { return category("pointers"); }
    @TestFactory Stream<DynamicTest> preprocessor() throws IOException { return category("preprocessor"); }
    @TestFactory Stream<DynamicTest> registerAllocation() throws IOException { return category("register-allocation"); }
    @TestFactory Stream<DynamicTest> screen() throws IOException { return category("screen"); }
    @TestFactory Stream<DynamicTest> stackCalls() throws IOException { return category("stack-calls"); }
    @TestFactory Stream<DynamicTest> strings() throws IOException { return category("strings"); }
    @TestFactory Stream<DynamicTest> structPointers() throws IOException { return category("struct-pointers"); }
    @TestFactory Stream<DynamicTest> structs() throws IOException { return category("structs"); }
    @TestFactory Stream<DynamicTest> types() throws IOException { return category("types"); }
    @TestFactory Stream<DynamicTest> unions() throws IOException { return category("unions"); }
    @TestFactory Stream<DynamicTest> zeroPage() throws IOException { return category("zero-page"); }
}
