  // Commodore 64 PRG executable file
.file [name="var-register.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

  .label x = 2
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::x#7 = 0 [phi:main->main::@1#0] -- vbuz1=vbuc1 
  lda #0
  sta.z x
  // [1] phi from main::@5 to main::@1 [phi:main::@5->main::@1]
  // [1] phi main::x#7 = main::x#1 [phi:main::@5->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // [2] phi main::y#4 = 0 [phi:main::@1->main::@2#0] -- vbuxx=vbuc1 
  ldx #0
  // [2] phi from main::@4 to main::@2 [phi:main::@4->main::@2]
  // [2] phi main::y#4 = main::y#1 [phi:main::@4->main::@2#0] -- register_copy 
  // main::@2
__b2:
  // [3] phi from main::@2 to main::@3 [phi:main::@2->main::@3]
  // [3] phi main::a#2 = 0 [phi:main::@2->main::@3#0] -- vbuyy=vbuc1 
  ldy #0
  // [3] phi from main::@6 to main::@3 [phi:main::@6->main::@3]
  // [3] phi main::a#2 = main::a#1 [phi:main::@6->main::@3#0] -- register_copy 
  // main::@3
__b3:
  // [4] main::val1#0 = main::a#2 + main::x#7 -- vbuaa=vbuyy_plus_vbuz1 
  tya
  clc
  adc.z x
  // [5] print::idx#0 = main::y#4
  // [6] print::val#0 = main::val1#0
  // [7] call print
  jsr print
  // main::@6
  // [8] main::a#1 = ++ main::a#2 -- vbuyy=_inc_vbuyy 
  iny
  // [9] if(main::a#1!=$65) goto main::@3 -- vbuyy_neq_vbuc1_then_la1 
  cpy #$65
  bne __b3
  // main::@4
  // [10] main::y#1 = ++ main::y#4 -- vbuxx=_inc_vbuxx 
  inx
  // [11] if(main::y#1!=$65) goto main::@2 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$65
  bne __b2
  // main::@5
  // [12] main::x#1 = ++ main::x#7 -- vbuz1=_inc_vbuz1 
  inc.z x
  // [13] if(main::x#1!=$65) goto main::@1 -- vbuz1_neq_vbuc1_then_la1 
  lda #$65
  cmp.z x
  bne __b1
  // main::@return
  // [14] return 
  rts
}

    // code segment
.segment Code
  // print
// void print(__register(X) char idx, __register(A) char val)
print: {

    // constants
  .label SCREEN = $400

    // variables

    // [15] print::SCREEN[print::idx#0] = print::val#0 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN,x
  // print::@return
  // [16] return 
  rts
}

    // File Data Internal or Ignore

