package kickc.runtime;

/** Host devices are opened, polled and closed on the same background thread. */
interface GamepadSource extends AutoCloseable {
   /** Zero-based device index. Return -1 for disconnected or the five pressed bits. */
   int read(int index);
   default String name(int index) { return "USB joystick " + (index + 1); }
   @Override default void close() {}

   static GamepadSource open() {
      if(System.getProperty("os.name", "").startsWith("Windows")) return new WindowsGamepads();
      return index -> -1;
   }
}
