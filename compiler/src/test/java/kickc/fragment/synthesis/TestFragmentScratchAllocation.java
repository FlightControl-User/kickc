package kickc.fragment.synthesis;

import kickc.Linker;
import kickc.asm.AsmProgram;
import kickc.fragment.AsmFragmentInstanceSpec;
import kickc.fragment.microop.ScratchLayout;
import kickc.fragment.signature.AsmFragmentBindings;
import kickc.fragment.signature.AsmFragmentSignature;
import kickc.linker.LinkObjectFile;
import kickc.model.CompileError;
import kickc.model.Program;
import kickc.model.values.ScopeRef;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.IntStream;

import static kickc.model.TargetCpu.MOS6502;
import static org.junit.jupiter.api.Assertions.*;

class TestFragmentScratchAllocation {
    @TempDir Path dir;

    private static Program withFreeBytes(int... addresses) {
        Program program = new Program();
        program.addReservedZps(IntStream.range(0, 256)
                .filter(i -> IntStream.of(addresses).noneMatch(a -> a == i)).boxed().toList());
        var asm = new AsmProgram(MOS6502);
        asm.startChunk(ScopeRef.ROOT, null, "variables-zero-page");
        asm.startChunk(ScopeRef.ROOT, null, "statement");
        program.setAsm(asm);
        return program;
    }

    private static AsmFragmentInstanceSpec spec(Program program) {
        return new AsmFragmentInstanceSpec(program, AsmFragmentSignature.parse("vbuxx=vbuyy"),
                new AsmFragmentBindings(program), ScopeRef.ROOT);
    }

    @Test
    void fragmentedFreeSpaceSupportsSeparateSlotsAndRelocatablePointers() {
        var program = withFreeBytes(0x10, 0x11, 0x80);
        var asm = program.getAsm();
        var scratch = asm.getScratch();
        var first = scratch.bind(spec(program), asm.getCurrentChunk(), ScratchLayout.symbolic(1, 2));
        var second = scratch.bind(spec(program), asm.getCurrentChunk(), ScratchLayout.symbolic(2));
        assertEquals(first.get("s2"), second.get("s1"));
        assertNotEquals(first.get("s1"), first.get("s2"));
        assertTrue(scratch.tryResolve(program));
        assertEquals(List.of(0x10, 0x80), scratch.regions().stream().map(FragmentScratchAllocation.Region::address).toList());
        var fields = new LinkObjectFile(program, dir.resolve("scratch.o")).jsonScopeFieldBindings(ScopeRef.ROOT).build();
        assertEquals(2, fields.size());
        var pointer = fields.getJsonObject(0);
        assertEquals(first.get("s2"), pointer.getString("name"));
        assertEquals(2, pointer.getInt("size"));
        assertEquals("ZP", pointer.getString("register"));
        assertFalse(pointer.containsKey("zp_fixed"));
    }

    @Test
    void largeSlotsLeaveRoomForTwoIndependentPointerPairs() {
        var program = withFreeBytes(4, 5, 6, 7, 9, 10, 11);
        var asm = program.getAsm();
        asm.getScratch().bind(spec(program), asm.getCurrentChunk(), ScratchLayout.symbolic(2, 3, 2));
        assertTrue(asm.getScratch().tryResolve(program));
        assertEquals(List.of(9, 4, 6), asm.getScratch().regions().stream()
                .map(FragmentScratchAllocation.Region::address).toList());
    }

    @Test
    void noPointerFitIsAnErrorEvenWhenTheOldScratchRangeIsReserved() {
        var program = withFreeBytes(0x10, 0x12);
        var asm = program.getAsm();
        asm.getScratch().bind(spec(program), asm.getCurrentChunk(), ScratchLayout.symbolic(2));
        assertFalse(asm.getScratch().tryResolve(program));
        var error = assertThrows(CompileError.class, () ->
                new kickc.passes.Pass4RegistersFinalize(program).makeRoomForScratch(new java.util.BitSet()));
        assertTrue(error.getMessage().contains("2 consecutive bytes"));
    }

    @Test
    void formerlyReservedBytesAreOrdinaryAllocatableStorage() throws IOException {
        var program = FragmentCompilation.compile(dir, """
                #pragma target(c64)
                #pragma zp_reserve(0x02..0xfb)
                #include <c64dtv.h>
                void main() {
                    dtvSetCpuBankSegment1(2);
                }
                """);
        var assembly = program.getAsm().toString();
        assertTrue(assembly.contains("cpuBank"), assembly);
        assertFalse(assembly.contains("lda $ff"), assembly);
        assertFalse(program.getReservedZps().contains(0xfc));
        assertFalse(program.getReservedZps().contains(0xff));
    }

    @Test
    void foregroundAndIrqUseSeparatePairsThroughObjectLinking() throws IOException {
        var source = Files.writeString(dir.resolve("scratch-irq.c"), """
                #pragma target(c64)
                #include <c64.h>
                #pragma zp_reserve(0x02..0x3f)
                __mem char * volatile ptr = (char*)0x4000;
                void main() {
                    *KERNEL_IRQ = &irq;
                    (*ptr)++;
                }
                __interrupt(rom_sys_c64) void irq() {
                    (*ptr)--;
                }
                """);
        var program = FragmentCompilation.compile(dir, source, "c64", false);
        var regions = program.getAsm().getScratch().regions();
        assertEquals(2, regions.size(), program.getAsm()::toString);
        assertTrue(regions.stream().allMatch(r -> r.size() == 2 && r.address() >= 0x40));
        Path object = dir.resolve("scratch-irq.o");
        new LinkObjectFile(program, object).generateObjectFile(program.getAsm());
        var linker = new Linker(program);
        program.addLibraryPath(dir.toString());
        linker.link(List.of(object), program.getLibraryPaths());
        var linked = linker.getLinkedZpAddresses();
        assertTrue(linked.size() >= 4, linked::toString);
        assertTrue(linked.stream().allMatch(z -> z >= 0x40), linked::toString);
    }

    @Test
    void compiledPointerAccessPreservesReservedBytes() throws IOException {
        var file = Files.writeString(dir.resolve("scratch-pointer.c"), """
                #pragma zp_reserve(0x02..0x3f, 0xfc..0xff)
                __mem unsigned char* volatile ptr;
                void main() {
                    asm {
                        lda #0
                        sta ptr
                        lda #$40
                        sta ptr+1
                    }
                    *ptr = 0xa5;
                }
                """);
        var program = FragmentCompilation.compile(dir, file, "rt", false);
        var regions = program.getAsm().getScratch().regions();
        assertFalse(regions.isEmpty(), program.getAsm()::toString);
        assertTrue(regions.stream().allMatch(r -> r.address() >= 0x40 && r.address() + r.size() <= 0xfc));
        var ram = FragmentCompilation.run(dir, file, bytes -> {
            for (int i = 0xfc; i < 256; i++) bytes[i] = (byte) i;
        });
        assertEquals(0xa5, ram[0x4000] & 255);
        for (int i = 0xfc; i < 256; i++) assertEquals(i, ram[i] & 255);
    }
}
