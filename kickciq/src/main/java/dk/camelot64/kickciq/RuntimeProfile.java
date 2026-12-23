package dk.camelot64.kickciq;

import dk.camelot64.kickc.runtime.CbmKeyboard;
import javax.swing.*;
import java.awt.event.KeyAdapter;
import java.util.List;
import java.util.function.Consumer;

/** The backend factory and its Swing views belong to the same runtime selection. */
class RuntimeProfile {
   record View(String name, Docking.Slot slot, JComponent content) {}

   final String id;
   final String title;
   final DebugBackend.Factory factory;

   RuntimeProfile(String id, String title, DebugBackend.Factory factory) {
      this.id = id;
      this.title = title;
      this.factory = factory;
   }

   @Override public String toString() { return title; }
   String displayName() { return "RT display"; }
   List<View> views() { return List.of(); }
   void update(DebugBackend.Devices devices) {}
   void configure(JMenu menu) {}

   KeyAdapter keyboard(Consumer<Consumer<DebugBackend>> send) {
      return new CbmKeyboard(key -> send.accept(target -> target.enqueueKey(key)),
            pressed -> send.accept(target -> target.setStopPressed(pressed)));
   }
}
