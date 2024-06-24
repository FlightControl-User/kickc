  // Commodore 64 PRG executable file
.file [name="inline-assignment.prg", type="prg", segments="Program"]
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
  // [1] phi main::a#1 = 0 [phi:main->main::@1#0] -- vbuxx=vbuc1 
  ldx #0
  // [1] phi from main::@1 to main::@1 [phi:main::@1->main::@1]
  // [1] phi main::a#1 = main::i#1 [phi:main::@1->main::@1#0] -- register_copy 
  // main::@1
__b1:
  // [2] SCREEN[main::a#1] = main::a#1 -- pbuc1_derefidx_vbuxx=vbuxx 
  txa
  sta SCREEN,x
  // [3] (SCREEN+$50)[main::a#1] = main::a#1 -- pbuc1_derefidx_vbuxx=vbuxx 
  txa
  sta SCREEN+$50,x
  // [4] main::i#1 = ++ main::a#1 -- vbuxx=_inc_vbuxx 
  inx
  // [5] if(main::i#1!=$28) goto main::@1 -- vbuxx_neq_vbuc1_then_la1 
  cpx #$28
  bne __b1
  // main::@return
  // [6] return 
  rts
}

    // File Data Internal or Ignore

