  // Commodore 64 PRG executable file
.file [name="loopnest3.prg", type="prg", segments="Program"]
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

    // variables

    // code segment
.segment Code
  // main
// void main()
main: {

    // constants

    // variables

    // [1] phi from main to main::@1 [phi:main->main::@1]
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuaa=vbuc1 
  lda #0
  // [1] phi from main::@2 to main::@1 [phi:main::@2->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@2->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] b::i#0 = main::i#2
  // [3] call b
  jsr b
  // main::@2
  // [4] main::i#1 = ++ main::i#2 -- vbuaa=_inc_vbuaa 
  clc
  adc #1
  // [5] if(main::i#1!=$65) goto main::@1 -- vbuaa_neq_vbuc1_then_la1 
  cmp #$65
  bne __b1
  // main::@return
  // [6] return 
  rts
}

    // code segment
.segment Code
  // b
// void b(__register(A) char i)
b: {

    // constants

    // variables

    // [7] c::i#0 = b::i#0
  // [8] call c
  // [10] phi from b to c [phi:b->c]
  jsr c
  // b::@return
  // [9] return 
  rts
}

    // code segment
.segment Code
  // c
// void c(__register(A) char i)
c: {

    // constants

    // variables

    // [11] phi from c to c::@1 [phi:c->c::@1]
  // [11] phi c::j#2 = 0 [phi:c->c::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [11] phi from c::@1 to c::@1 [phi:c::@1->c::@1]
  // [11] phi c::j#2 = c::j#1 [phi:c::@1->c::@1#0] -- register_copy 
  // c::@1
__b1:
  // [12] SCREEN[c::j#2] = c::i#0 -- pbuc1_derefidx_vbuxx=vbuaa 
  sta SCREEN,x
  // [13] c::j#1 = ++ c::j#2 -- vbuxx=_inc_vbuxx 
  inx
  // [14] if(c::j#1!=$65) goto c::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$65
  bne __b1
  // c::@return
  // [15] return 
  rts
}

    // File Data Internal or Ignore

