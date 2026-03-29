package dk.camelot64.kickc.model;

import dk.camelot64.kickc.asm.AsmProgram;

import java.util.Map;

/** Immutable baseline snapshot used by phase-5 uplift delta regeneration/scoring. */
public class RegisterUpliftBaselineSnapshot {

   private final AsmProgram baselineAsm;
   private final int baselineScore;
   private final Map<Integer, Integer> loopDepthCache;

   public RegisterUpliftBaselineSnapshot(AsmProgram baselineAsm, int baselineScore, Map<Integer, Integer> loopDepthCache) {
	  this.baselineAsm = baselineAsm;
	  this.baselineScore = baselineScore;
	  this.loopDepthCache = loopDepthCache;
   }

   public AsmProgram getBaselineAsm() {
	  return baselineAsm;
   }

   public int getBaselineScore() {
	  return baselineScore;
   }

   public Map<Integer, Integer> getLoopDepthCache() {
	  return loopDepthCache;
   }
}

