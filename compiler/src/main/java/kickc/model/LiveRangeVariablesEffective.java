package kickc.model;

import kickc.model.statements.Statement;
import kickc.model.values.VariableRef;
import kickc.passes.Pass2AliasElimination;

import java.util.*;

public interface LiveRangeVariablesEffective {

   Collection<VariableRef> getAliveEffective(Statement statement);

   AliveCombinations getAliveCombinations(Statement statement);

   String getSizeInfo();

   /**
    * Combinations of variables effectively alive at a specific statement.
    */
   interface AliveCombinations {

      /**
       * Get all effective alive combinations for a specific statement.
       * @return All effective alive combinations
       */
      Collection<AliveCombination> getAll();

   }

   /** An alive combination at a specific statement */
   interface AliveCombination {

      Collection<VariableRef> getEffectiveAliveAtStmt();

      Pass2AliasElimination.Aliases getEffectiveAliasesAtStmt();

      String toString(Program program);
   }

}
