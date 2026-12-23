  // Commodore 64 PRG executable file
.file [name="constant-string-concat-0.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Concatenates string constants in different ways
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label SCREEN = $400

    // variables

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // main::@1
__b1:
  // [2] if(main::msg[main::i#2]!=0) goto main::@2 -- pbuc1_derefidx_vbuxx_neq_0_then_la1 
  lda msg,x
  cmp #0
  bne __b2
  // main::@return
  // [3] return 
  rts
  // main::@2
__b2:
  // [4] main::SCREEN[main::i#2] = main::msg[main::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda msg,x
  sta SCREEN,x
  // [5] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#0] -- register_copy 
  jmp __b1
.segment Data
  msg: .text "camelot"
  .byte 0
}

    // File Data Internal or Ignore

