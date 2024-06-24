  // Commodore 64 PRG executable file
.file [name="initializer-0.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Demonstrates initializing an object using = { ... } syntax
// Array of chars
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
  // [1] phi main::idx#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi main::i#2 = 0 [phi:main->main::@1#1] -- vbuyy=vbuc1 
  ldy #0
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::idx#2 = main::idx#1 [phi:main::@1->main::@1#0] -- register_copy 
  // [1] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#1] -- register_copy 
  // main::@1
__b1:
  // [2] main::SCREEN[main::idx#2] = chars[main::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuyy 
  lda chars,y
  sta SCREEN,x
  // [3] main::idx#1 = ++ main::idx#2 -- vbuxx=_inc_vbuxx 
  inx
  // [4] main::i#1 = ++ main::i#2 -- vbuyy=_inc_vbuyy 
  iny
  // [5] if(main::i#1!=3) goto main::@1 -- vbuyy_neq_vbuc1_then_la1 
  cpy #3
  bne __b1
  // main::@return
  // [6] return 
  rts
}

    // File Data Internal or Ignore
.segment Data
  chars: .byte 1, 2, 3

