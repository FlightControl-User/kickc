package kickc.model.values;

import kickc.model.Program;

/** An unresolved forward variable reference.
 * Created in {@link kickc.passes.Pass0GenerateStatementSequence}.
 * Resolved in {@link kickc.passes.Pass1ResolveForwardReferences}.
 * After this point they are never present in the program.
 * */
public class ForwardVariableRef extends SymbolVariableRef implements LValue {

   /** The referenced unresolved variable name. */
   private String name;

   public ForwardVariableRef(String name) {
      super(name);
      this.name = name;
   }

   public String getName() {
      return name;
   }

   @Override
   public String toString(Program program) {
      return name;
   }
}
