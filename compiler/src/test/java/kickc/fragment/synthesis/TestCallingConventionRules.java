package kickc.fragment.synthesis;

import kickc.fragment.signature.AsmFragmentSignature;
import kickc.fragment.signature.AsmFragmentSignatureExpr;
import kickc.fragment.microop.ScratchSlot;
import kickc.model.TargetCpu;
import kickc.runtime.InProcess6502Runtime;
import kickc.runtime.PrgLoader;
import kickass.KickAssembler65CE02;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import static kickc.model.TargetCpu.MOS6502;
import static org.junit.jupiter.api.Assertions.*;

class TestCallingConventionRules {

    @Test
    void bankedCallsRoundTripThroughTheSignatureGrammar() {
        for (String abi : java.util.List.of("phi", "stack", "var")) {
            for (String distance : java.util.List.of("near", "close", "far")) {
                var call = new AsmFragmentSignature.CallBanked(abi, distance, distance.equals("near") ? null : "cx16_ram");
                var parsed = AsmFragmentSignature.parse(call.getName());
                assertEquals(call.getName(), parsed.getName());
                assertEquals(AsmFragmentSignature.CallBanked.class, parsed.getClass());
            }
        }
    }

    @Test
    void hardwareIsrRestoresInterruptFrameEvenAfterClobberPruning() throws IOException {
        for (TargetCpu cpu : List.of(MOS6502, TargetCpu.WDC65C02, TargetCpu.CSG65CE02)) {
            String entry = body(cpu, "isr_hardware_all_entry");
            String exit = body(cpu, "isr_hardware_all_exit");
            String registers = cpu.getCpu65xx().hasRegisterZ() ? "axyz" : "axy";
            for (String used : List.of("", "x", registers)) {
                StringBuilder code = new StringBuilder(prune(entry, used));
                for (char reg : used.toCharArray()) code.append("\nld").append(reg).append(" #$77");
                code.append("\n").append(prune(exit, used)).append("\nbrk\nbrk");
                var machine = new ExtendedFragmentCpu(cpu, assemble(cpu, "isr-" + used, code.toString()));
                machine.reset(0);
                // IRQ hardware has pushed the return address and status before the entry fragment.
                machine.setStackPointer(0xfc);
                machine.write(0x1fd, 1, 0x61);
                machine.write(0x1fe, 2, ExtendedFragmentCpu.START + machine.size());
                assertFalse(machine.execute());
                assertEquals(0xff, machine.getStackPointer());
                assertEquals(0x61, machine.getStatus());
                assertEquals(0x35, machine.getAccumulator());
                assertEquals(0x9a, machine.getX());
                assertEquals(0x67, machine.getY());
                assertEquals(0xe2, machine.getZ());
            }
        }
        assertEquals("", body(MOS6502, "isr_hardware_none_entry"));
        assertEquals("rti", body(MOS6502, "isr_hardware_none_exit"));
    }

    /** Apply the same register masks used when Pass4InterruptClobberFix prunes an ISR. */
    private static String prune(String code, String used) {
        return code.lines().filter(line -> {
            int index = line.indexOf(" @clob_");
            if (index < 0) return true;
            String mask = line.substring(index + " @clob_".length());
            return mask.equals("none") ? !used.isEmpty() : used.contains(mask);
        }).map(line -> line.split(" @")[0]).collect(Collectors.joining("\n"));
    }

    @Test
    void romExitsSelectThePlatformHandlerAndUseAbsoluteJumps() {
        for (String row : List.of("c64 $ea81 $ea31", "vic20 $eb18 $eabf", "plus4 $fcc3 $ce0e", "cx16 $e049 (isr_vsync)")) {
            String[] fields = row.split(" ");
            for (int i = 1; i <= 2; i++) {
                String prefix = "isr_rom_" + (i == 1 ? "min_" : "sys_") + fields[0];
                assertEquals("", body(MOS6502, prefix + "_entry"));
                assertEquals("jmp " + fields[i], body(TargetCpu.WDC65C02, prefix + "_exit"));
            }
        }
    }

    @Test
    void indirectJumpAndStagingShareOneRelocatablePointer() {
        for (String name : List.of("call__deref_pprm1", "call__deref_(qprm1_derefidx_vbuaa)")) {
            var template = AsmFragmentTableGenerator.generate(AsmFragmentSignature.parse(name), MOS6502);
            assertNotNull(template, name);
            var widths = template.getScratchLayout().slots().stream().map(ScratchSlot::byteSize).toList();
            assertEquals(name.contains("qpr") ? List.of(2, 1) : List.of(2), widths);
            assertTrue(template.getBody().contains("sta {s1}+1"));
            assertTrue(template.getBody().contains("jmp ({s1})"));
            assertTrue(template.render(0x67).contains(name.contains("qpr") ? "jmp ($65)" : "jmp ($66)"));
            assertTrue(template.render(0x37).contains(name.contains("qpr") ? "jmp ($35)" : "jmp ($36)"));
        }
    }

    @Test
    void directAndIndirectCallsReturnOnceAcrossPageBoundaries() throws IOException {
        var signatures = new java.util.ArrayList<>(List.of("call_vprc1", "call__deref_pprc1",
                "call__deref_pprm1", "call__deref_pprz1"));
        for (String base : List.of("c1", "z1", "m1")) {
            signatures.add("call__deref_(_deref_qpr" + base + ")");
            for (String index : List.of("aa", "xx", "yy", "c2", "z2", "m2"))
                signatures.add("call__deref_(qpr" + base + "_derefidx_vbu" + index + ")");
        }
        for (String signature : signatures) {
            boolean indexed = signature.contains("qpr");
            String code = body(MOS6502, signature).replace("{c1}", indexed ? "$34ef" : "$2000")
                    .replace("{m1}", "$32ff").replace("{z1}", "$20").replace("{la1}", "indirect")
                    .replace("{m2}", "$3400").replace("{z2}", "$22").replace("{c2}", "$10");
            // KickC stashes the annotated trampoline outside the caller's fallthrough path.
            String caller = code.lines().filter(l -> !l.contains("@outside_flow")).collect(Collectors.joining("\n"));
            String trampoline = code.lines().filter(l -> l.contains("@outside_flow"))
                    .map(l -> l.replace("@outside_flow", "")).collect(Collectors.joining("\n"));
            byte[] binary = assemble(MOS6502, signature, caller + "\nbrk\n" + trampoline + "\n*=$2000\ninc $40\nrts");
            for (int index : new int[]{0, 0x10, 0xfe, 0xff}) {
                InProcess6502Runtime cpu = new InProcess6502Runtime();
                cpu.resetTo(PrgLoader.loadToMemory(binary, cpu.getMemory()).startAddress());
                int a = signature.contains("vbuaa") ? index : 0xa6;
                int x = signature.contains("vbuxx") ? index : 0x56;
                int y = signature.contains("vbuyy") ? index : 0x65;
                cpu.setAccumulator(a);
                cpu.setX(x);
                cpu.setY(y);
                Arrays.fill(cpu.getMemory(), 0xfc, 0x100, (byte) 0x57);
                cpu.getMemory()[0x22] = (byte) index;
                cpu.getMemory()[0x3400] = (byte) index;
                // Offset $10 splits the callee address across $34ff and $3500.
                writeWord(cpu, 0x32ff, indexed ? 0x34ef : 0x2000);
                writeWord(cpu, 0x20, indexed ? 0x34ef : 0x2000);
                cpu.getMemory()[0x34ef] = 0x55;
                int offset = signature.contains("_deref_qpr") ? 0 : signature.contains("vbuc2") ? 0x10 : index;
                writeWord(cpu, 0x34ef + offset, 0x2000);
                assertEquals(InProcess6502Runtime.StopReason.BRK, cpu.runUntilStop(64).stopReason(), signature);
                assertEquals(1, cpu.getMemory()[0x40], signature);
                assertEquals(0xff, cpu.getStackPointer(), signature);
                assertEquals(a, cpu.getAccumulator(), signature);
                assertEquals(x, cpu.getX(), signature);
                assertEquals(y, cpu.getY(), signature);
                for (int i = 0xfc; i < 0x100; i++) assertEquals(0x57, cpu.getMemory()[i], signature);
            }
        }
    }

    @Test
    void bankSwitchRestoresThePreviousBankAndPhiResult() throws IOException {
        for (String convention : List.of("phi", "stack", "var"))
            assertEquals("jsr {la1}", body(MOS6502, new AsmFragmentSignature.CallBanked(convention, "near", null)));
        for (String area : List.of("cx16_ram", "cx16_rom")) {
            int bank = area.equals("cx16_ram") ? 0 : 1;
            for (String convention : List.of("phi", "stack")) {
                var call = new AsmFragmentSignature.CallBanked(convention, "close", area);
                String caller = body(MOS6502, call).replace("{la1}", "callee").replace("{c1}", "17");
                String callee = "\nbrk\ncallee:\nsta $40\nlda " + bank + "\nsta $41\nlda #$a6\nrts";
                byte[] binary = assemble(MOS6502, call.getName(), caller + callee);
                InProcess6502Runtime cpu = new InProcess6502Runtime();
                cpu.resetTo(PrgLoader.loadToMemory(binary, cpu.getMemory()).startAddress());
                cpu.getMemory()[bank] = 42;
                cpu.getMemory()[0xff] = 0x57;
                cpu.setAccumulator(0x35);
                assertEquals(InProcess6502Runtime.StopReason.BRK, cpu.runUntilStop(40).stopReason());
                assertEquals(17, cpu.getMemory()[0x41]);
                assertEquals(42, cpu.getMemory()[bank]);
                assertEquals(0x57, cpu.getMemory()[0xff]);
                assertEquals(0xff, cpu.getStackPointer());
                if (convention.equals("phi")) {
                    assertEquals(0x35, cpu.getMemory()[0x40]);
                    assertEquals(0xa6, cpu.getAccumulator());
                }
            }
            var far = new AsmFragmentSignature.CallBanked("phi", "far", area);
            String body = body(MOS6502, far).replace("{la1}", "$a123").replace("{c1}", "$42");
            byte[] binary = assemble(MOS6502, far.getName(), body);
            assertArrayEquals(new byte[]{0x20, 0x6e, (byte) 0xff, 0x23, (byte) 0xa1, 0x42},
                    Arrays.copyOfRange(binary, 2, binary.length));
        }
    }

    @Test
    void petEditorIrqRestoresTheRegistersSavedByRom() throws IOException {
        String program = body(MOS6502, "isr_rom_min_pet_entry") + "\n" + body(MOS6502, "isr_rom_min_pet_exit");
        var machine = new ExtendedFragmentCpu(MOS6502, assemble(MOS6502, "pet-editor", program + "\nbrk\nbrk"));
        machine.reset(0);
        machine.setStackPointer(0xf9);
        machine.write(0x1fa, 1, 0x78);
        machine.write(0x1fb, 1, 0x56);
        machine.write(0x1fc, 1, 0x34);
        machine.write(0x1fd, 1, 0x61);
        machine.write(0x1fe, 2, ExtendedFragmentCpu.START + machine.size());
        assertFalse(machine.execute());
        assertEquals(0xff, machine.getStackPointer());
        assertEquals(0x61, machine.getStatus());
        assertEquals(0x34, machine.getAccumulator());
        assertEquals(0x56, machine.getX());
        assertEquals(0x78, machine.getY());
    }

    @Test
    void unsupportedTargetsDoNotFallBackToAStandardCall() {
        var entry = AsmFragmentSignature.Isr.EntryExit.Entry;
        for (AsmFragmentSignature signature : List.of(
                new AsmFragmentSignature.Isr("rom_sys_unknown", entry),
                new AsmFragmentSignature.CallBanked("unknown", "near", null),
                new AsmFragmentSignature.CallBanked("stack", "far", "cx16_ram"),
                new AsmFragmentSignature.CallBanked("phi", "close", "other"),
                new AsmFragmentSignature.Call(new AsmFragmentSignatureExpr.Variable("vbuc1", null))))
            assertNull(AsmFragmentTableGenerator.generate(signature, MOS6502), signature.getName());
    }

    private static void writeWord(InProcess6502Runtime cpu, int address, int word) {
        cpu.getMemory()[address] = (byte) word;
        cpu.getMemory()[address + 1] = (byte) (word >>> 8);
    }

    private static String body(TargetCpu cpu, String text) {
        return body(cpu, AsmFragmentSignature.parse(text));
    }

    private static String body(TargetCpu cpu, AsmFragmentSignature signature) {
        var template = AsmFragmentTableGenerator.generate(signature, cpu);
        assertNotNull(template, signature.getName());
        return template.render(0x67);
    }

    private static byte[] assemble(TargetCpu cpu, String name, String code) throws IOException {
        Path dir = Files.createDirectories(Path.of("target/conventions-coverage", cpu.getName())).toAbsolutePath();
        String source = ".cpu " + cpu.getAsmName() + "\n*=$1000\n" + code + "\n";
        Path asm = Files.writeString(dir.resolve(name + ".asm"), source);
        Path prg = dir.resolve(name + ".prg");
        assertEquals(0, KickAssembler65CE02.main2(new String[]{asm.toString(), "-o", prg.toString()}), source);
        return Files.readAllBytes(prg);
    }
}
