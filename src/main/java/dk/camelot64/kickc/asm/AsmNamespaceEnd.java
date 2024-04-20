package dk.camelot64.kickc.asm;

/** #820/1 - The end of a namespace scope (for an .asm library and other assembler level encapsulation purposes) */
public class AsmNamespaceEnd extends AsmLine {

   public AsmNamespaceEnd() {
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
      return "} // namespace";
   }

   @Override
   public String toString() {
      return getAsm();
   }

}
