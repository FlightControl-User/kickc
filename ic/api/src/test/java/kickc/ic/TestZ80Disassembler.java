package kickc.ic;

import org.junit.jupiter.api.Test;

import java.util.function.IntUnaryOperator;

import static kickc.ic.Z80Disassembler.*;
import static kickc.ic.Z80Disassembler.Flow.*;
import static org.junit.jupiter.api.Assertions.*;

class TestZ80Disassembler {
   /** Signed data, no padding, and a wrapping instruction fetch. */
   private static void check(Flow flow, String text, int... bytes) {
      IntUnaryOperator peek = address -> (byte)bytes[(address - 0xfffe) & 0xffff];
      assertEquals(new Instruction(text, bytes.length), decode(0xfffe, peek));
      assertEquals(flow, flow(0xfffe, 0, peek));
   }

   @Test void decodesLittleEndianLoadsPortsJumpsAndStackOperations() {
      check(OTHER, "ld sp,$1234", 0x31, 0x34, 0x12);
      check(OTHER, "ld ($CAFE),hl", 0x22, 0xfe, 0xca);
      check(OTHER, "ld a,(bc)", 0x0a);
      check(OTHER, "adc a,(hl)", 0x8e);
      check(OTHER, "out ($FF),a", 0xd3, 0xff);
      check(OTHER, "in a,($00)", 0xdb, 0);
      check(OTHER, "jr nz,$FFFE", 0x20, 0xfe);
      check(OTHER, "djnz $007F", 0x10, 0x7f);
      check(OTHER, "jp pe,$ABCD", 0xea, 0xcd, 0xab);
      check(OTHER, "push af", 0xf5);
      check(OTHER, "ex af,af'", 8);
      check(CALL, "call $0005", 0xcd, 5, 0);
      check(RETURN, "ret", 0xc9);
   }

   @Test void displacementsFollowTheLastIndexPrefixAndOnlyAffectIndexedOperands() {
      check(OTHER, "ld iy,$1234", 0xdd, 0xfd, 0x21, 0x34, 0x12);
      check(OTHER, "ld (ix-$80),$42", 0xdd, 0x36, 0x80, 0x42);
      check(OTHER, "ld h,(iy+$01)", 0xfd, 0x66, 1);
      check(OTHER, "ld (ix+$00),l", 0xdd, 0x75, 0);
      check(OTHER, "ld iyh,iyl", 0xfd, 0x65);
      check(OTHER, "ex de,hl", 0xdd, 0xeb);
      check(OTHER, "ex (sp),iy", 0xfd, 0xe3);
      check(OTHER, "jp (ix)", 0xdd, 0xe9);
      check(OTHER, "jr $0004", 0xdd, 0x18, 3);
      check(OTHER, "halt", 0xfd, 0x76);
      check(CALL, "call $0100", 0xfd, 0xdd, 0xcd, 0, 1);
      assertEquals(new Instruction(".byte $DD", 1), decode(0x100, address -> 0xdd));
      assertEquals(OTHER, flow(0x100, 0, address -> 0xfd));
   }

   @Test void indexedBitTestsDoNotCopyTheirOperandToARegister() {
      check(OTHER, "sll a", 0xcb, 0x37);
      check(OTHER, "bit 7,(hl)", 0xcb, 0x7e);
      check(OTHER, "bit 5,(ix-$01)", 0xdd, 0xcb, 0xff, 0x68);
      check(OTHER, "rlc (iy+$0A),b", 0xfd, 0xcb, 10, 0);
      check(OTHER, "res 7,(ix+$09)", 0xdd, 0xcb, 9, 0xbe);
      check(OTHER, "set 2,(iy-$04),h", 0xfd, 0xcb, 0xfc, 0xd4);
   }

   @Test void extendedOperationsIgnoreIndexPrefixes() {
      check(OTHER, "ld hl,($5678)", 0xfd, 0xed, 0x6b, 0x78, 0x56);
      check(OTHER, "adc hl,de", 0xdd, 0xed, 0x5a);
      check(OTHER, "sbc hl,sp", 0xed, 0x72);
      check(OTHER, "im 2", 0xed, 0x5e);
      check(OTHER, "in a,(c)", 0xed, 0x78);
      check(OTHER, "out (c),0", 0xed, 0x71);
      check(OTHER, "ldir", 0xed, 0xb0);
      check(OTHER, "cpdr", 0xed, 0xb9);
      check(OTHER, "indr", 0xed, 0xba);
      check(OTHER, "otir", 0xed, 0xb3);
      check(OTHER, "nop", 0xed, 0xcd);
      check(RETURN, "reti", 0xed, 0x4d);
      check(RETURN, "retn", 0xdd, 0xed, 0x45);
   }

   @Test void conditionalCallsAndReturnsRespectTheFlagsBeforeExecution() {
      int[] mask = {0x40, 0x01, 0x04, 0x80};
      for(int cc = 0; cc < 8; cc++) {
         int condition = cc << 3;
         int taken = cc % 2 == 0 ? 255 ^ mask[cc / 2] : mask[cc / 2];
         for(int opcode : new int[]{0xc4 | condition, 0xc0 | condition}) {
            assertEquals((opcode & 4) == 4 ? CALL : RETURN, flow(0, taken, a -> opcode));
            assertEquals(OTHER, flow(0, taken ^ 255, a -> opcode));
         }
         assertEquals(CALL, flow(0, 0, a -> 0xc7 | condition));
         assertEquals(RETURN, flow(0, 0, a -> a == 0 ? 0xed : 0x45 | condition));
      }
   }

   @Test void everyOpcodePageConsumesExactlyItsOwnOperands() {
      for(int op = 0; op < 256; op++) {
         int length = switch(op) {
            case 0x01, 0x11, 0x21, 0x31, 0x22, 0x2a, 0x32, 0x3a,
                 0xc2, 0xc3, 0xc4, 0xca, 0xcc, 0xcd, 0xd2, 0xd4, 0xda, 0xdc,
                 0xe2, 0xe4, 0xea, 0xec, 0xf2, 0xf4, 0xfa, 0xfc -> 3;
            case 0x06, 0x0e, 0x10, 0x16, 0x18, 0x1e, 0x20, 0x26, 0x28, 0x2e,
                 0x30, 0x36, 0x38, 0x3e, 0xc6, 0xcb, 0xce, 0xd3, 0xd6, 0xdb, 0xdd,
                 0xde, 0xe6, 0xed, 0xee, 0xf6, 0xfd, 0xfe -> 2;
            default -> 1;
         };
         boolean displacement = switch(op) {
            case 0x34, 0x35, 0x36, 0x46, 0x4e, 0x56, 0x5e, 0x66, 0x6e, 0x70, 0x71,
                 0x72, 0x73, 0x74, 0x75, 0x77, 0x7e, 0x86, 0x8e, 0x96, 0x9e,
                 0xa6, 0xae, 0xb6, 0xbe, 0xcb -> true;
            default -> false;
         };
         length(length, op);
         length(2, 0xcb, op);
         length((op & 0xc7) == 0x43 ? 4 : 2, 0xed, op);
         for(int prefix : new int[]{0xdd, 0xfd}) {
            length(length + (displacement ? 2 : 1), prefix, op);
            length(4, prefix, 0xcb, 0, op);
         }
      }
   }

   private static void length(int expected, int... bytes) {
      var result = decode(0, i -> i < bytes.length ? bytes[i] : 0);
      assertEquals(expected, result.length(), result.text());
      assertFalse(result.text().isBlank());
   }
}
