package kickc.runtime.vic20;

import kickc.ic.CpuModule;
import kickc.ic.IcModules;
import kickc.ic.Via;
import kickc.ic.VicI;
import kickc.runtime.RuntimeCpu;

/** The board has two independent VIA sockets and a region-specific VIC-I. */
public record Vic20Chips(RuntimeCpu cpu, Via.Module via, VicI.Module vic) {
   public static Vic20Chips stock(Vic20Model model) {
      return select(model, IcModules.discover(), RuntimeCpu.parse("mos6502x"));
   }

   public static Vic20Chips select(Vic20Model model, IcModules modules) {
      return select(model, modules, RuntimeCpu.of(modules.require(CpuModule.class, "mos6502x")));
   }

   private static Vic20Chips select(Vic20Model model, IcModules modules, RuntimeCpu cpu) {
      return new Vic20Chips(cpu, modules.require(Via.Module.class, "mos6522"),
            modules.require(VicI.Module.class, model.standard() == VicI.Standard.PAL ? "mos6561" : "mos6560"));
   }
}
