package kickc.fragment.synthesis;

import kickc.asm.AsmInstruction;
import kickc.fragment.AsmFragmentInstanceSpecBuilder;
import kickc.fragment.synthesis.graph.ConsumerRequirement;
import kickc.model.Program;
import kickc.model.statements.StatementAssignment;
import kickc.model.values.VariableRef;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static kickc.fragment.microop.RegisterId.A;
import static kickc.fragment.microop.RegisterId.X;
import static kickc.fragment.microop.RegisterId.Y;
import static org.junit.jupiter.api.Assertions.*;

class TestConsumerRequirements {
    @TempDir Path temp;

    @Test
    void fieldsPreferTheActualDestination() throws IOException {
        Program program = compile("""
                volatile unsigned long __address(0x6000) input;
                void main() {
                    __ma __mem unsigned long field = input;
                    __ma __mem unsigned int copy = WORD1(field);
                    *(unsigned int*)0x400 = copy;
                    __ma __mem unsigned int reg = WORD0(input);
                    register(X) unsigned char hi = BYTE1(reg);
                    ((unsigned char*)0x500)[hi] = 0x52;
                }
                """);

        assertEquals(new ConsumerRequirement(2, A), requirement(program, "field"));
        assertEquals(new ConsumerRequirement(0, A), requirement(program, "copy"));
        assertEquals(new ConsumerRequirement(1, X), requirement(program, "reg"));
    }

    @Test
    void arithmeticStartsWithTheLowByteOfTheLeftOperand() throws IOException {
        Program program = compile("""
                volatile unsigned int __address(0x6000) input;
                void main() {
                    __ma __mem unsigned int left = input;
                    *(unsigned int*)0x404 = left - 0x123;
                    __ma __mem unsigned int shifted = input;
                    *(unsigned int*)0x406 = shifted << 2;
                    __ma __mem unsigned int right = input;
                    *(unsigned int*)0x408 = 0x3456 - right;
                }
                """);

        assertEquals(new ConsumerRequirement(0, A), requirement(program, "left"));
        assertEquals(new ConsumerRequirement(0, A), requirement(program, "shifted"));
        assertNull(requirement(program, "right"));
    }

    @Test
    void indirectReadsAndWritesUseYAcrossAPageBoundary() throws IOException {
        Path source = Files.writeString(temp.resolve("consumer-index.c"), """
                volatile unsigned char __address(0x6000) input = 0x21;
                volatile unsigned int __address(0x6002) dest = 0x5f0;
                void main() {
                    unsigned char* ptr = (unsigned char*)dest;
                    __ma __mem unsigned char idx = input;
                    ptr[idx] = 0xa5;
                    __ma __mem unsigned char next = input;
                    *(unsigned char*)0x400 = ptr[next];
                    __ma __mem unsigned char absolute = input;
                    ((unsigned char*)0x500)[absolute] = 0x9a;
                }
                """);
        Program program = FragmentCompilation.compile(temp, source, "rt", false);
        assertEquals(new ConsumerRequirement(0, Y), requirement(program, "idx"));
        assertEquals(new ConsumerRequirement(0, Y), requirement(program, "next"));
        assertEquals(new ConsumerRequirement(0, X), requirement(program, "absolute"));

        byte[] ram = FragmentCompilation.run(temp, source, null);
        assertEquals(0xa5, ram[0x611] & 255);
        assertEquals(0xa5, ram[0x400] & 255);
        assertEquals(0x9a, ram[0x521] & 255);
    }

    @Test
    void privateIndexRemainsAvailableAcrossScreenStores() throws IOException {
        // Force the loop-carried index into compiler-managed zero page. Without the
        // clobber, it can live entirely in X and there is no private load to test.
        var program = compile("""
                void main() {
                    byte* const SCREEN = (byte*)0x400;
                    byte* const NEXT_ROW = (byte*)0x428;
                    for (byte idx : 0..3) {
                        asm(clobbers "AXY") { nop }
                        SCREEN[idx] = 0x31;
                        NEXT_ROW[idx] = 0x32;
                    }
                }
                """);
        var instructions = program.getAsm().getChunks().stream().flatMap(c -> c.getLines().stream())
                .filter(AsmInstruction.class::isInstance)
                .map(AsmInstruction.class::cast).toList();
        var loads = instructions.stream()
                .filter(i -> "ldx".equals(i.getCpuOpcode().getMnemonic()) && "idx".equals(i.getOperand1())).toList();
        assertEquals(1, loads.size(), instructions::toString);
        assertTrue(loads.get(0).isPrivateByte());
        loads.get(0).setOperand1("shared");
        assertFalse(loads.get(0).isPrivateByte());
    }

    @Test
    void indirectStoreCanOverwriteItsOwnIndex() throws IOException {
        for (boolean alias : new boolean[] {true, false}) {
            Path source = Files.writeString(temp.resolve("index-alias-" + alias + ".c"), """
                    __ma __mem unsigned char idx;
                    unsigned char* volatile pointer = %s;
                    volatile unsigned char __address(0x6002) input = 0;
                    void main() {
                        unsigned char* ptr = pointer;
                        idx = input;
                        ptr[idx] = 0xa5;
                        *(unsigned char*)0x400 = idx;
                    }
                    """.formatted(alias ? "&idx" : "(unsigned char*)0x500"));
            byte[] ram = FragmentCompilation.run(temp, source, null);
            assertEquals(alias ? 0xa5 : 0, ram[0x400] & 255);
            if (!alias) assertEquals(0xa5, ram[0x500] & 255);
        }
    }

    @Test
    void savedLowByteSurvivesOnlyUntilAPossiblyAliasedWrite() throws IOException {
        Path source = Files.writeString(temp.resolve("consumer-word-alias.c"), """
                volatile unsigned long __address(0x6002) input = 0x1234;
                void main() {
                    __ma unsigned char* ptr = (unsigned char*) *(unsigned int*)0x6000;
                    __ma __mem unsigned int value = WORD0(input);
                    *(unsigned int*)0x400 = value - 1;
                    *ptr = 0xa5;
                    *(unsigned char*)0x402 = BYTE0(value);
                }
                """);
        byte[] ram = FragmentCompilation.runWithSymbols(temp, source, (memory, symbols) -> {
            var match = java.util.regex.Pattern.compile("[.]label value=[$]([0-9a-fA-F]+)").matcher(symbols);
            assertTrue(match.find(), symbols);
            int address = Integer.parseInt(match.group(1), 16);
            memory[0x6000] = (byte) address;
            memory[0x6001] = (byte) (address >> 8);
        });
        assertEquals(0x33, ram[0x400] & 255);
        assertEquals(0x12, ram[0x401] & 255);
        assertEquals(0xa5, ram[0x402] & 255);
    }

    @Test
    void noReuseForVolatileOrFixedOutputsOrAcrossBlocks() throws IOException {
        Program program = compile("""
                volatile unsigned char __address(0x6000) input;
                __ma __mem unsigned char idx;
                __ma __mem volatile unsigned char observable;
                __ma __address(0x6200) unsigned char placed;
                void main() {
                    observable = input;
                    *(unsigned char*)0x401 = observable;
                    placed = input;
                    *(unsigned char*)0x402 = placed;
                    idx = input;
                    if(input) *(unsigned char*)0x403 = idx;
                    *(unsigned char*)0x404 = idx;
                }
                """);

        assertNull(requirement(program, "observable"));
        assertNull(requirement(program, "placed"));
        var definition = producer(program, "idx");
        var use = program.getGraph().getAllStatements().stream()
                .filter(s -> s instanceof StatementAssignment a && definition.getlValue().equals(a.getrValue2()))
                .findFirst().orElseThrow();
        var statements = program.getStatementInfos();
        assertNotEquals(statements.getBlockRef(definition), statements.getBlockRef(use));
        assertNull(requirement(program, "idx"));
    }

    private Program compile(String source) throws IOException {
        return FragmentCompilation.compile(temp, Files.writeString(temp.resolve("consumers.c"), source), "rt", false);
    }

    private static StatementAssignment producer(Program program, String name) {
        return program.getGraph().getAllStatements().stream()
                .filter(StatementAssignment.class::isInstance).map(StatementAssignment.class::cast)
                // Ignore implicit zero initialization of globals.
                .filter(a -> a.getrValue2() instanceof VariableRef)
                .filter(a -> a.getlValue() instanceof VariableRef ref && ref.getLocalNameUnversioned().equals(name))
                .findFirst().orElseThrow(() -> new AssertionError("No assignment to " + name));
    }

    private static ConsumerRequirement requirement(Program program, String name) {
        var assignment = producer(program, name);
        var spec = AsmFragmentInstanceSpecBuilder.assignment(assignment, program);
        return FragmentRegisterPressure.consumer(spec, assignment.getIndex());
    }
}
