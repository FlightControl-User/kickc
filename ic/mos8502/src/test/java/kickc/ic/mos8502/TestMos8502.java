package kickc.ic.mos8502;

import kickc.ic.ClockedCpu;
import kickc.ic.CpuModule;
import kickc.ic.IcModules;
import kickc.ic.ProcessorPort;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TestMos8502 {
   @Test
   void seventhPinSamplesTheBoardOrDrivesItsOwnLatch() {
      CpuModule module = IcModules.discover().require(CpuModule.class, "mos8502");
      assertEquals("mos8502", module.id());
      assertEquals(List.of("8502"), module.aliases());
      var cpu = module.create(null);
      assertInstanceOf(ClockedCpu.class, cpu);
      var port = assertInstanceOf(ProcessorPort.class, cpu);
      cpu.reset(0x1c0d);
      assertEquals(0x7f, port.readPort(1, 0xff));
      port.writePort(0, 0x2f);
      port.writePort(1, 0x05);
      assertEquals(0x15, port.readPort(1, 0xbf));
      assertEquals(0x55, port.readPort(1, 0xff));
      port.writePort(0, 0x6f);
      assertEquals(0x15, port.readPort(1, 0xff));
      port.writePort(1, 0x45);
      assertEquals(0x45, port.readPort(1, 0));

      var checkpoint = module.create(null);
      checkpoint.copyStateFrom(cpu);
      cpu.reset(0);
      assertEquals(0, port.readPort(0, 0xff));
      assertEquals(0x45, ((ProcessorPort)checkpoint).readPort(1, 0));
   }
}
