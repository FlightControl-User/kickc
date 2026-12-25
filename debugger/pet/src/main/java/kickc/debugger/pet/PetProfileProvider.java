package kickc.debugger.pet;

import kickc.debugger.RuntimeProfile;
import kickc.runtime.pet.PetModel;

import java.util.Arrays;
import java.util.List;
import java.util.prefs.Preferences;
import java.util.stream.Stream;

/** Model selection is independent of firmware installation. Only opening a PRG loads ROMs. */
public final class PetProfileProvider implements RuntimeProfile.Provider {
   @Override public RuntimeProfile create(Preferences preferences) {
      return new PetProfile(PetModel.PET8032, preferences);
   }

   @Override public List<RuntimeProfile> createAll(Preferences preferences) {
      return Stream.concat(Arrays.stream(PetModel.values()).<RuntimeProfile>map(model -> new PetProfile(model, preferences)),
            Stream.of(new PetProfile(preferences))).toList();
   }
}
