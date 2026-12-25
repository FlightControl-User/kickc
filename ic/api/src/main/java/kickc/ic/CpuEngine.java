package kickc.ic;

import kickc.cpu.CpuOpcode;

/**
 * Per-machine registers and execution for a 65xx CPU. RT supplies opcode decoding,
 * tracing, timing and host services. All memory access must use the attached bus.
 */
public abstract class CpuEngine {
   public static final int FLAG_CARRY = 0x01;
   public static final int FLAG_ZERO = 0x02;
   public static final int FLAG_INTERRUPT_DISABLE = 0x04;
   public static final int FLAG_DECIMAL = 0x08;
   public static final int FLAG_BREAK = 0x10;
   public static final int FLAG_UNUSED = 0x20;
   public static final int FLAG_OVERFLOW = 0x40;
   public static final int FLAG_NEGATIVE = 0x80;

   protected final CpuBus bus;
   protected int pc, sp, a, x, y, z, p;

   protected CpuEngine(CpuBus bus) {
      this.bus = bus;
   }

   /** PC points at the first operand. RT has charged the opcode's base cycles. */
   public abstract void execute(CpuOpcode opcode);

   /** Service a hardware IRQ or NMI, including the interrupt cycle cost. */
   public abstract void interrupt(int vector);

   public boolean isReturn(int opcode) {
      return opcode == 0x60;
   }

   /** Reset registers, leaving RAM intact. Override to reset any additional CPU state. */
   public void reset(int start) {
      pc = start & 0xffff;
      sp = 0xff;
      a = x = y = z = 0;
      p = normalizeStatus(FLAG_UNUSED);
   }

   /** Start from the hardware reset vector after the CPU and its peripherals have been reset. */
   public void startFromResetVector() {
      pc = bus.fetch(0xfffc) | bus.fetch(0xfffd) << 8;
   }

   /** Copy registers for a debugger checkpoint. Override to deep-copy any additional CPU state. */
   public void copyStateFrom(CpuEngine source) {
      pc = source.pc;
      sp = source.sp;
      a = source.a;
      x = source.x;
      y = source.y;
      z = source.z;
      p = source.p;
   }

   protected int normalizeStatus(int status) {
      return (status | FLAG_UNUSED) & 0xff;
   }

   public int getProgramCounter() {
      return pc & 0xffff;
   }

   public int getStackPointer() {
      return sp & 0xff;
   }

   public int getAccumulator() {
      return a & 0xff;
   }

   public int getX() {
      return x & 0xff;
   }

   public int getY() {
      return y & 0xff;
   }

   public int getZ() {
      return z;
   }

   public void setZ(int value) {
      z = value & 0xff;
   }

   public int getStatus() {
      return normalizeStatus(p);
   }

   public void setProgramCounter(int programCounter) {
      this.pc = programCounter & 0xffff;
   }

   public void setStackPointer(int stackPointer) {
      this.sp = stackPointer & 0xff;
   }

   public void setAccumulator(int accumulator) {
      this.a = accumulator & 0xff;
   }

   public void setX(int x) {
      this.x = x & 0xff;
   }

   public void setY(int y) {
      this.y = y & 0xff;
   }

   public void setStatus(int status) {
      this.p = normalizeStatus(status);
   }

   public boolean getFlag(int mask) {
      return (p & mask) != 0;
   }

   public void setZN(int value) {
      setFlag(FLAG_ZERO, (value & 0xff) == 0);
      setFlag(FLAG_NEGATIVE, (value & 0x80) != 0);
   }

   public void setFlag(int mask, boolean enabled) {
      if(enabled) {
         p |= mask;
      } else {
         p &= ~mask;
      }
      p = normalizeStatus(p);
   }
}
