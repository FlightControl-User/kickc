package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.asm.AsmInstruction;
import dk.camelot64.kickc.fragment.AsmFragmentInstanceSpec;
import dk.camelot64.kickc.fragment.AsmFragmentInstanceSpecBuilder;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAddresses;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAddresses.IndexRange;
import dk.camelot64.kickc.model.Program;
import dk.camelot64.kickc.model.operators.Operators;
import dk.camelot64.kickc.model.statements.StatementAssignment;
import dk.camelot64.kickc.model.statements.StatementConditionalJump;
import dk.camelot64.kickc.model.statements.StatementPhiBlock;
import dk.camelot64.kickc.model.symbols.Variable;
import dk.camelot64.kickc.model.types.SymbolType;
import dk.camelot64.kickc.model.values.ConstantInteger;
import dk.camelot64.kickc.model.values.VariableRef;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TestFragmentIndexRanges {
    private static Program compile(Path dir, String file) throws IOException {
        return FragmentCompilation.compile(dir, Files.readString(Path.of("src/test/kc", file + ".c")));
    }

    private static AsmFragmentInstanceSpec indexed(Program program, String operation) {
        for (var stmt : program.getGraph().getAllStatements()) {
            if (!(stmt instanceof StatementAssignment a)) continue;
            var spec = AsmFragmentInstanceSpecBuilder.assignment(a, program);
            if (spec.getSignature().contains("_derefidx_") && spec.getSignature().contains(operation)) return spec;
        }
        throw new AssertionError("Missing indexed operation " + operation);
    }

    private static FragmentAddresses bound(AsmFragmentInstanceSpec spec, int max) {
        var facts = FragmentBindingAddresses.resolve(spec);
        assertEquals(List.of(new IndexRange(0, max)), List.copyOf(facts.ranges().values()), spec.getSignature());
        return facts;
    }

    @Test
    void topTestNarrowsOnlyTheGuardedOffset(@TempDir Path temp) throws IOException {
        var program = compile(temp, "inner-index-problem");
        var spec = indexed(program, "_plus_pwuc2");
        var facts = bound(spec, 8);
        assertEquals(10, facts.symbols().get("c1").extent());
        assertEquals(10, facts.symbols().get("c2").extent());
        var test = program.getGraph().getAllStatements().stream()
                .filter(StatementConditionalJump.class::isInstance).map(StatementConditionalJump.class::cast)
                .findFirst().orElseThrow();
        var counter = program.getScope().getVariable((VariableRef) test.getrValue1());
        // The loop exit still sees the sentinel, so the phi cannot be narrowed globally.
        assertNull(FragmentIndexRanges.infer(program, counter));
        test.setOperator(Operators.NEQ);
        bound(spec, 254);
        test.setOperator(Operators.LT);
        counter.setType(SymbolType.BYTE.getQualified(true, false));
        bound(spec, 254);
    }

    @Test
    void directCallPhiMustCoverEveryCallerAndReachTheSentinelBeforeWrap(@TempDir Path temp) throws IOException {
        var program = compile(temp, "signed-indexed-subtract");
        var spec = indexed(program, "_minus_");
        assertEquals(18, bound(spec, 16).symbols().get("c1").extent());
        var phis = program.getGraph().getAllStatements().stream().filter(StatementPhiBlock.class::isInstance)
                .map(StatementPhiBlock.class::cast).flatMap(phi -> phi.getPhiVariables().stream()).toList();
        var counter = phis.stream().filter(p -> p.getVariable().getFullName().startsWith("main::i#"))
                .findFirst().orElseThrow();
        var seed = counter.getValues().stream().filter(v -> v.getrValue() instanceof ConstantInteger)
                .findFirst().orElseThrow();
        var original = seed.getrValue();
        seed.setrValue(new ConstantInteger(250L));
        bound(spec, 254);
        seed.setrValue(original);
        bound(spec, 16);
        var formal = phis.stream().filter(p -> p.getVariable().getFullName().startsWith("sub::idx#"))
                .findFirst().orElseThrow();
        assertEquals(3, formal.getValues().size());
        formal.getValues().remove(0);
        bound(spec, 254);
    }

    @Test
    void clampedArgumentMustBeBoundedOnEveryCallAndOnlyOnTheTestedEdge(@TempDir Path temp) throws IOException {
        var program = FragmentCompilation.compile(temp, Path.of("src/test/kc/rt/algorithms/eightqueens.c"), "rt", false);
        var statements = program.getGraph().getAllStatements();
        var lineTest = statements.stream().filter(StatementConditionalJump.class::isInstance)
                .map(StatementConditionalJump.class::cast)
                .filter(test -> test.getrValue1() instanceof VariableRef v
                        && v.getFullName().startsWith("conio_c64_init::line#")).findFirst().orElseThrow();
        var raw = program.getScope().getVariable((VariableRef) lineTest.getrValue1());
        var phis = statements.stream().filter(StatementPhiBlock.class::isInstance)
                .map(StatementPhiBlock.class::cast).flatMap(phi -> phi.getPhiVariables().stream())
                .filter(p -> p.getVariable().getFullName().startsWith("gotoxy::y#")).toList();
        var formal = phis.stream().filter(p -> p.getValues().size() == 3).findFirst().orElseThrow();
        var result = phis.stream().filter(p -> p.getValues().stream()
                .anyMatch(input -> formal.getVariable().equals(input.getrValue()))).findFirst().orElseThrow();
        var argument = program.getScope().getVariable(formal.getVariable());
        var row = program.getScope().getVariable(result.getVariable());
        assertNull(FragmentIndexRanges.infer(program, raw));
        assertEquals(new IndexRange(0, 24), FragmentIndexRanges.infer(program, argument));
        assertEquals(new IndexRange(0, 24), FragmentIndexRanges.infer(program, row));

        var text = ((Variable) program.getScope().getLocalSymbol("conio_line_text")).getVariableRef();
        var color = ((Variable) program.getScope().getLocalSymbol("conio_line_color")).getVariableRef();
        var aliases = new FragmentGlobalAliases(program);
        assertTrue(aliases.test(text));
        assertTrue(aliases.test(color));
        var instructions = program.getAsm().getChunks().stream().flatMap(c -> c.getLines().stream())
                .filter(AsmInstruction.class::isInstance).map(AsmInstruction.class::cast).toList();
        assertEquals(1, instructions.stream().filter(i -> "ldy".equals(i.getCpuOpcode().getMnemonic())
                && "conio_cursor_x".equals(i.getOperand1())).count());
        assertTrue(instructions.stream().anyMatch(i -> text.equals(i.getGlobal())
                && "sta".equals(i.getCpuOpcode().getMnemonic())));

        // gotoxy's own y > 25 check allows 25. The tighter bound depends on every caller.
        var constant = formal.getValues().stream().filter(input -> input.getrValue() instanceof ConstantInteger n
                && n.getInteger() == 5).findFirst().orElseThrow();
        var original = constant.getrValue();
        constant.setrValue(new ConstantInteger(25L));
        assertEquals(new IndexRange(0, 25), FragmentIndexRanges.infer(program, row));
        assertFalse(new FragmentGlobalAliases(program).test(text), "the counter can now miss its reset and wrap");
        constant.setrValue(original);

        lineTest.setOperator(Operators.GE);
        assertNull(FragmentIndexRanges.infer(program, argument));
        lineTest.setOperator(Operators.LT);
        raw.setType(SymbolType.BYTE.getQualified(true, false));
        assertNull(FragmentIndexRanges.infer(program, argument));
    }
}
