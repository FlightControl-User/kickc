package kickc.debugger.c64;

import kickc.debugger.RuntimeProfile;

import java.util.prefs.Preferences;

/** Registers the C64 with KickC-Debug when this module is on the class path. */
public final class C64ProfileProvider implements RuntimeProfile.Provider {
   @Override public RuntimeProfile create(Preferences preferences) {
      return new C64Profile(preferences);
   }
}
