  // Commodore 64 PRG executable file
.file [name="flipper-rex2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
  // Global constants and variables

    // constants
  .label RASTER = $d012
  .label SCREEN = $400

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] call prepare
  // [11] phi from main to prepare [phi:main->prepare]
  jsr prepare
  // [2] phi from main main::@5 to main::@1 [phi:main/main::@5->main::@1]
__b3:
  // [2] phi main::c#4 = $19 [phi:main/main::@5->main::@1#0] -- vbuxx=vbuc1 
  ldx #$19
  // [2] phi from main::@1 main::@3 to main::@1 [phi:main::@1/main::@3->main::@1]
  // [2] phi main::c#4 = main::c#4 [phi:main::@1/main::@3->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [3] if(*RASTER!=$fe) goto main::@1 -- _deref_pbuc1_neq_vbuc2_then_la1 
  lda #$fe
  cmp RASTER
  bne __b1
  // main::@2
__b2:
  // [4] if(*RASTER!=$ff) goto main::@2 -- _deref_pbuc1_neq_vbuc2_then_la1 
  lda #$ff
  cmp RASTER
  bne __b2
  // main::@3
  // [5] main::c#1 = -- main::c#4 -- vbuxx=_dec_vbuxx 
  dex
  // [6] if(main::c#1!=0) goto main::@1 -- vbuxx_neq_0_then_la1 
  cpx #0
  bne __b1
  // [7] phi from main::@3 to main::@4 [phi:main::@3->main::@4]
  // main::@4
  // [8] call flip
  // [17] phi from main::@4 to flip [phi:main::@4->flip]
  jsr flip
  // [9] phi from main::@4 to main::@5 [phi:main::@4->main::@5]
  // main::@5
  // [10] call plot
  // [33] phi from main::@5 to plot [phi:main::@5->plot]
  jsr plot
  jmp __b3
}

    // code segment
.segment Code
  // prepare
// Prepare buffer
// void prepare()
prepare: {

    // constants

    // variables

    // [12] phi from prepare to prepare::@1 [phi:prepare->prepare::@1]
  // [12] phi prepare::i#2 = 0 [phi:prepare->prepare::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [12] phi from prepare::@1 to prepare::@1 [phi:prepare::@1->prepare::@1]
  // [12] phi prepare::i#2 = prepare::i#1 [phi:prepare::@1->prepare::@1#0] -- register_copy 
  // prepare::@1
__b1:
  // [13] buffer1[prepare::i#2] = prepare::i#2 -- pbuc1_derefidx_vbuxx=vbuxx 
  txa
  sta buffer1,x
  // [14] prepare::i#1 = ++ prepare::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [15] if(prepare::i#1!=0) goto prepare::@1 -- vbuxx_neq_0_then_la1 
  cpx #0
  bne __b1
  // prepare::@return
  // [16] return 
  rts
}

    // code segment
.segment Code
  // flip
// Flip buffer
// void flip()
flip: {

    // constants

    // variables

  .label r = 2
  .label c = 3
    // [18] phi from flip to flip::@1 [phi:flip->flip::@1]
  // [18] phi flip::r#4 = $10 [phi:flip->flip::@1#0] -- vbuz1=vbuc1 
  lda #$10
  sta.z r
  // [18] phi flip::dstIdx#5 = $f [phi:flip->flip::@1#1] -- vbuxx=vbuc1 
  ldx #$f
  // [18] phi flip::srcIdx#3 = 0 [phi:flip->flip::@1#2] -- vbuyy=vbuc1 
  ldy #0
  // [18] phi from flip::@3 to flip::@1 [phi:flip::@3->flip::@1]
  // [18] phi flip::r#4 = flip::r#1 [phi:flip::@3->flip::@1#0] -- register_copy 
  // [18] phi flip::dstIdx#5 = flip::dstIdx#2 [phi:flip::@3->flip::@1#1] -- register_copy 
  // [18] phi flip::srcIdx#3 = flip::srcIdx#1 [phi:flip::@3->flip::@1#2] -- register_copy 
  // flip::@1
__b1:
  // [19] phi from flip::@1 to flip::@2 [phi:flip::@1->flip::@2]
  // [19] phi flip::c#2 = $10 [phi:flip::@1->flip::@2#0] -- vbuz1=vbuc1 
  lda #$10
  sta.z c
  // [19] phi flip::dstIdx#3 = flip::dstIdx#5 [phi:flip::@1->flip::@2#1] -- register_copy 
  // [19] phi flip::srcIdx#2 = flip::srcIdx#3 [phi:flip::@1->flip::@2#2] -- register_copy 
  // [19] phi from flip::@2 to flip::@2 [phi:flip::@2->flip::@2]
  // [19] phi flip::c#2 = flip::c#1 [phi:flip::@2->flip::@2#0] -- register_copy 
  // [19] phi flip::dstIdx#3 = flip::dstIdx#1 [phi:flip::@2->flip::@2#1] -- register_copy 
  // [19] phi flip::srcIdx#2 = flip::srcIdx#1 [phi:flip::@2->flip::@2#2] -- register_copy 
  // flip::@2
__b2:
  // [20] buffer2[flip::dstIdx#3] = buffer1[flip::srcIdx#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuyy 
  lda buffer1,y
  sta buffer2,x
  // [21] flip::srcIdx#1 = ++ flip::srcIdx#2 -- vbuyy=_inc_vbuyy 
  iny
  // [22] flip::dstIdx#1 = flip::dstIdx#3 + $10 -- vbuxx=vbuxx_plus_vbuc1 
  txa
  axs #-[$10]
  // [23] flip::c#1 = -- flip::c#2 -- vbuz1=_dec_vbuz1 
  dec.z c
  // [24] if(flip::c#1!=0) goto flip::@2 -- vbuz1_neq_0_then_la1 
  lda.z c
  bne __b2
  // flip::@3
  // [25] flip::dstIdx#2 = -- flip::dstIdx#1 -- vbuxx=_dec_vbuxx 
  dex
  // [26] flip::r#1 = -- flip::r#4 -- vbuz1=_dec_vbuz1 
  dec.z r
  // [27] if(flip::r#1!=0) goto flip::@1 -- vbuz1_neq_0_then_la1 
  lda.z r
  bne __b1
  // [28] phi from flip::@3 to flip::@4 [phi:flip::@3->flip::@4]
  // [28] phi flip::i#2 = 0 [phi:flip::@3->flip::@4#0] -- vbuxx=vbuc1 
  ldx #0
  // [28] phi from flip::@4 to flip::@4 [phi:flip::@4->flip::@4]
  // [28] phi flip::i#2 = flip::i#1 [phi:flip::@4->flip::@4#0] -- register_copy 
  // flip::@4
__b4:
  // [29] buffer1[flip::i#2] = buffer2[flip::i#2] -- pbuc1_derefidx_vbuxx=pbuc2_derefidx_vbuxx 
  lda buffer2,x
  sta buffer1,x
  // [30] flip::i#1 = ++ flip::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [31] if(flip::i#1!=0) goto flip::@4 -- vbuxx_neq_0_then_la1 
  cpx #0
  bne __b4
  // flip::@return
  // [32] return 
  rts
}

    // code segment
.segment Code
  // plot
// Plot buffer on screen
// void plot()
plot: {

    // constants

    // variables

  .label line = 4
  .label y = 2
    // [34] phi from plot to plot::@1 [phi:plot->plot::@1]
  // [34] phi plot::y#4 = $10 [phi:plot->plot::@1#0] -- vbuz1=vbuc1 
  lda #$10
  sta.z y
  // [34] phi plot::line#5 = SCREEN+5*$28+$c [phi:plot->plot::@1#1] -- pbuz1=pbuc1 
  lda #<SCREEN+5*$28+$c
  sta.z line
  lda #>SCREEN+5*$28+$c
  sta.z line+1
  // [34] phi plot::i#4 = 0 [phi:plot->plot::@1#2] -- vbuxx=vbuc1 
  ldx #0
  // [34] phi from plot::@4 to plot::@1 [phi:plot::@4->plot::@1]
  // [34] phi plot::y#4 = plot::y#1 [phi:plot::@4->plot::@1#0] -- register_copy 
  // [34] phi plot::line#5 = plot::line#1 [phi:plot::@4->plot::@1#1] -- register_copy 
  // [34] phi plot::i#4 = plot::i#2 [phi:plot::@4->plot::@1#2] -- register_copy 
  // plot::@1
__b1:
  // [35] phi from plot::@1 to plot::@2 [phi:plot::@1->plot::@2]
  // [35] phi plot::i#2 = plot::i#4 [phi:plot::@1->plot::@2#0] -- register_copy 
  // [35] phi plot::x#2 = 0 [phi:plot::@1->plot::@2#1] -- vbuyy=vbuc1 
  ldy #0
  // plot::@2
__b2:
  // [36] if(plot::x#2<$10) goto plot::@3 -- vbuyy_lt_vbuc1_then_la1 
  cpy #$10
  bcc __b3
  // plot::@4
  // [37] plot::line#1 = plot::line#5 + $28 -- pbuz1=pbuz1_plus_vbuc1 
  lda #$28
  clc
  adc.z line
  sta.z line
  bcc !+
  inc.z line+1
!:
  // [38] plot::y#1 = -- plot::y#4 -- vbuz1=_dec_vbuz1 
  dec.z y
  // [39] if(plot::y#1!=0) goto plot::@1 -- vbuz1_neq_0_then_la1 
  lda.z y
  bne __b1
  // plot::@return
  // [40] return 
  rts
  // plot::@3
__b3:
  // [41] plot::line#5[plot::x#2] = buffer1[plot::i#2] -- pbuz1_derefidx_vbuyy=pbuc1_derefidx_vbuxx 
  lda buffer1,x
  sta (line),y
  // [42] plot::i#1 = ++ plot::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [43] plot::x#1 = ++ plot::x#2 -- vbuyy=_inc_vbuyy 
  iny
  // [35] phi from plot::@3 to plot::@2 [phi:plot::@3->plot::@2]
  // [35] phi plot::i#2 = plot::i#1 [phi:plot::@3->plot::@2#0] -- register_copy 
  // [35] phi plot::x#2 = plot::x#1 [phi:plot::@3->plot::@2#1] -- register_copy 
  jmp __b2
}

    // File Data Internal or Ignore
.segment Data
  buffer1: .fill $10*$10, 0
.segment Data
  buffer2: .fill $10*$10, 0

