  // Commodore 64 PRG executable file
.file [name="strength-reduction-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test loop invariant computation detection
// http://www.cs.toronto.edu/~pekhimenko/courses/cscd70-w18/docs/Lecture%205%20[LICM%20and%20Strength%20Reduction]%2002.08.2018.pdf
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

    // [0] main::x#0 = *SCREEN -- vbuxx=_deref_pbuc1 
  ldx SCREEN
  // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::c#2 = 0 [phi:main->main::@1#0] -- vbuyy=vbuc1 
  ldy #0
  // main::@1
__b1:
  // [2] if(main::c#2<$28) goto main::@2 -- vbuyy_lt_vbuc1_then_la1 
  cpy #$28
  bcc __b2
  // main::@return
  // [3] return 
  rts
  // main::@2
__b2:
  // [4] main::$1 = main::x#0 + 5 -- vbuaa=vbuxx_plus_vbuc1 
  txa
  clc
  adc #5
  // [5] SCREEN[main::c#2] = main::$1 -- pbuc1_derefidx_vbuyy=vbuaa 
  // x+5 is a loop invariant computation
  sta SCREEN,y
  // [6] main::c#1 = ++ main::c#2 -- vbuyy=_inc_vbuyy 
  iny
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::c#2 = main::c#1 [phi:main::@2->main::@1#0] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore

