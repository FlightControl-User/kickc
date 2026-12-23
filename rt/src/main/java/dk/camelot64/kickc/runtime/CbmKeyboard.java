package dk.camelot64.kickc.runtime;

import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/** Host key translation shared by the RT screen and KickCIQ. */
public final class CbmKeyboard extends KeyAdapter implements FocusListener {
   private final IntConsumer enqueue;
   private final Consumer<Boolean> stop;
   private boolean stopDown;

   public CbmKeyboard(IntConsumer enqueueKey, Consumer<Boolean> setStopPressed) {
      enqueue = enqueueKey;
      stop = setStopPressed;
   }

   @Override
   public void keyTyped(KeyEvent event) {
      if(event.isControlDown() || event.isMetaDown() || event.isAltDown()) return;
      char ch = event.getKeyChar();
      if(ch >= 'a' && ch <= 'z') ch = Character.toUpperCase(ch);
      if(ch >= ' ' && ch <= '_') {
         enqueue.accept(ch);
         event.consume();
      }
   }

   @Override
   public void keyPressed(KeyEvent event) {
      if(event.isControlDown() || event.isMetaDown() || event.isAltDown()) return;
      if(event.getKeyCode() == KeyEvent.VK_ESCAPE) {
         if(!stopDown) stop.accept(true);
         stopDown = true;
         event.consume();
         return;
      }
      int key = switch(event.getKeyCode()) {
         case KeyEvent.VK_ENTER -> 0x0d;
         case KeyEvent.VK_DELETE, KeyEvent.VK_BACK_SPACE -> 0x14;
         case KeyEvent.VK_INSERT -> 0x94;
         case KeyEvent.VK_HOME -> event.isShiftDown() ? 0x93 : 0x13;
         case KeyEvent.VK_UP -> 0x91;
         case KeyEvent.VK_DOWN -> 0x11;
         case KeyEvent.VK_LEFT -> 0x9d;
         case KeyEvent.VK_RIGHT -> 0x1d;
         default -> 0;
      };
      if(key != 0) {
         enqueue.accept(key);
         event.consume();
      }
   }

   @Override
   public void keyReleased(KeyEvent event) {
      if(event.getKeyCode() == KeyEvent.VK_ESCAPE) releaseStop();
   }

   @Override
   public void focusLost(FocusEvent event) {
      releaseStop();
   }

   @Override
   public void focusGained(FocusEvent event) {
   }

   private void releaseStop() {
      if(stopDown) stop.accept(false);
      stopDown = false;
   }
}
