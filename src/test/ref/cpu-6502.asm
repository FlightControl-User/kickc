  .cpu _6502NoIllegals// Commodore 64 PRG executable file
.file [name="cpu-6502.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test the 6502 CPU without support for illegal opcodes
// By a program that normally uses illegal opcodes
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
  // [1] phi main::c#3 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // main::@1
__b1:
  // [2] if(main::c#3<$64) goto main::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$64
  bcc __b2
  // main::@return
  // [3] return 
  rts
  // main::@2
__b2:
  // [4] main::screen[main::c#3] = '*' -- pbuc1_derefidx_vbuxx=vbuc2 
  lda #'*'
  sta screen,x
  // [5] main::$1 = main::c#3 & 4 -- vbuaa=vbuxx_band_vbuc1 
  txa
  and #4
  // [6] if(main::$1!=0) goto main::@3 -- vbuaa_neq_0_then_la1 
  cmp #0
  bne __b3
  // main::@4
  // [7] main::c#2 = main::c#3 + 5 -- vbuxx=vbuxx_plus_vbuc1 
  txa
  clc
  adc #5
  tax
  // [8] phi from main::@2 main::@4 to main::@3 [phi:main::@2/main::@4->main::@3]
  // [8] phi main::c#5 = main::c#3 [phi:main::@2/main::@4->main::@3#0] -- register_copy 
  // main::@3
__b3:
  // [9] main::c#1 = ++ main::c#5 -- vbuxx=_inc_vbuxx 
  inx
  // [1] phi from main::@3 to main::@1 [phi:main::@3->main::@1]
  // [1] phi main::c#3 = main::c#1 [phi:main::@3->main::@1#0] -- register_copy 
  jmp __b1
}

    // File Data Internal or Ignore

