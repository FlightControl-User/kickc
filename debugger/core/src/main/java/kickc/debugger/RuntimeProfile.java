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
   /** Only this built-in profile uses the selectable flat RT processor. */
   static final RuntimeProfile RT = new RuntimeProfile("rt", "RT", RtBackend::new);

   /** Optional machines register a provider with ServiceLoader. Construct Swing views lazily on the EDT. */
   public interface Provider {
      RuntimeProfile create(Preferences preferences);

      /** A single module can supply a family of individually selectable models. */
      default List<RuntimeProfile> createAll(Preferences preferences) {
         return List.of(create(preferences));
      }
   }

   public record View(String name, Docking.Slot slot, JComponent content) {}

   protected final String id;
   final String title;
   final DebugBackend.Factory factory;

   protected RuntimeProfile(String id, String title, DebugBackend.Factory factory) {
      this.id = id;
      this.title = title;
      this.factory = factory;
   }

   @Override public String toString() { return title; }
   /** Profiles sharing a menu also share the configuration actions of their first profile. */
   protected String family() { return null; }
   /** Optional submenu for additional configurations beyond the family's toolbar presets. */
   protected String subgroup() { return null; }
   /** Several hardware profiles can run programs built for the same KickC target. */
   protected String compilerTarget() { return id; }
   protected String displayName() { return "RT display"; }
   protected int displayPixelHeight() { return 1; }
   protected String keyboardHint() { return "Click to send keys to the program. Hold Escape for RUN/STOP."; }
   protected boolean capturesTab() { return false; }
   /** A machine may support both firmware boot and ordinary KickC PRGs. */
   protected boolean bootsFirmware() { return false; }
   /** Select the native binary loader for machines outside the KickC PRG toolchain. */
   protected boolean nativePrograms() { return false; }
   protected List<String> nativeExtensions() { return List.of("s19", "srec", "mot", "prg", "bin"); }
   protected List<View> views() { return List.of(); }
   protected void update(DebugBackend.Devices devices) {}
   /** Optional display to reveal once when firmware changes video output. */
   protected String displayTransition(DebugBackend.Devices devices) { return null; }
   protected void configure(JMenu menu) {}

   protected KeyAdapter keyboard(Consumer<Consumer<DebugBackend>> send) {
      return new CbmKeyboard(key -> send.accept(target -> target.enqueueKey(key)),
            pressed -> send.accept(target -> target.setStopPressed(pressed)));
   }
}
