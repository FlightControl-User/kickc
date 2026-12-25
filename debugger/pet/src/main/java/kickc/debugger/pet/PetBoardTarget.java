package kickc.debugger.pet;

import kickc.debugger.LocalTarget;
import kickc.runtime.FramePacer;
import kickc.runtime.pet.InProcessPetRuntime;
import kickc.runtime.pet.PetDisplay;
import kickc.runtime.pet.PetSpeaker;

import java.awt.image.BufferedImage;
import java.util.function.BooleanSupplier;

/** Shared PET peripherals. Only the live target may drive the host speaker. */
abstract class PetBoardTarget implements LocalTarget {
   final InProcessPetRuntime board;
   private final BooleanSupplier audio;
   private PetSpeaker speaker;
   byte[] visible;

   PetBoardTarget(InProcessPetRuntime board, BooleanSupplier audio) {
      this.board = board;
      this.audio = audio;
   }

   @Override public FrameClock frameClock() {
      return new FrameClock() {
         private final FramePacer pacer = new FramePacer(1_000_000, cycles());
         private long frame = board.frames();

         @Override public boolean nextFrame() throws InterruptedException {
            if(frame == board.frames()) return false;
            frame = board.frames();
            if(speaker != null) speaker.awaitReady();
            // The 6809 has its own cycle counter. Both CPUs clock the same video board.
            pacer.await(cycles());
            return true;
         }
      };
   }

   @Override public void setRunning(boolean running) {
      if(running && speaker == null && audio.getAsBoolean()) {
         speaker = PetSpeaker.live(100);
         board.setSpeaker(speaker);
      } else if(!running && speaker != null) {
         board.setSpeaker(null);
         speaker.discard();
         if(speaker.error() != null) System.err.println("PET audio: " + speaker.error());
         speaker = null;
      }
   }

   final void key(int row, int column, boolean pressed) {
      board.setKey(row, column, pressed);
      visible = null;
   }

   @Override public byte[] historyMemory() { return board.getMemory(); }

   @Override public byte[] memory() {
      if(visible == null) {
         visible = board.getMemory().clone();
         // Inspect mirrors, banks, ROM and I/O through the active processor's bus.
         for(int i = board.model().ramSize(); i < visible.length; i++) visible[i] = (byte)peek(i);
      }
      return visible;
   }

   @Override public BufferedImage display() { return PetDisplay.image(board); }
   @Override public PetSnapshot devices() { return PetSnapshot.capture(board); }
}
