  // Commodore 64 PRG executable file
.file [name="loop-while-continue.prg", type="prg", segments="Program"]
.segmentdef Program [segments="Basic, Code, Data"]
.segmentdef Basic [start=$0801]
.segmentdef Code [start=$80d]
.segmentdef Data [startAfter="Code"]
.segment Basic
:BasicUpstart(main)
    // File Comments
// Tests break statement in a simple loop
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
  // [1] phi main::i#2 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi from main::@2 main::@3 to main::@1 [phi:main::@2/main::@3->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@2/main::@3->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [3] if(main::i#1<$28*6) goto main::@2 -- vbuxx_lt_vbuc1_then_la1 
  cpx #$28*6
  bcc __b2
  // main::@return
  // [4] return 
  rts
  // main::@2
__b2:
  // [5] if(SCREEN[main::i#1]==' ') goto main::@1 -- pbuc1_derefidx_vbuxx_eq_vbuc2_then_la1 
  lda SCREEN,x
  cmp #' '
  beq __b1
  // main::@3
  // [6] SCREEN[main::i#1] = ++ SCREEN[main::i#1] -- pbuc1_derefidx_vbuxx=_inc_pbuc1_derefidx_vbuxx 
  inc SCREEN,x
  jmp __b1
}

    // File Data Internal or Ignore

