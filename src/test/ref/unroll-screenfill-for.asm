  // Commodore 64 PRG executable file
.file [name="unroll-screenfill-for.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Fills the screen using an unrolled inner ranged for()-loop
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
  // [1] phi main::x#4 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi from main::@3 to main::@1 [phi:main::@3->main::@1]
  // [1] phi main::x#4 = main::x#1 [phi:main::@3->main::@1#0] -- register_copy 
  // main::@1
  // main::@2
__b2:
  // [2] main::SCREEN[main::x#4] = main::x#4 -- pbuc1_derefidx_vbuxx=vbuxx 
  txa
  sta SCREEN,x
  // main::@2_1
  // [3] (main::SCREEN+1*$28)[main::x#4] = main::x#4 -- pbuc1_derefidx_vbuxx=vbuxx 
  txa
  sta SCREEN+1*$28,x
  // main::@2_2
  // [4] (main::SCREEN+2*$28)[main::x#4] = main::x#4 -- pbuc1_derefidx_vbuxx=vbuxx 
  txa
  sta SCREEN+2*$28,x
  // main::@2_3
  // [5] (main::SCREEN+3*$28)[main::x#4] = main::x#4 -- pbuc1_derefidx_vbuxx=vbuxx 
  txa
  sta SCREEN+3*$28,x
  // main::@2_4
  // [6] (main::SCREEN+4*$28)[main::x#4] = main::x#4 -- pbuc1_derefidx_vbuxx=vbuxx 
  txa
  sta SCREEN+4*$28,x
  // main::@2_5
  // [7] (main::SCREEN+5*$28)[main::x#4] = main::x#4 -- pbuc1_derefidx_vbuxx=vbuxx 
  txa
  sta SCREEN+5*$28,x
  // main::@2_6
  // [8] (main::SCREEN+6*$28)[main::x#4] = main::x#4 -- pbuc1_derefidx_vbuxx=vbuxx 
  txa
  sta SCREEN+6*$28,x
  // main::@2_7
  // [9] (main::SCREEN+7*$28)[main::x#4] = main::x#4 -- pbuc1_derefidx_vbuxx=vbuxx 
  txa
  sta SCREEN+7*$28,x
  // main::@2_8
  // [10] (main::SCREEN+8*$28)[main::x#4] = main::x#4 -- pbuc1_derefidx_vbuxx=vbuxx 
  txa
  sta SCREEN+8*$28,x
  // main::@2_9
  // [11] (main::SCREEN+9*$28)[main::x#4] = main::x#4 -- pbuc1_derefidx_vbuxx=vbuxx 
  txa
  sta SCREEN+9*$28,x
  // main::@2_10
  // [12] (main::SCREEN+$a*$28)[main::x#4] = main::x#4 -- pbuc1_derefidx_vbuxx=vbuxx 
  txa
  sta SCREEN+$a*$28,x
  // main::@2_11
  // [13] (main::SCREEN+$b*$28)[main::x#4] = main::x#4 -- pbuc1_derefidx_vbuxx=vbuxx 
  txa
  sta SCREEN+$b*$28,x
  // main::@2_12
  // [14] (main::SCREEN+$c*$28)[main::x#4] = main::x#4 -- pbuc1_derefidx_vbuxx=vbuxx 
  txa
  sta SCREEN+$c*$28,x
  // main::@2_13
  // [15] (main::SCREEN+$d*$28)[main::x#4] = main::x#4 -- pbuc1_derefidx_vbuxx=vbuxx 
  txa
  sta SCREEN+$d*$28,x
  // main::@2_14
  // [16] (main::SCREEN+$e*$28)[main::x#4] = main::x#4 -- pbuc1_derefidx_vbuxx=vbuxx 
  txa
  sta SCREEN+$e*$28,x
  // main::@2_15
  // [17] (main::SCREEN+$f*$28)[main::x#4] = main::x#4 -- pbuc1_derefidx_vbuxx=vbuxx 
  txa
  sta SCREEN+$f*$28,x
  // main::@2_16
  // [18] (main::SCREEN+$10*$28)[main::x#4] = main::x#4 -- pbuc1_derefidx_vbuxx=vbuxx 
  txa
  sta SCREEN+$10*$28,x
  // main::@2_17
  // [19] (main::SCREEN+$11*$28)[main::x#4] = main::x#4 -- pbuc1_derefidx_vbuxx=vbuxx 
  txa
  sta SCREEN+$11*$28,x
  // main::@2_18
  // [20] (main::SCREEN+$12*$28)[main::x#4] = main::x#4 -- pbuc1_derefidx_vbuxx=vbuxx 
  txa
  sta SCREEN+$12*$28,x
  // main::@2_19
  // [21] (main::SCREEN+$13*$28)[main::x#4] = main::x#4 -- pbuc1_derefidx_vbuxx=vbuxx 
  txa
  sta SCREEN+$13*$28,x
  // main::@2_20
  // [22] (main::SCREEN+$14*$28)[main::x#4] = main::x#4 -- pbuc1_derefidx_vbuxx=vbuxx 
  txa
  sta SCREEN+$14*$28,x
  // main::@2_21
  // [23] (main::SCREEN+$15*$28)[main::x#4] = main::x#4 -- pbuc1_derefidx_vbuxx=vbuxx 
  txa
  sta SCREEN+$15*$28,x
  // main::@2_22
  // [24] (main::SCREEN+$16*$28)[main::x#4] = main::x#4 -- pbuc1_derefidx_vbuxx=vbuxx 
  txa
  sta SCREEN+$16*$28,x
  // main::@2_23
  // [25] (main::SCREEN+$17*$28)[main::x#4] = main::x#4 -- pbuc1_derefidx_vbuxx=vbuxx 
  txa
  sta SCREEN+$17*$28,x
  // main::@2_24
  // [26] (main::SCREEN+$18*$28)[main::x#4] = main::x#4 -- pbuc1_derefidx_vbuxx=vbuxx 
  txa
  sta SCREEN+$18*$28,x
  // main::@3
  // [27] main::x#1 = ++ main::x#4 -- vbuxx=_inc_vbuxx 
  inx
  // [28] if(main::x#1!=$28) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$28
  bne __b2
  // main::@return
  // [29] return 
  rts
}

    // File Data Internal or Ignore

