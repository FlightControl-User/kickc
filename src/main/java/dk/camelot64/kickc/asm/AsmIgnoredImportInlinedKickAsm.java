package dk.camelot64.kickc.asm;

/** A label / jump target */
public class AsmIgnoredImportInlinedKickAsm extends AsmLine {

   private String identifier;
   private AsmInlineKickAsm body;

   public AsmIgnoredImportInlinedKickAsm(String identifier, AsmInlineKickAsm body) {
      if(identifier != null)
         this.identifier = new AsmIdentifier(identifier).getAsm();
      this.body = body;
   }

   public long getLineCount() {
      return body.getLineCount() + 2;
   }

   @Override
   public int getLineBytes() {
      return body.getLineBytes();
   }

   @Override
   public double getLineCycles() {
      return body.getLineCycles();
   }

   @Override
   public String getAsm() {
      StringBuilder asm = new StringBuilder();
      asm.append("#if !__asm_import__").append(identifier).append("__\n");
      asm.append(body);
      asm.append("#endif\n");
      return asm.toString();
   }

   @Override
   public String toString() {
      return getAsm();
   }
}
