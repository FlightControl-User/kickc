package kickc.passes.calcs;

import kickc.model.ControlFlowBlock;
import kickc.model.Graph;
import kickc.model.PhiTransitions;
import kickc.model.Program;
import kickc.model.values.LabelRef;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Generate phi-transitions for all phi-block transitions
 */
public class PassNCalcPhiTransitions extends PassNCalcBase<Map<LabelRef, PhiTransitions>> {

   public PassNCalcPhiTransitions(Program program) {
      super(program);
   }

   @Override
   public Map<LabelRef, PhiTransitions> calculate() {
      LinkedHashMap<LabelRef, PhiTransitions> phiTransitions = new LinkedHashMap<>();
      for(var block : getGraph().getAllBlocks()) {
         PhiTransitions blockTransitions = new PhiTransitions(getProgram(), block);
         phiTransitions.put(block.getLabel(), blockTransitions);
      }
      return phiTransitions;
   }


}
