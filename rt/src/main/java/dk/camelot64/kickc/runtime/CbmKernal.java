package dk.camelot64.kickc.runtime;

import java.util.ArrayDeque;

/** API-only C64 services. No ROM, vectors or guest workspace are installed. */
final class CbmKernal {
   enum Entry {
      CLRSCR(0xff7b), KBHIT(0xff7e), // RT extensions
      SETMSG(0xff90), READST(0xffb7), SETLFS(0xffba), SETNAM(0xffbd),
      OPEN(0xffc0), CLOSE(0xffc3), CHKIN(0xffc6), CHKOUT(0xffc9),
      CLRCHN(0xffcc), CHRIN(0xffcf), CHROUT(0xffd2), LOAD(0xffd5), SAVE(0xffd8),
      SETTIM(0xffdb), RDTIM(0xffde), STOP(0xffe1), GETIN(0xffe4),
      CLALL(0xffe7), SCREEN(0xffed), PLOT(0xfff0);

      private final int address;
      private static final Entry[] PAGE = new Entry[256];

      static {
         for(Entry entry : values()) PAGE[entry.address & 0xff] = entry;
      }

      Entry(int address) {
         this.address = address;
      }

      static Entry at(int address) {
         return address >>> 8 == 0xff ? PAGE[address & 0xff] : null;
      }
   }

   final CbmScreenEditor screen;
   final CbmIo io;
   private final ArrayDeque<Integer> keys = new ArrayDeque<>();
   private final ArrayDeque<Integer> line = new ArrayDeque<>();
   private boolean stopPressed;
   private long clockStart;
   private int initialJiffies;

   CbmKernal() {
      screen = new CbmScreenEditor();
      io = new CbmIo();
   }

   /** Copy a stopped CPU's state, retaining fractional jiffies across a cycle counter reset. */
   CbmKernal(CbmKernal source, long cycleDelta) {
      screen = new CbmScreenEditor(source.screen);
      io = new CbmIo(source.io);
      clockStart = source.clockStart + cycleDelta;
      initialJiffies = source.initialJiffies;
      synchronized(source) {
         keys.addAll(source.keys);
         line.addAll(source.line);
         stopPressed = source.stopPressed;
      }
   }

   // The Swing event thread can provide input while the CPU is running.
   synchronized void enqueue(int petscii) {
      keys.addLast(petscii & 0xff);
   }

   synchronized int getin() {
      return keys.isEmpty() ? 0 : keys.removeFirst();
   }

   synchronized boolean waitingForLine() {
      return !io.hasInput() && !io.screenInput() && line.isEmpty() && !keys.contains(0x0d);
   }

   /** CHRIN delivers one edited line, including RETURN. GETIN still sees later keys. */
   synchronized int chrin() {
      if(line.isEmpty()) {
         int key;
         do {
            key = keys.removeFirst();
            if(key == 0x14) line.pollLast();
            else line.addLast(key);
         } while(key != 0x0d);
      }
      return line.removeFirst();
   }

   synchronized boolean kbhit() {
      return !keys.isEmpty();
   }

   synchronized void setStopPressed(boolean pressed) {
      stopPressed = pressed;
   }

   synchronized boolean stop() {
      if(stopPressed) {
         keys.clear();
         line.clear();
      }
      return stopPressed;
   }

   void setTime(long cycles, int jiffies) {
      clockStart = cycles;
      initialJiffies = jiffies;
   }

   int readTime(long cycles) {
      // Nominal 1 MHz CPU, independent of host throttling and debugger pauses.
      long elapsed = (cycles - clockStart) * 60 / 1_000_000;
      if(elapsed == 0) return initialJiffies;
      return (int)((initialJiffies + elapsed) % (24 * 60 * 60 * 60));
   }
}
