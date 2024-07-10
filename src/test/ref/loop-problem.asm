  // Commodore 64 PRG executable file
.file [name="loop-problem.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// A simple loop results in NullPointerException during loop analysis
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

    // [0] *SCREEN = '0' -- _deref_pbuc1=vbuc2 
  lda #'0'
  sta SCREEN
  // [1] call d
  jsr d
  // [2] phi from main to main::@1 [phi:main->main::@1]
  // main::@1
  // [3] call b
  // [7] phi from main::@1 to b [phi:main::@1->b]
  jsr b
  // main::@return
  // [4] return 
  rts
}

    // code segment
.segment Code
  // b
// void b()
b: {

    // constants

    // variables

    // [8] phi from b to b::@1 [phi:b->b::@1]
  // [8] phi b::i#2 = 0 [phi:b->b::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [8] phi from b::@2 to b::@1 [phi:b::@2->b::@1]
  // [8] phi b::i#2 = b::i#1 [phi:b::@2->b::@1#0] -- register_copy 
  // b::@1
__b1:
  // [9] call d
  jsr d
  // b::@2
  // [10] b::i#1 = ++ b::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [11] if(b::i#1!=4) goto b::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #4
  bne __b1
  // b::@return
  // [12] return 
  rts
}

    // code segment
.segment Code
  // d
// void d()
d: {

    // constants

    // variables

    // [5] *SCREEN = ++ *SCREEN -- _deref_pbuc1=_inc__deref_pbuc1 
  inc SCREEN
  // d::@return
  // [6] return 
  rts
}

    // File Data Internal or Ignore

