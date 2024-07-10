  // Commodore 64 PRG executable file
.file [name="intermediates-simple.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test intermediate vars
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

  .label i = 2
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi idx#12 = 0 [phi:main->main::@1#0] -- vbuyy=vbuc1 
  ldy #0
  // [1] phi main::i#2 = 0 [phi:main->main::@1#1] -- vbuz1=vbuc1 
  tya
  sta.z i
  // main::@1
__b1:
  // [2] if(main::i#2<5) goto main::@2 -- vbuz1_lt_vbuc1_then_la1 
  lda.z i
  cmp #5
  bcc __b4
  // main::@return
  // [3] return 
  rts
  // [4] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
__b4:
  // [4] phi idx#11 = idx#12 [phi:main::@1->main::@2#0] -- register_copy 
  // [4] phi main::j#2 = 0 [phi:main::@1->main::@2#1] -- vbuxx=vbuc1 
  ldx #0
  // main::@2
__b2:
  // [5] if(main::j#2<5) goto main::@3 -- vbuxx_lt_vbuc1_then_la1 
  cpx #5
  bcc __b3
  // main::@4
  // [6] main::i#1 = ++ main::i#2 -- vbuz1=_inc_vbuz1 
  inc.z i
  // [1] phi from main::@4 to main::@1 [phi:main::@4->main::@1]
  // [1] phi idx#12 = idx#11 [phi:main::@4->main::@1#0] -- register_copy 
  // [1] phi main::i#2 = main::i#1 [phi:main::@4->main::@1#1] -- register_copy 
  jmp __b1
  // main::@3
__b3:
  // [7] main::x#0 = main::i#2 + main::j#2 -- vbuaa=vbuz1_plus_vbuxx 
  txa
  clc
  adc.z i
  // [8] SCREEN[idx#11] = main::x#0 -- pbuc1_derefidx_vbuyy=vbuaa 
  sta SCREEN,y
  // [9] idx#0 = ++ idx#11 -- vbuyy=_inc_vbuyy 
  iny
  // [10] sum::a#0 = main::i#2 -- vbuaa=vbuz1 
  lda.z i
  // [11] sum::b#0 = main::j#2
  // [12] call sum
  jsr sum
  // [13] sum::return#0 = sum::return#1
  // main::@5
  // [14] main::y#0 = sum::return#0
  // [15] SCREEN[idx#0] = main::y#0 -- pbuc1_derefidx_vbuyy=vbuaa 
  sta SCREEN,y
  // [16] idx#1 = ++ idx#0 -- vbuyy=_inc_vbuyy 
  iny
  // [17] main::j#1 = ++ main::j#2 -- vbuxx=_inc_vbuxx 
  inx
  // [4] phi from main::@5 to main::@2 [phi:main::@5->main::@2]
  // [4] phi idx#11 = idx#1 [phi:main::@5->main::@2#0] -- register_copy 
  // [4] phi main::j#2 = main::j#1 [phi:main::@5->main::@2#1] -- register_copy 
  jmp __b2
}

    // code segment
.segment Code
  // sum
// __register(A) char sum(__register(A) char a, __register(X) char b)
sum: {

    // constants

    // variables

    // [18] sum::return#1 = sum::a#0 + sum::b#0 -- vbuaa=vbuaa_plus_vbuxx 
  stx.z $ff
  clc
  adc.z $ff
  // sum::@return
  // [19] return 
  rts
}

    // File Data Internal or Ignore

