package kickc.debugger.cbm2;

import kickc.debugger.RuntimeProfile;
import kickc.runtime.cbm2.Cbm2Model;

import java.util.Arrays;
import java.util.List;
import java.util.prefs.Preferences;

public final class Cbm2ProfileProvider implements RuntimeProfile.Provider {
   @Override public RuntimeProfile create(Preferences preferences) {
      return new Cbm2Profile(Cbm2Model.CBM610, preferences);
   }

   @Override public List<RuntimeProfile> createAll(Preferences preferences) {
      return Arrays.stream(Cbm2Model.values()).<RuntimeProfile>map(model -> new Cbm2Profile(model, preferences)).toList();
   }
}
