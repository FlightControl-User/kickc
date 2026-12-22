package dk.camelot64.kickc.asm;

import dk.camelot64.cpufamily6502.CpuAddressingMode;
import dk.camelot64.cpufamily6502.CpuClobber;
import dk.camelot64.cpufamily6502.CpuOpcode;
import dk.camelot64.kickc.model.values.VariableRef;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Perform static analysis of an ASM program infering information about the values of registers entering each instruction
 */
public class AsmProgramStaticRegisterValues {

   /** Direct accesses establish equalities. Keep the allocation proof through transfers. */
   private record Memory(String operand, boolean privateByte, VariableRef global, boolean reused) {
      Memory(String operand, boolean privateByte) {
         this(operand, privateByte, null, false);
      }

      Memory afterWrite(String written, VariableRef pointer, Predicate<VariableRef> outsideZeroPage) {
         if(written != null) return written.equals(operand) ? null : this;
         if(privateByte) return this;
         if(global == null || pointer == null || !outsideZeroPage.test(pointer)) return null;
         return new Memory(operand, false, global, true);
      }
   }

   private record MemoryRule(String load, String store, Function<AsmRegisterValues, Memory> get,
                             BiConsumer<AsmRegisterValues, Memory> set) {}

   private static final List<MemoryRule> MEMORY = List.of(
         new MemoryRule("lda", "sta", v -> v.aMem, (v, m) -> v.aMem = m),
         new MemoryRule("ldx", "stx", v -> v.xMem, (v, m) -> v.xMem = m),
         new MemoryRule("ldy", "sty", v -> v.yMem, (v, m) -> v.yMem = m),
         new MemoryRule("ldz", "stz", v -> v.zMem, (v, m) -> v.zMem = m));
   private static final Set<String> OTHER_BYTE_WRITES = Set.of("sax", "inc", "dec", "ror", "rol", "lsr", "asl");

   private void trackMemory(AsmRegisterValues values, AsmInstruction instruction, String mnemonic, CpuAddressingMode mode) {
      if(mode == CpuAddressingMode.NON || mode == CpuAddressingMode.IMM) return;
      boolean direct = mode == CpuAddressingMode.ZP || mode == CpuAddressingMode.ABS;
      MemoryRule access = null;
      for(var rule : MEMORY) {
         if(rule.load.equals(mnemonic) || rule.store.equals(mnemonic)) {
            access = rule;
            break;
         }
      }
      if((access != null && access.store.equals(mnemonic)) || OTHER_BYTE_WRITES.contains(mnemonic) || mnemonic.equals("stq")) {
         // An indexed or indirect write may overwrite the index variable itself.
         // Keep immediates, flags and compiler-private bytes.
         String written = direct && !mnemonic.equals("stq") ? instruction.getOperand1() : null;
         VariableRef pointer = mode == CpuAddressingMode.IZY && mnemonic.equals("sta") ? instruction.getGlobal() : null;
         for(var rule : MEMORY) {
            var fact = rule.get.apply(values);
            if(fact != null) rule.set.accept(values, fact.afterWrite(written, pointer, outsideZeroPage));
         }
      }
      if(direct && access != null)
         access.set.accept(values, new Memory(instruction.getOperand1(), instruction.isPrivateByte(),
               mode == CpuAddressingMode.ZP ? instruction.getGlobal() : null, false));
   }

   private final Predicate<VariableRef> outsideZeroPage;
   private AsmProgram program;

   private Map<AsmInstruction, AsmRegisterValues> values;

   public AsmProgramStaticRegisterValues(AsmProgram program) {
      this(program, pointer -> false);
   }

   public AsmProgramStaticRegisterValues(AsmProgram program, Predicate<VariableRef> outsideZeroPage) {
      this.outsideZeroPage = outsideZeroPage;
      this.program = program;
      this.values = new LinkedHashMap<>();
      initValues();
   }

   public static Integer getImmValue(String parameter) {
      Integer immValue = null;
      if(parameter != null) {
         if(parameter.startsWith("<")) {
            try {
               int parValue = Integer.parseInt(parameter.substring(1));
               return 0xff & parValue;
            } catch(NumberFormatException e) {
               // ignore
            }
         } else if(parameter.startsWith(">")) {
            try {
               int parValue = Integer.parseInt(parameter.substring(1));
               return 0xff & ((parValue & 0xffff) / 0x100);
            } catch(NumberFormatException e) {
               // ignore
            }
         } else {
            try {
               immValue = Integer.parseInt(parameter);
               return immValue;
            } catch(NumberFormatException e) {
               // ignore
            }
         }
      }
      return immValue;
   }

   public static boolean matchImm(String immVal1, String immVal2) {
      if(immVal1 != null && immVal2 != null && immVal1.equals(immVal2)) {
         return true;
      }
      Integer immInt1 = getImmValue(immVal1);
      Integer immInt2 = getImmValue(immVal2);
      if(immInt1 != null && immInt2 != null && immInt1.equals(immInt2)) {
         return true;
      }
      return false;
   }

   public AsmRegisterValues getValues(AsmInstruction instruction) {
      return values.get(instruction);
   }

   private void initValues() {
      AsmRegisterValues current = new AsmRegisterValues();
      for(AsmChunk chunk : program.getChunks()) {
         for(AsmLine line : chunk.getLines()) {
            current = updateStaticRegisterValues(current, line);
         }
      }
   }

   private AsmRegisterValues updateStaticRegisterValues(AsmRegisterValues current, AsmLine line) {
      if(line instanceof AsmLabel) {
         current = new AsmRegisterValues();
      } else if(line instanceof AsmScopeBegin) {
         current = new AsmRegisterValues();
      } else if(line instanceof AsmScopeEnd) {
         current = new AsmRegisterValues();
      } else if(line instanceof AsmInlineKickAsm) {
         current = new AsmRegisterValues(current);
         final CpuClobber cpuClobber = ((AsmInlineKickAsm) line).getClobber();
         handleClobber(current, cpuClobber);
      } else if(line instanceof AsmInstruction) {
         AsmInstruction instruction = (AsmInstruction) line;
         values.put(instruction, current);
         current = new AsmRegisterValues(current);
         CpuOpcode cpuOpcode = instruction.getCpuOpcode();
         CpuClobber cpuClobber = cpuOpcode.getClobber();
         if(instruction.getCpuOpcode().getMnemonic().equals("jsr")) {
            cpuClobber = CpuClobber.CLOBBER_ALL;
         }
         handleClobber(current, cpuClobber);
         String mnemnonic = cpuOpcode.getMnemonic();
         CpuAddressingMode addressingMode = cpuOpcode.getAddressingMode();
         trackMemory(current, instruction, mnemnonic, addressingMode);
         if(mnemnonic.equals("lda") && addressingMode.equals(CpuAddressingMode.IMM)) {
            current.setA(instruction.getOperand1());
            current.setaMem(null);
            Integer immValue = getImmValue(instruction.getOperand1());
            if(immValue != null) {
               current.setFlagZ(immValue == 0);
               current.setFlagN(immValue > 127);
            }
         }
         if(mnemnonic.equals("ldx") && addressingMode.equals(CpuAddressingMode.IMM)) {
            current.setX(instruction.getOperand1());
            current.setxMem(null);
            Integer immValue = getImmValue(instruction.getOperand1());
            if(immValue != null) {
               current.setFlagZ(immValue == 0);
               current.setFlagN(immValue > 127);
            }
         }
         if(mnemnonic.equals("ldy") && addressingMode.equals(CpuAddressingMode.IMM)) {
            current.setY(instruction.getOperand1());
            current.setyMem(null);
            Integer immValue = getImmValue(instruction.getOperand1());
            if(immValue != null) {
               current.setFlagZ(immValue == 0);
               current.setFlagN(immValue > 127);
            }
         }
         if(mnemnonic.equals("ldz") && addressingMode.equals(CpuAddressingMode.IMM)) {
            current.setZ(instruction.getOperand1());
            current.setzMem(null);
            Integer immValue = getImmValue(instruction.getOperand1());
            if(immValue != null) {
               current.setFlagZ(immValue == 0);
               current.setFlagN(immValue > 127);
            }
         }
         if(mnemnonic.equals("txa")) {
            current.setA(current.getX());
            current.aMem = current.xMem;
         }
         if(mnemnonic.equals("tax")) {
            current.setX(current.getA());
            current.xMem = current.aMem;
         }
         if(mnemnonic.equals("tya")) {
            current.setA(current.getY());
            current.aMem = current.yMem;
         }
         if(mnemnonic.equals("tay")) {
            current.setY(current.getA());
            current.yMem = current.aMem;
         }
         if(mnemnonic.equals("tza")) {
            current.setA(current.getZ());
            current.aMem = current.zMem;
         }
         if(mnemnonic.equals("taz")) {
            current.setZ(current.getA());
            current.zMem = current.aMem;
         }
         if(mnemnonic.equals("sec")) {
            current.setFlagC(Boolean.TRUE);
         }
         if(mnemnonic.equals("clc")) {
            current.setFlagC(Boolean.FALSE);
         }
      }
      return current;
   }

   private void handleClobber(AsmRegisterValues current, CpuClobber cpuClobber) {
      if(cpuClobber.isRegisterA()) {
         current.setA(null);
         current.setaMem(null);
      }
      if(cpuClobber.isRegisterX()) {
         current.setX(null);
         current.setxMem(null);
      }
      if(cpuClobber.isRegisterY()) {
         current.setY(null);
         current.setyMem(null);
      }
      if(cpuClobber.isRegisterZ()) {
         current.setZ(null);
         current.setzMem(null);
      }
      if(cpuClobber.isFlagC()) {
         current.setFlagC(null);
      }
      if(cpuClobber.isFlagN()) {
         current.setFlagN(null);
      }
      if(cpuClobber.isFlagV()) {
         current.setFlagV(null);
      }
      if(cpuClobber.isFlagZ()) {
         current.setFlagZ(null);
      }
   }

   /**
    * Known values of registers/flags at an instruction. null where value is unknown.
    */
   public static class AsmRegisterValues {
      private Boolean flagC;
      private Boolean flagV;
      private Boolean flagN;
      private Boolean flagZ;
      private String a;
      private String x;
      private String y;
      private String z;
      private Memory aMem;
      private Memory xMem;
      private Memory yMem;
      private Memory zMem;

      public boolean reusedGlobal(AsmInstruction load) {
         for(var rule : MEMORY) {
            var fact = rule.get.apply(this);
            if(fact != null && fact.reused && fact.operand.equals(load.getOperand1())) return true;
         }
         return false;
      }

      public AsmRegisterValues() {
      }

      public AsmRegisterValues(AsmRegisterValues original) {
         this.a = original.getA();
         this.x = original.getX();
         this.y = original.getY();
         this.z = original.getZ();
         this.flagZ = original.getFlagZ();
         this.flagC = original.getFlagC();
         this.flagV = original.getFlagV();
         this.flagN = original.getFlagN();
         this.aMem = original.aMem;
         this.xMem = original.xMem;
         this.yMem = original.yMem;
         this.zMem = original.zMem;
      }

      public String getA() {
         return a;
      }

      public void setA(String a) {
         this.a = a;
      }

      public String getaMem() {
         return aMem == null ? null : aMem.operand();
      }

      public void setaMem(String aMem) {
         this.aMem = aMem == null ? null : new Memory(aMem, false);
      }

      public String getX() {
         return x;
      }

      public void setX(String x) {
         this.x = x;
      }

      public String getY() {
         return y;
      }

      public void setY(String y) {
         this.y = y;
      }

      public String getZ() {
         return z;
      }

      public void setZ(String z) {
         this.z = z;
      }

      public Boolean getFlagC() {
         return flagC;
      }

      public void setFlagC(Boolean flagC) {
         this.flagC = flagC;
      }

      public Boolean getFlagV() {
         return flagV;
      }

      public void setFlagV(Boolean flagV) {
         this.flagV = flagV;
      }

      public Boolean getFlagN() {
         return flagN;
      }

      public void setFlagN(Boolean flagN) {
         this.flagN = flagN;
      }

      public Boolean getFlagZ() {
         return flagZ;
      }

      public void setFlagZ(Boolean flagZ) {
         this.flagZ = flagZ;
      }

      public String getxMem() {
         return xMem == null ? null : xMem.operand();
      }

      public void setxMem(String xMem) {
         this.xMem = xMem == null ? null : new Memory(xMem, false);
      }

      public String getyMem() {
         return yMem == null ? null : yMem.operand();
      }

      public void setyMem(String yMem) {
         this.yMem = yMem == null ? null : new Memory(yMem, false);
      }

      public String getzMem() {
         return zMem == null ? null : zMem.operand();
      }

      public void setzMem(String zMem) {
         this.zMem = zMem == null ? null : new Memory(zMem, false);
      }


   }

}
