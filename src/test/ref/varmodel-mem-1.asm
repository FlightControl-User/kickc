  // Commodore 64 PRG executable file
.file [name="varmodel-mem-1.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Test that memory model "mem" affects intermediates
  // Global constants and variables

    // constants

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants
  // A local pointer 
  .label SCREEN = $400

    // variables

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
// A local counter
  // [1] phi from main::@3 to main::@1 [phi:main::@3->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@3->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] sum::a#0 = main::i#2 -- vbuaa=vbuxx 
  txa
  // [3] sum::b#0 = main::i#2
  // [4] call sum
  // [17] phi from main::@1 to sum [phi:main::@1->sum]
  // [17] phi sum::b#2 = sum::b#0 [phi:main::@1->sum#0] -- register_copy 
  // [17] phi sum::a#2 = sum::a#0 [phi:main::@1->sum#1] -- register_copy 
  jsr sum
  // [5] sum::return#0 = sum::return#2
  // main::@2
  // [6] main::$1 = sum::return#0 -- vbum1=vbuaa 
  sta main__1
  // [7] sum::a#1 = main::i#2 -- vbuaa=vbuxx 
  txa
  // [8] sum::b#1 = main::i#2
  // [9] call sum
  // [17] phi from main::@2 to sum [phi:main::@2->sum]
  // [17] phi sum::b#2 = sum::b#1 [phi:main::@2->sum#0] -- register_copy 
  // [17] phi sum::a#2 = sum::a#1 [phi:main::@2->sum#1] -- register_copy 
  jsr sum
  // [10] sum::return#1 = sum::return#2
  // main::@3
  // [11] main::$2 = sum::return#1
  // [12] main::$3 = main::$1 + main::$2 -- vbuaa=vbum1_plus_vbuaa 
  clc
  adc main__1
  // [13] main::SCREEN[main::i#2] = main::$3 -- pbuc1_derefidx_vbuxx=vbuaa 
  // Generates an intermediate
  sta SCREEN,x
  // [14] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [15] if(main::i#1!=6) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #6
  bne __b1
  // main::@return
  // [16] return 
  rts
.segment Data
  main__1: .byte 0
}

    // code segment
.segment Code
  // sum
// __register(A) char sum(__register(A) char a, __register(X) char b)
sum: {

    // constants

    // variables

    // [18] sum::return#2 = sum::a#2 + sum::b#2 -- vbuaa=vbuaa_plus_vbuxx 
  stx.z $ff
  clc
  adc.z $ff
  // sum::@return
  // [19] return 
  rts
}

    // File Data Internal or Ignore

