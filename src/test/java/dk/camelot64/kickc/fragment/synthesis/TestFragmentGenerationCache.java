package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.asm.AsmInstruction;
import dk.camelot64.kickc.asm.AsmProgram;
import dk.camelot64.kickc.fragment.AsmFragmentInstanceSpec;
import dk.camelot64.kickc.fragment.AsmFragmentInstanceSpecBuilder;
import dk.camelot64.kickc.fragment.AsmFragmentTemplate;
import dk.camelot64.kickc.fragment.microop.MicroOp;
import dk.camelot64.kickc.fragment.signature.AsmFragmentBindings;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr.Binary;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr.Variable;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentAStarSolver;
import dk.camelot64.kickc.fragment.synthesis.graph.FragmentEdge;
import dk.camelot64.kickc.model.CompileError;
import dk.camelot64.kickc.model.Program;
import dk.camelot64.kickc.model.Registers;
import dk.camelot64.kickc.model.TargetCpu;
import dk.camelot64.kickc.model.operators.Operators;
import dk.camelot64.kickc.model.statements.StatementAssignment;
import dk.camelot64.kickc.model.symbols.Variable.MemoryArea;
import dk.camelot64.kickc.model.types.SymbolType;
import dk.camelot64.kickc.model.values.ConstantInteger;
import dk.camelot64.kickc.model.values.ConstantPointer;
import dk.camelot64.kickc.model.values.ScopeRef;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class TestFragmentGenerationCache {
    private static final String LOAD = "vbuaa=vbuc1";
    @TempDir Path base;

    private AsmFragmentTemplateSynthesizer synthesizer() {
        return new AsmFragmentTemplateSynthesizer(TargetCpu.MOS6502, base);
    }

    private static AsmFragmentInstanceSpec load(Program program, ConstantInteger value) {
        var bindings = new AsmFragmentBindings(program);
        bindings.variables.put("vbuc1", value);
        return new AsmFragmentInstanceSpec(program, AsmFragmentSignature.parse(LOAD), bindings, ScopeRef.ROOT);
    }

    private static AsmFragmentInstanceSpec indexedAdd(Program program, long dst, long src) {
        var bindings = new AsmFragmentBindings(program);
        bindings.variables.put("pwsc1", new ConstantPointer(dst, SymbolType.WORD));
        bindings.variables.put("pwsc2", new ConstantPointer(src, SymbolType.WORD));
        var signature = AsmFragmentSignature.parse(
                "pwsc1_derefidx_vbuxx=pwsc1_derefidx_vbuxx_plus_pwsc2_derefidx_vbuxx");
        return new AsmFragmentInstanceSpec(program, signature, bindings, ScopeRef.ROOT);
    }

    @Test
    void consumerPreferenceIsLocalToTheRequestAndBothTemplatesAreReusable() throws IOException {
        var program = FragmentCompilation.compile(base, Files.readString(Path.of("src/test/kc/rt/byte-word-operations/operator-word1.c")));
        var projection = program.getGraph().getAllStatements().stream()
                .filter(StatementAssignment.class::isInstance).map(StatementAssignment.class::cast)
                .filter(a -> a.getOperator() == Operators.WORD1)
                .filter(a -> FragmentRegisterPressure.consumer(AsmFragmentInstanceSpecBuilder.assignment(a, program),
                        a.getIndex()) != null)
                .findFirst().orElseThrow();
        var spec = AsmFragmentInstanceSpecBuilder.assignment(projection, program);
        var generator = synthesizer();
        generator.getFragmentInstance(spec, null);
        var original = FragmentAStarSolver.lastSolution();
        assertNotNull(original);
        generator.getFragmentInstance(spec, null, projection.getIndex());
        var preferred = FragmentAStarSolver.lastSolution();
        assertNotNull(preferred, "Unhinted template leaked into the next-use lookup");
        assertNotEquals(original.sequence().getOps(), preferred.sequence().getOps());
        assertEquals(original.bytes(), preferred.bytes());
        generator.getFragmentInstance(spec, null);
        assertNull(FragmentAStarSolver.lastStats());
        generator.getFragmentInstance(spec, null, projection.getIndex());
        assertNull(FragmentAStarSolver.lastStats());
    }

    @Test
    void indexedWordAdditionsCostTheSameForSeparateSharedAndUnknownStorage() {
        var generator = synthesizer();
        var program = new Program();
        var disjoint = indexedAdd(program, 0x3000, 0x5000);
        generator.getFragmentInstance(disjoint, null);
        int streaming = FragmentAStarSolver.lastSolution().bytes();
        generator.getFragmentInstance(indexedAdd(program, 0x3000, 0x3000), null);
        assertNotNull(FragmentAStarSolver.lastStats(), "Different address facts require a fresh lookup");
        assertEquals(streaming, FragmentAStarSolver.lastSolution().bytes());
        generator.getFragmentInstance(indexedAdd(program, 0x3000, 0x5000), null);
        assertNull(FragmentAStarSolver.lastStats());
        generator.getBestTemplates(disjoint.getSignature(), null);
        assertEquals(streaming, FragmentAStarSolver.lastSolution().bytes());
    }

    @Test
    void lowAbsoluteIndicesSurviveParsingBindingAndFinalRendering() {
        var spec = indexedAdd(new Program(), 0xd0, 0x80);
        var instance = synthesizer().getFragmentInstance(spec, null);
        var asm = new AsmProgram(TargetCpu.MOS6502);
        asm.startChunk(ScopeRef.ROOT, null, spec.getSignature());
        instance.generate(asm);
        var indexed = asm.getChunks().get(0).getLines().stream()
                .filter(AsmInstruction.class::isInstance).map(AsmInstruction.class::cast)
                .filter(line -> line.getAsm().endsWith(",x")).toList();
        assertEquals(6, indexed.size(), asm::toString);
        for (var line : indexed) {
            assertEquals(3, line.getLineBytes(), line::getAsm);
            assertTrue(line.getAsm().contains(".a "), line::getAsm);
        }
    }

    @Test
    void anIndependentDwordScheduleCannotLeakToOverlappingOrUnboundLookups() {
        var program = new Program();
        var result = AsmFragmentTemplate.createLoadStore("result", SymbolType.DWORD, program.getScope(),
                MemoryArea.MAIN_MEMORY, null);
        var bindings = new AsmFragmentBindings(program);
        bindings.variables.put("vdum1", result);
        bindings.variables.put("pduc1", new ConstantPointer(0x5000L, SymbolType.DWORD));
        var spec = new AsmFragmentInstanceSpec(program,
                AsmFragmentSignature.parse("vdum1=vdum1_plus_pduc1_derefidx_vbuxx"), bindings, ScopeRef.ROOT);
        var generator = synthesizer();
        result.setAllocation(new Registers.RegisterMainMem(result.getVariableRef(), 4, null, false));
        generator.getFragmentInstance(spec, null);
        int unbound = FragmentAStarSolver.lastSolution().bytes();
        result.setAllocation(new Registers.RegisterMainMem(result.getVariableRef(), 4, 0x600L, true));
        generator.getFragmentInstance(spec, null);
        int streaming = FragmentAStarSolver.lastSolution().bytes();
        assertTrue(streaming < unbound);
        result.setAllocation(new Registers.RegisterMainMem(result.getVariableRef(), 4, 0x5002L, true));
        generator.getFragmentInstance(spec, null);
        assertTrue(FragmentAStarSolver.lastSolution().bytes() > streaming);
    }

    @Test
    void twoFixedWordsSharingAnAddressCanStoreTheLowByteImmediately() {
        var program = new Program();
        var bindings = new AsmFragmentBindings(program);
        for (int i = 1; i <= 2; i++) {
            var word = AsmFragmentTemplate.createLoadStore("word" + i, SymbolType.WORD, program.getScope(),
                    MemoryArea.MAIN_MEMORY, null);
            word.setAllocation(new Registers.RegisterMainMem(word.getVariableRef(), 2, 0x4000L, true));
            bindings.variables.put("vwum" + i, word);
        }
        var spec = new AsmFragmentInstanceSpec(program, AsmFragmentSignature.parse("vwum1=vwum1_plus_vwum2"),
                bindings, ScopeRef.ROOT);
        synthesizer().getFragmentInstance(spec, null);
        var ops = FragmentAStarSolver.lastSolution().sequence().getOps();
        assertEquals(1, ops.stream().takeWhile(op -> !(op instanceof MicroOp.Store))
                .filter(MicroOp.Adc.class::isInstance).count(), ops::toString);
    }

    @Test
    void productionLookupSharesOnlyTheTemplate() {
        var generator = synthesizer();
        var program = new Program();
        var first = new ConstantInteger(1L);
        var second = new ConstantInteger(2L);
        var one = generator.getFragmentInstance(load(program, first), null);
        assertNotNull(FragmentAStarSolver.lastStats());
        assertTrue(FragmentAStarSolver.lastConsideredEdges().isEmpty());
        assertTrue(FragmentAStarSolver.generationChosenEdges().isEmpty());
        var two = generator.getFragmentInstance(load(program, second), null);
        assertNull(FragmentAStarSolver.lastStats(), "A cache hit must not report an earlier solve");
        assertNotSame(one, two);
        assertSame(first, one.getBinding("vbuc1"));
        assertSame(second, two.getBinding("vbuc1"));
        var template = generator.generateTemplate(LOAD, AsmFragmentSignature.parse(LOAD));
        assertSame(template, generator.getBestTemplates(LOAD, null).iterator().next().getFragment());
    }

    @Test
    void variationUsesNewWidthAndCanRetryAnInitiallyWideConstant() {
        var program = new Program();
        var value = new ConstantInteger(200L);
        var bindings = new AsmFragmentBindings(program);
        bindings.variables.put("vwuc1", value);
        var spec = new AsmFragmentInstanceSpec(program, AsmFragmentSignature.parse("vbuaa=vwuc1"),
                bindings, ScopeRef.ROOT);
        spec.nextVariation();
        assertEquals(LOAD, spec.getSignature());
        assertEquals(LOAD, spec.getTypedSignature().getName());
        var generator = synthesizer();
        var instance = generator.getFragmentInstance(spec, null);
        assertSame(value, instance.getBinding("vbuc1"));
        assertNull(instance.getBinding("vwuc1"));
        assertNotNull(FragmentAStarSolver.lastStats());
        generator.getFragmentInstance(load(program, value), null);
        assertNull(FragmentAStarSolver.lastStats(), "The variation should populate the byte template");
    }

    @Test
    void variationRetainsRightNestedSubtractionWithoutExplicitParentheses() {
        var program = new Program();
        var bindings = new AsmFragmentBindings(program);
        bindings.variables.put("vwuc1", new ConstantInteger(200L));
        var a = new Variable("vbuaa", SymbolType.BYTE);
        var b = new Variable("vbum1", SymbolType.BYTE);
        var c = new Variable("vwuc1", SymbolType.WORD);
        var rhs = new Binary(Operators.MINUS, a, new Binary(Operators.MINUS, b, c));
        var original = new AsmFragmentSignature.Assignment(a, rhs);
        var spec = new AsmFragmentInstanceSpec(program, original, bindings, ScopeRef.ROOT);

        spec.nextVariation();
        assertEquals("vbuaa=vbuaa_minus_vbum1_minus_vbuc1", spec.getSignature());
        var assignment = assertInstanceOf(AsmFragmentSignature.Assignment.class, spec.getTypedSignature());
        var outer = assertInstanceOf(Binary.class, assignment.getRValue());
        var inner = assertInstanceOf(Binary.class, outer.getRight());
        var constant = assertInstanceOf(Variable.class, inner.getRight());
        assertEquals("vbuc1", constant.getName());
        assertEquals(SymbolType.BYTE, constant.getType());
        assertEquals("vbuaa=vbuaa_minus_vbum1_minus_vwuc1", original.getName());
    }

    @Test
    void detailedTraceBypassesCacheAndRetainsEdges() {
        var generator = synthesizer();
        var cached = generator.generateTemplate(LOAD, null);
        generator.getBestTemplates(LOAD, null);
        boolean previous = FragmentEdge.isThreadCaptureOriginEnabled();
        try {
            FragmentEdge.setThreadCaptureOrigin(true);
            generator.getBestTemplates(LOAD, null);
            assertFalse(FragmentAStarSolver.lastConsideredEdges().isEmpty());
            assertEquals(cached, generator.generateTemplate(LOAD, null));
            assertFalse(FragmentAStarSolver.lastConsideredEdges().isEmpty());
            assertFalse(FragmentAStarSolver.generationChosenEdges().isEmpty());
            assertEquals(FragmentAStarSolver.lastConsideredEdges(), FragmentAStarSolver.generationConsideredEdges());
        } finally {
            FragmentEdge.setThreadCaptureOrigin(previous);
        }
        assertSame(cached, generator.generateTemplate(LOAD, null));
        assertTrue(FragmentAStarSolver.generationConsideredEdges().isEmpty());
    }

    @Test
    void requiredCopyReportsTheLimitAtTheSourceStatement() {
        FragmentAStarSolver.withExpansionLimit(0, () -> {
            var error = assertThrows(CompileError.class, () -> FragmentCompilation.compile(base,
                    "void main() { *((char*)0x400) = *((char*)0xd012); }"));
            assertTrue(error.getMessage().contains("expansion limit"), error::getMessage);
            assertFalse(error.getMessage().contains("Missing ASM fragment"), error::getMessage);
            assertNotNull(error.getSource());
        });
    }

    @Test
    void exhaustedBudgetDoesNotPoisonLaterLookups() {
        var generator = synthesizer();
        FragmentAStarSolver.withExpansionLimit(0, () -> {
            assertTrue(generator.getBestTemplates(LOAD, null).isEmpty());
            assertTrue(FragmentAStarSolver.lastStats().budgetExhausted());
            var spec = load(new Program(), new ConstantInteger(1L));
            var error = assertThrows(AsmFragmentTemplateSynthesizer.SearchLimitException.class,
                    () -> generator.getFragmentInstance(spec, null));
            assertTrue(error.getMessage().contains(LOAD));
            assertTrue(error.getMessage().contains("0 expanded states"));
        });
        assertFalse(generator.getBestTemplates(LOAD, null).isEmpty());
        assertFalse(FragmentAStarSolver.lastStats().budgetExhausted());
    }
}
