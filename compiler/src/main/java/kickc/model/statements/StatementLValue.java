package kickc.model.statements;

import kickc.model.values.LValue;

/**
 * Single Static Assignment Form Statement with an LValue - that is a statement assigning a value to a variable.
 */
public interface StatementLValue extends Statement {

   LValue getlValue();

   void setlValue(LValue lValue);

   boolean isInitialAssignment();

   void setInitialAssignment(boolean initialAssignment);

}
