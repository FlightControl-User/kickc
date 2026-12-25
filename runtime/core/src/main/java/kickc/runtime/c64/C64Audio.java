package kickc.runtime.c64;

import kickc.ic.C64Sid;
import kickc.runtime.PcmOutput;

import javax.sound.sampled.LineUnavailableException;
import java.util.function.IntConsumer;

/** SID attachment and compatibility API for the shared mono PCM output. */
public final class C64Audio implements AutoCloseable, IntConsumer {
   public static final class Controls extends PcmOutput.Controls {}

   private final PcmOutput output;
   private C64Sid sid;

   public C64Audio(Controls controls) {
      this(new PcmOutput(controls));
   }

   C64Audio(Controls controls, PcmOutput.LineFactory factory) {
      this(new PcmOutput(controls, factory));
   }

   private C64Audio(PcmOutput output) {
      this.output = output;
   }

   public static C64Audio paced(Controls controls) {
      return new C64Audio(PcmOutput.paced(controls));
   }

   public static C64Audio live(Controls controls) {
      return new C64Audio(PcmOutput.live(controls));
   }

   static C64Audio live(Controls controls, PcmOutput.LineFactory factory) {
      return new C64Audio(PcmOutput.live(controls, factory));
   }

   public static C64Audio open(C64Sid sid) throws LineUnavailableException {
      return open(sid, new Controls());
   }

   /** Attach directly to the SID for the lifetime of a standalone run. */
   public static C64Audio open(C64Sid sid, Controls controls) throws LineUnavailableException {
      C64Audio sound = new C64Audio(PcmOutput.open(controls));
      sound.sid = sid;
      sid.audio(sound);
      return sound;
   }

   public void prepare() { output.prepare(); }
   public void awaitReady() throws InterruptedException { output.awaitReady(); }
   @Override public void accept(int value) { output.accept(value); }

   private void detach() {
      if(sid != null) {
         sid.audio(null);
         sid = null;
      }
   }

   public void discard() {
      detach();
      output.discard();
   }

   @Override public void close() {
      detach();
      output.close();
   }
}
