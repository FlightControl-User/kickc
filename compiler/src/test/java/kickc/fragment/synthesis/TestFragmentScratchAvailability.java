package kickc.fragment.synthesis;

import kickc.asm.AsmInstruction;
import kickc.asm.AsmProgram;
import kickc.fragment.AsmFragmentInstance;
import kickc.fragment.AsmFragmentInstanceSpecBuilder;
import kickc.model.CompileError;
import kickc.model.ControlFlowBlock;
import kickc.model.ControlFlowGraph;
import kickc.model.LiveRangeVariables;
import kickc.model.Program;
import kickc.model.Registers.RegisterMainMem;
import kickc.model.Registers.RegisterZpMem;
import kickc.model.TargetCpu;
import kickc.model.statements.StatementAssignment;
import kickc.model.statements.StatementCall;
import kickc.model.statements.StatementPhiBlock;
import kickc.model.symbols.Bank;
import kickc.model.symbols.Procedure;
import kickc.model.symbols.Variable;
import kickc.model.types.SymbolType;
import kickc.model.types.SymbolTypeProcedure;
import kickc.model.values.ConstantInteger;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class TestFragmentScratchAvailability {
    private final Program program = new Program();
    private final ControlFlowBlock main = procedure("main");
    private final FragmentScratchAvailability scratch = new FragmentScratchAvailability();

    private ControlFlowBlock procedure(String name) {
        var procedure = program.getScope().add(new Procedure(name,
                new SymbolTypeProcedure(SymbolType.VOID, List.of()), program.getScope(),
                "Code", "Data", Procedure.CallingConvention.PHI_CALL, Bank.COMMON));
        procedure.setParameters(List.of());
        var block = new ControlFlowBlock(procedure.getRef().getLabelRef(), procedure.getRef());
        program.createProcedureCompilation(procedure.getRef()).setGraph(new ControlFlowGraph(List.of(block)));
        return block;
    }

    private Variable word(String name, int address) {
        var owner = program.getProcedure(main);
        var v = owner.add(new Variable(name, Variable.Kind.INTERMEDIATE, SymbolType.WORD, owner,
                Variable.MemoryArea.ZEROPAGE_MEMORY, "Data", null));
        v.setAllocation(new RegisterZpMem(address, 2));
        return v;
    }

    private void liveAtFirst(Variable live) {
        program.setStartProcedure(program.getProcedure(main).getRef());
        program.setEnableLiveRangeCallPath(false);
        var ranges = new LiveRangeVariables(program);
        ranges.addAlive(live.getVariableRef(), 1);
        program.setLiveRangeVariables(ranges);
        program.getLiveRangeVariablesEffective();
    }

    @Test
    void reuseChangesWithLivenessAndProtectsInputsResultsAndAliases() {
        var source = word("source", 4);
        var result = word("result", 6);
        var live = word("live", 8);
        word("alias", 8).setAsmName("live");
        word("differentName", 10);
        word("sameAddress", 10);
        var dead = word("dead", 0xfe);
        word("persistent", 12).setPermanent(true);
        word("escaped", 14).setKind(Variable.Kind.LOAD_STORE);
        word("partial", 16);
        word("overlap", 17);
        var first = new StatementAssignment(result.getVariableRef(), source.getVariableRef(), false, null, List.of());
        var second = new StatementAssignment(source.getVariableRef(), result.getVariableRef(), false, null, List.of());
        first.setIndex(1);
        second.setIndex(2);
        main.addStatement(first);
        main.addStatement(second);
        liveAtFirst(live);
        var spec = AsmFragmentInstanceSpecBuilder.assignment(first, program);
        assertEquals(List.of(dead), scratch.available(spec, 1));
        var after = scratch.available(AsmFragmentInstanceSpecBuilder.assignment(second, program), 2);
        assertEquals(List.of(8, 0xfe), after.stream().map(v -> ((RegisterZpMem) v.getAllocation()).getZp()).toList());
        assertTrue(scratch.available(spec, null).isEmpty());
        program.clearLiveRangeVariablesEffective();
        assertTrue(scratch.available(spec, 1).isEmpty());
        assertFalse(program.hasLiveRangeVariablesEffective());
    }

    @Test
    void oneTemplateBindsTheDeadWordAtEachPlacement() {
        var source = word("source", 4);
        var result = word("result", 6);
        var left = word("left", 8);
        var right = word("right", 10);
        var first = new StatementAssignment(result.getVariableRef(), source.getVariableRef(), false, null, List.of());
        var second = new StatementAssignment(source.getVariableRef(), result.getVariableRef(), false, null, List.of());
        first.setIndex(1);
        second.setIndex(2);
        main.addStatement(first);
        main.addStatement(second);
        liveAtFirst(left);
        program.getLiveRangeVariables().addAlive(right.getVariableRef(), 2);
        program.clearLiveRangeVariablesEffective();
        program.getLiveRangeVariablesEffective();
        var asm = new AsmProgram(TargetCpu.MOS6502);
        var template = FragmentAssembly.template("vwuz1=vwuz2", """
                // @scratch 2
                lda {z2}
                sta {s1}
                lda {z2}+1
                sta {s1}+1
                sta {z1}+1
                lda {s1}
                sta {z1}
                """, TargetCpu.MOS6502);
        for (var assignment : List.of(first, second)) {
            var spec = AsmFragmentInstanceSpecBuilder.assignment(assignment, program);
            asm.startChunk(main.getScope(), assignment.getIndex(), spec.getSignature());
            new AsmFragmentInstance(spec, template).generate(asm);
        }
        var scratchStores = asm.getChunks().stream().map(chunk -> chunk.getLines().stream()
                .filter(AsmInstruction.class::isInstance).map(AsmInstruction.class::cast)
                .filter(instruction -> instruction.getCpuOpcode().getMnemonic().equals("sta"))
                .map(AsmInstruction::getOperand1).limit(2).toList()).toList();
        assertEquals(List.of(List.of("right", "right+1"), List.of("left", "left+1")), scratchStores);
        assertTrue(asm.getScratch().regions().isEmpty());
    }

    @Test
    void allCopiesInAPhiBlockStayProtected() {
        var a = word("a", 4);
        var b = word("b", 6);
        var c = word("c", 8);
        var d = word("d", 10);
        var spare = word("spare", 12);
        var phi = new StatementPhiBlock(List.of());
        phi.addPhiVariable(a.getVariableRef()).setrValue(main.getLabel(), b.getVariableRef());
        phi.addPhiVariable(c.getVariableRef()).setrValue(main.getLabel(), d.getVariableRef());
        phi.setIndex(1);
        main.addStatement(phi);
        liveAtFirst(a);
        var copy = AsmFragmentInstanceSpecBuilder.assignment(a.getVariableRef(), b.getVariableRef(), program, main.getScope());
        assertEquals(List.of(spare), scratch.available(copy, 1));
    }

    @Test
    void unallocatedBytesExcludeEveryReservationAndFullDeclaredWidths() {
        program.addReservedZps(List.of(3, 0xfd));
        program.getProcedure(main).setReservedZps(List.of(4));
        word("local", 5);
        var declared = word("declared", 7);
        declared.setAllocation(null);
        declared.setRegister(new RegisterZpMem(7, -1, true));
        var free = scratch.unused(program);
        assertEquals(2, free.nextSetBit(0));
        assertEquals(9, free.nextSetBit(3));
        assertTrue(free.get(0xfc));
        assertFalse(free.get(0xfd));
        assertTrue(free.get(0xfe));
        assertTrue(free.get(0xff));
        free.clear();
        assertTrue(scratch.unused(program).get(2));
    }

    @Test
    void linkerReservationsIncludeAbsoluteStorageOutsideTheZpBindings() {
        program.addReservedZps(List.of(3));
        program.getProcedure(main).setReservedZps(List.of(4));
        word("relocatable", 5);
        word("fixed", 7).setAllocation(new RegisterZpMem(7, 2, true));
        var absolute = word("absolute", 10);
        absolute.setAllocation(null);
        absolute.setMemoryAddress(new ConstantInteger(10L));
        var memory = word("memory", 12);
        memory.setAllocation(new RegisterMainMem(memory.getVariableRef(), 2, 12L, true));
        assertEquals(Set.of(3, 4, 10, 11, 12, 13), FragmentScratchAvailability.reservations(program));
        assertEquals(14, scratch.unused(program).nextSetBit(10));
    }

    @Test
    void separateInterruptCallTreesAndRejectSharedScratch() {
        var irq = procedure("irq");
        var helper = procedure("helper");
        var shared = procedure("shared");
        program.setStartProcedure(program.getProcedure(main).getRef());
        program.getProcedure(irq).setInterruptType("hardware_all");
        call(irq, helper, 1);
        call(helper, shared, 2);
        call(main, shared, 3);
        assertEquals("", scratch.context(program, "main"));
        assertEquals("irq", scratch.context(program, "irq"));
        assertEquals("irq", scratch.context(program, "helper"));
        var error = assertThrows(CompileError.class, () -> scratch.context(program, "shared"));
        assertTrue(error.getMessage().contains("shared"));
    }

    private void call(ControlFlowBlock from, ControlFlowBlock to, int index) {
        var procedure = program.getProcedure(to);
        var call = new StatementCall(null, procedure.getFullName(), List.of(), null, List.of());
        call.setProcedure(procedure.getRef());
        call.setIndex(index);
        from.addStatement(call);
    }
}
