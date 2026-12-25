package kickc.debugger.c64;

import kickc.debugger.DebugBackend;
import kickc.runtime.c64.C64Audio;
import kickc.runtime.c64.C64Keyboard;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.prefs.Preferences;

import static kickc.ide.ui.Docking.Slot.*;

/** VIC-II, SID and CIA views shared by the C64 and C128. */
public abstract class PalProfile<T extends PalTarget<?>> extends PalMachineProfile<T> {
   private C64Graphics graphics;
   private C64Monitors monitors;
   private List<View> views;

   protected PalProfile(String id, String title, String machine, Class<T> targetType, Preferences preferences,
                        C64Audio.Controls playback, DebugBackend.Factory factory) {
      super(id, title, machine, targetType, preferences, playback, factory);
   }

   protected abstract void addMachineViews(List<View> views);
   protected abstract String processorName();

   @Override protected final List<View> views() {
      if(views == null) {
         graphics = new C64Graphics();
         monitors = new C64Monitors(playback, processorName());
         var items = new ArrayList<View>();
         addMachineViews(items);
         items.add(new View("Sprites", DISPLAY, graphics.sprites()));
         items.add(new View("Bitmap", DISPLAY, graphics.bitmap()));
         items.add(new View("Character map", DISPLAY, graphics.characters()));
         items.add(new View("Sound monitor", STACK, monitors.sound()));
         items.add(new View("Interrupt monitor", CPU, monitors.interrupts()));
         views = List.copyOf(items);
      }
      return views;
   }

   protected final void updatePal(C64Snapshot data) {
      graphics.update(data);
      monitors.update(data);
   }

   @Override protected C64Keyboard keyboardSwitches(Consumer<Consumer<T>> input) {
      return new C64Keyboard(
            (column, row, down) -> input.accept(target -> target.key(column, row, down)),
            down -> input.accept(target -> target.restoreKey(down)));
   }
}
