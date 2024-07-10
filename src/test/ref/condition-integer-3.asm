  // Commodore 64 PRG executable file
.file [name="condition-integer-3.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests using integer conditions in ternary operator
// This should produce '++0++' at the top of the screen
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
  // [1] phi main::idx#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi main::i#2 = -2 [phi:main->main::@1#1] -- vbsyy=vbsc1 
  ldy #-2
  // [1] phi from main::@3 to main::@1 [phi:main::@3->main::@1]
  // [1] phi main::idx#2 = main::idx#1 [phi:main::@3->main::@1#0] -- register_copy 
  // [1] phi main::i#2 = main::i#1 [phi:main::@3->main::@1#1] -- register_copy 
  // main::@1
__b1:
  // [2] if(0!=main::i#2) goto main::@2 -- 0_neq_vbsyy_then_la1 
  cpy #0
  bne __b2
  // [4] phi from main::@1 to main::@3 [phi:main::@1->main::@3]
  // [4] phi main::j#0 = '0' [phi:main::@1->main::@3#0] -- vbuaa=vbuc1 
  lda #'0'
  jmp __b3
  // [3] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // main::@2
__b2:
  // [4] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // [4] phi main::j#0 = '+' [phi:main::@2->main::@3#0] -- vbuaa=vbuc1 
  lda #'+'
  // main::@3
__b3:
  // [5] SCREEN[main::idx#2] = main::j#0 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN,x
  // [6] main::idx#1 = ++ main::idx#2 -- vbuxx=_inc_vbuxx 
  inx
  // [7] main::i#1 = ++ main::i#2 -- vbsyy=_inc_vbsyy 
  iny
  // [8] if(main::i#1!=3) goto main::@1 -- vbsyy_neq_vbsc1_then_la1 
  cpy #3
  bne __b1
  // main::@return
  // [9] return 
  rts
}

    // File Data Internal or Ignore

