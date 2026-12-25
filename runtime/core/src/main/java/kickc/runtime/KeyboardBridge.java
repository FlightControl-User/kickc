package kickc.runtime;

import javax.swing.ButtonGroup;
import javax.swing.JMenu;
import javax.swing.JRadioButtonMenuItem;
import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.util.Objects;
import java.util.function.Consumer;

/** Shared host input for runtime displays. Each board supplies its own key handling. */
public abstract class KeyboardBridge extends KeyAdapter implements FocusListener {
   private KeyboardLayout layout;
   private JoystickBridge joysticks;
   private boolean captured;

   protected KeyboardBridge() { this(KeyboardLayout.preferred()); }
   protected KeyboardBridge(KeyboardLayout layout) { this.layout = Objects.requireNonNull(layout); }

   public final KeyboardLayout layout() { return layout; }

   public final void setLayout(KeyboardLayout next) {
      if(layout != Objects.requireNonNull(next)) {
         // A release may use a different key code once the host layout changes.
         resetKeys();
         layout = next;
      }
   }

   protected final char printable(KeyEvent event) { return layout.printable(event); }

   public final JoystickBridge joysticks() { return joysticks; }

   public final void setJoysticks(JoystickBridge bridge) {
      if(joysticks == bridge) return;
      if(joysticks != null) joysticks.close();
      joysticks = bridge;
   }

   /** Capture joystick keys before they reach PETSCII or the machine's keyboard matrix. */
   @Override public final void keyPressed(KeyEvent event) {
      captured = joysticks != null && joysticks.press(event, layout);
      if(captured) event.consume();
      else pressKey(event);
   }

   @Override public final void keyTyped(KeyEvent event) {
      if(captured) event.consume();
      else typeKey(event);
   }

   @Override public final void keyReleased(KeyEvent event) {
      captured = false;
      if(joysticks != null && joysticks.release(event)) event.consume();
      else releaseKey(event);
   }

   protected abstract void pressKey(KeyEvent event);
   protected abstract void releaseKey(KeyEvent event);
   protected void typeKey(KeyEvent event) {}
   protected abstract void releaseKeys();

   private void resetKeys() {
      captured = false;
      if(joysticks != null) joysticks.releaseKeys();
      releaseKeys();
   }

   @Override public final void focusGained(FocusEvent event) {
      if(joysticks != null) joysticks.focusGained();
   }

   @Override public final void focusLost(FocusEvent event) {
      if(joysticks != null) joysticks.release();
      captured = false;
      releaseKeys();
   }

   public static JMenu layoutMenu(Consumer<KeyboardLayout> change) {
      return layoutMenu(KeyboardLayout.preferred(), change);
   }

   static JMenu layoutMenu(KeyboardLayout selected, Consumer<KeyboardLayout> change) {
      JMenu menu = new JMenu("Keyboard layout");
      ButtonGroup group = new ButtonGroup();
      for(var layout : KeyboardLayout.values()) {
         var item = new JRadioButtonMenuItem(layout.label, layout == selected);
         group.add(item);
         menu.add(item);
         item.addActionListener(event -> {
            layout.remember();
            change.accept(layout);
         });
      }
      return menu;
   }
}
