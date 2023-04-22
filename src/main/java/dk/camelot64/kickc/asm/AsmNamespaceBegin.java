package dk.camelot64.kickc.asm;

/** The beginning of a namespace scope (for an .asm library and other assembler level encapsulation purposes) */
public class AsmNamespaceBegin extends AsmLine {

   private String namespace;

   public AsmNamespaceBegin(String namespace) {
      this.namespace = namespace;
   }

   public String getNamespace() {
      return namespace;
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
      return ".namespace " + namespace + " {";
   }

   @Override
   public String toString() {
      return getAsm();
   }

}
