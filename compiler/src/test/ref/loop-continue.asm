  // Commodore 64 PRG executable file
.file [name="loop-continue.prg", type="prg", segments="Program"]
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
  // [1] phi from main::@3 to main::@1 [phi:main::@3->main::@1]
  // [1] phi main::i#2 = main::i#1 [phi:main::@3->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] if(SCREEN[main::i#2]==' ') goto main::@3 -- pbuc1_derefidx_vbuxx_eq_vbuc2_then_la1 
  lda SCREEN,x
  cmp #' '
  beq __b3
  // main::@2
  // [3] SCREEN[main::i#2] = ++ SCREEN[main::i#2] -- pbuc1_derefidx_vbuxx=_inc_pbuc1_derefidx_vbuxx 
  inc SCREEN,x
  // main::@3
__b3:
  // [4] main::i#1 = ++ main::i#2 -- vbuxx=_inc_vbuxx 
  inx
  // [5] if(main::i#1!=$28*6+1) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$28*6+1
  bne __b1
  // main::@return
  // [6] return 
  rts
}

    // File Data Internal or Ignore

