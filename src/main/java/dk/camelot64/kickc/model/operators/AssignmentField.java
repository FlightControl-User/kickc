package dk.camelot64.kickc.model.operators;

import java.util.List;

/** A byte or word field of a little-endian value. Offset and width are in bytes. */
public record AssignmentField(OperatorUnary read, OperatorBinary write, int offset, int width) {

   private static final List<AssignmentField> FIELDS = List.of(
         new AssignmentField(Operators.BYTE0, Operators.SET_BYTE0, 0, 1),
         new AssignmentField(Operators.BYTE1, Operators.SET_BYTE1, 1, 1),
         new AssignmentField(Operators.BYTE2, Operators.SET_BYTE2, 2, 1),
         new AssignmentField(Operators.BYTE3, Operators.SET_BYTE3, 3, 1),
         new AssignmentField(Operators.WORD0, Operators.SET_WORD0, 0, 2),
         new AssignmentField(Operators.WORD1, Operators.SET_WORD1, 2, 2));

   public static AssignmentField forRead(Operator op) {
      for(AssignmentField field : FIELDS)
         if(field.read.equals(op))
            return field;
      return null;
   }

   public static AssignmentField forWrite(Operator op) {
      for(AssignmentField field : FIELDS)
         if(field.write.equals(op))
            return field;
      return null;
   }

   public boolean fits(int bytes) {
      return offset + width <= bytes;
   }
}
