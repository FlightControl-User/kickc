package kickc.debugger.vic20;

import kickc.debugger.RuntimeProfile;
import kickc.runtime.vic20.Vic20Model;

import java.util.List;
import java.util.prefs.Preferences;

/** Profiles use the runtime's canonical IDs so workspace files preserve every expansion block. */
public final class Vic20ProfileProvider implements RuntimeProfile.Provider {
   @Override public RuntimeProfile create(Preferences preferences) {
      return new Vic20Profile(Vic20Model.PAL, preferences);
   }

   @Override public List<RuntimeProfile> createAll(Preferences preferences) {
      return Vic20Model.all().stream().<RuntimeProfile>map(model -> new Vic20Profile(model, preferences)).toList();
   }
}
