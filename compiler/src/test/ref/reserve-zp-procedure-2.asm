  // Commodore 64 PRG executable file
.file [name="reserve-zp-procedure-2.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Demonstrates a procedure reserving addresses on zeropage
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

  .label i = 2
    // [0] main::i = 0 -- vbuz1=vbuc1 
  lda #0
  sta.z i
  // main::@1
__b1:
  // [1] sub1::i#0 = main::i -- vbuaa=vbuz1 
  lda.z i
  // [2] call sub1
  jsr sub1
  // [3] sub1::return#0 = sub1::return#1
  // main::@2
  // [4] main::$0 = sub1::return#0
  // [5] main::SCREEN[main::i] = main::$0 -- pbuc1_derefidx_vbuz1=vbuaa 
  ldy.z i
  sta SCREEN,y
  // [6] sub2::i#0 = main::i -- vbuxx=vbuz1 
  ldx.z i
  // [7] call sub2
  jsr sub2
  // [8] sub2::return#0 = sub2::return#1
  // main::@3
  // [9] main::$1 = sub2::return#0
  // [10] (main::SCREEN+$28)[main::i] = main::$1 -- pbuc1_derefidx_vbuz1=vbuaa 
  ldy.z i
  sta SCREEN+$28,y
  // [11] main::i = ++ main::i -- vbuz1=_inc_vbuz1 
  inc.z i
  // [12] if(main::i!=3) goto main::@1 -- vbuz1_neq_vbuc1_then_la1 
  lda #3
  cmp.z i
  bne __b1
  // main::@return
  // [13] return 
  rts
}

    // code segment
.segment Code
  // sub1
// __register(A) char sub1(__register(A) char i)
sub1: {

    // constants

    // variables

    // [14] sub1::return#1 = sub1::i#0 + sub1::i#0 -- vbuaa=vbuaa_plus_vbuaa 
  asl
  // sub1::@return
  // [15] return 
  rts
}

    // code segment
.segment Code
  // sub2
// __register(A) char sub2(__register(X) char i)
sub2: {

    // constants

    // variables

    // [16] sub2::$0 = sub2::i#0 + sub2::i#0 -- vbuaa=vbuxx_plus_vbuxx 
  txa
  asl
  // [17] sub2::return#1 = sub2::$0 + sub2::i#0 -- vbuaa=vbuaa_plus_vbuxx 
  stx.z $ff
  clc
  adc.z $ff
  // sub2::@return
  // [18] return 
  rts
}

    // File Data Internal or Ignore

