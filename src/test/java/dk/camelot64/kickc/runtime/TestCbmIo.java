package dk.camelot64.kickc.runtime;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** Drive the virtual devices through the CPU's jump table, including the register ABI. */
class TestCbmIo {
   private static final int SETMSG = 0xff90, READST = 0xffb7, SETLFS = 0xffba, SETNAM = 0xffbd;
   private static final int OPEN = 0xffc0, CLOSE = 0xffc3, CHKIN = 0xffc6, CHKOUT = 0xffc9;
   private static final int CLRCHN = 0xffcc, CHRIN = 0xffcf, CHROUT = 0xffd2, LOAD = 0xffd5;
   private static final int SAVE = 0xffd8, GETIN = 0xffe4, CLALL = 0xffe7;

   private final InProcess6502Runtime cpu = new InProcess6502Runtime();
   private final byte[] ram = cpu.getMemory();

   TestCbmIo() {
      cpu.enableCbmKernal();
   }

   private int invoke(int entry, int a, int x, int y, int expectedCarry) {
      cpu.setAccumulator(a);
      cpu.setX(x);
      cpu.setY(y);
      cpu.setStackPointer(0xfd);
      cpu.setProgramCounter(entry);
      cpu.step();
      assertEquals(expectedCarry, cpu.getStatus() & 1, InProcess6502Runtime.kernalEntryName(entry));
      return cpu.getAccumulator();
   }

   private int call(int entry, int a, int x, int y) {
      return invoke(entry, a, x, y, 0);
   }

   private int call(int entry) {
      return call(entry, 0, 0, 0);
   }

   private void select(int logical, int device, int secondary, String name) {
      for(int i = 0; i < name.length(); i++) ram[0x3000 + i] = (byte) name.charAt(i);
      call(SETNAM, name.length(), 0, 0x30);
      call(SETLFS, logical, device, secondary);
   }

   @Test
   void loadRelocatesAndVerifiesWithoutWritingWorkspace() {
      byte[] prg = {2, 0x20, 42, -1};
      cpu.mountFile(8, "Sprite", prg);
      prg[2] = 0;
      select(1, 8, 1, "0:SPRITE");
      byte[] expected = ram.clone();
      expected[0x2002] = 42;
      expected[0x2003] = -1;
      call(LOAD);
      assertArrayEquals(expected, ram);
      assertEquals(4, cpu.getX());
      assertEquals(0x20, cpu.getY());
      call(LOAD, 1, 0, 0);
      assertEquals(0x40, call(READST));
      ram[0x2002] = 23;
      call(LOAD, 1, 0, 0);
      assertEquals(0x50, call(READST));
      assertEquals(23, ram[0x2002]);
      call(SETLFS, 1, 8, 0);
      call(LOAD, 0, 0xff, 0x40);
      assertEquals(42, ram[0x40ff]);
      assertEquals(-1, ram[0x4100]);
      assertEquals(1, cpu.getX());
      assertEquals(0x41, cpu.getY());
   }

   @Test
   void saveUsesCallerPointerAndExclusiveEndAndKeepsDisksSeparate() {
      ram[0x80] = 7;
      ram[0x81] = 0x21;
      ram[0x2107] = 15;
      ram[0x2108] = 31;
      select(1, 30, 1, "data");
      byte[] expected = ram.clone();
      call(SAVE, 0x80, 8, 0x21);
      assertArrayEquals(expected, ram);
      ram[0x2107] = ram[0x2108] = 0;
      call(LOAD);
      assertEquals(15, ram[0x2107]);
      assertEquals(0, ram[0x2108]);
      call(SETLFS, 1, 8, 1);
      assertEquals(4, invoke(LOAD, 0, 0, 0, 1));
   }

   @Test
   void redirectedBinaryChannelsSupportAppendEoiAndCloseAll() {
      select(1, 9, 2, "data,s,w");
      call(OPEN);
      assertEquals(0, call(CHKOUT, 42, 1, 0));
      call(CHROUT, 0, 0, 0);
      call(CHROUT, 0x93, 0, 0);
      call(CLRCHN);
      call(CHROUT, 'A', 0, 0);
      assertEquals(1, ram[0x0400]);
      call(CLOSE, 1, 0, 0);
      select(2, 9, 2, "DATA,SEQ,A");
      call(OPEN);
      call(CHKOUT, 0, 2, 0);
      call(CHROUT, 0xff, 0, 0);
      call(CLALL);
      select(2, 9, 2, "DATA,SEQ,R");
      call(OPEN);
      assertEquals(0, call(CHKIN, 42, 2, 0));
      assertEquals(0, call(CHRIN));
      assertEquals(0, call(READST));
      assertEquals(0x93, call(GETIN));
      assertEquals(0xff, call(CHRIN));
      assertEquals(0x40, call(READST));
      call(CLOSE, 2, 0, 0);
      cpu.enqueueKey('K');
      assertEquals('K', call(GETIN));
   }

   @Test
   void tapeCanReadWithoutFilenameAndWriteWithSecondaryTwo() {
      cpu.mountFile(1, "FIRST", new byte[]{44});
      select(1, 1, 0, "");
      call(OPEN);
      call(CHKIN, 0, 1, 0);
      assertEquals(44, call(CHRIN));
      call(CLALL);
      select(1, 1, 2, "SECOND");
      call(OPEN);
      call(CHKOUT, 0, 1, 0);
      call(CHROUT, 99, 0, 0);
      call(CLALL);
      call(SETLFS, 1, 1, 0);
      call(OPEN);
      call(CHKIN, 0, 1, 0);
      assertEquals(99, call(CHRIN));
   }

   @Test
   void screenAndKeyboardCanBeExplicitlySelected() {
      select(10, 3, 0, "");
      call(OPEN);
      call(CHKOUT, 0, 10, 0);
      call(CHROUT, 'B', 0, 0);
      assertEquals(2, ram[0x0400]);
      ram[0x0401] = 3;
      call(CHKIN, 0, 10, 0);
      assertEquals('C', call(CHRIN));
      select(11, 0, 0, "");
      call(OPEN);
      call(CHKIN, 0, 11, 0);
      cpu.enqueueKey('A');
      assertEquals('A', call(GETIN));
   }

   @Test
   void serialLoopbackAndPrintersAreIndependentAcrossSnapshots() {
      select(2, 2, 0, "");
      call(OPEN);
      call(CHKOUT, 0, 2, 0);
      call(CHROUT, 0xab, 0, 0);
      call(CHKIN, 0, 2, 0);
      for(int id = 4; id <= 7; id++) {
         select(id, id, 0, "");
         call(OPEN);
         call(CHKOUT, 0, id, 0);
         call(CHROUT, id, 0, 0);
         assertArrayEquals(new byte[]{(byte) id}, cpu.deviceOutput(id));
      }
      var checkpoint = new InProcess6502Runtime();
      checkpoint.copyKernalStateFrom(cpu);
      call(CHROUT, 42, 0, 0);
      assertEquals(0xab, call(GETIN));
      assertEquals(0, call(GETIN));
      cpu.copyKernalStateFrom(checkpoint);
      assertArrayEquals(new byte[]{7}, cpu.deviceOutput(7));
      assertEquals(0xab, call(CHRIN));
   }

   @Test
   void checkpointsPreserveUnfinishedWritesAndReadPosition() {
      select(2, 8, 1, "DATA,P,W");
      call(OPEN);
      call(CHKOUT, 0, 2, 0);
      call(CHROUT, 'A', 0, 0);
      var checkpoint = new InProcess6502Runtime();
      checkpoint.copyKernalStateFrom(cpu);
      call(CHROUT, 'B', 0, 0);
      call(CLALL);
      cpu.copyKernalStateFrom(checkpoint);
      call(CHROUT, 'C', 0, 0);
      call(CLALL);
      select(1, 8, 0, "DATA");
      call(OPEN);
      call(CHKIN, 0, 1, 0);
      assertEquals('A', call(CHRIN));
      checkpoint.copyKernalStateFrom(cpu);
      assertEquals('C', call(CHRIN));
      cpu.copyKernalStateFrom(checkpoint);
      assertEquals('C', call(CHRIN));
      assertEquals(0x40, call(READST));
   }

   @Test
   void errorsReturnCarryAccumulatorAndSeparateIoStatus() {
      select(1, 31, 0, "NAME");
      assertEquals(5, invoke(OPEN, 0, 0, 0, 1));
      assertEquals(0x80, invoke(READST, 0, 0, 0, 1));
      assertEquals(0x80, invoke(SETMSG, 0, 0, 0, 1));
      cpu.setStatus(0);
      select(1, 4, 0, "");
      call(OPEN);
      assertEquals(2, invoke(OPEN, 0, 0, 0, 1));
      assertEquals(6, invoke(CHKIN, 0, 1, 0, 1));
      assertEquals(3, invoke(CHKOUT, 0, 2, 0, 1));
      assertEquals(9, invoke(LOAD, 0, 0, 0, 1));
      cpu.setStatus(0);
      select(2, 0, 0, "");
      call(OPEN);
      assertEquals(7, invoke(CHKOUT, 0, 2, 0, 1));
      cpu.setStatus(0);
      select(3, 8, 1, "");
      assertEquals(8, invoke(SAVE, 0, 0, 0, 1));
   }
}
