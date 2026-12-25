package kickc.runtime.c64;

import kickc.ic.C64Cia;
import kickc.ic.C64Pla;
import kickc.ic.C64Sid;
import kickc.ic.C64VicII;
import kickc.ic.CpuModule;
import kickc.ic.IcModules;
import kickc.runtime.RuntimeCpu;

/**
 * Chip selection for one PAL motherboard. The two CIA sockets can use different
 * models. Every machine, including a debugger fork, asks for new instances.
 */
public record C64Chips(RuntimeCpu cpu, C64VicII.Module vic, C64Cia.Module cia1,
                       C64Cia.Module cia2, C64Sid.Module sid, C64Pla pla) {
   public static C64Chips pal() {
      return pal(IcModules.discover(), RuntimeCpu.parse("mos6510"));
   }

   /** Resolve all sockets from a caller-supplied catalog, e.g. a specific directory of ICs. */
   public static C64Chips pal(IcModules modules) {
      return pal(modules, RuntimeCpu.of(modules.require(CpuModule.class, "mos6510")));
   }

   private static C64Chips pal(IcModules modules, RuntimeCpu cpu) {
      var cia = modules.require(C64Cia.Module.class, "mos6526");
      return new C64Chips(cpu,
            modules.require(C64VicII.Module.class, "mos6569"), cia, cia,
            modules.require(C64Sid.Module.class, "mos6581"), modules.require(C64Pla.class, "mos906114"));
   }
}
