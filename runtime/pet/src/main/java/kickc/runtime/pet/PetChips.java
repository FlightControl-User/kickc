package kickc.runtime.pet;

import kickc.ic.CpuModule;
import kickc.ic.Crtc;
import kickc.ic.IcModules;
import kickc.ic.Pia;
import kickc.ic.Via;
import kickc.runtime.RuntimeCpu;

/** The original discrete video boards have no CRTC socket. */
public record PetChips(RuntimeCpu cpu, Pia.Module pia, Via.Module via, Crtc.Module crtc) {
   public static PetChips stock(PetModel model) {
      return select(model, IcModules.discover(), RuntimeCpu.parse("mos6502x"));
   }

   public static PetChips select(PetModel model, IcModules modules) {
      return select(model, modules, RuntimeCpu.of(modules.require(CpuModule.class, "mos6502x")));
   }

   private static PetChips select(PetModel model, IcModules modules, RuntimeCpu cpu) {
      return new PetChips(cpu, modules.require(Pia.Module.class, "mos6520"),
            modules.require(Via.Module.class, "mos6522"),
            model.crtc() ? modules.require(Crtc.Module.class, "mc6845") : null);
   }
}
