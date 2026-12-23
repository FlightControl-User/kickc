  // Commodore 64 PRG executable file
.file [name="arrays-init-short.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test a short array initializer - the rest should be zero-filled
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

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // main::@1
__b1:
  // [2] if(0!=msg1[main::i#2]) goto main::@2 -- 0_neq_pbuc1_derefidx_vbuxx_then_la1 
  lda msg1,x
  cmp #0
  bne __b2
  // [3] phi from main::@1 to main::@3 [phi:main::@1->main::@3]
  // [3] phi main::i1#2 = 0 [phi:main::@1->main::@3#0] -- vbuxx=vbuc1 
  ldx #0
  // main::@3
__b3:
  // [4] if(0!=msg2[main::i1#2]) goto main::@4 -- 0_neq_pbuc1_derefidx_vbuxx_then_la1 
  lda msg2,x
  cmp #0
  bne __b4
  // main::@return
  // [5] return 
  rts
  // main::@4
__b4:
  // [6] (SCREEN+$28)[main::i1#2] = msg2[main::i1#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda msg2,x
  sta SCREEN+$28,x
  // [7] main::i1#1 = ++ main::i1#2 -- vbuxx=_inc_vbuxx 
  inx
  // [3] phi from main::@4 to main::@3 [phi:main::@4->main::@3]
  // [3] phi main::i1#2 = main::i1#1 [phi:main::@4->main::@3#0] -- register_copy 
  jmp __b3
  // main::@2
__b2:
  // [8] SCREEN[main::i#2] = msg1[main::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda msg1,x
  sta SCREEN,x
  // [9] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#0] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
  msg1: .text "camelot"
  .byte 0
  .fill 8, 0
.segment Data
  msg2: .byte 'c', 'm', 'l'
  .fill $d, 0

