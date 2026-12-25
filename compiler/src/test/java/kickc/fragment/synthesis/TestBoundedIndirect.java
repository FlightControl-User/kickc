package kickc.fragment.synthesis;

import kickc.asm.AsmFormat;
import kickc.asm.AsmProgram;
import kickc.fragment.AsmFragmentInstanceSpecBuilder;
import kickc.fragment.signature.AsmFragmentSignature;
import kickc.fragment.synthesis.graph.FragmentAStarSolver;
import kickc.fragment.synthesis.graph.FragmentAddresses;
import kickc.fragment.synthesis.graph.FragmentAddresses.IndexRange;
import kickc.fragment.synthesis.graph.FragmentAddresses.Symbolic;
import kickc.fragment.synthesis.graph.ResourceNode;
import kickc.fragment.synthesis.graph.WideOperand;
import kickc.model.Registers;
import kickc.model.TargetCpu;
import kickc.model.statements.StatementAssignment;
import kickc.model.symbols.Variable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static kickc.fragment.synthesis.SignatureInputs.address;
import static org.junit.jupiter.api.Assertions.*;

class TestBoundedIndirect {
    private static final String WORD = "vwum1=pwuz2_derefidx_vbuyy";
    private static final String DWORD = "vdum1=pduz2_derefidx_vbuyy";
    private static final String HIGH = "vwum1=_word1_pduz2_derefidx_vbuyy";
    private static final String LIVE = "({z2}),y";

    private static FragmentAddresses facts(String slot, int max) {
        return new FragmentAddresses(Map.of("z2", address("z2")),
                Map.of("z2", new Symbolic("pointer", 0, 2, true)),
                Map.of(slot, new IndexRange(0, max)));
    }

    private static String body(String signature, FragmentAddresses facts) {
        var template = AsmFragmentTableGenerator.generate(AsmFragmentSignature.parse(signature), TargetCpu.MOS6502, facts);
        assertNotNull(template, signature);
        return template.render(0xff);
    }

    @Test
    void scaledWordStoreKeepsTheOriginalIndexOnTheCopiedPointer() {
        String store = "(_deref_qwuc1)_derefidx_vbuyy=vwuc2";
        var signature = AsmFragmentSignature.parse(store);
        var template = AsmFragmentTableGenerator.generate(signature, TargetCpu.MOS6502);
        assertNotNull(template);
        String compact = template.render(0xff);
        assertTrue(compact.contains("iny") && !compact.contains("adc") && !compact.contains("ldy"), compact);
        assertEquals(19, FragmentAStarSolver.lastSolution().bytes(), compact);
        assertEquals(compact, body(store, facts("yval", 254)));
        // Explicit low-level solver inputs carry only the supplied facts.
        assertTrue(body(store, facts("yval", 255)).contains("adc"));
        assertTrue(body(store, FragmentAddresses.UNKNOWN).contains("adc"));
    }

    @Test
    void directWordStoreNeedsNoTemporaryByte() {
        var signature = AsmFragmentSignature.parse("(_deref_qwuc1)_derefidx_vbuyy=vwum1");
        var template = AsmFragmentTableGenerator.generate(signature, TargetCpu.MOS6502);
        assertNotNull(template);
        assertEquals(21, FragmentAStarSolver.lastSolution().bytes(), template.getBody());
        assertFalse(template.getClobber().isClobberX(), template.getBody());
    }

    @Test
    void rawByteDisplacementUsesTheLastLegalWordOffset(@TempDir Path temp) throws IOException {
        var source = Files.writeString(temp.resolve("raw-byte-word-offset.c"), """
                void main() {
                    unsigned char* base = *(unsigned char**)0xd010;
                    register(Y) unsigned char offset = *(unsigned char*)0xd012;
                    *(unsigned int*)(base + offset) = 0x1234;
                }
                """);
        byte[] ram = FragmentCompilation.run(temp, source, memory -> {
            memory[0xd010] = 1;
            memory[0xd011] = 0x40;
            memory[0xd012] = (byte) 0xfe;
        });
        assertEquals(0x34, ram[0x40ff]);
        assertEquals(0x12, ram[0x4100]);
        String asm = Files.readString(Path.of("target/fragment-runtime/raw-byte-word-offset/raw-byte-word-offset.asm"));
        assertTrue(asm.contains("iny") && asm.contains("),y") && !asm.contains("adc"), asm);
    }

    @Test
    void byteIndexContractKeepsBindingFactsAndExcludesWordIndices() {
        var word = AsmFragmentSignature.parse(WORD);
        var unrestricted = facts("yval", 255);
        var typed = FragmentIndexRanges.forSignature(word, unrestricted);
        assertTrue(body(WORD, typed).contains(LIVE));
        assertEquals(unrestricted.ranges(), typed.ranges());
        var unaligned = new FragmentAddresses(typed.bases(), typed.symbols(), Map.of("yval", new IndexRange(3, 3)));
        assertEquals(unaligned.ranges(), FragmentIndexRanges.forSignature(word, unaligned).ranges());
        var outside = new FragmentAddresses(typed.bases(), typed.symbols(), Map.of("yval", new IndexRange(255, 255)));
        assertFalse(body(WORD, FragmentIndexRanges.forSignature(word, outside)).contains(LIVE));
        assertTrue(FragmentIndexRanges.scaledOffsets(AsmFragmentSignature.parse("vwum1=pwuz2_derefidx_vwum3")).isEmpty());
    }

    @Test
    void compilerScalesAnUnrestrictedWordIndexBeforeTheStore(@TempDir Path temp) throws IOException {
        var program = FragmentCompilation.compile(temp, """
                void main() {
                    word* p = *(word**)0xd010;
                    char i = *(char*)0xd012;
                    p[i] = 0x1234;
                }
                """);
        String asm = program.getAsm().toString(new AsmProgram.AsmPrintState(false), program);
        assertTrue(asm.contains("iny") && asm.contains("),y") && !asm.contains("adc "), asm);
    }

    @Test
    void publicCompilerCarriesTheScaledIndexIntoSelection(@TempDir Path temp) throws IOException {
        var program = FragmentCompilation.compile(temp, """
                void main() {
                    word* p = *(word**)0xd010;
                    char i = *(char*)0xd012;
                    word value = p[i & 7];
                    *(word*)0x400 = value + 17;
                }
                """);
        var spec = program.getGraph().getAllStatements().stream().filter(StatementAssignment.class::isInstance)
                .map(StatementAssignment.class::cast).map(a -> AsmFragmentInstanceSpecBuilder.assignment(a, program))
                .filter(s -> s.getSignature().contains("_derefidx_")).findFirst().orElseThrow();
        var proof = FragmentBindingAddresses.resolve(spec);
        assertTrue(proof.ranges().containsValue(new IndexRange(0, 14)), proof::toString);
        String asm = program.getAsm().toString(new AsmProgram.AsmPrintState(false), program);
        // Even when the result and pointer use one slot, the pointer's
        // qualifiers and placement must participate in the read proof.
        var binding = spec.getBindings().entrySet().stream().filter(e -> e.getKey().startsWith("pwuz"))
                .findFirst().orElseThrow();
        var slot = binding.getKey().substring(3);
        var pointer = (Variable) binding.getValue();
        // The short operand uses the first binding of a coalesced slot, which
        // may carry the destination's name. It must still be the same allocation.
        var emitted = (Variable) spec.getBindings().entrySet().stream()
                .filter(e -> e.getKey().endsWith(slot)).findFirst().orElseThrow().getValue();
        assertEquals(pointer.getAllocation(), emitted.getAllocation());
        String symbol = AsmFormat.getAsmSymbolName(program, emitted, spec.getCodeScope());
        assertTrue(asm.contains("iny") && asm.contains("(" + symbol + "),y"), asm);
        assertTrue(proof.symbols().containsKey(slot));
        var type = pointer.getType();
        pointer.setType(type.getQualified(true, false));
        assertFalse(FragmentBindingAddresses.resolve(spec).symbols().containsKey(slot));
        pointer.setType(type);
        pointer.setAllocation(new Registers.RegisterZpMem(proof.bases().get(slot), 2, true));
        assertFalse(FragmentBindingAddresses.resolve(spec).symbols().containsKey(slot));
    }

    @Test
    void directRightShiftRequiresAnAllocationEvenForOneBinding(@TempDir Path temp) throws IOException {
        var program = FragmentCompilation.compile(temp,
                "void main(){word i=*(word*)0xd010; *(word*)0x400=i>>7;}");
        var spec = program.getGraph().getAllStatements().stream().filter(StatementAssignment.class::isInstance)
                .map(StatementAssignment.class::cast).map(a -> AsmFragmentInstanceSpecBuilder.assignment(a, program))
                .filter(s -> s.getSignature().contains("_ror_")).findFirst().orElseThrow();
        var proof = FragmentBindingAddresses.resolve(spec);
        var source = WideOperand.binding("z1", 2, false);
        assertTrue(proof.canReorderReads(source), proof::toString);
        assertFalse(new FragmentAddresses(proof.bases()).canReorderReads(source));
        assertFalse(proof.canReorderReads(WideOperand.binding("z1", 4, false)));
    }

    @Test
    void everyReadMustFitAndThePointerSlotMustBeOrdinary() {
        var safe = facts("yval", 254);
        for (var unknown : List.of(FragmentAddresses.UNKNOWN, facts("yval", 255), facts("xval", 254),
                new FragmentAddresses(safe.bases(), Map.of(), safe.ranges()),
                new FragmentAddresses(Map.of("z2", 255), safe.symbols(), safe.ranges())))
            assertFalse(body(WORD, unknown).contains(LIVE));
        String word = body(WORD, safe);
        assertTrue(word.contains(LIVE), word);
        assertEquals(11, FragmentAStarSolver.lastSolution().bytes(), word);
        assertFalse(body(DWORD, facts("yval", 253)).contains(LIVE));
        assertTrue(body(DWORD, facts("yval", 252)).contains(LIVE));
        assertFalse(body("pwuz2_derefidx_vbuyy=vwum1", safe).contains(LIVE));
        assertFalse(body("vwum1=pwuz2_derefidx_vbuyy_plus_pwuz3_derefidx_vbuyy", safe).contains(LIVE));
        var assignment = (AsmFragmentSignature.Assignment) AsmFragmentSignature.parse(WORD);
        var protectedX = AsmFragmentTableGenerator.generateAssignment(assignment, TargetCpu.MOS6502,
                safe, Set.of(ResourceNode.X));
        assertNotNull(protectedX);
        assertTrue(protectedX.getBody().contains(LIVE));
        assertFalse(protectedX.getClobber().isClobberX());
        assertNull(AsmFragmentTableGenerator.generateAssignment(assignment, TargetCpu.MOS6502,
                safe, Set.of(ResourceNode.Y)));
    }

    @Test
    void liveAndStagedReadsAcrossPageAndAliasBoundaries(@TempDir Path temp) throws IOException {
        for (int max : List.of(252, 253, 254, 255)) {
            var pairs = new LinkedHashMap<String, CorpusMismatch.Bodies>();
            for (String name : List.of(WORD, DWORD, HIGH, "vwuz2=pwuz2_derefidx_vbuyy",
                    "vwum1=vwum4_minus_pwuz2_derefidx_vbuyy", "vwum1=pwuz2_derefidx_vbuyy_ror_1",
                    "pwuz2_derefidx_vbuyy=vwum1")) {
                // Feed identical input via a byte in memory and via Y. The oracle
                // reads that byte directly, so no change to the register fixtures is needed.
                String memory = name.replace("vbuyy", "vbuz3");
                String y = body(name, facts("yval", max));
                boolean live = max <= (name.contains("pduz2") ? 252 : 254) && !name.startsWith("p");
                assertEquals(live, y.contains(LIVE), y);
                String indexed = body(memory, facts("z3", max));
                assertEquals(live, indexed.contains(LIVE), indexed);
                // Replay asserts its generated side. Put both variants there with
                // distinct bindings, comparing each to the staged baseline.
                String inputY = name.replace("vbuyy", "vbuz5");
                pairs.put(inputY, new CorpusMismatch.Bodies("ldy {z5}\n" + y, body(inputY, FragmentAddresses.UNKNOWN)));
                pairs.put(memory, new CorpusMismatch.Bodies(indexed, body(memory, FragmentAddresses.UNKNOWN)));
            }
            Mos6502CorpusVerifier.replay(pairs, temp.resolve("max-" + max), in -> {
                int index = switch (in.sample % 3) { case 0 -> 0; case 1 -> 1; default -> max; };
                int target = switch ((in.sample / 3) % 4) {
                    case 0 -> 0x70ff;
                    case 1 -> address("m1") - 2;
                    case 2 -> address("m1");
                    default -> address("z2");
                };
                int pointer = target - index;
                in.before[address("z2")] = (byte) pointer;
                in.before[address("z2") + 1] = (byte) (pointer >>> 8);
                in.before[address("z3")] = (byte) index;
                in.before[address("z5")] = (byte) index;
            });
        }
    }
}
