  // Commodore 64 PRG executable file
.file [name="multiply-2s-left.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Check that multiplication by factors of 2 on the left side is converted to shifts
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
  // [3] main::$1 = main::i#2 << 1 -- vbuaa=vbuxx_rol_1 
  txa
  asl
  // [4] (main::SCREEN+1*$28)[main::i#2] = main::$1 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN+1*$28,x
  // [5] main::$2 = main::i#2 << 2 -- vbuaa=vbuxx_rol_2 
  txa
  asl
  asl
  // [6] (main::SCREEN+2*$28)[main::i#2] = main::$2 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN+2*$28,x
  // [7] main::$3 = main::i#2 << 3 -- vbuaa=vbuxx_rol_3 
  txa
  asl
  asl
  asl
  // [8] (main::SCREEN+3*$28)[main::i#2] = main::$3 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN+3*$28,x
  // [9] main::sb#0 = - (signed char)main::i#2 -- vbsaa=_neg_vbsxx 
  // And a single signed byte
  txa
  eor #$ff
  clc
  adc #1
  // [10] main::$5 = main::sb#0 << 1 -- vbsaa=vbsaa_rol_1 
  asl
  // [11] (main::SCREEN+5*$28)[main::i#2] = (char)main::$5 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN+5*$28,x
  // [12] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [13] if(main::i#1!=$b) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$b
  bne __b1
  // main::@return
  // [14] return 
  rts
}

    // File Data Internal or Ignore

