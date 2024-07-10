  // Commodore 64 PRG executable file
.file [name="ternary-3.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests the ternary operator - when the condition is constant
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
  // [1] phi from main::@4 to main::@1 [phi:main::@4->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@4->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] cond::b#0 = main::i#2 -- vbuaa=vbuxx 
  txa
  // [3] call cond
  jsr cond
  // [4] cond::return#0 = cond::return#1
  // main::@5
  // [5] main::$0 = cond::return#0
  // [6] if(main::$0) goto main::@2 -- vboaa_then_la1 
  cmp #0
  bne __b2
  // main::@3
  // [7] m2::i#0 = main::i#2 -- vbuaa=vbuxx 
  txa
  // [8] call m2
  jsr m2
  // [9] m2::return#0 = m2::return#1
  // main::@7
  // [10] main::$2 = m2::return#0
  // [11] phi from main::@6 main::@7 to main::@4 [phi:main::@6/main::@7->main::@4]
  // [11] phi main::$5 = main::$4 [phi:main::@6/main::@7->main::@4#0] -- register_copy 
  // main::@4
__b4:
  // [12] main::SCREEN[main::i#2] = main::$5 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN,x
  // [13] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [14] if(main::i#1!=$a) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$a
  bne __b1
  // main::@return
  // [15] return 
  rts
  // main::@2
__b2:
  // [16] m1::i#0 = main::i#2 -- vbuaa=vbuxx 
  txa
  // [17] call m1
  jsr m1
  // [18] m1::return#0 = m1::return#1
  // main::@6
  // [19] main::$4 = m1::return#0
  jmp __b4
}

    // code segment
.segment Code
  // cond
// __register(A) bool cond(__register(A) char b)
cond: {

    // constants

    // variables

    // [20] cond::return#1 = cond::b#0 < 5 -- vboaa=vbuaa_lt_vbuc1 
  cmp #5
  lda #0
  rol
  eor #1
  // cond::@return
  // [21] return 
  rts
}

    // code segment
.segment Code
  // m1
// __register(A) char m1(__register(A) char i)
m1: {

    // constants

    // variables

    // [24] m1::return#1 = 5 + m1::i#0 -- vbuaa=vbuc1_plus_vbuaa 
  clc
  adc #5
  // m1::@return
  // [25] return 
  rts
}

    // code segment
.segment Code
  // m2
// __register(A) char m2(__register(A) char i)
m2: {

    // constants

    // variables

    // [22] m2::return#1 = $a + m2::i#0 -- vbuaa=vbuc1_plus_vbuaa 
  clc
  adc #$a
  // m2::@return
  // [23] return 
  rts
}

    // File Data Internal or Ignore

