  // Commodore 64 PRG executable file
.file [name="loop-for-continue.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests continue statement in a simple for()-loop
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
  // [1] phi main::idx#2 = 0 [phi:main->main::@1#0] -- vbuyy=vbuc1 
  ldy #0
  // [1] phi main::i#2 = 0 [phi:main->main::@1#1] -- vbuxx=vbuc1 
  ldx #0
  // main::@1
__b1:
  // [2] if(0!=MESSAGE[main::i#2]) goto main::@2 -- 0_neq_pbuc1_derefidx_vbuxx_then_la1 
  lda MESSAGE,x
  cmp #0
  bne __b2
  // main::@return
  // [3] return 
  rts
  // main::@2
__b2:
  // [4] if(MESSAGE[main::i#2]==' ') goto main::@4 -- pbuc1_derefidx_vbuxx_eq_vbuc2_then_la1 
  lda MESSAGE,x
  cmp #' '
  beq __b4
  // main::@3
  // [5] SCREEN[main::idx#2] = MESSAGE[main::i#2] -- pbuc1_derefidx_vbuyy=pbuc2_derefidx_vbuxx 
  lda MESSAGE,x
  sta SCREEN,y
  // [6] main::idx#1 = ++ main::idx#2 -- vbuyy=_inc_vbuyy 
  iny
  // [7] phi from main::@2 main::@3 to main::@4 [phi:main::@2/main::@3->main::@4]
  // [7] phi main::idx#5 = main::idx#2 [phi:main::@2/main::@3->main::@4#0] -- register_copy 
  // main::@4
__b4:
  // [8] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [1] phi from main::@4 to main::@1 [phi:main::@4->main::@1]
  // [1] phi main::idx#2 = main::idx#5 [phi:main::@4->main::@1#0] -- register_copy 
  // [1] phi main::i#2 = main::i#1 [phi:main::@4->main::@1#1] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore
.segment Data
  MESSAGE: .text "hello brave new world!"
  .byte 0

