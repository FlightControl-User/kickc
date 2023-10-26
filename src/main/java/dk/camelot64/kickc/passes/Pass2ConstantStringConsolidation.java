package dk.camelot64.kickc.passes;

import dk.camelot64.kickc.model.Program;
import dk.camelot64.kickc.model.symbols.ArraySpec;
import dk.camelot64.kickc.model.symbols.ProgramScope;
import dk.camelot64.kickc.model.symbols.Variable;
import dk.camelot64.kickc.model.types.SymbolType;
import dk.camelot64.kickc.model.types.SymbolTypePointer;
import dk.camelot64.kickc.model.values.*;

import java.util.*;

/**
 * Compiler Pass finding and consolidating identical constant strings.
 * The term "root" refers to the consolidated string that will actually result in a declaration
 * in the assembler. The children will point to this declared root.
 * The string consolidation will act for each data segment independently.
 * So a program with multiple data segments will have multiple string consolidated roots.
 */
public class Pass2ConstantStringConsolidation extends Pass2SsaOptimization {

   public Pass2ConstantStringConsolidation(Program program) {
      super(program);
   }


   /**
    * Find identical constant strings and consolidate
    *
    * @return true optimization was performed. false if no optimization was possible.
    */
   @Override
   public boolean step() {
      boolean modified = false;
      // Build a map with all constant strings
      Map<ConstantString, List<Variable>> constantStringMap = new LinkedHashMap<>();
      for(Variable constVar : getProgramScope().getAllConstants(true)) {
         ConstantValue constVal = constVar.getInitValue();
         if(constVal instanceof ConstantString) {
            ConstantString constString = (ConstantString) constVal;
            List<Variable> constantVars = constantStringMap.computeIfAbsent(constString, k -> new ArrayList<>());
            constantVars.add(constVar);
         }
      }
      // Handle all constant strings with duplicate definitions
      for(ConstantString constantString : constantStringMap.keySet()) {
         List<Variable> constantVars = constantStringMap.get(constantString);
         if(constantVars.size() > 1) {
            // Found duplicate constant strings
            modified |= handleDuplicateConstantString(constantVars, constantString);

         }
      }
      return modified;
   }

   /**
    * Handle duplicate constants strings with identical values
    *
    * @param constantVars The constant strings with identical values
    * @return true if any optimization was performed
    */
   private boolean handleDuplicateConstantString(List<Variable> constantVars, ConstantString constString) {
      boolean modified = false;
      Map<String, List<Variable>> segmentDataMap = new LinkedHashMap<>();
      for(Variable constantVar : constantVars) {
         String segmentData = constantVar.getDataSegment();
         if(segmentData!= null && !segmentDataMap.containsKey(segmentData)) {
            segmentDataMap.put(segmentData, new LinkedList<Variable>());
         }
         List<Variable> constantVarsSegmentData = segmentDataMap.get(segmentData);
         constantVarsSegmentData.add(constantVar);
      }
      for(String segmentData : segmentDataMap.keySet()) {
         List<Variable> constantVarsSegmentData = segmentDataMap.get(segmentData);
         // Look for a constant in the root scope - or check if they are all in the same scope
         boolean modifiedSegment = false;
         Variable rootConstant = null;
         boolean isCommonScope = true;
         ScopeRef commonScope = null;
         for(Variable constantVar : constantVarsSegmentData) {
            if (constantVar.getDataSegment().equals(segmentData)) {
               ScopeRef constScope = constantVar.getScope().getRef();
               if (constScope.equals(ScopeRef.ROOT)) {
                  rootConstant = constantVar;
                  break;
               }
               if (commonScope == null) {
                  commonScope = constScope;
               } else {
                  if (!commonScope.equals(constScope)) {
                     // Found two different scopes
                     isCommonScope = false;
                  }
               }
            }

            if (rootConstant == null) {
               if (isCommonScope) {
                  // If all constants are in the same scope pick the first one as root
                  rootConstant = constantVarsSegmentData.get(0);
               } else {
                  // Create a new root - and roll around again
                  ProgramScope rootScope = getProgramScope();
                  String localName = getRootName(constantVars, segmentData);
                  final long stringLength = constString.getStringLength();
                  final ConstantInteger arraySize = new ConstantInteger(stringLength, stringLength < 256 ? SymbolType.BYTE : SymbolType.WORD);
                  Variable newRootConstant = Variable.createConstant(localName, new SymbolTypePointer(SymbolType.BYTE, new ArraySpec(arraySize), false, false), rootScope, constString, segmentData);
                  rootScope.add(newRootConstant);
                  rootConstant = newRootConstant;
               }
            }
         }
         // Modify all other constants to be references to the root constant
         for (Variable constantVar : constantVars) {
            if(constantVar.getDataSegment().equals(segmentData)) {
               if (!constantVar.equals(rootConstant)) {
                  constantVar.setInitValue(new ConstantRef(rootConstant));
                  modifiedSegment = true;
               }
            }
         }
         if(modifiedSegment) {
            getLog().append("Consolidated constant strings into " + rootConstant);
         }
         modified |= modifiedSegment;
      }
      return modified;
   }

   private String getRootName(List<Variable> constantVars, String segmentData) {
      String constName = null;
      // Try all variables with non-intermediate names
      for(Variable constantVar : constantVars) {
         if(constantVar.getDataSegment().equals(segmentData)) {
            if (!constantVar.getRef().isIntermediate()) {
               String candidateName = constantVar.getLocalName();
               if (getProgramScope().getLocalSymbol(candidateName) == null) {
                  if (constName == null || constName.length() > candidateName.length()) {
                     constName = candidateName;
                  }
               }
            }
         }
      }
      if(constName != null) {
         return constName;
      }
      // Try string_nn until an unused name is found
      int i = 0;
      do {
         String candidateName = "string_" + i + "_" + segmentData;
         if(getProgramScope().getLocalSymbol(candidateName) == null) {
            return candidateName;
         }
         i++;
      } while(true);
   }

}
