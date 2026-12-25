package kickc.runtime.plus4;

import kickc.ic.CpuModule;
import kickc.ic.IcModules;
import kickc.ic.Ted;
import kickc.runtime.RuntimeCpu;

/** CPU and video controller sockets shared by both PAL machines. */
public record Plus4Chips(RuntimeCpu cpu, Ted.Module ted) {
   public static Plus4Chips pal() {
      return new Plus4Chips(RuntimeCpu.parse("mos7501"), IcModules.discover().require(Ted.Module.class, "mos7360"));
   }

   public static Plus4Chips pal(IcModules modules) {
      return new Plus4Chips(RuntimeCpu.of(modules.require(CpuModule.class, "mos7501")),
            modules.require(Ted.Module.class, "mos7360"));
   }
}
