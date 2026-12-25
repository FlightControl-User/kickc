package kickc.runtime.cbm2;

import kickc.ic.Acia;
import kickc.ic.C64Cia;
import kickc.ic.C64Sid;
import kickc.ic.C64VicII;
import kickc.ic.CpuModule;
import kickc.ic.Crtc;
import kickc.ic.IcModules;
import kickc.ic.Tpi;
import kickc.runtime.RuntimeCpu;

/** Only the P500 has a VIC-II. The business machines require the CRTC instead. */
public record Cbm2Chips(RuntimeCpu cpu, Tpi.Module tpi, Acia.Module acia, C64Cia.Module cia,
                        C64Sid.Module sid, Crtc.Module crtc, C64VicII.Module vic) {
   public static Cbm2Chips stock(Cbm2Model model) {
      return select(model, IcModules.discover(), RuntimeCpu.parse("mos6509"));
   }

   public static Cbm2Chips select(Cbm2Model model, IcModules modules) {
      return select(model, modules, RuntimeCpu.of(modules.require(CpuModule.class, "mos6509")));
   }

   private static Cbm2Chips select(Cbm2Model model, IcModules modules, RuntimeCpu cpu) {
      return new Cbm2Chips(cpu, modules.require(Tpi.Module.class, "mos6525"),
            modules.require(Acia.Module.class, "mos6551"), modules.require(C64Cia.Module.class, "mos6526"),
            modules.require(C64Sid.Module.class, "mos6581"),
            model.vic() ? null : modules.require(Crtc.Module.class, "mc6845"),
            model.vic() ? modules.require(C64VicII.Module.class, "mos6569") : null);
   }
}
