package kickc.model.values;

import kickc.model.Program;


/** Any value (variable, constant, label) */
public interface Value {
   String toString(Program program);
}
