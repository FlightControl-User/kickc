package dk.camelot64.kickc.fragment.synthesis;

import dk.camelot64.kickc.asm.AsmInstruction;
import dk.camelot64.kickc.asm.AsmProgram;
import dk.camelot64.kickc.fragment.AsmFragmentInstanceSpec;
import dk.camelot64.kickc.fragment.AsmFragmentInstanceSpecBuilder;
import dk.camelot64.kickc.model.Registers;
import dk.camelot64.kickc.model.TargetCpu;
import dk.camelot64.kickc.model.operators.Operators;
import dk.camelot64.kickc.model.statements.StatementAssignment;
import dk.camelot64.kickc.model.symbols.Variable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class TestFragmentRegisterPressure {
    private static final String ADD = "vwum1=vwum1_plus_pwuc1_derefidx_";
    @TempDir Path temp;

    @Test
    void cachedWordAddPreservesYWithoutASpill() throws IOException {
        exercise("Y");
    }

    @Test
    void cachedWordAddPreservesXWithoutASpill() throws IOException {
        exercise("X");
    }

    private void exercise(String register) throws IOException {
        // The absolute source and relocatable sum may coincide as whole words.
        var program = FragmentCompilation.compile(temp, """
                volatile unsigned int __address(0xd010) input;
                volatile unsigned char __address(0xd012) idx;
                void main() {
                    __ma __mem unsigned int sum = input;
                    register(%s) unsigned char save = idx;
                    sum += ((unsigned int*)0x6000)[idx & 31];
                    *(unsigned char*)0x402 = save;
                    sum += ((unsigned int*)0x6000)[idx & 31];
                    *(unsigned int*)0x400 = sum;
                }
                """.formatted(register));
        var generator = new AsmFragmentTemplateSynthesizer(TargetCpu.MOS6502, temp);
        var assignments = program.getGraph().getAllStatements().stream()
                .filter(StatementAssignment.class::isInstance).map(StatementAssignment.class::cast).toList();
        var additions = assignments.stream().filter(s -> s.getOperator() == Operators.PLUS).toList();
        assertEquals(2, additions.size());
        var first = additions.get(0);
        var second = additions.get(1);
        var firstSpec = AsmFragmentInstanceSpecBuilder.assignment(first, program);
        var secondSpec = AsmFragmentInstanceSpecBuilder.assignment(second, program);
        String index = register.equals("X") ? "vbuyy" : "vbuxx";
        assertEquals(ADD + index, firstSpec.getSignature());
        assertEquals(ADD + "vbuxx", secondSpec.getSignature());

        // Initial selection and a lookup without statement context use the normal schedule.
        program.clearLiveRangeVariablesEffective();
        checkNoTemporary(generator, firstSpec, first.getIndex());
        assertFalse(program.hasLiveRangeVariablesEffective());
        var live = program.getLiveRangeVariablesEffective();
        var save = live.getAliveEffective(first).stream()
                .filter(ref -> Registers.getRegister(register).equals(program.getScope().getVariable(ref).getAllocation()))
                .findFirst().orElseThrow();
        assertFalse(live.getAliveEffective(second).contains(save));

        // With save in Y both statements have precisely the same signature and binding facts.
        checkNoTemporary(generator, firstSpec, first.getIndex());
        // The next statement consumes the low byte. Y is now free to hold it for that store.
        var consumed = render(generator, secondSpec, second.getIndex());
        assertTrue(consumed.getClobber().isRegisterY(), consumed::toString);
        checkNoTemporary(generator, secondSpec, null);
        checkNoTemporary(generator, firstSpec, null);

        // A definition writes the new value of save, so its register may be clobbered.
        var definition = assignments.stream().filter(a -> a.getlValue().equals(save)).findFirst().orElseThrow();
        var assigned = AsmFragmentInstanceSpecBuilder.assignment(definition, program);
        var template = generator.generateTemplate(assigned.getSignature(), assigned.getTypedSignature());
        assertTrue(register.equals("X") ? template.getClobber().isClobberX() : template.getClobber().isClobberY());
        assertTrue(live.getAliveEffective(definition).contains(save));
        assertTrue(FragmentRegisterPressure.conflicts(assigned, definition.getIndex(), template).isEmpty());

        // Replay the allocator's earlier trial with the byte index in zero page.
        var indexVariable = (Variable) firstSpec.getBindings().get(index);
        indexVariable.setAllocation(new Registers.RegisterZpMem(0x20, 1));
        var zp = AsmFragmentInstanceSpecBuilder.assignment(first, program);
        assertEquals(ADD + "vbuz2", zp.getSignature());
        var asm = render(generator, zp, first.getIndex());
        assertEquals(register.equals("Y"), asm.getClobber().isRegisterX(), asm::toString);
        assertEquals(register.equals("X"), asm.getClobber().isRegisterY(), asm::toString);
    }

    private static AsmProgram render(AsmFragmentTemplateSynthesizer generator, AsmFragmentInstanceSpec spec,
                                     Integer index) {
        var asm = new AsmProgram(TargetCpu.MOS6502);
        asm.startChunk(spec.getCodeScope(), index, spec.getSignature());
        generator.getFragmentInstance(spec, null, index).generate(asm);
        return asm;
    }

    private static void checkNoTemporary(AsmFragmentTemplateSynthesizer generator, AsmFragmentInstanceSpec spec,
                                         Integer index) {
        var asm = render(generator, spec, index);
        assertFalse(asm.getClobber().isRegisterX(), asm::toString);
        assertFalse(asm.getClobber().isRegisterY(), asm::toString);
        var ops = asm.getChunks().get(0).getLines().stream().filter(AsmInstruction.class::isInstance)
                .map(AsmInstruction.class::cast).map(i -> i.getCpuOpcode().getMnemonic()).toList();
        assertFalse(ops.contains("pha") || ops.contains("pla"), asm::toString);
    }
}
