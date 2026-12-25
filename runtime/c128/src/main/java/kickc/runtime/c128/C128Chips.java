package kickc.runtime.c128;

import kickc.ic.C128Mmu;
import kickc.ic.C128Vdc;
import kickc.ic.C64Cia;
import kickc.ic.C64Pla;
import kickc.ic.C64Sid;
import kickc.ic.C64VicII;
import kickc.ic.CpuModule;
import kickc.ic.IcModules;
import kickc.ic.Z80;
import kickc.runtime.RuntimeCpu;

/** Socket selection for one PAL board. Both memory decoders use the same physical chips. */
public record C128Chips(RuntimeCpu cpu, Z80.Module z80, C64VicII.Module vic, C64Cia.Module cia1, C64Cia.Module cia2,
                        C64Sid.Module sid, C128Mmu.Module mmu, C128Vdc.Module vdc, C64Pla pla) {
   public static C128Chips pal() {
      return pal(IcModules.discover(), RuntimeCpu.parse("mos8502"));
   }

   public static C128Chips pal(IcModules modules) {
      return pal(modules, RuntimeCpu.of(modules.require(CpuModule.class, "mos8502")));
   }

   private static C128Chips pal(IcModules modules, RuntimeCpu cpu) {
      var cia = modules.require(C64Cia.Module.class, "mos6526");
      return new C128Chips(cpu, modules.require(Z80.Module.class, "z80"),
            modules.require(C64VicII.Module.class, "mos8566"), cia, cia,
            modules.require(C64Sid.Module.class, "mos6581"), modules.require(C128Mmu.Module.class, "mos8722"),
            modules.require(C128Vdc.Module.class, "mos8563"), modules.require(C64Pla.class, "mos906114"));
   }
}
