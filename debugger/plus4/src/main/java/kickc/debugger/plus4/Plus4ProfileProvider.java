package kickc.debugger.plus4;

import kickc.debugger.RuntimeProfile;
import kickc.runtime.plus4.Plus4Model;

import java.util.List;
import java.util.prefs.Preferences;

/** Offer both compiler targets even before the user installs firmware. */
public final class Plus4ProfileProvider implements RuntimeProfile.Provider {
   @Override public RuntimeProfile create(Preferences preferences) {
      return new Plus4Profile(Plus4Model.PLUS4, preferences);
   }

   @Override public List<RuntimeProfile> createAll(Preferences preferences) {
      return List.of(create(preferences), new Plus4Profile(Plus4Model.C16, preferences));
   }
}
