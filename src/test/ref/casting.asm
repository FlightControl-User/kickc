  // Commodore 64 PRG executable file
.file [name="casting.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
  // Global constants and variables

    // constants
  .label SCREEN = $400
  .label SCREEN2 = SCREEN+$28*3
  .label SCREEN3 = SCREEN+$28*6
  .label SCREEN4 = SCREEN+$28*9

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::b#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::b#2 = main::b#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] main::b2#0 = $c8 - main::b#2 -- vbuaa=vbuc1_minus_vbuxx 
  //Subtract unsigned byte from unsigned byte
  txa
  eor #$ff
  sec
  adc #$c8
  // [3] SCREEN[main::b#2] = main::b2#0 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN,x
  // [4] main::sb#0 = - (signed char)main::b#2 -- vbsaa=_neg_vbsxx 
  // Cast unsigned byte to signed byte & negate
  txa
  eor #$ff
  clc
  adc #1
  // [5] SCREEN2#0[main::b#2] = (char)main::sb#0 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN2,x
  // [6] main::b#1 = ++ main::b#2 -- vbuxx=_inc_vbuxx 
  inx
  // [7] if(main::b#1!=$65) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$65
  bne __b1
  // [8] phi from main::@1 to main::@2 [phi:main::@1->main::@2]
  // main::@2
  // [9] call w
  // [11] phi from main::@2 to w [phi:main::@2->w]
  jsr w
  // main::@return
  // [10] return 
  rts
}

    // code segment
.segment Code
  // w
// void w()
w: {

    // constants
  .const w1 = $514
  .const w2 = $4e2
  .const b = w1-w2

    // variables

    // [12] phi from w to w::@1 [phi:w->w::@1]
  // [12] phi w::i#2 = 0 [phi:w->w::@1#0] -- vbuyy=vbuc1 
  ldy #0
  // [12] phi from w::@1 to w::@1 [phi:w::@1->w::@1]
  // [12] phi w::i#2 = w::i#1 [phi:w::@1->w::@1#0] -- register_copy 
  // w::@1
__b1:
  // [13] w::b2#0 = (char)$578-$546 + w::i#2 -- vbuxx=vbuc1_plus_vbuyy 
  tya
  tax
  axs #-[$578-$546]
  // [14] SCREEN3#0[w::i#2] = w::b#0 -- pbuc1_derefidx_vbuyy=vbuc2 
  lda #b
  sta SCREEN3,y
  // [15] SCREEN4#0[w::i#2] = w::b2#0 -- pbuc1_derefidx_vbuyy=vbuxx 
  txa
  sta SCREEN4,y
  // [16] w::i#1 = ++ w::i#2 -- vbuyy=_inc_vbuyy 
  iny
  // [17] if(w::i#1!=$b) goto w::@1 -- vbuyy_neq_vbuc1_then_la1 
  cpy #$b
  bne __b1
  // w::@return
  // [18] return 
  rts
}

    // File Data Internal or Ignore

