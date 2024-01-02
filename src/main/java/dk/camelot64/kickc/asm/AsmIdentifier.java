package dk.camelot64.kickc.asm;

/**
 * Provide a string and handle the bridge between kickasm and the external world.
 * This class was created to support file names (.c and .h file names) to
 * be used to define .asm library names. For this, the file names may not contain any
 * illegal kickasm characters!
 */
public class AsmIdentifier extends AsmLine {

   private String identifier;

   public AsmIdentifier(String identifier) {
      this.identifier = identifier;
   }

   public String getIdentifier() {
      return identifier;
   }

   public void setIdentifier(String identifier) {
      this.identifier = identifier;
   }

   @Override
   public int getLineBytes() {
      return 0;
   }

   @Override
   public double getLineCycles() {
      return 0;
   }

   @Override
   /**
    * Returns a legal kickasm identifier string, replacing any
    * illegal kickasm identifier character with an _.
    * @return the kickasm identifier version of the string.
    */
   public String getAsm() {
      return identifier != null ? identifier.replace("-","_") : null;
   }

   /**
    * Returns the string as was given, without any
    * illegal kickasm identifier character replacement.
    * @return The original string given.
    */
   public String toString() {
      return identifier != null ? identifier : null;
   }
}
