  // Commodore 64 PRG executable file
.file [name="ternary-inference.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Type inference into the ternary operator
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  .label screen = $400

    // variables

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi from main::@3 to main::@1 [phi:main::@3->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@3->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] if(main::i#2<5) goto main::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #5
  bcc __b2
  // [4] phi from main::@1 to main::@3 [phi:main::@1->main::@3]
  // [4] phi main::$3 = '0' [phi:main::@1->main::@3#0] -- vbuaa=vbuc1 
  lda #'0'
  jmp __b3
  // [3] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // main::@2
__b2:
  // [4] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // [4] phi main::$3 = $57 [phi:main::@2->main::@3#0] -- vbuaa=vbuc1 
  lda #$57
  // main::@3
__b3:
  // [5] main::$4 = main::$3 + main::i#2 -- vbuaa=vbuaa_plus_vbuxx 
  stx.z $ff
  clc
  adc.z $ff
  // [6] main::screen[main::i#2] = main::$4 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta screen,x
  // [7] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [8] if(main::i#1!=$b) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$b
  bne __b1
  // main::@return
  // [9] return 
  rts
}

    // File Data Internal or Ignore

