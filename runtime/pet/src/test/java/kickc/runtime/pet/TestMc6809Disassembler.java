package kickc.runtime.pet;

import org.junit.jupiter.api.Test;

import java.util.function.IntUnaryOperator;

import static kickc.runtime.pet.Mc6809Disassembler.*;
import static kickc.runtime.pet.Mc6809Disassembler.Flow.*;
import static org.junit.jupiter.api.Assertions.*;

class TestMc6809Disassembler {
   private static void check(Flow flow, String text, int... bytes) {
      // Supply signed values and no padding. Reading past the instruction is an error.
      IntUnaryOperator peek = address -> (byte)bytes[(address - 0xfffe) & 0xffff];
      var expected = new Instruction(text, bytes.length, flow == CALL, flow == RETURN);
      assertEquals(expected, decode(0xfffe, peek));
      assertEquals(flow, flow(0xfffe, peek));
   }

   @Test
   void distinguishesBigEndianOperandsAndOpcodePages() {
      check(NORMAL, "lda #$F0", 0x86, 0xf0);
      check(NORMAL, "ldd #$ABCD", 0xcc, 0xab, 0xcd);
      check(NORMAL, "lds #$8000", 0x10, 0xce, 0x80, 0x00);
      check(NORMAL, "cmpu #$0102", 0x11, 0x83, 1, 2);
      check(NORMAL, "cmpy <$FF", 0x10, 0x9c, 0xff);
      check(NORMAL, "cmps $EFFE", 0x11, 0xbc, 0xef, 0xfe);
      check(NORMAL, "sta $8000", 0xb7, 0x80, 0);
      check(NORMAL, "sty $0400", 0x10, 0xbf, 4, 0);
      check(NORMAL, "rorb", 0x56);
      check(NORMAL, "asl <$12", 0x08, 0x12);
      check(NORMAL, "jmp $F000", 0x7e, 0xf0, 0);
   }

   @Test
   void resolvesRelativeDestinationsAfterTheInstructionWithWraparound() {
      check(NORMAL, "bne $FFFE", 0x26, 0xfe);
      check(NORMAL, "lbra $0124", 0x16, 1, 0x23);
      check(NORMAL, "lbne $8002", 0x10, 0x26, 0x80, 0);
      check(NORMAL, "leax $FFF1,pcr", 0x30, 0x8c, 0xf0);
      check(NORMAL, "ldy [$1003,pcr]", 0x10, 0xae, 0x9d, 0x10, 0);
   }

   @Test
   void decodesIndexedPostbytesAndConsumesOnlyTheirDisplacements() {
      check(NORMAL, "lda -16,x", 0xa6, 0x10);
      check(NORMAL, "lda 15,y", 0xa6, 0x2f);
      check(NORMAL, "ldx ,u", 0xae, 0xc4);
      check(NORMAL, "neg ,s+", 0x60, 0xe0);
      check(NORMAL, "leau ,-x", 0x33, 0x82);
      check(NORMAL, "ldd [,s++]", 0xec, 0xf1);
      check(NORMAL, "sta [,--y]", 0xa7, 0xb3);
      check(NORMAL, "ldd [d,u]", 0xec, 0xdb);
      check(NORMAL, "clr b,s", 0x6f, 0xe5);
      check(NORMAL, "ldu a,x", 0xee, 0x86);
      check(NORMAL, "ldd [-128,x]", 0xec, 0x98, 0x80);
      check(NORMAL, "sts -32768,y", 0x10, 0xef, 0xa9, 0x80, 0);
   }

   @Test
   void identifiesCallsAndInterrupts() {
      check(CALL, "bsr $0002", 0x8d, 2);
      check(CALL, "lbsr $FFFF", 0x17, 0xff, 0xfe);
      check(CALL, "jsr <$11", 0x9d, 0x11);
      check(CALL, "jsr [$FFFE]", 0xad, 0x9f, 0xff, 0xfe);
      check(CALL, "jsr $FD00", 0xbd, 0xfd, 0);
      check(CALL, "swi", 0x3f);
      check(CALL, "swi2", 0x10, 0x3f);
      check(CALL, "swi3", 0x11, 0x3f);
      check(RETURN, "rts", 0x39);
      check(RETURN, "rti", 0x3b);
   }

   @Test
   void decodesRegisterPairsAndDistinguishesPullsFromReturns() {
      check(NORMAL, "tfr a,dp", 0x1f, 0x8b);
      check(NORMAL, "exg x,u", 0x1e, 0x13);
      check(NORMAL, "pshs cc,a,b,dp,x,y,u,pc", 0x34, 0xff);
      check(NORMAL, "pshu s,pc", 0x36, 0xc0);
      check(NORMAL, "puls a,b", 0x35, 0x06);
      check(RETURN, "puls a,b,pc", 0x35, 0x86);
      check(RETURN, "pulu pc", 0x37, 0x80);
   }

   @Test
   void decodesEveryDocumentedOpcodePage() {
      int[] bytes = new int[5];
      IntUnaryOperator peek = i -> bytes[i];
      // Zero is a valid postbyte for register, indexed and stack instructions.
      for(int prefix : new int[]{0, 0x10, 0x11}) {
         int count = 0;
         bytes[0] = prefix;
         for(int op = 0; op <= 255; op++) {
            bytes[prefix == 0 ? 0 : 1] = op;
            if(!decode(0, peek).text().startsWith(".byte")) count++;
         }
         assertEquals(prefix == 0 ? 221 : prefix == 0x10 ? 38 : 9, count);
      }
   }

   @Test
   void invalidIndexedPostbytesNeverIncreaseCallDepth() {
      int[] bytes = {0xad, 0, 0, 0};
      IntUnaryOperator peek = i -> bytes[i];
      int valid = 0;
      for(int post = 0; post <= 255; post++) {
         bytes[1] = post;
         var instruction = decode(0, peek);
         assertEquals(instruction.call(), flow(0, peek) == CALL);
         if(instruction.call()) valid++;
      }
      assertEquals(217, valid); // 128 small offsets, 22 modes per base register and extended indirect.
   }

   @Test
   void handlesDataAndUndefinedPostbytesWithoutLosingAlignment() {
      for(int[] bytes : new int[][]{{1}, {0x87}, {0x10, 0x20}, {0x11, 0x8e}, {0x1f, 0x07},
            {0xa6, 0x90}, {0xa6, 0x92}, {0xa6, 0x8f}}) {
         var data = decode(0, i -> bytes[i]);
         assertEquals(new Instruction(".byte $%02X".formatted(bytes[0]), 1, false, false), data);
      }
   }
}
