package kickc.debugger;

import kickc.ide.ui.Docking;

import kickc.runtime.CbmKeyboard;
import javax.swing.*;
import java.awt.event.KeyAdapter;
import java.util.List;
import java.util.function.Consumer;
import java.util.prefs.Preferences;

/** The backend factory and its Swing views belong to the same runtime selection. */
public class RuntimeProfile {
   /** Optional machines register a provider with ServiceLoader. Construct Swing views lazily on the EDT. */
   public interface Provider {
      RuntimeProfile create(Preferences preferences);
   }

   public record View(String name, Docking.Slot slot, JComponent content) {}

   final String id;
   final String title;
   final DebugBackend.Factory factory;

   protected RuntimeProfile(String id, String title, DebugBackend.Factory factory) {
      this.id = id;
      this.title = title;
      this.factory = factory;
   }

   @Override public String toString() { return title; }
   protected String displayName() { return "RT display"; }
   protected List<View> views() { return List.of(); }
   protected void update(DebugBackend.Devices devices) {}
   protected void configure(JMenu menu) {}

   protected KeyAdapter keyboard(Consumer<Consumer<DebugBackend>> send) {
      return new CbmKeyboard(key -> send.accept(target -> target.enqueueKey(key)),
            pressed -> send.accept(target -> target.setStopPressed(pressed)));
   }
}
