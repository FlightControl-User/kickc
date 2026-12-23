  // Commodore 64 PRG executable file
.file [name="multiply-ns.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Check that multiplication by constants is converted to shift/add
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

  .label main__21 = 2
  .label main__46 = 3
    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] main::SCREEN[main::i#2] = main::i#2 -- pbuc1_derefidx_vbuxx=vbuxx 
  txa
  sta SCREEN,x
  // [3] main::$16 = main::i#2 << 1 -- vbuaa=vbuxx_rol_1 
  txa
  asl
  // [4] (main::SCREEN+1*$28)[main::i#2] = main::$16 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN+1*$28,x
  // [5] main::$21 = main::$16 + main::i#2 -- vbuz1=vbuaa_plus_vbuxx 
  stx.z $ff
  clc
  adc.z $ff
  sta.z main__21
  // [6] (main::SCREEN+2*$28)[main::i#2] = main::$21 -- pbuc1_derefidx_vbuxx=vbuz1 
  sta SCREEN+2*$28,x
  // [7] main::$18 = main::i#2 << 2 -- vbuaa=vbuxx_rol_2 
  txa
  asl
  asl
  // [8] (main::SCREEN+3*$28)[main::i#2] = main::$18 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN+3*$28,x
  // [9] main::$30 = main::$18 + main::i#2 -- vbuyy=vbuaa_plus_vbuxx 
  stx.z $ff
  clc
  adc.z $ff
  tay
  // [10] (main::SCREEN+4*$28)[main::i#2] = main::$30 -- pbuc1_derefidx_vbuxx=vbuyy 
  tya
  sta SCREEN+4*$28,x
  // [11] main::$25 = main::$21 << 1 -- vbuaa=vbuz1_rol_1 
  lda.z main__21
  asl
  // [12] (main::SCREEN+5*$28)[main::i#2] = main::$25 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN+5*$28,x
  // [13] main::$46 = main::$25 + main::i#2 -- vbuz1=vbuaa_plus_vbuxx 
  stx.z $ff
  clc
  adc.z $ff
  sta.z main__46
  // [14] (main::SCREEN+6*$28)[main::i#2] = main::$46 -- pbuc1_derefidx_vbuxx=vbuz1 
  sta SCREEN+6*$28,x
  // [15] main::$27 = main::i#2 << 3 -- vbuaa=vbuxx_rol_3 
  txa
  asl
  asl
  asl
  // [16] (main::SCREEN+(unsigned int)7*$28)[main::i#2] = main::$27 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN+7*$28,x
  // [17] main::$8 = main::$27 + main::i#2 -- vbuaa=vbuaa_plus_vbuxx 
  stx.z $ff
  clc
  adc.z $ff
  // [18] (main::SCREEN+(unsigned int)8*$28)[main::i#2] = main::$8 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN+8*$28,x
  // [19] main::$34 = main::$30 << 1 -- vbuaa=vbuyy_rol_1 
  tya
  asl
  // [20] (main::SCREEN+(unsigned int)9*$28)[main::i#2] = main::$34 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN+9*$28,x
  // [21] main::$10 = main::$34 + main::i#2 -- vbuaa=vbuaa_plus_vbuxx 
  stx.z $ff
  clc
  adc.z $ff
  // [22] (main::SCREEN+(unsigned int)$a*$28)[main::i#2] = main::$10 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN+$a*$28,x
  // [23] main::$41 = main::$21 << 2 -- vbuaa=vbuz1_rol_2 
  lda.z main__21
  asl
  asl
  // [24] (main::SCREEN+(unsigned int)$b*$28)[main::i#2] = main::$41 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN+$b*$28,x
  // [25] main::$12 = main::$41 + main::i#2 -- vbuaa=vbuaa_plus_vbuxx 
  stx.z $ff
  clc
  adc.z $ff
  // [26] (main::SCREEN+(unsigned int)$c*$28)[main::i#2] = main::$12 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN+$c*$28,x
  // [27] main::$52 = main::$46 << 1 -- vbuaa=vbuz1_rol_1 
  lda.z main__46
  asl
  // [28] (main::SCREEN+(unsigned int)$d*$28)[main::i#2] = main::$52 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN+$d*$28,x
  // [29] main::$14 = main::$52 + main::i#2 -- vbuaa=vbuaa_plus_vbuxx 
  stx.z $ff
  clc
  adc.z $ff
  // [30] (main::SCREEN+(unsigned int)$e*$28)[main::i#2] = main::$14 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN+$e*$28,x
  // [31] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [32] if(main::i#1!=$12) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$12
  bne __b1
  // main::@return
  // [33] return 
  rts
}

    // File Data Internal or Ignore

