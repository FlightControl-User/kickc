package kickc.debugger.c128;

import kickc.debugger.RuntimeProfile;

import java.util.List;
import java.util.prefs.Preferences;

import static kickc.debugger.c128.C128Profile.Boot.*;

/** Both settings of the 40/80 DISPLAY key use the same firmware directory. */
public final class C128ProfileProvider implements RuntimeProfile.Provider {
   @Override public RuntimeProfile create(Preferences preferences) {
      return new C128Profile(preferences, false, BASIC);
   }

   @Override public List<RuntimeProfile> createAll(Preferences preferences) {
      return List.of(create(preferences), new C128Profile(preferences, true, BASIC),
            new C128Profile(preferences, false, C64),
            new C128Profile(preferences, false, Z80), new C128Profile(preferences, true, Z80));
   }
}
