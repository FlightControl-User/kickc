package kickc.ic;

/** Character-clock CRT controller. The board supplies video RAM and the character generator. */
public interface Crtc {
   interface Module extends IcModule {
      Crtc create();
   }

   void reset();
   void write(int address, int value);
   int read(int address);
   int startAddress();
   int rasterHeight();
   int displayedColumns();
   int displayedRows();
   int clocksPerFrame();
   /** Vertical sync level at the supplied character clock within a frame. */
   boolean vsync(int clock);
   void copyStateFrom(Crtc source);
}
