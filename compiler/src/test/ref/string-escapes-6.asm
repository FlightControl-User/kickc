  // Commodore 64 PRG executable file
.file [name="string-escapes-6.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test using some simple supported string escape
// Uses \0 to add null-characters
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
  // [1] phi main::i#3 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // main::@1
__b1:
  // [2] if(0!=MESSAGE[main::i#3]) goto main::@2 -- 0_neq_pbuc1_derefidx_vbuxx_then_la1 
  lda MESSAGE,x
  cmp #0
  bne __b2
  // main::@return
  // [3] return 
  rts
  // [4] phi from main::@1 main::@3 to main::@2 [phi:main::@1/main::@3->main::@2]
  // [4] phi main::i#4 = main::i#3 [phi:main::@1/main::@3->main::@2#0] -- register_copy 
  // main::@2
__b2:
  // [5] if(0!=MESSAGE[main::i#4]) goto main::@3 -- 0_neq_pbuc1_derefidx_vbuxx_then_la1 
  lda MESSAGE,x
  cmp #0
  bne __b3
  // main::@4
  // [6] SCREEN[main::i#4] = ' ' -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #' '
  sta SCREEN,x
  // [7] main::i#2 = ++ main::i#4 -- vbuxx=_inc_vbuxx 
  inx
  // [1] phi from main::@4 to main::@1 [phi:main::@4->main::@1]
  // [1] phi main::i#3 = main::i#2 [phi:main::@4->main::@1#0] -- register_copy 
  jmp __b1
  // main::@3
__b3:
  // [8] SCREEN[main::i#4] = MESSAGE[main::i#4] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda MESSAGE,x
  sta SCREEN,x
  // [9] main::i#1 = ++ main::i#4 -- vbuxx=_inc_vbuxx 
  inx
  jmp __b2
}

    // File Data Internal or Ignore
.segment Data
  MESSAGE: .text "a@bb@ccc@"
  .byte 0

