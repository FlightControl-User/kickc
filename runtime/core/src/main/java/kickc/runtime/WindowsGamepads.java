package kickc.runtime;

import java.lang.foreign.Arena;
import java.lang.foreign.FunctionDescriptor;
import java.lang.foreign.Linker;
import java.lang.foreign.MemorySegment;
import java.lang.foreign.SymbolLookup;
import java.lang.invoke.MethodHandle;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;

import static java.lang.foreign.ValueLayout.ADDRESS;
import static java.lang.foreign.ValueLayout.JAVA_INT;
import static kickc.runtime.JoystickBridge.*;

/** WinMM exposes USB HID sticks and dual joystick adapters in the same device list. */
final class WindowsGamepads implements GamepadSource {
   private static final int MAX_IDS = 16;
   private final int[] ids = {-1, -1};
   private final GamepadSource devices;
   private final LongSupplier clock;
   private long nextScan;
   private boolean closed;

   WindowsGamepads() {
      this(open(), System::nanoTime);
   }

   WindowsGamepads(GamepadSource devices, LongSupplier clock) {
      this.devices = devices;
      this.clock = clock;
      nextScan = clock.getAsLong();
   }

   private static GamepadSource open() {
      if(!System.getProperty("os.name").startsWith("Windows")) return index -> -1;
      Arena arena = Arena.ofShared();
      try {
         return new WinMM(arena);
      } catch(RuntimeException | LinkageError unavailable) {
         // Native access may be disabled. Keyboard joysticks must still work.
         arena.close();
         return index -> -1;
      }
   }

   @Override public synchronized int read(int index) {
      if(closed) return -1;
      if(ids[index] < 0) {
         long now = clock.getAsLong();
         if(now - nextScan < 0) return -1;
         nextScan = now + TimeUnit.SECONDS.toNanos(1);
         // Windows IDs can have gaps. Keep the other player's stick in place on unplug.
         for(int id = 0; id < MAX_IDS; id++) {
            if(id == ids[0] || id == ids[1] || devices.read(id) < 0) continue;
            ids[ids[0] < 0 ? 0 : 1] = id;
            if(ids[0] >= 0 && ids[1] >= 0) break;
         }
      }
      if(ids[index] < 0) return -1;
      int state = devices.read(ids[index]);
      if(state < 0) ids[index] = -1;
      return state;
   }

   @Override public synchronized String name(int index) {
      if(!closed && ids[index] >= 0) {
         String name = devices.name(ids[index]);
         if(!name.isBlank()) return name;
      }
      return GamepadSource.super.name(index);
   }

   @Override public synchronized void close() {
      if(!closed) {
         closed = true;
         devices.close();
      }
   }

   /** JOYCAPSW reports ranges per device. Digital adapters may have only three positions. */
   record Stick(String name, int minX, int maxX, int minY, int maxY, int povFlag) {
      private static final int[] HAT = {UP, UP | RIGHT, RIGHT, DOWN | RIGHT, DOWN, DOWN | LEFT, LEFT, UP | LEFT};

      int mask(int x, int y, int buttons, int pov) {
         // The four buttons on a Competition Pro USB share one Commodore fire line.
         int fire = (buttons & 0x0f) != 0 ? FIRE : 0;
         // A pressed hat takes priority over the stick. WinMM uses hundredths of a degree.
         if(povFlag != 0 && pov >= 0 && pov < 36000)
            return fire | HAT[((pov + 2250) / 4500) & 7];
         return fire | axis(x, minX, maxX, LEFT, RIGHT) | axis(y, minY, maxY, UP, DOWN);
      }

      private static int axis(int value, int min, int max, int low, int high) {
         // Leave the central third neutral to avoid drift on analog controllers.
         long span = (long)max - min;
         if(span <= 0) return 0;
         long offset = 3L * (value - (long)min);
         return offset < span ? low : offset > 2 * span ? high : 0;
      }
   }

   /** Structure offsets from the Windows SDK joystickapi.h. Buffers are reused for every poll. */
   static final class WinMM implements GamepadSource {
      private static final int JOY_RETURNX = 1, JOY_RETURNY = 2, JOY_RETURNBUTTONS = 0x80;
      private static final int JOY_RETURNPOV = 0x40, JOY_RETURNPOVCTS = 0x200;
      private static final int JOYCAPS_HASPOV = 0x10, JOYCAPS_POVCTS = 0x40;
      private final Stick[] sticks = new Stick[MAX_IDS];
      private final Arena arena;
      private final MethodHandle position, capabilities;
      private final MemorySegment info, caps;

      WinMM(Arena arena) {
         this.arena = arena;
         var dll = Path.of(System.getenv("SystemRoot"), "System32", "winmm.dll");
         var winmm = SymbolLookup.libraryLookup(dll, arena);
         var linker = Linker.nativeLinker();
         position = linker.downcallHandle(winmm.findOrThrow("joyGetPosEx"),
               FunctionDescriptor.of(JAVA_INT, JAVA_INT, ADDRESS));
         // joyGetDevCapsW takes a pointer-sized unsigned device ID (UINT_PTR).
         capabilities = linker.downcallHandle(winmm.findOrThrow("joyGetDevCapsW"),
               FunctionDescriptor.of(JAVA_INT, linker.canonicalLayouts().get("size_t"), ADDRESS, JAVA_INT));
         info = arena.allocate(13 * Integer.BYTES, Integer.BYTES); // JOYINFOEX
         caps = arena.allocate(728, Integer.BYTES); // JOYCAPSW
      }

      @Override public int read(int id) {
         Stick stick = sticks[id];
         info.set(JAVA_INT, 0, (int)info.byteSize());
         info.set(JAVA_INT, 4, JOY_RETURNX | JOY_RETURNY | JOY_RETURNBUTTONS |
               (stick == null ? JOY_RETURNPOV : stick.povFlag()));
         try {
            if((int)position.invokeExact(id, info) != 0) {
               sticks[id] = null;
               return -1;
            }
            if(stick == null) {
               if((int)capabilities.invoke(id, caps, (int)caps.byteSize()) != 0) return -1;
               stick = sticks[id] = describe(caps);
            }
         } catch(Throwable failure) {
            if(failure instanceof Error error) throw error;
            throw new IllegalStateException("Windows joystick query failed", failure);
         }
         return stick.mask(info.get(JAVA_INT, 8), info.get(JAVA_INT, 12),
               info.get(JAVA_INT, 32), info.get(JAVA_INT, 40));
      }

      static Stick describe(MemorySegment caps) {
         // Two WORDs, a 32-WCHAR name, then UINT ranges and capability flags.
         String name = caps.asSlice(4, 64).getString(0, StandardCharsets.UTF_16LE).strip();
         int flags = caps.get(JAVA_INT, 128);
         int pov = (flags & JOYCAPS_HASPOV) == 0 ? 0 :
               (flags & JOYCAPS_POVCTS) != 0 ? JOY_RETURNPOVCTS : JOY_RETURNPOV;
         return new Stick(name, caps.get(JAVA_INT, 68), caps.get(JAVA_INT, 72),
               caps.get(JAVA_INT, 76), caps.get(JAVA_INT, 80), pov);
      }

      @Override public String name(int id) { return sticks[id].name(); }
      @Override public void close() { arena.close(); }
   }
}
