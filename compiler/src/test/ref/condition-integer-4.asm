  // Commodore 64 PRG executable file
.file [name="condition-integer-4.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests using integer conditions in && and || operator
// This should produce '01010101', '00110011', '00010001', '01110111' at the top of the screen
  // Global constants and variables

    // constants
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label main__4 = 2
  .label main__5 = 3
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::idx#10 = 0 [phi:main->main::@1#0] -- vbuyy=vbuc1 
  ldy #0
  // [1] phi main::i#10 = 0 [phi:main->main::@1#1] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi from main::@5 to main::@1 [phi:main::@5->main::@1]
  // [1] phi main::idx#10 = main::idx#1 [phi:main::@5->main::@1#0] -- register_copy 
  // [1] phi main::i#10 = main::i#1 [phi:main::@5->main::@1#1] -- register_copy 
  // main::@1
__b1:
  // [2] main::$4 = main::i#10 & 1 -- vbuz1=vbuxx_band_vbuc1 
  lda #1
  sax.z main__4
  // [3] if(0==main::$4) goto main::@2 -- 0_eq_vbuz1_then_la1 
  lda.z main__4
  beq __b2
  // main::@6
  // [4] SCREEN[main::idx#10] = '+' -- pbuc1_derefidx_vbuyy=vbuc2 
  lda #'+'
  sta SCREEN,y
  // main::@2
__b2:
  // [5] main::$5 = main::i#10 & 2 -- vbuz1=vbuxx_band_vbuc1 
  lda #2
  sax.z main__5
  // [6] if(0==main::$5) goto main::@3 -- 0_eq_vbuz1_then_la1 
  lda.z main__5
  beq __b3
  // main::@7
  // [7] (SCREEN+$28*1)[main::idx#10] = '+' -- pbuc1_derefidx_vbuyy=vbuc2 
  lda #'+'
  sta SCREEN+$28*1,y
  // main::@3
__b3:
  // [8] if(0==main::$4) goto main::@4 -- 0_eq_vbuz1_then_la1 
  lda.z main__4
  beq __b4
  // main::@10
  // [9] if(0==main::$5) goto main::@4 -- 0_eq_vbuz1_then_la1 
  lda.z main__5
  beq __b4
  // main::@8
  // [10] (SCREEN+$28*2)[main::idx#10] = '+' -- pbuc1_derefidx_vbuyy=vbuc2 
  lda #'+'
  sta SCREEN+$28*2,y
  // main::@4
__b4:
  // [11] if(0!=main::$4) goto main::@9 -- 0_neq_vbuz1_then_la1 
  lda.z main__4
  bne __b9
  // main::@11
  // [12] if(0==main::$5) goto main::@5 -- 0_eq_vbuz1_then_la1 
  lda.z main__5
  beq __b5
  // main::@9
__b9:
  // [13] (SCREEN+$28*3)[main::idx#10] = '+' -- pbuc1_derefidx_vbuyy=vbuc2 
  lda #'+'
  sta SCREEN+$28*3,y
  // main::@5
__b5:
  // [14] main::idx#1 = ++ main::idx#10 -- vbuyy=_inc_vbuyy 
  iny
  // [15] main::i#1 = ++ main::i#10 -- vbuxx=_inc_vbuxx 
  inx
  // [16] if(main::i#1!=8) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #8
  bne __b1
  // main::@return
  // [17] return 
  rts
}

    // File Data Internal or Ignore

