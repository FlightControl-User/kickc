package dk.camelot64.kickc.asm;

/** The end of a scope */
public class AsmImportOnce extends AsmLine {

   public AsmImportOnce() {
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
   public String getAsm() {
      return "#importonce";
   }

   @Override
   public String toString() {
      return getAsm();
   }

}
