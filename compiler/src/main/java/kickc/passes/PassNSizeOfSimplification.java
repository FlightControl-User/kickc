package kickc.passes;

import kickc.model.CompileError;
import kickc.model.ConstantNotLiteral;
import kickc.model.Program;
import kickc.model.iterator.ProgramValue;
import kickc.model.iterator.ProgramValueIterator;
import kickc.model.operators.Operators;
import kickc.model.statements.StatementAssignment;
import kickc.model.symbols.Variable;
import kickc.model.types.SymbolType;
import kickc.model.types.SymbolTypePointer;
import kickc.model.values.ConstantArrayList;
import kickc.model.values.ConstantBinary;
import kickc.model.values.ConstantInteger;
import kickc.model.values.ConstantLiteral;
import kickc.model.values.ConstantRef;
import kickc.model.values.ConstantString;
import kickc.model.values.ConstantUnary;
import kickc.model.values.ConstantValue;
import kickc.model.values.SymbolVariableRef;
import kickc.passes.utils.SizeOfConstants;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Simplifies sizeof() operators whenever the expression is constant
 */
public class PassNSizeOfSimplification extends Pass2SsaOptimization {

   public PassNSizeOfSimplification(Program program) {
      super(program);
   }

   @Override
   public boolean step() {
      AtomicBoolean modified = new AtomicBoolean(false);

      for(var statement : getGraph().getAllStatements()) {
         if(statement instanceof StatementAssignment assignment) {
            if(Operators.SIZEOF.equals(assignment.getOperator())) {
               if(assignment.getrValue2() instanceof SymbolVariableRef symbolRef) {
                  Variable symbolVar = (Variable) getProgramScope().getSymbol(symbolRef);
                  SymbolType symbolType = symbolVar.getType();
                  if(!(symbolVar.isArray())) {
                     getLog().append("Resolving sizeof() " + assignment.toString(getProgram(), false));
                     ConstantRef sizeOfConstantVar = SizeOfConstants.getSizeOfConstantVar(getProgramScope(), symbolType);
                     assignment.setrValue2(sizeOfConstantVar);
                     assignment.setOperator(null);
                     modified.set(true);
                  }
               }
            }
         }
      }

      ProgramValueIterator.execute(getProgram(), (programValue, currentStmt, stmtIt, currentBlock) -> {
               if(programValue.get() instanceof ConstantUnary unary) {
                  if(unary.getOperator().equals(Operators.SIZEOF)) {
                     ConstantValue operand = unary.getOperand();
                     resolveConstantSizeOf(modified, programValue, unary, operand);
                  }
               }
            }
      );

      return modified.get();
   }

   public void resolveConstantSizeOf(AtomicBoolean modified, ProgramValue programValue, ConstantUnary unary, ConstantValue operand) {
      if(operand instanceof ConstantRef) {
         Variable constant = getProgramScope().getConstant((ConstantRef) operand);
         SymbolType symbolType = constant.getType();
         if(constant.isArray() && symbolType instanceof SymbolTypePointer arrayType) {
            ConstantValue arraySize = constant.getArraySize();
            if(arraySize!=null) {
               getLog().append("Resolving array sizeof() " + unary.toString(getProgram()));
               ConstantRef sizeOfConstantVar = SizeOfConstants.getSizeOfConstantVar(getProgramScope(), arrayType.getElementType());
               programValue.set(new ConstantBinary(arraySize, Operators.MULTIPLY, sizeOfConstantVar));
               modified.set(true);
            } else if(constant.getInitValue() instanceof ConstantArrayList) {
               getLog().append("Resolving array sizeof() " + unary.toString(getProgram()));
               int size = ((ConstantArrayList) constant.getInitValue()).getElements().size();
               ConstantRef sizeOfConstantVar = SizeOfConstants.getSizeOfConstantVar(getProgramScope(), arrayType.getElementType());
               programValue.set(new ConstantBinary(new ConstantInteger((long) size), Operators.MULTIPLY, sizeOfConstantVar));
               modified.set(true);
            } else {
               // Try to calculate the literal to check if it is a string
               ConstantLiteral<?> stringLiteral = null;
               try {
                  stringLiteral = constant.getInitValue().calculateLiteral(getProgram().getScope());
               } catch(ConstantNotLiteral e) {
                  // Ignore
               }
               if(stringLiteral instanceof ConstantString constString) {
                  int length = constString.getStringLength();
                  getLog().append("Resolving string sizeof() " + unary.toString(getProgram()));
                  ConstantRef sizeOfChar = SizeOfConstants.getSizeOfConstantVar(getProgramScope(), SymbolType.BYTE);
                  programValue.set(new ConstantBinary(new ConstantInteger((long) length), Operators.MULTIPLY, sizeOfChar));
                  modified.set(true);
               } else {
                  throw new CompileError("Not implemented!");
               }
            }
         } else if(symbolType instanceof SymbolTypePointer ){
            getLog().append("Resolving sizeof() " + unary.toString(getProgram()));
            ConstantRef sizeOfConstantVar = SizeOfConstants.getSizeOfConstantVar(getProgramScope(), symbolType);
            programValue.set(sizeOfConstantVar);
            modified.set(true);
         } else {
            getLog().append("Resolving sizeof() " + unary.toString(getProgram()));
            ConstantLiteral<?> literal = operand.calculateLiteral(getProgram().getScope());
            SymbolType constType = literal.getType(getProgram().getScope());
            ConstantRef sizeOfConstantVar = SizeOfConstants.getSizeOfConstantVar(getProgramScope(), constType);
            programValue.set(sizeOfConstantVar);
            modified.set(true);
         }
      } else {
         getLog().append("Resolving sizeof() " + unary.toString(getProgram()));
         ConstantLiteral<?> literal = operand.calculateLiteral(getProgram().getScope());
         SymbolType constType = literal.getType(getProgram().getScope());
         ConstantRef sizeOfConstantVar = SizeOfConstants.getSizeOfConstantVar(getProgramScope(), constType);
         programValue.set(sizeOfConstantVar);
         modified.set(true);
      }
   }

}
