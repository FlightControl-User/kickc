  // Commodore 64 PRG executable file
.file [name="coalesce-assignment.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests variable coalescing over assignments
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

  .label a = 2
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::idx#3 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi main::a#4 = 0 [phi:main->main::@1#1] -- vbuz1=vbuc1 
  txa
  sta.z a
  // [1] phi from main::@3 to main::@1 [phi:main::@3->main::@1]
  // [1] phi main::idx#3 = main::idx#1 [phi:main::@3->main::@1#0] -- register_copy 
  // [1] phi main::a#4 = main::a#1 [phi:main::@3->main::@1#1] -- register_copy 
  // main::@1
__b1:
  // [2] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // [2] phi main::idx#2 = main::idx#3 [phi:main::@1->main::@2#0] -- register_copy 
  // [2] phi main::d#0 = 0 [phi:main::@1->main::@2#1] -- vbuyy=vbuc1 
  ldy #0
  // [2] phi from main::@2 to main::@2 [phi:main::@2->main::@2]
  // [2] phi main::idx#2 = main::idx#1 [phi:main::@2->main::@2#0] -- register_copy 
  // [2] phi main::d#0 = main::b#1 [phi:main::@2->main::@2#1] -- register_copy 
  // main::@2
__b2:
  // [3] main::f#0 = main::d#0 + main::a#4 -- vbuaa=vbuyy_plus_vbuz1 
  tya
  clc
  adc.z a
  // [4] main::g#0 = main::f#0 + main::f#0 -- vbuaa=vbuaa_plus_vbuaa 
  asl
  // [5] main::SCREEN[main::idx#2] = main::g#0 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN,x
  // [6] main::idx#1 = ++ main::idx#2 -- vbuxx=_inc_vbuxx 
  inx
  // [7] main::b#1 = ++ main::d#0 -- vbuyy=_inc_vbuyy 
  iny
  // [8] if(main::b#1!=6) goto main::@2 -- vbuyy_neq_vbuc1_then_la1 
  cpy #6
  bne __b2
  // main::@3
  // [9] main::a#1 = ++ main::a#4 -- vbuz1=_inc_vbuz1 
  inc.z a
  // [10] if(main::a#1!=6) goto main::@1 -- vbuz1_neq_vbuc1_then_la1 
  lda #6
  cmp.z a
  bne __b1
  // main::@return
  // [11] return 
  rts
}

    // File Data Internal or Ignore

