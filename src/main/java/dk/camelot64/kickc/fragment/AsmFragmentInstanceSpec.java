package dk.camelot64.kickc.fragment;

import dk.camelot64.kickc.fragment.signature.AsmFragmentBindings;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignature;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr;
import dk.camelot64.kickc.fragment.signature.AsmFragmentSignatureExpr.*;
import dk.camelot64.kickc.model.ConstantNotLiteral;
import dk.camelot64.kickc.model.Program;
import dk.camelot64.kickc.model.statements.Statement;
import dk.camelot64.kickc.model.types.SymbolType;
import dk.camelot64.kickc.model.types.SymbolTypeIntegerFixed;
import dk.camelot64.kickc.model.values.ConstantChar;
import dk.camelot64.kickc.model.values.ConstantInteger;
import dk.camelot64.kickc.model.values.ConstantLiteral;
import dk.camelot64.kickc.model.values.ConstantValue;
import dk.camelot64.kickc.model.values.ScopeRef;
import dk.camelot64.kickc.model.values.Value;

import java.util.*;

/**
 * A fragment specification generated from a {@link Statement} used to load/synthesize an {@link AsmFragmentInstance} for creating ASM code for the statement
 */
public class AsmFragmentInstanceSpec {

   /**
    * The symbol table.
    */
   private Program program;

   /**
    * The string signature/name of the fragment template.
    */
   private String signature;

   /**
    * The typed fragment signature object. Preserved for use by the table-driven generator.
    * See [FRAG-INTEGRATION].
    */
   private AsmFragmentSignature typedSignature;

   /**
    * Binding of named values in the fragment to values (constants, variables, ...) .
    */
   private Map<String, Value> bindings;

   /**
    * The scope containing the fragment. Used when referencing symbols defined in other scopes.
    */
   private ScopeRef codeScopeRef;

   /**
    * Creates an asm fragment instance specification.
    *
    * @param program The symbol table
    * @param signature The fragment signature.
    * @param bindings Binding of named values in the fragment to values (constants, variables, ...)
    * @param codeScopeRef The scope containing the fragment. Used when referencing symbols defined in other scopes.
    */
   public AsmFragmentInstanceSpec(Program program, AsmFragmentSignature signature, AsmFragmentBindings bindings, ScopeRef codeScopeRef) {
      this.program = program;
      this.signature = signature.getName();
      this.typedSignature = signature;
      this.bindings = bindings.variables;
      this.codeScopeRef = codeScopeRef;
   }


   public String getSignature() {
      return signature;
   }

   /**
    * Get the typed fragment signature object, if available.
    * @return The typed signature, or null if not preserved
    */
   public AsmFragmentSignature getTypedSignature() {
      return typedSignature;
   }

   public Program getProgram() {
      return program;
   }

   public Map<String, Value> getBindings() {
      return bindings;
   }

   public ScopeRef getCodeScope() {
      return codeScopeRef;
   }

   /** When iterating variations this is iterates the potential types for the constant value. */
   private Iterator<SymbolTypeIntegerFixed> variationIterator;

   /** The name of the current variation in the bindings. */
   private String variationCurrentName;

   /**
    * Does any more variations of the ASM fragment instance specification exist?
    * Variations are used for finding the right fragment to use for constant numbers.
    * For instance the number 1000 can be represented as several types (unsigned/signed word/dword).
    *
    * @return true if more variations exits
    */
   public boolean hasNextVariation() {
      if(variationIterator == null) {
         // Look for variations
         // TODO Currently only one iterable constant value is handled - add support for multiple iterable constant values!
         for(String name : bindings.keySet()) {
            if(name.matches("v..c[1-9]")) {
               // Found a constant value that may be multi-typed
               Value value = bindings.get(name);
               if(value instanceof ConstantValue) {
                  ConstantLiteral constantLiteral = null;
                  try {
                     constantLiteral = ((ConstantValue) value).calculateLiteral(program.getScope());
                  } catch (ConstantNotLiteral e) {
                     // ignore
                  }
                  Long constIntValue = null;
                  if(constantLiteral instanceof ConstantInteger) {
                     constIntValue = ((ConstantInteger) constantLiteral).getValue();
                  } else if(constantLiteral instanceof ConstantChar) {
                     constIntValue = ((ConstantChar) constantLiteral).getInteger();
                  }
                  if(constIntValue != null) {
                     List<SymbolTypeIntegerFixed> types = getVariationTypes(constIntValue);
                     if(types.size() > 1) {
                        // The original type need not be the narrowest type.
                        types.removeIf(type -> name.startsWith(AsmFragmentBindings.getTypePrefix(type)));
                        variationIterator = types.iterator();
                        variationCurrentName = name;
                     }
                  }
               }
            }
         }
         // If no variations exist add empty iterator
         if(variationIterator == null) {
            List<SymbolTypeIntegerFixed> empty = new ArrayList<>();
            variationIterator = empty.iterator();
         }
      }
      return variationIterator.hasNext();
   }

   /**
    * Find any fixed integer types that can contain the passed integer value
    *
    * @param value the value to examine
    * @return All fixed size integer types capable of representing the passed value
    */
   public static List<SymbolTypeIntegerFixed> getVariationTypes(Long value) {
      ArrayList<SymbolTypeIntegerFixed> potentialTypes = new ArrayList<>();
      for(SymbolTypeIntegerFixed typeInteger : SymbolTypeIntegerFixed.getIntegerFixedTypes()) {
         if(typeInteger.contains(value)) {
            potentialTypes.add(typeInteger);
         }
      }
      return potentialTypes;
   }


   /**
    * Updates the ASM fragment instance specification to the next available variation.
    * If no more variations exist the ASM fragment instance specification will become unusable.
    */
   public void nextVariation() {
      if(hasNextVariation()) {
         SymbolType nextVariationValue = variationIterator.next();
         // Find the next name
         String variationConstName = "c" + variationCurrentName.substring(variationCurrentName.length() - 1);
         String variationNextName = AsmFragmentBindings.getTypePrefix(nextVariationValue) + variationConstName;
         // Update bindings
         Value constValue = bindings.get(variationCurrentName);
         bindings.remove(variationCurrentName);
         bindings.put(variationNextName, constValue);
         // Binary.getName() omits grouping, so parsing a renamed string can change the expression.
         var replacement = new Variable(variationNextName, nextVariationValue);
         typedSignature = new ConstantVariation(variationCurrentName, replacement).apply(typedSignature);
         signature = typedSignature.getName();
         variationCurrentName = variationNextName;
      } else {
         this.typedSignature = null;
         this.signature = "no-more-variations";
         this.bindings = new LinkedHashMap<>();
      }
   }

   /** Retype the constant wherever it occurs, retaining the original operators and grouping. */
   private record ConstantVariation(String name, Variable replacement) {
      AsmFragmentSignature apply(AsmFragmentSignature sig) {
         if(sig instanceof AsmFragmentSignature.Assignment a)
            return new AsmFragmentSignature.Assignment(rewrite(a.getLValue()), rewrite(a.getRValue()));
         if(sig instanceof AsmFragmentSignature.ConditionalJump j)
            return new AsmFragmentSignature.ConditionalJump(rewrite(j.getCondition()), j.getLabel());
         if(sig instanceof AsmFragmentSignature.Call c)
            return new AsmFragmentSignature.Call(rewrite(c.getProcedure()));
         if(sig instanceof AsmFragmentSignature.ExprSideEffect e)
            return new AsmFragmentSignature.ExprSideEffect(rewrite(e.getExpr()));
         return sig;
      }

      private AsmFragmentSignatureExpr rewrite(AsmFragmentSignatureExpr expr) {
         if(expr instanceof Variable v && name.equals(v.getName())) return replacement;
         if(expr instanceof Binary b) return new Binary(b.getOperator(), rewrite(b.getLeft()), rewrite(b.getRight()));
         if(expr instanceof Unary u) return new Unary(u.getOperator(), rewrite(u.getOperand()));
         if(expr instanceof Par p) return new Par(rewrite(p.getInner()));
         if(expr instanceof DerefIdx i) return new DerefIdx(rewrite(i.getPointer()), rewrite(i.getIndex()));
         if(expr instanceof DerefSimple d) return new DerefSimple(rewrite(d.getPointer()));
         if(expr instanceof Memcpy c) return new Memcpy(rewrite(c.getSource()), rewrite(c.getSize()));
         if(expr instanceof Memset m) return new Memset(rewrite(m.getSize()));
         if(expr instanceof Makelong4 m)
            return new Makelong4(rewrite(m.getByte0()), rewrite(m.getByte1()), rewrite(m.getByte2()), rewrite(m.getByte3()));
         if(expr instanceof StackIdx i) return new StackIdx(i.getType(), rewrite(i.getStructTypeSize()), rewrite(i.getOffset()));
         if(expr instanceof StackPush p) return new StackPush(p.getType(), rewrite(p.getStructTypeSize()));
         if(expr instanceof StackPull p) return new StackPull(p.getType(), rewrite(p.getStructTypeSize()));
         return expr;
      }
   }

   @Override
   public String toString() {
      StringBuilder str = new StringBuilder();
      str.append(signature).append("(");
      str.append(codeScopeRef).append(":: ");
      for(String bound : bindings.keySet()) {
         str.append(bound).append("=").append(bindings.get(bound).toString(getProgram())).append(" ");
      }
      str.append(") ");
      return str.toString();
   }

   @Override
   public boolean equals(Object o) {
      if(this == o) return true;
      if(o == null || getClass() != o.getClass()) return false;
      AsmFragmentInstanceSpec that = (AsmFragmentInstanceSpec) o;
      return
            Objects.equals(signature, that.signature) &&
            Objects.equals(bindings, that.bindings) &&
            Objects.equals(codeScopeRef, that.codeScopeRef);
   }

   @Override
   public int hashCode() {
      return Objects.hash(signature, bindings, codeScopeRef);
   }
}
