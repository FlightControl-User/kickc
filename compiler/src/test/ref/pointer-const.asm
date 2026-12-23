  // Commodore 64 PRG executable file
.file [name="pointer-const.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test pointer to const and const pointer
  // Global constants and variables

    // constants
  // Const pointer
  .label SCREEN = $400
  // Const pointer to const
  .label BASIC = $a004

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#4 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // main::@1
__b1:
  // [2] if(0!=MSG[main::i#4]) goto main::@2 -- 0_neq_pbuc1_derefidx_vbuxx_then_la1 
  lda MSG,x
  cmp #0
  bne __b2
  // [3] phi from main::@1 to main::@3 [phi:main::@1->main::@3]
  // [3] phi main::i#6 = 0 [phi:main::@1->main::@3#0] -- vbuxx=vbuc1 
  ldx #0
  // main::@3
__b3:
  // [4] if(BASIC[main::i#6]!='0') goto main::@4 -- pbuc1_derefidx_vbuxx_neq_vbuc2_then_la1 
  lda BASIC,x
  cmp #'0'
  bne __b4
  // main::@return
  // [5] return 
  rts
  // main::@4
__b4:
  // [6] main::$2 = BASIC[main::i#6] & $3f -- vbuaa=pbuc1_derefidx_vbuxx_band_vbuc2 
  lda #$3f
  and BASIC,x
  // [7] (SCREEN+$28)[main::i#6] = main::$2 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN+$28,x
  // [8] main::i#3 = ++ main::i#6 -- vbuxx=_inc_vbuxx 
  inx
  // [3] phi from main::@4 to main::@3 [phi:main::@4->main::@3]
  // [3] phi main::i#6 = main::i#3 [phi:main::@4->main::@3#0] -- register_copy 
  jmp __b3
  // main::@2
__b2:
  // [9] SCREEN[main::i#4] = MSG[main::i#4] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda MSG,x
  sta SCREEN,x
  // [10] main::i#1 = ++ main::i#4 -- vbuxx=_inc_vbuxx 
  inx
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::i#4 = main::i#1 [phi:main::@2->main::@1#0] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
  // Pointer to const
  MSG: .text "hello world!"
  .byte 0

