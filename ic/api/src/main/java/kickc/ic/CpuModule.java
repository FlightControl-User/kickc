package kickc.ic;

import kickc.cpu.Cpu65xx;

import java.util.List;

/**
 * Stateless provider of a 65xx CPU for RT. Register the provider in
 * META-INF/services/kickc.ic.CpuModule. Each runtime gets a fresh engine.
 */
public interface CpuModule extends IcModule {
   default List<String> aliases() { return List.of(); }
   Cpu65xx instructionSet();
   CpuEngine create(CpuBus bus);
}
