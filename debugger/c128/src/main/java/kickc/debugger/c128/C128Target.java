package kickc.debugger.c128;

import kickc.debugger.DebugBackend;
import kickc.debugger.DebugTarget;
import kickc.debugger.DebugProcessor;
import kickc.debugger.c64.PalTarget;
import kickc.ic.Z80Disassembler;
import kickc.runtime.c128.C128Roms;
import kickc.runtime.c128.InProcessC128Runtime;
import kickc.runtime.c64.C64Audio;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;

/** One session follows the bus owner through Z80/8502 handoffs. */
final class C128Target extends PalTarget<InProcessC128Runtime> {
   private final boolean columns80;
   private final String description;
   private byte[] history;

   C128Target(Path program, Integer entry, C128Roms roms, C64Audio.Controls playback, boolean columns80) throws IOException {
      this(program, entry, new InProcessC128Runtime(roms, columns80), playback, columns80);
   }

   C128Target(Path program, Integer entry, InProcessC128Runtime machine, C64Audio.Controls playback, boolean columns80) throws IOException {
      super(machine, InProcessC128Runtime::fork, program, entry, machine.c64Mode() ? 0x0801 : 0x1c01, playback);
      this.columns80 = columns80;
      description = entryDescription(machine.c64Mode() ? "C128 C64 mode" : "C128");
   }

   /** Capture the prepared Z80 machine as the restart point, without running a BASIC SYS. */
   C128Target(InProcessC128Runtime machine, C64Audio.Controls playback, boolean columns80, String label) throws IOException {
      super(machine, InProcessC128Runtime::fork, null, null, 0x1c01, playback);
      this.columns80 = columns80;
      description = "C128 Z80 %s at $%04X".formatted(label, machine.getProgramCounter());
   }

   private C128Target(C128Target source) {
      super(source, source.cpu.fork());
      columns80 = source.columns80;
      description = source.description;
   }

   @Override public String entryDescription() { return description; }
   @Override public DebugProcessor processor() {
      return cpu.z80Active() ? new Z80Processor(cpu.z80()) : DebugProcessor.MOS;
   }

   @Override public int a() { return cpu.z80Active() ? cpu.z80().af() >>> 8 : super.a(); }
   @Override public int sp() { return cpu.z80Active() ? cpu.z80().sp() : super.sp(); }
   @Override public int returnSlot() { return cpu.z80Active() ? cpu.z80().sp() : -1; }
   @Override public int flags() { return cpu.z80Active() ? cpu.z80().af() & 255 : super.flags(); }
   @Override public int peek(int address) { return cpu.z80Active() ? cpu.peekZ80(address) : super.peek(address); }

   @Override public Step step() {
      if(!cpu.z80Active()) return super.step();
      visible = null;
      var z80 = cpu.z80();
      var flow = z80.halted() ? Z80Disassembler.Flow.OTHER : Z80Disassembler.flow(pc(), flags(), this::peek);
      cpu.step();
      if(z80.interruptTaken()) return Step.CALL;
      return switch(flow) {
         case CALL -> Step.CALL;
         case RETURN -> Step.RETURN;
         case OTHER -> Step.NORMAL;
      };
   }
   @Override public C128Target fork() { return new C128Target(this); }
   @Override protected void restoreBoard(InProcessC128Runtime saved) { cpu.restore(saved); }
   @Override public void restore(DebugTarget saved) {
      if(!(saved instanceof C128Target other)) throw new IllegalArgumentException("Expected a C128 checkpoint");
      restoreFrom(other);
   }

   void extraKey(int column, int row, boolean pressed) {
      cpu.setExtraKey(column, row, pressed);
      visible = null;
   }

   void capsLock(boolean pressed) {
      cpu.setCapsLock(pressed);
      visible = null;
   }

   /** Only history replay needs this image. A mapping change itself is not a RAM write. */
   @Override public byte[] historyMemory() {
      if(history == null) history = new byte[0x24000];
      System.arraycopy(cpu.bank(0), 0, history, 0, 0x10000);
      System.arraycopy(cpu.bank(1), 0, history, 0x10000, 0x10000);
      var vdc = cpu.vdc();
      for(int i = 0; i < 0x4000; i++) history[0x20000 + i] = (byte)vdc.peekVram(i);
      return history;
   }

   @Override public String historyAddress(int offset) {
      String region = offset < 0x10000 ? "RAM0" : offset < 0x20000 ? "RAM1" : "VDC";
      return region + ":" + super.historyAddress(offset & 0xffff);
   }

   @Override public BufferedImage display() {
      return columns80 ? copyImage(cpu.vdc().image()) : super.display();
   }

   @Override public C128Snapshot devices() { return C128Snapshot.capture(cpu, orderedSamples()); }

   @Override public DebugBackend.Devices devices(BufferedImage display, boolean inspect) {
      var secondary = copyImage(columns80 ? cpu.vic().image() : cpu.vdc().image());
      if(!inspect) return new C128Snapshot.Secondary(secondary, cpu.c64Mode());
      return C128Snapshot.capture(cpu, orderedSamples(), columns80 ? secondary : display, columns80 ? display : secondary);
   }
}
