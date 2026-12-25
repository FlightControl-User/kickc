package kickc.runtime;

import java.awt.event.KeyEvent;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

/** Host key translation shared by the RT screen and KickC-Debug. */
public final class CbmKeyboard extends KeyboardBridge {
   private final IntConsumer enqueue;
   private final Consumer<Boolean> stop;
   private boolean stopDown;
   private boolean handledPress;

   public CbmKeyboard(IntConsumer enqueueKey, Consumer<Boolean> setStopPressed) {
      this(enqueueKey, setStopPressed, KeyboardLayout.preferred());
   }

   public CbmKeyboard(IntConsumer enqueueKey, Consumer<Boolean> setStopPressed, KeyboardLayout layout) {
      super(layout);
      enqueue = enqueueKey;
      stop = setStopPressed;
   }

   private boolean shortcut(KeyEvent event) {
      return event.isMetaDown() || ((event.isControlDown() || event.isAltDown()) && !layout().altGr(event));
   }

   private int petscii(KeyEvent event) {
      char ch = printable(event);
      if(ch == '£') return 0x5c;
      if(ch >= 'a' && ch <= 'z') ch = Character.toUpperCase(ch);
      return ch >= ' ' && ch <= '_' ? ch : 0;
   }

   @Override
   protected void typeKey(KeyEvent event) {
      // AWT normally sends both pressed and typed. Composed text may arrive on its own.
      if(handledPress) {
         handledPress = false;
         event.consume();
      } else if(!shortcut(event)) {
         int key = petscii(event);
         if(key != 0) {
            enqueue.accept(key);
            event.consume();
         }
      }
   }

   @Override
   protected void pressKey(KeyEvent event) {
      handledPress = false;
      if(shortcut(event)) return;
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
         case KeyEvent.VK_F1, KeyEvent.VK_F3, KeyEvent.VK_F5, KeyEvent.VK_F7 ->
               0x85 + (event.getKeyCode() - KeyEvent.VK_F1) / 2 + (event.isShiftDown() ? 4 : 0);
         case KeyEvent.VK_F2, KeyEvent.VK_F4, KeyEvent.VK_F6, KeyEvent.VK_F8 ->
               0x89 + (event.getKeyCode() - KeyEvent.VK_F2) / 2;
         default -> petscii(event);
      };
      if(key != 0) {
         handledPress = true;
         enqueue.accept(key);
         event.consume();
      }
   }

   @Override
   protected void releaseKey(KeyEvent event) {
      handledPress = false;
      if(event.getKeyCode() == KeyEvent.VK_ESCAPE) releaseStop();
   }

   @Override
   protected void releaseKeys() {
      handledPress = false;
      releaseStop();
   }

   private void releaseStop() {
      if(stopDown) stop.accept(false);
      stopDown = false;
   }
}
